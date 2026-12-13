# SmellLens

**Detector de *code smells* para Java + extensión de VS Code**

Proyecto final · Lenguajes de Programación 2026-2 · Universidad Nacional de Colombia

**Integrantes:**

- Daniel Alejandro Acosta Avila
- Miguel Angel Suarez Cortes
- Julian Mendoza Wilches

## Contenido

1. [¿Qué es?](#1-qué-es)
2. [Reglas implementadas](#2-reglas-implementadas)
3. [Requisitos](#3-requisitos)
4. [Cómo compilar](#4-cómo-compilar)
5. [Uso desde la consola](#5-cómo-usar-el-analizador-desde-la-consola)
6. [Instalación y uso de la extensión](#6-cómo-instalar-y-usar-la-extensión)
7. [Pruebas y ejemplos](#7-pruebas-y-ejemplos)
8. [Estructura del proyecto](#8-estructura-del-proyecto)
9. [Referencias](#9-referencias)

## 1. ¿Qué es?

SmellLens detecta *code smells* (síntomas de mal diseño) en código Java y los muestra dentro de VS Code, subrayados en el editor y listados en el panel **Problems**.

Tiene dos piezas independientes que se comunican por JSON:

```text
archivo .java --> [Analizador: Java + ANTLR v4] --JSON--> [Extensión de VS Code] --> subrayados
                   java -jar analyzer.jar                  TypeScript + API de VS Code
```

- **Analizador** (carpeta `analyzer/`): parsea el código con la gramática de Java de grammars-v4, recorre el árbol sintáctico con el patrón **Listener** de ANTLR, aplica las reglas e imprime los hallazgos en JSON por la salida estándar.
- **Extensión** (carpeta `extension/`): ejecuta el `.jar` al abrir o guardar un `.java`, lee el JSON y lo convierte en diagnósticos de VS Code (`vscode.Diagnostic`).

## 2. Reglas implementadas

| Id | Nombre (JSON) | Severidad | Qué detecta | Umbral |
|---|---|---|---|---|
| R1 | `LongMethod` | warning | Método con demasiadas líneas | 30 líneas |
| R2 | `TooManyParameters` | warning | Demasiados parámetros | 4 |
| R3 | `DeepNesting` | warning | `if`/`for`/`while`/`do`/`try`/`switch` muy anidados (un `else if` no suma nivel) | 3 niveles |
| R4 | `CyclomaticComplexity` | warning | 1 + `if`, `for`, `while`, `case`, `catch`, `&&`, `\|\|`, `?:` | 10 |
| R5 | `EmptyCatch` | warning | `catch` sin ninguna sentencia | — |
| R6 | `MagicNumber` | info | Literales numéricos fuera de constantes `static final` (se excluyen 0, 1 y -1) | — |
| R7 | `GodClass` | warning | Clase con demasiados métodos o atributos | 20 / 15 |
| R8 | `NamingConvention` | info | PascalCase (tipos), camelCase (métodos y variables), UPPER_SNAKE_CASE (constantes) | — |
| R9 | `DebugOutput` | info | `System.out`/`err.print*` y `printStackTrace()` | — |
| R10 | `SwitchWithoutDefault` | warning | `switch` (sentencia) sin rama `default` | — |

Los errores de sintaxis también se reportan, como hallazgos `ParseError` de severidad **error**.

## 3. Requisitos

- JDK 17 o superior (probado con Temurin 21), con `java` en el PATH.
- Apache Maven 3.8+ (solo para compilar el analizador).
- Node.js 18+ y npm (solo para compilar la extensión).
- Visual Studio Code 1.85 o superior.

Si solo se quiere **usar** la herramienta basta con Java 17+ y VS Code: el `.vsix` ya trae el `analyzer.jar` adentro (carpeta `binarios/` del `.zip` de entrega).

## 4. Cómo compilar

### Opción rápida

Compila todo de una vez, desde la raíz del proyecto:

```powershell
# Windows
powershell -ExecutionPolicy Bypass -File scripts\build.ps1
```

```bash
# Linux / macOS
bash scripts/build.sh
```

El script:

1. Compila el analizador y corre sus pruebas.
2. Regenera `ejemplos/salida/`.
3. Compila y empaqueta la extensión.

Resultado:

- `analyzer/target/analyzer.jar`
- `extension/smelllens-0.1.0.vsix`

### Paso a paso

**4.1 Analizador**

```bash
cd analyzer
mvn package
```

El plugin `antlr4-maven-plugin` genera el lexer, el parser y el listener a partir de `src/main/antlr4/.../JavaLexer.g4` y `JavaParser.g4`; luego se compila, se corren las 38 pruebas JUnit y `maven-shade-plugin` arma el *fat jar* `target/analyzer.jar` con todas las dependencias (ANTLR runtime y Gson).

**4.2 Extensión**

Primero copie `analyzer/target/analyzer.jar` a `extension/server/analyzer.jar` y luego:

```bash
cd extension
npm install
npm run compile
npx vsce package --allow-missing-repository
```

Esto genera `extension/smelllens-0.1.0.vsix`.

## 5. Cómo usar el analizador desde la consola

```bash
java -jar analyzer.jar <archivo.java | carpeta>... [opciones]
```

| Opción | Por defecto | Descripción |
|---|---|---|
| `--maxMethodLines <n>` | 30 | Líneas máximas por método |
| `--maxParams <n>` | 4 | Parámetros máximos |
| `--maxNesting <n>` | 3 | Niveles máximos de anidamiento |
| `--maxComplexity <n>` | 10 | Complejidad ciclomática máxima |
| `--maxMethods <n>` | 20 | Métodos máximos por clase |
| `--maxFields <n>` | 15 | Atributos máximos por clase |
| `--disable R6,NamingConvention` | — | Desactiva reglas por id o por nombre |
| `--pretty` | — | JSON con sangría |
| `--list-rules` | — | Lista las reglas |
| `--help` | — | Ayuda |

Ejemplos:

```bash
java -jar analyzer.jar ejemplos/entrada --pretty
java -jar analyzer.jar src/Pedido.java --maxMethodLines 50 --disable MagicNumber
```

La salida es un arreglo JSON (ver [docs/contrato-json.md](docs/contrato-json.md)):

```json
[{"rule":"LongMethod","severity":"warning",
  "message":"El método 'procesar' tiene 41 líneas (máx. 30)",
  "file":"ejemplos/entrada/Pedido.java","line":32,"column":18,"endLine":72,"length":8}]
```

Código de salida: `0` = análisis hecho (con o sin hallazgos); `2` = error de uso.

## 6. Cómo instalar y usar la extensión

### Instalar

- Desde VS Code: panel Extensiones (`Ctrl+Shift+X`) > menú `...` > **Install from VSIX...** > elegir `smelllens-0.1.0.vsix`.
- O desde la consola:

  ```bash
  code --install-extension smelllens-0.1.0.vsix
  ```

### Usar

- Abrir una carpeta con archivos `.java`. Cada `.java` se analiza al abrirlo y al guardarlo.
- Los hallazgos se ven subrayados (amarillo = warning, azul = info, rojo = error) y en el panel **Problems** (`Ctrl+Shift+M`). Además, cada línea con un *smell* muestra el mensaje al final de la línea, el fondo coloreado según la severidad, un ícono en el margen y una marca en la barra de desplazamiento.
- Al pasar el mouse por la línea aparece un *tooltip* que explica la regla: por qué importa y cómo corregirla, con un ejemplo.
- `Ctrl+Shift+P` > **SmellLens: Analizar proyecto** analiza todo el *workspace*. También están **SmellLens: Analizar archivo actual** y **SmellLens: Limpiar diagnósticos**.
- La barra de estado muestra el total de hallazgos; con un clic se analiza el proyecto.

### Configurar

En **File > Preferences > Settings**, buscar "SmellLens":

| Ajuste | Descripción |
|---|---|
| `smelllens.javaPath` | Ejecutable de Java (por defecto `java`) |
| `smelllens.analyzerJar` | Ruta a otro `analyzer.jar` (vacío = el incluido) |
| `smelllens.analyzeOnOpen` | Analizar al abrir (`true`) |
| `smelllens.analyzeOnSave` | Analizar al guardar (`true`) |
| `smelllens.inlineMessages` | Mensaje al final de la línea (`true`) |
| `smelllens.highlightLines` | Fondo de la línea coloreado (`true`) |
| `smelllens.gutterIcons` | Ícono en el margen izquierdo (`true`) |
| `smelllens.explainOnHover` | *Tooltip* con la explicación de la regla (`true`) |
| `smelllens.maxMethodLines`, `maxParams`, `maxNesting`, `maxComplexity`, `maxMethods`, `maxFields` | Umbrales de las reglas |
| `smelllens.rules.<Regla>` | Activar o desactivar cada regla (`true`) |

Al cambiar cualquier ajuste se vuelve a analizar automáticamente.

> **Si aparece "No se encontró Java":** instalar un JDK 17+ o poner en `smelllens.javaPath` la ruta completa, p. ej. `C:\Program Files\Eclipse Adoptium\jdk-21\bin\java.exe`. Los detalles de cada análisis quedan en **View > Output > "SmellLens"**.

## 7. Pruebas y ejemplos

| Ruta | Contenido |
|---|---|
| `ejemplos/entrada/` | 4 archivos Java: tres con *smells* sembrados (`Pedido`, `Inventario`, `GestorTotal`) y uno limpio de control (`Limpio`). Cada *smell* esperado está marcado en su línea con el comentario `// ESPERADO: Regla` |
| `ejemplos/salida/` | El JSON que produce el analizador para cada archivo |
| [ejemplos/esperado.md](ejemplos/esperado.md) | Tabla de hallazgos esperados frente a obtenidos (18/18) |

Pruebas automáticas:

```bash
cd analyzer
mvn test
```

- `RulesTest`: pruebas por regla, con casos borde (`else-if`, el `?` de los genéricos, `static final`, `-1`, `switch` expresión, `@Override`, ...).
- `ExpectedFindingsTest`: analiza `ejemplos/entrada` y compara con los `// ESPERADO`.
- `MainTest`: argumentos del CLI, códigos de salida y campos del JSON.

## 8. Estructura del proyecto

```text
analyzer/                         Analizador (Maven)
  pom.xml
  src/main/antlr4/.../parser/     JavaLexer.g4, JavaParser.g4 (gramática ANTLR)
  src/main/java/.../smelllens/
    Main.java                     CLI: argumentos y salida JSON
    Config.java                   umbrales y reglas desactivadas
    Analyzer.java                 parseo con ANTLR (SLL -> LL) y recorrido con las reglas
    Finding.java                  un hallazgo (contrato JSON)
    rules/Rule.java               clase base: extiende JavaParserBaseListener
    rules/MethodRule.java         base para reglas por método
    rules/RuleRegistry.java       registro de reglas
    rules/*Rule.java              las 10 reglas
    parser/JavaParserBase.java    clase de apoyo que exige la gramática
  src/test/java/                  pruebas JUnit 5
extension/                        Extensión de VS Code (TypeScript)
  package.json                    comandos y Settings
  src/extension.ts                activación, eventos, comandos, barra de estado
  src/runner.ts                   ejecuta java -jar con child_process y parsea el JSON
  src/diagnostics.ts              JSON -> vscode.Diagnostic
  src/config.ts                   Settings -> argumentos del CLI
  src/decorations.ts              mensajes en línea, color de línea, íconos y tooltip
  src/rules.ts                    explicación de cada regla (por qué importa, cómo corregir)
  media/                          íconos del margen (error, warning, info)
ejemplos/                         entradas, salidas y resultados esperados
docs/contrato-json.md             formato del JSON
scripts/                          build.ps1, build.sh, empaquetar.ps1
```

## 9. Referencias

- **Gramática de Java:** [antlr/grammars-v4, carpeta java/java](https://github.com/antlr/grammars-v4/tree/master/java/java) (`JavaLexer.g4`, `JavaParser.g4` y `JavaParserBase.java`), commit 3905400 (28/11/2026), licencia BSD.
- **ANTLR v4.13.2:** <https://www.antlr.org/> · T. Parr, *The Definitive ANTLR 4 Reference*.
- **API de extensiones de VS Code:** <https://code.visualstudio.com/api> ([Diagnostics](https://code.visualstudio.com/api/language-extensions/programmatic-language-features)).
- M. Fowler, *Refactoring: Improving the Design of Existing Code* (catálogo de *code smells*).
- T. McCabe, "A Complexity Measure", *IEEE TSE*, 1976 (complejidad ciclomática).
- **Herramientas similares:** SonarQube, PMD, Checkstyle.
