package co.edu.unal.smelllens.rules;

import co.edu.unal.smelllens.Config;
import co.edu.unal.smelllens.Finding;
import co.edu.unal.smelllens.parser.JavaParserBaseListener;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;

/**
 * Clase base de todas las reglas. Cada regla es un listener de ANTLR: sobrescribe los
 * métodos {@code enterX}/{@code exitX} de los nodos que le interesan y llama a
 * {@link #report} cuando encuentra un smell.
 *
 * <p>Se crea una instancia nueva de cada regla por archivo analizado, así que las reglas
 * pueden guardar estado (contadores, pilas) sin preocuparse por reiniciarlo.
 */
public abstract class Rule extends JavaParserBaseListener {

    protected final Config config;
    private final String file;
    private final List<Finding> findings = new ArrayList<>();

    protected Rule(Config config, String file) {
        this.config = config;
        this.file = file;
    }

    /** Identificador corto: R1, R2, ... */
    public abstract String id();

    /** Nombre de la regla tal como aparece en el JSON ({@code rule}). */
    public abstract String name();

    /** Severidad: error, warning o info. */
    public abstract String severity();

    public List<Finding> findings() {
        return Collections.unmodifiableList(findings);
    }

    /** Reporta un hallazgo que subraya un solo token. */
    protected void report(Token token, String message) {
        report(token, token.getLine(), tokenLength(token), message);
    }

    /** Reporta un hallazgo que subraya el texto de un nodo (o su primera línea si ocupa varias). */
    protected void report(ParserRuleContext ctx, String message) {
        report(ctx.getStart(), ctx.getStop().getLine(), lengthOnFirstLine(ctx), message);
    }

    /**
     * Reporta un hallazgo anclado en {@code anchor} (lo que se subraya) cuyo alcance llega
     * hasta {@code endLine} (por ejemplo, el final de un método largo).
     */
    protected void report(Token anchor, int endLine, int length, String message) {
        findings.add(new Finding(name(), severity(), message, file,
                anchor.getLine(), anchor.getCharPositionInLine(),
                Math.max(endLine, anchor.getLine()), Math.max(length, 1)));
    }

    protected static int tokenLength(Token token) {
        if (token.getStartIndex() < 0 || token.getStopIndex() < token.getStartIndex()) {
            return 1;
        }
        String text = token.getText();
        int nl = text.indexOf('\n');
        return nl >= 0 ? nl : token.getStopIndex() - token.getStartIndex() + 1;
    }

    /** Longitud del nodo si cabe en una línea; si no, solo la de su primer token. */
    protected static int lengthOnFirstLine(ParserRuleContext ctx) {
        Token start = ctx.getStart();
        Token stop = ctx.getStop();
        if (stop != null && stop.getLine() == start.getLine() && stop.getStopIndex() >= start.getStartIndex()) {
            return stop.getStopIndex() - start.getStartIndex() + 1;
        }
        return tokenLength(start);
    }

    /** Número de líneas que ocupa un nodo, contando la primera y la última. */
    protected static int lineSpan(ParserRuleContext ctx) {
        return ctx.getStop().getLine() - ctx.getStart().getLine() + 1;
    }

    /** Busca el ancestro más cercano de un tipo dado (o null). */
    protected static <T extends ParserRuleContext> T ancestor(ParserRuleContext ctx, Class<T> type) {
        ParserRuleContext p = ctx.getParent();
        while (p != null) {
            if (type.isInstance(p)) {
                return type.cast(p);
            }
            p = p.getParent();
        }
        return null;
    }
}
