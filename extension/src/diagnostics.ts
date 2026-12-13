import * as path from 'path';
import * as vscode from 'vscode';
import { Finding } from './runner';

const SEVERITY: Record<string, vscode.DiagnosticSeverity> = {
    error: vscode.DiagnosticSeverity.Error,
    warning: vscode.DiagnosticSeverity.Warning,
    info: vscode.DiagnosticSeverity.Information,
};

/**
 * Convierte un hallazgo en un Diagnostic de VS Code.
 * ANTLR numera las líneas desde 1 y VS Code desde 0: por eso se resta 1 a `line`.
 * Las columnas ya empiezan en 0 en ambos.
 */
export function toDiagnostic(f: Finding, document?: vscode.TextDocument): vscode.Diagnostic {
    const line = Math.max(0, f.line - 1);
    const startCol = Math.max(0, f.column);
    let endCol: number;
    if (typeof f.length === 'number' && f.length > 0) {
        endCol = startCol + f.length;
    } else if (document && line < document.lineCount) {
        endCol = document.lineAt(line).range.end.character; // hasta el fin de la línea
    } else {
        endCol = startCol + 1;
    }
    const range = new vscode.Range(line, startCol, line, Math.max(endCol, startCol + 1));
    const diagnostic = new vscode.Diagnostic(range, f.message, SEVERITY[f.severity] ?? vscode.DiagnosticSeverity.Warning);
    diagnostic.source = 'SmellLens';
    diagnostic.code = f.rule;
    return diagnostic;
}

/** Agrupa los hallazgos por archivo (Uri), resolviendo rutas relativas contra `cwd`. */
export function groupByFile(findings: Finding[], cwd: string): Map<string, { uri: vscode.Uri; findings: Finding[] }> {
    const groups = new Map<string, { uri: vscode.Uri; findings: Finding[] }>();
    for (const f of findings) {
        const fsPath = path.isAbsolute(f.file) ? f.file : path.resolve(cwd, f.file);
        const uri = vscode.Uri.file(fsPath);
        const key = uri.toString();
        let group = groups.get(key);
        if (!group) {
            group = { uri, findings: [] };
            groups.set(key, group);
        }
        group.findings.push(f);
    }
    return groups;
}
