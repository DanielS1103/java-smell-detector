package co.edu.unal.smelllens.rules;

import co.edu.unal.smelllens.Config;
import co.edu.unal.smelllens.parser.JavaParser;
import org.antlr.v4.runtime.Token;

/** R5 · catch vacío: un catchClause cuyo bloque no tiene ninguna sentencia. */
public final class EmptyCatchRule extends Rule {

    public EmptyCatchRule(Config config, String file) {
        super(config, file);
    }

    @Override
    public String id() {
        return "R5";
    }

    @Override
    public String name() {
        return "EmptyCatch";
    }

    @Override
    public String severity() {
        return "warning";
    }

    @Override
    public void enterCatchClause(JavaParser.CatchClauseContext ctx) {
        if (!ctx.block().blockStatement().isEmpty()) {
            return;
        }
        // Se subraya "catch (Tipo e)" si cabe en una línea.
        Token start = ctx.CATCH().getSymbol();
        Token rparen = ctx.RPAREN().getSymbol();
        int length = rparen.getLine() == start.getLine()
                ? rparen.getStopIndex() - start.getStartIndex() + 1
                : tokenLength(start);
        report(start, ctx.getStop().getLine(), length,
                String.format("Bloque catch vacío: la excepción %s se ignora en silencio", ctx.catchType().getText()));
    }
}
