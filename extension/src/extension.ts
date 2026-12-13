import * as path from 'path';
import * as vscode from 'vscode';
import { readSettings, readVisualSettings, VISUAL_SETTINGS } from './config';
import { SmellDecorator, SmellHoverProvider } from './decorations';
import { groupByFile, toDiagnostic } from './diagnostics';
import { AnalyzerError, runAnalyzer } from './runner';

let collection: vscode.DiagnosticCollection;
let output: vscode.OutputChannel;
let status: vscode.StatusBarItem;
let extensionContext: vscode.ExtensionContext;
let decorator: SmellDecorator;

/** Número de ejecución más reciente por archivo: descarta resultados viejos si se guarda varias veces seguidas. */
const latestRun = new Map<string, number>();
let runCounter = 0;
/** Si ya se analizó el proyecto completo, al cambiar los Settings se vuelve a analizar todo. */
let workspaceAnalyzed = false;
let lastErrorShown = '';

export function activate(context: vscode.ExtensionContext): void {
    extensionContext = context;
    collection = vscode.languages.createDiagnosticCollection('smelllens');
    output = vscode.window.createOutputChannel('SmellLens');
    status = vscode.window.createStatusBarItem(vscode.StatusBarAlignment.Left, 50);
    status.command = 'smelllens.analyzeWorkspace';
    status.tooltip = 'SmellLens: clic para analizar todo el proyecto';
    context.subscriptions.push(collection, output, status);

    // Visualización en el editor: mensaje al final de la línea, color de línea, ícono y tooltip.
    decorator = new SmellDecorator(collection, context.extensionUri);
    decorator.configure(readVisualSettings());
    context.subscriptions.push(
        decorator,
        vscode.languages.registerHoverProvider(
            { language: 'java', scheme: 'file' },
            new SmellHoverProvider(collection, () => readVisualSettings().explainOnHover)),
        vscode.window.onDidChangeVisibleTextEditors(() => decorator.refreshAll()),
        vscode.languages.onDidChangeDiagnostics(() => decorator.refreshAll()),
    );

    context.subscriptions.push(
        vscode.commands.registerCommand('smelllens.analyzeWorkspace', analyzeWorkspace),
        vscode.commands.registerCommand('smelllens.analyzeFile', () => {
            const doc = vscode.window.activeTextEditor?.document;
            if (doc && isJava(doc)) {
                void analyzeDocument(doc, true);
            } else {
                void vscode.window.showInformationMessage('SmellLens: abre un archivo .java para analizarlo.');
            }
        }),
        vscode.commands.registerCommand('smelllens.clear', () => {
            collection.clear();
            workspaceAnalyzed = false;
            updateStatus();
        }),

        vscode.workspace.onDidOpenTextDocument((doc) => {
            if (isJava(doc) && readSettings(context, doc.uri).analyzeOnOpen) {
                void analyzeDocument(doc);
            }
        }),
        vscode.workspace.onDidSaveTextDocument((doc) => {
            if (isJava(doc) && readSettings(context, doc.uri).analyzeOnSave) {
                void analyzeDocument(doc);
            }
        }),
        vscode.workspace.onDidChangeConfiguration((e) => {
            const visualOnly = VISUAL_SETTINGS.some((k) => e.affectsConfiguration(`smelllens.${k}`));
            if (visualOnly) {
                decorator.configure(readVisualSettings());
            } else if (e.affectsConfiguration('smelllens')) {
                output.appendLine('Cambió la configuración: se vuelve a analizar.');
                void reanalyzeAll();
            }
        }),
    );

    // Archivos que ya estaban abiertos cuando se activó la extensión.
    for (const doc of vscode.workspace.textDocuments) {
        if (isJava(doc) && readSettings(context, doc.uri).analyzeOnOpen) {
            void analyzeDocument(doc);
        }
    }
    updateStatus();
}

export function deactivate(): void {
    // Los recursos se liberan con context.subscriptions.
}

function isJava(doc: vscode.TextDocument): boolean {
    return doc.uri.scheme === 'file' && (doc.languageId === 'java' || doc.fileName.endsWith('.java'));
}

/** Analiza un solo archivo y reemplaza sus diagnósticos. */
async function analyzeDocument(doc: vscode.TextDocument, showErrors = false): Promise<void> {
    const key = doc.uri.toString();
    const run = ++runCounter;
    latestRun.set(key, run);

    const settings = readSettings(extensionContext, doc.uri);
    const folder = vscode.workspace.getWorkspaceFolder(doc.uri);
    const cwd = folder?.uri.fsPath ?? path.dirname(doc.uri.fsPath);
    const started = Date.now();
    try {
        const findings = await runAnalyzer({
            javaPath: settings.javaPath,
            jarPath: settings.jarPath,
            args: settings.cliArgs,
            targets: [doc.uri.fsPath],
            cwd,
        });
        if (latestRun.get(key) !== run) {
            return; // llegó un resultado más reciente
        }
        const diagnostics = findings.map((f) => toDiagnostic(f, doc));
        collection.set(doc.uri, diagnostics);
        output.appendLine(`${path.basename(doc.fileName)}: ${findings.length} hallazgo(s) en ${Date.now() - started} ms`);
        updateStatus();
    } catch (e) {
        reportError(e, showErrors);
    }
}

/** Comando «SmellLens: Analizar proyecto»: analiza todas las carpetas del workspace. */
async function analyzeWorkspace(): Promise<void> {
    const folders = vscode.workspace.workspaceFolders;
    if (!folders || folders.length === 0) {
        void vscode.window.showInformationMessage('SmellLens: abre una carpeta para analizar el proyecto.');
        return;
    }
    await vscode.window.withProgress({
        location: vscode.ProgressLocation.Notification,
        title: 'SmellLens: analizando el proyecto…',
    }, async () => {
        let total = 0;
        let files = 0;
        for (const folder of folders) {
            const settings = readSettings(extensionContext, folder.uri);
            const cwd = folder.uri.fsPath;
            try {
                const findings = await runAnalyzer({
                    javaPath: settings.javaPath,
                    jarPath: settings.jarPath,
                    args: settings.cliArgs,
                    targets: ['.'],
                    cwd,
                });
                // Se limpian los diagnósticos previos de esta carpeta y se ponen los nuevos.
                collection.forEach((uri) => {
                    if (vscode.workspace.getWorkspaceFolder(uri)?.uri.toString() === folder.uri.toString()) {
                        collection.delete(uri);
                    }
                });
                for (const { uri, findings: group } of groupByFile(findings, cwd).values()) {
                    const doc = vscode.workspace.textDocuments.find((d) => d.uri.toString() === uri.toString());
                    collection.set(uri, group.map((f) => toDiagnostic(f, doc)));
                    files++;
                }
                total += findings.length;
            } catch (e) {
                reportError(e, true);
                return;
            }
        }
        workspaceAnalyzed = true;
        updateStatus();
        output.appendLine(`Proyecto: ${total} hallazgo(s) en ${files} archivo(s).`);
        void vscode.window.showInformationMessage(
            `SmellLens: ${total} hallazgo(s) en ${files} archivo(s). Revisa el panel Problems.`);
    });
}

/** Tras cambiar los Settings: vuelve a analizar el proyecto o los archivos abiertos. */
async function reanalyzeAll(): Promise<void> {
    if (workspaceAnalyzed) {
        await analyzeWorkspace();
        return;
    }
    const docs = vscode.workspace.textDocuments.filter(isJava);
    await Promise.all(docs.map((d) => analyzeDocument(d)));
}

function updateStatus(): void {
    let count = 0;
    collection.forEach((_uri, diagnostics) => {
        count += diagnostics.length;
    });
    status.text = `$(search) SmellLens: ${count}`;
    status.show();
}

function reportError(e: unknown, force: boolean): void {
    const message = e instanceof AnalyzerError ? e.message : `Error inesperado: ${String(e)}`;
    output.appendLine(`[error] ${message}`);
    // Para no molestar en cada guardado, el mismo error se muestra una sola vez (salvo comandos explícitos).
    if (force || message !== lastErrorShown) {
        lastErrorShown = message;
        void vscode.window.showErrorMessage(`SmellLens: ${message}`, 'Ver salida').then((choice) => {
            if (choice) {
                output.show();
            }
        });
    }
}
