# Ejemplos de entrada y salida · hallazgos esperados frente a obtenidos

Cada archivo de `entrada/` tiene smells «sembrados». La línea donde debe salir cada hallazgo
está marcada en el propio archivo con un comentario `// ESPERADO: Regla`. La salida real del
analizador (con los umbrales por defecto) está en `salida/<Archivo>.json`.

La prueba automática `ExpectedFindingsTest` (JUnit) compara las dos cosas cada vez que se
compila con `mvn package`: si sobra o falta un hallazgo, la compilación falla.

Comando usado para generar las salidas (desde la raíz del proyecto):

```
java -jar analyzer/target/analyzer.jar ejemplos/entrada/Pedido.java --pretty > ejemplos/salida/Pedido.json
```

## Pedido.java · smells estructurales (R1–R4)

| Línea | Regla esperada | Obtenido | Mensaje |
|---|---|---|---|
| 26 | TooManyParameters (R2) | ✔ | El método 'crear' tiene 6 parámetros (máx. 4) |
| 32 | LongMethod (R1) | ✔ | El método 'procesar' tiene 41 líneas (máx. 30) |
| 32 | CyclomaticComplexity (R4) | ✔ | El método 'procesar' tiene complejidad ciclomática 12 (máx. 10) |
| 79 | DeepNesting (R3) | ✔ | Anidamiento de 4 niveles (máx. 3) |

## Inventario.java · smells de calidad (R5, R6, R9, R10)

| Línea | Regla esperada | Obtenido | Mensaje |
|---|---|---|---|
| 25 | EmptyCatch (R5) | ✔ | Bloque catch vacío: la excepción IOException se ignora en silencio |
| 30 | MagicNumber (R6) | ✔ | Número mágico 1.19 |
| 40 | SwitchWithoutDefault (R10) | ✔ | switch sin rama default |
| 42 | MagicNumber (R6) | ✔ | Número mágico 2 |
| 45 | MagicNumber (R6) | ✔ | Número mágico 3 |
| 53 | DebugOutput (R9) | ✔ | Salida de depuración con System.out.println |
| 62 | DebugOutput (R9) | ✔ | printStackTrace() imprime la traza en consola |

No se reportan (a propósito): la constante `STOCK_MINIMO = 5`, los índices `0` y `1`, el `-1`
y la switch *expresión* de `nivel()` (el compilador ya exige que sea exhaustiva).

## GestorTotal.java · clase dios y nombres (R7, R8)

| Línea | Regla esperada | Obtenido | Mensaje |
|---|---|---|---|
| 6 | GodClass (R7) | ✔ | La clase 'GestorTotal' tiene 16 atributos (máx. 15) |
| 8 | NamingConvention (R8) | ✔ | La constante 'maxUsuarios' debería escribirse en UPPER_SNAKE_CASE |
| 12 | NamingConvention (R8) | ✔ | El atributo 'Direccion' debería escribirse en camelCase |
| 26 | NamingConvention (R8) | ✔ | El método 'Guardar' debería escribirse en camelCase |
| 30 | NamingConvention (R8) | ✔ | El método 'calcular_saldo' debería escribirse en camelCase |
| 30 | NamingConvention (R8) | ✔ | El parámetro 'Monto_Base' debería escribirse en camelCase |
| 45 | NamingConvention (R8) | ✔ | La clase 'reporte_ventas' debería escribirse en PascalCase |

## Limpio.java · caso de control

Salida esperada: `[]` (ningún hallazgo). ✔

Incluye los casos borde que podrían dar falsos positivos: una cadena de `else if` (no cuenta
como anidamiento), el comodín `?` de los genéricos (no es un ternario), constantes `static final`,
constantes de interfaz, argumentos de constantes de enum, `-1`, `0L`, `1.0`, un `switch` con
`default`, una variable local `final` en mayúsculas y un `toString()` con `@Override`.

## Resumen

| Archivo | Esperados | Obtenidos | Coinciden |
|---|---|---|---|
| Pedido.java | 4 | 4 | ✔ |
| Inventario.java | 7 | 7 | ✔ |
| GestorTotal.java | 7 | 7 | ✔ |
| Limpio.java | 0 | 0 | ✔ |
| **Total** | **18** | **18** | **100 %** |

Además hay 34 pruebas unitarias por regla (`RulesTest`, `MainTest`) para los casos borde,
los umbrales configurables, las reglas desactivadas y los errores de sintaxis.
