package co.edu.unal.smelllens.rules;

import co.edu.unal.smelllens.Config;
import co.edu.unal.smelllens.parser.JavaParser;
import org.antlr.v4.runtime.Token;

/**
 * R10 · switch sin default. Aplica a los switch usados como sentencia (con ':' o con '->').
 * Las switch <em>expresiones</em> que producen un valor no se reportan: el compilador ya
 * exige que sean exhaustivas.
 */
public final class SwitchWithoutDefaultRule extends Rule {

    public SwitchWithoutDefaultRule(Config config, String file) {
        super(config, file);
    }

    @Override
    public String id() {
        return "R10";
    }

    @Override
    public String name() {
        return "SwitchWithoutDefault";
    }

    @Override
    public String severity() {
        return "warning";
    }

    @Override
    public void enterStatement(JavaParser.StatementContext ctx) {
        if (ctx.SWITCH() == null) {
            return;
        }
        boolean hasDefault = ctx.switchLabel().stream().anyMatch(l -> l.DEFAULT() != null)
                || ctx.switchBlockStatementGroup().stream()
                        .flatMap(g -> g.switchLabel().stream())
                        .anyMatch(l -> l.DEFAULT() != null);
        if (!hasDefault) {
            reportSwitch(ctx.SWITCH().getSymbol(), ctx.RPAREN().getSymbol());
        }
    }

    @Override
    public void enterSwitchExpression(JavaParser.SwitchExpressionContext ctx) {
        if (!usedAsStatement(ctx)) {
            return;
        }
        boolean hasDefault = ctx.switchLabeledRule().stream().anyMatch(r -> r.DEFAULT() != null);
        if (!hasDefault) {
            reportSwitch(ctx.SWITCH().getSymbol(), ctx.RPAREN().getSymbol());
        }
    }

    private static boolean usedAsStatement(JavaParser.SwitchExpressionContext ctx) {
        if (ctx.getParent() instanceof JavaParser.StatementContext) {
            return true;
        }
        return ctx.getParent() instanceof JavaParser.ExpressionSwitchContext e
                && e.getParent() instanceof JavaParser.StatementContext s
                && s.statementExpression == e;
    }

    private void reportSwitch(Token keyword, Token rparen) {
        int length = rparen.getLine() == keyword.getLine()
                ? rparen.getStopIndex() - keyword.getStartIndex() + 1
                : tokenLength(keyword);
        report(keyword, keyword.getLine(), length,
                "switch sin rama default: agrega un default que maneje los casos no previstos");
    }
}
