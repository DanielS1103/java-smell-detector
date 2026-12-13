import * as vscode from 'vscode';
import { RULE_INFO } from './rules';

type Level = 'error' | 'warning' | 'info';

export interface VisualSettings {
    inlineMessages: boolean;
    highlightLines: boolean;
    gutterIcons: boolean;
}

const ICON: Record<Level, string> = { error: '✖', warning: '⚠', info: 'ℹ' };
const MAX_INLINE = 110;

function level(severity: vscode.DiagnosticSeverity): Level {
    if (severity === vscode.DiagnosticSeverity.Error) {
        return 'error';
    }
    return severity === vscode.DiagnosticSeverity.Warning ? 'warning' : 'info';
}

/**
 * Hace más visibles los hallazgos en el editor, además del subrayado normal:
 *  - el mensaje al final de la línea (como la extensión Error Lens),
 *  - la línea coloreada según la severidad,
 *  - un ícono en el margen izquierdo (gutter),
 *  - una marca en la barra de desplazamiento.
 * Los colores se definen en package.json (contributes.colors), así se adaptan al tema claro u oscuro.
 */
export class SmellDecorator implements vscode.Disposable {
    private types = new Map<Level, vscode.TextEditorDecorationType>();
    private settings: VisualSettings = { inlineMessages: true, highlightLines: true, gutterIcons: true };

    constructor(
        private readonly collection: vscode.DiagnosticCollection,
        private readonly extensionUri: vscode.Uri,
    ) {}

    /** (Re)crea los tipos de decoración según los Settings. */
    configure(settings: VisualSettings): void {
        this.settings = settings;
        this.disposeTypes();
        for (const lv of ['error', 'warning', 'info'] as Level[]) {
            const options: vscode.DecorationRenderOptions = {
                overviewRulerColor: new vscode.ThemeColor(`smelllens.${lv}Foreground`),
                overviewRulerLane: vscode.OverviewRulerLane.Right,
                after: {
                    margin: '0 0 0 2.5em',
                    color: new vscode.ThemeColor(`smelllens.${lv}Foreground`),
                    fontStyle: 'italic',
                },
            };
            if (settings.highlightLines) {
                options.isWholeLine = true;
                options.backgroundColor = new vscode.ThemeColor(`smelllens.${lv}LineBackground`);
            }
            if (settings.gutterIcons) {
                options.gutterIconPath = vscode.Uri.joinPath(this.extensionUri, 'media', `${lv}.svg`);
                options.gutterIconSize = '80%';
            }
            this.types.set(lv, vscode.window.createTextEditorDecorationType(options));
        }
        this.refreshAll();
    }

    refreshAll(): void {
        for (const editor of vscode.window.visibleTextEditors) {
            this.refresh(editor);
        }
    }

    /** Dibuja las decoraciones de un editor a partir de los diagnósticos de SmellLens. */
    refresh(editor: vscode.TextEditor): void {
        const doc = editor.document;
        const diagnostics = this.collection.get(doc.uri) ?? [];

        // Una sola decoración por línea, con la severidad más alta de esa línea.
        const byLine = new Map<number, vscode.Diagnostic[]>();
        for (const d of diagnostics) {
            const line = d.range.start.line;
            if (line < doc.lineCount) {
                byLine.set(line, [...(byLine.get(line) ?? []), d]);
            }
        }

        const ranges: Record<Level, vscode.DecorationOptions[]> = { error: [], warning: [], info: [] };
        for (const [line, diags] of byLine) {
            diags.sort((a, b) => a.severity - b.severity); // Error (0) primero
            const lv = level(diags[0].severity);
            const end = doc.lineAt(line).range.end;
            const option: vscode.DecorationOptions = { range: new vscode.Range(end, end) };
            if (this.settings.highlightLines) {
                option.range = doc.lineAt(line).range;
            }
            if (this.settings.inlineMessages) {
                option.renderOptions = { after: { contentText: inlineText(diags, lv) } };
            }
            ranges[lv].push(option);
        }
        for (const [lv, type] of this.types) {
            editor.setDecorations(type, ranges[lv]);
        }
    }

    private disposeTypes(): void {
        for (const type of this.types.values()) {
            type.dispose();
        }
        this.types.clear();
    }

    dispose(): void {
        this.disposeTypes();
    }
}

function inlineText(diags: vscode.Diagnostic[], lv: Level): string {
    const first = diags[0];
    const rule = String(typeof first.code === 'object' ? first.code.value : first.code ?? '');
    const title = RULE_INFO[rule]?.title ?? rule;
    let text = `${ICON[lv]} ${title}: ${first.message}`;
    if (text.length > MAX_INLINE) {
        text = text.slice(0, MAX_INLINE - 1) + '…';
    }
    if (diags.length > 1) {
        text += `   (+${diags.length - 1} más)`;
    }
    return text;
}

/** Tooltip con la explicación de la regla: qué es, por qué importa y cómo corregirlo. */
export class SmellHoverProvider implements vscode.HoverProvider {
    constructor(
        private readonly collection: vscode.DiagnosticCollection,
        private readonly enabled: () => boolean,
    ) {}

    provideHover(document: vscode.TextDocument, position: vscode.Position): vscode.Hover | undefined {
        if (!this.enabled()) {
            return undefined;
        }
        const diags = (this.collection.get(document.uri) ?? [])
            .filter((d) => d.range.start.line === position.line);
        if (diags.length === 0) {
            return undefined;
        }
        const md = new vscode.MarkdownString(undefined, true);
        diags.forEach((d, i) => {
            const rule = String(typeof d.code === 'object' ? d.code.value : d.code ?? '');
            const info = RULE_INFO[rule];
            const lv = level(d.severity);
            if (i > 0) {
                md.appendMarkdown('\n\n---\n\n');
            }
            md.appendMarkdown(`**SmellLens** · ${ICON[lv]} ${info ? `${info.id} · ${info.title}` : rule}\n\n`);
            md.appendText(d.message);
            if (info) {
                md.appendMarkdown(`\n\n**Por qué importa:** ${info.why}\n\n**Cómo corregirlo:** ${info.fix}`);
                if (info.example) {
                    md.appendMarkdown('\n\n');
                    md.appendCodeblock(info.example, 'java');
                }
            }
        });
        return new vscode.Hover(md);
    }
}
