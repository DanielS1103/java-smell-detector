SmellLens - Detector de code smells para Java + extensión de VS Code
=====================================================================
Proyecto final · Lenguajes de Programación 2026-2 · Universidad Nacional de Colombia

Integrantes:
  A · Núcleo del analizador ......... ____________________
  B · Reglas y pruebas .............. ____________________
  C · Extensión y presentación ...... ____________________


1. ¿QUÉ ES?
-----------
SmellLens detecta "code smells" (síntomas de mal diseño) en código Java y los muestra
dentro de VS Code, subrayados en el editor y listados en el panel Problems.

Tiene dos piezas independientes que se comunican por JSON:

  archivo .java --> [Analizador: Java + ANTLR v4] --JSON--> [Extensión de VS Code] --> subrayados
                     java -jar analyzer.jar                  TypeScript + API de VS Code

  - Analizador (carpeta analyzer/): parsea el código con la gramática de Java de
    grammars-v4, recorre el árbol sintáctico con el patrón Listener de ANTLR, aplica
    las reglas e imprime los hallazgos en JSON por la salida estándar.
  - Extensión (carpeta extension/): ejecuta el .jar al abrir o guardar un .java, lee el
    JSON y lo convierte en diagnósticos de VS Code (vscode.Diagnostic).


2. REGLAS IMPLEMENTADAS
-----------------------
  Id   Nombre (JSON)          Severidad  Qué detecta                                  Umbral
  R1   LongMethod             warning    Método con demasiadas líneas                 30 líneas
  R2   TooManyParameters      warning    Demasiados parámetros                        4
  R3   DeepNesting            warning    if/for/while/do/try/switch muy anidados      3 niveles
                                         (un "else if" no suma nivel)
  R4   CyclomaticComplexity   warning    1 + if, for, while, case, catch, &&, ||, ?:  10
  R5   EmptyCatch             warning    catch sin ninguna sentencia                  -
  R6   MagicNumber            info       Literales numéricos fuera de constantes      -
                                         static final (se excluyen 0, 1 y -1)
  R7   GodClass               warning    Clase con demasiados métodos o atributos     20 / 15
  R8   NamingConvention       info       PascalCase (tipos), camelCase (métodos y     -
                                         variables), UPPER_SNAKE_CASE (constantes)
  R9   DebugOutput            info       System.out/err.print* y printStackTrace()    -
  R10  SwitchWithoutDefault   warning    switch (sentencia) sin rama default          -

Los errores de sintaxis también se reportan, como hallazgos "ParseError" de severidad error.


3. REQUISITOS
-------------
  - JDK 17 o superior (probado con Temurin 21), con "java" en el PATH.
  - Apache Maven 3.8+ (solo para compilar el analizador).
  - Node.js 18+ y npm (solo para compilar la extensión).
  - Visual Studio Code 1.85 o superior.

Si solo se quiere USAR la herramienta basta con Java 17+ y VS Code: el .vsix ya trae el
analyzer.jar adentro (carpeta binarios/ del .zip de entrega).


4. CÓMO COMPILAR
----------------
Opción rápida (todo de una vez, desde la raíz del proyecto):

  Windows:      powershell -ExecutionPolicy Bypass -File scripts\build.ps1
  Linux/macOS:  bash scripts/build.sh

El script: (1) compila el analizador y corre sus pruebas, (2) regenera ejemplos/salida/
y (3) compila y empaqueta la extensión. Resultado:
  analyzer/target/analyzer.jar
  extension/smelllens-0.1.0.vsix

Paso a paso:

  4.1 Analizador
      cd analyzer
      mvn package
    El plugin antlr4-maven-plugin genera el lexer, el parser y el listener a partir de
    src/main/antlr4/.../JavaLexer.g4 y JavaParser.g4; luego se compila, se corren las
    pruebas JUnit (38) y maven-shade-plugin arma el "fat jar" target/analyzer.jar con
    todas las dependencias (ANTLR runtime y Gson).

  4.2 Extensión
      copiar analyzer/target/analyzer.jar a extension/server/analyzer.jar
      cd extension
      npm install
      npm run compile
      npx vsce package --allow-missing-repository
    Genera extension/smelllens-0.1.0.vsix.


5. CÓMO USAR EL ANALIZADOR DESDE LA CONSOLA
-------------------------------------------
  java -jar analyzer.jar <archivo.java | carpeta>... [opciones]

  Opciones:
    --maxMethodLines <n>   (30)   --maxParams <n>     (4)    --maxNesting <n>  (3)
    --maxComplexity <n>    (10)   --maxMethods <n>    (20)   --maxFields <n>   (15)
    --disable R6,NamingConvention   desactiva reglas por id o por nombre
    --pretty                        JSON con sangría
    --list-rules                    lista las reglas
    --help                          ayuda

  Ejemplos:
    java -jar analyzer.jar ejemplos/entrada --pretty
    java -jar analyzer.jar src/Pedido.java --maxMethodLines 50 --disable MagicNumber

  Salida (un arreglo JSON; ver docs/contrato-json.md):
    [{"rule":"LongMethod","severity":"warning",
      "message":"El método 'procesar' tiene 41 líneas (máx. 30)",
      "file":"ejemplos/entrada/Pedido.java","line":32,"column":18,"endLine":72,"length":8}]

  Código de salida: 0 = análisis hecho (con o sin hallazgos); 2 = error de uso.


6. CÓMO INSTALAR Y USAR LA EXTENSIÓN
------------------------------------
  Instalar:
    - Desde VS Code: panel Extensiones (Ctrl+Shift+X) > menú "..." >
      "Install from VSIX..." > elegir smelllens-0.1.0.vsix
    - O desde la consola:  code --install-extension smelllens-0.1.0.vsix

  Usar:
    - Abrir una carpeta con archivos .java. Cada .java se analiza al abrirlo y al guardarlo.
    - Los hallazgos se ven subrayados (amarillo = warning, azul = info, rojo = error) y en el
      panel Problems (Ctrl+Shift+M). Además, cada línea con un smell muestra el mensaje al
      final de la línea, el fondo coloreado según la severidad, un ícono en el margen y una
      marca en la barra de desplazamiento.
    - Al pasar el mouse por la línea aparece un tooltip que explica la regla: por qué importa
      y cómo corregirla, con un ejemplo.
    - Ctrl+Shift+P > "SmellLens: Analizar proyecto": analiza todo el workspace.
      También: "SmellLens: Analizar archivo actual" y "SmellLens: Limpiar diagnósticos".
    - La barra de estado muestra el total de hallazgos; con un clic se analiza el proyecto.

  Configurar (File > Preferences > Settings > buscar "SmellLens"):
    smelllens.javaPath          ejecutable de Java (por defecto "java")
    smelllens.analyzerJar       ruta a otro analyzer.jar (vacío = el incluido)
    smelllens.analyzeOnOpen     analizar al abrir (true)
    smelllens.analyzeOnSave     analizar al guardar (true)
    smelllens.inlineMessages    mensaje al final de la línea (true)
    smelllens.highlightLines    fondo de la línea coloreado (true)
    smelllens.gutterIcons       ícono en el margen izquierdo (true)
    smelllens.explainOnHover    tooltip con la explicación de la regla (true)
    smelllens.maxMethodLines, maxParams, maxNesting, maxComplexity, maxMethods, maxFields
    smelllens.rules.<Regla>     activar o desactivar cada regla (true)
  Al cambiar cualquier ajuste se vuelve a analizar automáticamente.

  Si aparece "No se encontró Java": instalar un JDK 17+ o poner en smelllens.javaPath la
  ruta completa, p. ej. C:\Program Files\Eclipse Adoptium\jdk-21\bin\java.exe.
  Los detalles de cada análisis quedan en View > Output > "SmellLens".


7. PRUEBAS Y EJEMPLOS
---------------------
  ejemplos/entrada/   4 archivos Java con smells sembrados (Pedido, Inventario,
                      GestorTotal) y uno limpio de control (Limpio). Cada smell esperado
                      está marcado en su línea con el comentario "// ESPERADO: Regla".
  ejemplos/salida/    El JSON que produce el analizador para cada archivo.
  ejemplos/esperado.md  Tabla de hallazgos esperados frente a obtenidos (18/18).

  Pruebas automáticas (cd analyzer && mvn test):
    - RulesTest: pruebas por regla, con casos borde (else-if, el "?" de los genéricos,
      static final, -1, switch expresión, @Override, ...).
    - ExpectedFindingsTest: analiza ejemplos/entrada y compara con los "// ESPERADO".
    - MainTest: argumentos del CLI, códigos de salida y campos del JSON.


8. ESTRUCTURA DEL PROYECTO
--------------------------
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
  presentacion/                     diapositivas y guion de la demo
  scripts/                          build.ps1, build.sh, empaquetar.ps1


9. REFERENCIAS
--------------
  - Gramática de Java: antlr/grammars-v4, carpeta java/java (JavaLexer.g4,
    JavaParser.g4 y JavaParserBase.java), commit 3905400 (28/11/2026), licencia BSD.
    https://github.com/antlr/grammars-v4/tree/master/java/java
  - ANTLR v4.13.2: https://www.antlr.org/ · T. Parr, "The Definitive ANTLR 4 Reference".
  - API de extensiones de VS Code: https://code.visualstudio.com/api
    (Diagnostics: https://code.visualstudio.com/api/language-extensions/programmatic-language-features)
  - M. Fowler, "Refactoring: Improving the Design of Existing Code" (catálogo de code smells).
  - T. McCabe, "A Complexity Measure", IEEE TSE, 1976 (complejidad ciclomática).
  - Herramientas similares: SonarQube, PMD, Checkstyle.
