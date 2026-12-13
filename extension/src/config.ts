import * as path from 'path';
import * as vscode from 'vscode';

/** Nombres de los umbrales: son los mismos en los Settings y en los argumentos del CLI. */
export const THRESHOLDS = [
    'maxMethodLines',
    'maxParams',
    'maxNesting',
    'maxComplexity',
    'maxMethods',
    'maxFields',
] as const;

/** Nombres de las reglas (campo "rule" del JSON). */
export const RULES = [
    'LongMethod',
    'TooManyParameters',
    'DeepNesting',
    'CyclomaticComplexity',
    'EmptyCatch',
    'MagicNumber',
    'GodClass',
    'NamingConvention',
    'DebugOutput',
    'SwitchWithoutDefault',
] as const;

export interface Settings {
    javaPath: string;
    jarPath: string;
    analyzeOnOpen: boolean;
    analyzeOnSave: boolean;
    /** Argumentos para el CLI: umbrales y reglas desactivadas. */
    cliArgs: string[];
}

/** Lee los Settings de la extensión y los traduce a argumentos del analizador. */
export function readSettings(context: vscode.ExtensionContext, scope?: vscode.Uri): Settings {
    const cfg = vscode.workspace.getConfiguration('smelllens', scope);

    const cliArgs: string[] = [];
    for (const name of THRESHOLDS) {
        const value = cfg.get<number>(name);
        if (typeof value === 'number' && Number.isFinite(value)) {
            cliArgs.push(`--${name}`, String(Math.max(0, Math.floor(value))));
        }
    }
    const disabled = RULES.filter((rule) => cfg.get<boolean>(`rules.${rule}`, true) === false);
    if (disabled.length > 0) {
        cliArgs.push('--disable', disabled.join(','));
    }

    let jarPath = cfg.get<string>('analyzerJar', '').trim();
    if (!jarPath) {
        jarPath = context.asAbsolutePath(path.join('server', 'analyzer.jar'));
    } else if (!path.isAbsolute(jarPath)) {
        const folder = vscode.workspace.workspaceFolders?.[0];
        if (folder) {
            jarPath = path.join(folder.uri.fsPath, jarPath);
        }
    }

    return {
        javaPath: cfg.get<string>('javaPath', 'java').trim() || 'java',
        jarPath,
        analyzeOnOpen: cfg.get<boolean>('analyzeOnOpen', true),
        analyzeOnSave: cfg.get<boolean>('analyzeOnSave', true),
        cliArgs,
    };
}

/** Ajustes de visualización: no requieren volver a analizar, solo redibujar. */
export const VISUAL_SETTINGS = ['inlineMessages', 'highlightLines', 'gutterIcons', 'explainOnHover'] as const;

export function readVisualSettings(): {
    inlineMessages: boolean;
    highlightLines: boolean;
    gutterIcons: boolean;
    explainOnHover: boolean;
} {
    const cfg = vscode.workspace.getConfiguration('smelllens');
    return {
        inlineMessages: cfg.get<boolean>('inlineMessages', true),
        highlightLines: cfg.get<boolean>('highlightLines', true),
        gutterIcons: cfg.get<boolean>('gutterIcons', true),
        explainOnHover: cfg.get<boolean>('explainOnHover', true),
    };
}
