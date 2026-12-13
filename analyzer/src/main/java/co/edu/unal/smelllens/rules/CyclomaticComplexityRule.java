package co.edu.unal.smelllens.rules;

import co.edu.unal.smelllens.Config;
import co.edu.unal.smelllens.parser.JavaParser;
import java.util.ArrayDeque;
import java.util.Deque;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;

/**
 * R4 · Complejidad ciclomática por método: 1 + if, for, while (incluye do-while), case,
 * catch, &amp;&amp;, || y el operador ternario ?:.
 */
public final class CyclomaticComplexityRule extends MethodRule {

    /** Un contador por método abierto (los métodos de clases anónimas tienen el suyo). */
    private final Deque<int[]> counters = new ArrayDeque<>();

    public CyclomaticComplexityRule(Config config, String file) {
        super(config, file);
    }

    @Override
    public String id() {
        return "R4";
    }

    @Override
    public String name() {
        return "CyclomaticComplexity";
    }

    @Override
    public String severity() {
        return "warning";
    }

    @Override
    protected void enterMethod(ParserRuleContext method) {
        counters.push(new int[] {1});
    }

    @Override
    protected void exitMethod(ParserRuleContext method) {
        int complexity = counters.pop()[0];
        int max = config.threshold("maxComplexity");
        if (complexity > max) {
            Token name = Methods.nameToken(method);
            report(name, method.getStop().getLine(), tokenLength(name),
                    String.format("%s '%s' tiene complejidad ciclomática %d (máx. %d)",
                            Methods.kind(method), name.getText(), complexity, max));
        }
    }

    private void add() {
        if (!counters.isEmpty()) {
            counters.peek()[0]++;
        }
    }

    @Override
    public void enterStatement(JavaParser.StatementContext ctx) {
        // do-while también tiene el token WHILE, así que cuenta una sola vez.
        if (ctx.IF() != null || ctx.FOR() != null || ctx.WHILE() != null) {
            add();
        }
    }

    @Override
    public void enterSwitchLabel(JavaParser.SwitchLabelContext ctx) {
        if (ctx.CASE() != null) {
            add();
        }
    }

    @Override
    public void enterSwitchLabeledRule(JavaParser.SwitchLabeledRuleContext ctx) {
        if (ctx.CASE() != null) {
            add();
        }
    }

    @Override
    public void enterCatchClause(JavaParser.CatchClauseContext ctx) {
        add();
    }

    @Override
    public void enterBinaryOperatorExpression(JavaParser.BinaryOperatorExpressionContext ctx) {
        if (ctx.bop != null && (ctx.bop.getType() == JavaParser.AND || ctx.bop.getType() == JavaParser.OR)) {
            add();
        }
    }

    @Override
    public void enterTernaryExpression(JavaParser.TernaryExpressionContext ctx) {
        add();
    }
}
