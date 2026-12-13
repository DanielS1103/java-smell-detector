SMELLLENS - Detector de code smells para Java (ANTLR v4) + extension de VS Code
===============================================================================
Proyecto final - Lenguajes de Programacion 2026-2
Universidad Nacional de Colombia

Integrantes:
  - Daniel Alejandro Acosta Avila
  - Miguel Angel Suarez Cortes
  - Julian Mendoza Wilches


DESCRIPCION
-----------
SmellLens analiza codigo Java con la gramatica de grammars-v4 y el patron
Listener de ANTLR, detecta 10 tipos de malos olores y entrega los resultados en
JSON. Una extension de VS Code los muestra subrayados en el editor.


CONTENIDO
---------
  gramatica/     JavaLexer.g4 y JavaParser.g4
  analyzer/      codigo fuente del analizador (Java, Maven)
  extension/     codigo fuente de la extension (TypeScript)
  ejemplos/      entrada/ (archivos .java), salida/ (JSON) y esperado.md
  binarios/      analyzer.jar y smelllens-0.1.0.vsix ya compilados
  docs/          formato del JSON
  scripts/       scripts de compilacion y empaquetado


REQUISITOS
----------
  Para usar:     Java (JDK) 17 o superior en el PATH.
                 VS Code 1.85 o superior (solo para la extension).
  Para compilar: ademas Apache Maven 3.8+ y Node.js 18+ con npm.


COMPILACION
-----------
Desde la carpeta principal:

  Windows:      powershell -ExecutionPolicy Bypass -File scripts\build.ps1
  Linux/macOS:  bash scripts/build.sh

El script compila el analizador, corre las pruebas, regenera ejemplos/salida/ y
empaqueta la extension. Genera:

  analyzer/target/analyzer.jar
  extension/smelllens-0.1.0.vsix

Para compilar solo el analizador:  mvn -f analyzer/pom.xml package


USO DESDE LA CONSOLA
--------------------
Desde la carpeta principal (con el .jar ya compilado):

  java -jar binarios/analyzer.jar ejemplos/entrada --pretty

Si se compilo desde el codigo, el .jar esta en analyzer/target/analyzer.jar.

Sintaxis:  java -jar analyzer.jar <archivo.java | carpeta>... [opciones]

  --maxMethodLines <n>   lineas por metodo (30)
  --maxParams <n>        parametros por metodo (4)
  --maxNesting <n>       niveles de anidamiento (3)
  --maxComplexity <n>    complejidad ciclomatica (10)
  --maxMethods <n>       metodos por clase (20)
  --maxFields <n>        atributos por clase (15)
  --disable R6,R8        desactiva reglas por id o nombre
  --pretty               JSON con sangria
  --list-rules           lista las reglas
  --help                 ayuda


USO EN VS CODE
--------------
  1. Instalar:  code --install-extension binarios/smelllens-0.1.0.vsix
  2. Abrir una carpeta con archivos .java. Se analizan al abrir y al guardar.
  3. Ver los hallazgos subrayados o en el panel Problems (Ctrl+Shift+M).
  4. Para todo el proyecto: Ctrl+Shift+P > "SmellLens: Analizar proyecto".

Los umbrales y las reglas se configuran en Settings, buscando "SmellLens".


REGLAS
------
  R1  LongMethod             R6  MagicNumber
  R2  TooManyParameters      R7  GodClass
  R3  DeepNesting            R8  NamingConvention
  R4  CyclomaticComplexity   R9  DebugOutput
  R5  EmptyCatch             R10 SwitchWithoutDefault


EJEMPLOS
--------
Cada archivo de ejemplos/entrada/ tiene su salida en ejemplos/salida/.
Los comentarios "// ESPERADO: Regla" marcan los hallazgos esperados.
Limpio.java es el caso de control y no produce ninguno.
