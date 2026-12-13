package co.edu.unal.smelllens.rules;

import co.edu.unal.smelllens.Config;
import co.edu.unal.smelllens.parser.JavaParser;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * R3 · Anidamiento profundo. Un contador sube al entrar y baja al salir de cada if, for,
 * while, do, try y switch. Un {@code else if} no cuenta como nivel nuevo (es una cadena, no
 * un anidamiento). Se reporta una sola vez por estructura que supera el umbral, con la
 * profundidad máxima alcanzada dentro de ella.
 */
public final class DeepNestingRule extends Rule {

    private int depth;
    /** Profundidad guardada al entrar a una clase anidada/anónima (sus métodos empiezan de cero). */
    private final Deque<Integer> saved = new ArrayDeque<>();
    /** Estructura que superó el umbral y aún no se ha reportado. */
    private JavaParser.StatementContext offender;
    private int deepest;

    public DeepNestingRule(Config config, String file) {
        super(config, file);
    }

    @Override
    public String id() {
        return "R3";
    }

    @Override
    public String name() {
        return "DeepNesting";
    }

    @Override
    public String severity() {
        return "warning";
    }

    static boolean isNesting(JavaParser.StatementContext s) {
        return s.IF() != null || s.FOR() != null || s.WHILE() != null || s.DO() != null
                || s.TRY() != null || s.SWITCH() != null || s.switchExpression() != null;
    }

    static boolean isElseIf(JavaParser.StatementContext s) {
        return s.IF() != null
                && s.getParent() instanceof JavaParser.StatementContext p
                && p.IF() != null && p.ELSE() != null
                && p.statement().size() == 2 && p.statement(1) == s;
    }

    private static boolean counts(JavaParser.StatementContext s) {
        return isNesting(s) && !isElseIf(s);
    }

    @Override
    public void enterStatement(JavaParser.StatementContext ctx) {
        if (!counts(ctx)) {
            return;
        }
        depth++;
        int max = config.threshold("maxNesting");
        if (depth > max) {
            if (offender == null) {
                offender = ctx;
                deepest = depth;
            } else {
                deepest = Math.max(deepest, depth);
            }
        }
    }

    @Override
    public void exitStatement(JavaParser.StatementContext ctx) {
        if (!counts(ctx)) {
            return;
        }
        depth--;
        if (ctx == offender) {
            report(ctx.getStart(), ctx.getStop().getLine(), tokenLength(ctx.getStart()),
                    String.format("Anidamiento de %d niveles (máx. %d); usa retornos tempranos o extrae un método",
                            deepest, config.threshold("maxNesting")));
            offender = null;
        }
    }

    @Override
    public void enterClassBody(JavaParser.ClassBodyContext ctx) {
        saved.push(depth);
        depth = 0;
    }

    @Override
    public void exitClassBody(JavaParser.ClassBodyContext ctx) {
        depth = saved.pop();
    }
}
