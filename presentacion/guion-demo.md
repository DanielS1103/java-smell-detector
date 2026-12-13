# Guion de la demo (3 minutos) · presenta C

**Antes de empezar:** VS Code abierto en la carpeta del proyecto, la extensión SmellLens instalada
(`code --install-extension smelllens-0.1.0.vsix`), ningún archivo abierto y el panel Problems visible
(`Ctrl+Shift+M`). Probar `java -version` (17+).

| Tiempo | Acción | Qué decir |
|---|---|---|
| 0:00 | Abrir `ejemplos/entrada/Inventario.java` | «Al abrir el archivo, la extensión ejecuta el analizador y aparecen los subrayados.» |
| 0:20 | Pasar el mouse sobre el `catch` vacío (línea 25) y sobre `1.19` (línea 30) | «Cada subrayado dice qué regla se incumple. Amarillo = warning, azul = info.» |
| 0:45 | Mostrar el panel Problems | «Aquí están todos: catch vacío, números mágicos, System.out, printStackTrace y el switch sin default.» |
| 1:05 | Abrir `Pedido.java`: método `procesar` (línea 32) y el `if` anidado (línea 79) | «Método largo, complejidad 12 y cuatro niveles de anidamiento. Las líneas del JSON van desde 1 y en VS Code desde 0.» |
| 1:30 | `Ctrl+,` → buscar «SmellLens» → cambiar **Max Method Lines** a 50 | «Los umbrales están en Settings.» → el aviso de método largo desaparece solo. |
| 1:55 | Desmarcar **Rules: Magic Number** | «Cada regla se puede apagar.» → desaparecen los números mágicos. |
| 2:10 | Restaurar los valores (clic en el engranaje → *Reset Setting*) | |
| 2:20 | `Ctrl+Shift+P` → **SmellLens: Analizar proyecto** | «Con un comando se analiza todo el workspace»: el contador de la barra de estado se actualiza. |
| 2:40 | Abrir `Limpio.java` | «Y un archivo limpio no muestra nada: cero falsos positivos.» |
| 2:50 | Cierre | «Todo esto lo produce el mismo jar que se puede usar desde la consola.» |

**Plan B** (si la extensión falla): en una terminal, desde la raíz del proyecto:

```
java -jar analyzer/target/analyzer.jar ejemplos/entrada --pretty
java -jar analyzer/target/analyzer.jar ejemplos/entrada/Pedido.java --maxMethodLines 50
```
