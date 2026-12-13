# Contrato JSON entre el analizador y la extensión

El analizador (`java -jar analyzer.jar <archivo|carpeta>... [opciones]`) imprime por la salida
estándar, en UTF-8, **un arreglo JSON** con un objeto por hallazgo:

```json
[{"rule": "LongMethod", "severity": "warning",
  "message": "El método 'procesar' tiene 41 líneas (máx. 30)",
  "file": "src/Pedido.java", "line": 32, "column": 18, "endLine": 72, "length": 8}]
```

| Campo | Tipo | Descripción |
|---|---|---|
| `rule` | string | Nombre de la regla (ver la tabla de abajo) o `ParseError` si hay un error de sintaxis |
| `severity` | string | `error`, `warning` o `info` |
| `message` | string | Mensaje en español para el usuario |
| `file` | string | Ruta del archivo con `/`: relativa a la carpeta de trabajo si está dentro de ella; si no, absoluta |
| `line` | int | Línea inicial, **desde 1** (ANTLR). La extensión le resta 1 |
| `column` | int | Columna inicial, desde 0 (igual en ANTLR y en VS Code) |
| `endLine` | int | Línea final del smell, desde 1 (p. ej. el final del método largo) |
| `length` | int | *Opcional (extensión del contrato)*: caracteres a subrayar desde `column` en la línea `line`. Si falta, la extensión subraya hasta el fin de la línea |

Código de salida: `0` si el análisis se hizo (haya o no hallazgos); `2` si hay un error de uso
(opción desconocida, valor inválido, archivo inexistente).

## Reglas y opciones

| Id | `rule` | Severidad | Umbral (opción del CLI) | Por defecto |
|---|---|---|---|---|
| R1 | LongMethod | warning | `--maxMethodLines` | 30 |
| R2 | TooManyParameters | warning | `--maxParams` | 4 |
| R3 | DeepNesting | warning | `--maxNesting` | 3 |
| R4 | CyclomaticComplexity | warning | `--maxComplexity` | 10 |
| R5 | EmptyCatch | warning | — | — |
| R6 | MagicNumber | info | — | — |
| R7 | GodClass | warning | `--maxMethods` / `--maxFields` | 20 / 15 |
| R8 | NamingConvention | info | — | — |
| R9 | DebugOutput | info | — | — |
| R10 | SwitchWithoutDefault | warning | — | — |

Otras opciones: `--disable R6,NamingConvention` (por id o nombre), `--pretty`, `--list-rules`, `--help`.
Los umbrales aceptan `--opcion valor` y `--opcion=valor`.
