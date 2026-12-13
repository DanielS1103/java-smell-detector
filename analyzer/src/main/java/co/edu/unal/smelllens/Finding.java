package co.edu.unal.smelllens;

/**
 * Un hallazgo (code smell) tal como se serializa en el JSON de salida.
 *
 * <p>Contrato acordado con la extensión:
 * <ul>
 *   <li>{@code line} y {@code endLine} empiezan en 1 (como ANTLR); la extensión les resta 1.</li>
 *   <li>{@code column} empieza en 0 (como ANTLR y como VS Code).</li>
 *   <li>{@code length} (opcional, extensión del contrato): cuántos caracteres subrayar a partir de
 *       {@code column} en la línea {@code line}. Si falta, la extensión subraya hasta el fin de línea.</li>
 * </ul>
 */
public record Finding(
        String rule,
        String severity,
        String message,
        String file,
        int line,
        int column,
        int endLine,
        Integer length) {
}
