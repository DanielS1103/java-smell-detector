# SmellLens

Extensión de VS Code que detecta **code smells en Java**. Usa un analizador propio escrito con
**ANTLR v4** (gramática de Java de grammars-v4 y el patrón Listener), que se ejecuta como `java -jar`
y devuelve los hallazgos en JSON. Los hallazgos aparecen subrayados en el editor y en el panel **Problems**.

## Reglas

| # | Regla | Umbral por defecto |
|---|---|---|
| R1 | Método largo (`LongMethod`) | 30 líneas |
| R2 | Demasiados parámetros (`TooManyParameters`) | 4 |
| R3 | Anidamiento profundo (`DeepNesting`) | 3 niveles |
| R4 | Complejidad ciclomática (`CyclomaticComplexity`) | 10 |
| R5 | catch vacío (`EmptyCatch`) | — |
| R6 | Números mágicos (`MagicNumber`) | — |
| R7 | Clase dios (`GodClass`) | 20 métodos / 15 atributos |
| R8 | Convenciones de nombres (`NamingConvention`) | — |
| R9 | Salida de depuración (`DebugOutput`) | — |
| R10 | switch sin default (`SwitchWithoutDefault`) | — |

## Cómo se ve

Además del subrayado y del panel **Problems**, cada línea con un smell muestra:

- **el mensaje al final de la línea**, en cursiva y del color de su severidad;
- **el fondo de la línea coloreado** (amarillo = warning, azul = info, rojo = error);
- **un ícono en el margen** izquierdo y una marca en la barra de desplazamiento;
- **un tooltip** al pasar el mouse, que explica la regla: por qué importa y cómo corregirla, con un ejemplo.

Cada una de estas ayudas se puede apagar en **Settings → SmellLens · Visualización**.

## Uso

- Los archivos `.java` se analizan al **abrirlos** y al **guardarlos**.
- Comando **SmellLens: Analizar proyecto** (`Ctrl+Shift+P`): analiza todo el workspace.
- Comando **SmellLens: Analizar archivo actual** y **SmellLens: Limpiar diagnósticos**.
- En **Settings → SmellLens** se cambian los umbrales, se activan o desactivan reglas y se configura
  la ruta de Java. Al cambiar un ajuste se vuelve a analizar automáticamente.

## Requisitos

Java 17 o superior (`java` en el PATH o configurado en `smelllens.javaPath`).
