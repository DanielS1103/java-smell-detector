import { execFile } from 'child_process';
import * as fs from 'fs';

/** Un hallazgo tal como lo imprime el analizador (ver docs/contrato-json.md). */
export interface Finding {
    rule: string;
    severity: 'error' | 'warning' | 'info';
    message: string;
    file: string;
    /** Línea inicial, desde 1 (convención de ANTLR). */
    line: number;
    /** Columna inicial, desde 0. */
    column: number;
    /** Línea final del smell, desde 1. */
    endLine: number;
    /** Opcional: caracteres a subrayar desde `column` en la línea `line`. */
    length?: number;
}

export class AnalyzerError extends Error {}

export interface RunOptions {
    javaPath: string;
    jarPath: string;
    args: string[];
    /** Archivos o carpetas a analizar. */
    targets: string[];
    /** Carpeta de trabajo; las rutas relativas del JSON se resuelven contra ella. */
    cwd: string;
}

/** Ejecuta `java -jar analyzer.jar ...` y devuelve los hallazgos parseados. */
export function runAnalyzer(opts: RunOptions): Promise<Finding[]> {
    if (!fs.existsSync(opts.jarPath)) {
        return Promise.reject(new AnalyzerError(
            `No se encontró el analizador en "${opts.jarPath}". Revisa el ajuste smelllens.analyzerJar.`));
    }
    const args = ['-jar', opts.jarPath, ...opts.args, ...opts.targets];
    return new Promise((resolve, reject) => {
        execFile(opts.javaPath, args, {
            cwd: opts.cwd,
            encoding: 'utf8',
            maxBuffer: 64 * 1024 * 1024,
            windowsHide: true,
        }, (error, stdout, stderr) => {
            if (error) {
                const code = (error as NodeJS.ErrnoException).code;
                if (code === 'ENOENT') {
                    reject(new AnalyzerError(
                        `No se encontró Java ("${opts.javaPath}"). Instala un JDK 17+ o configura smelllens.javaPath.`));
                } else {
                    const detail = (stderr || error.message).trim();
                    reject(new AnalyzerError(`El analizador terminó con error: ${detail}`));
                }
                return;
            }
            try {
                const parsed = JSON.parse(stdout);
                if (!Array.isArray(parsed)) {
                    throw new Error('la salida no es un arreglo JSON');
                }
                resolve(parsed as Finding[]);
            } catch (e) {
                reject(new AnalyzerError(
                    `No se pudo leer el JSON del analizador (${(e as Error).message}): ${stdout.slice(0, 200)}`));
            }
        });
    });
}
