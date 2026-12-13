package co.edu.unal.smelllens.rules;

import co.edu.unal.smelllens.Config;
import co.edu.unal.smelllens.parser.JavaParser;
import java.util.Set;

/** R9 · Salida de depuración: llamadas a System.out/System.err.print* y a printStackTrace(). */
public final class DebugOutputRule extends Rule {

    private static final Set<String> PRINT_METHODS = Set.of("print", "println", "printf", "format", "write");

    public DebugOutputRule(Config config, String file) {
        super(config, file);
    }

    @Override
    public String id() {
        return "R9";
    }

    @Override
    public String name() {
        return "DebugOutput";
    }

    @Override
    public String severity() {
        return "info";
    }

    @Override
    public void enterMemberReferenceExpression(JavaParser.MemberReferenceExpressionContext ctx) {
        JavaParser.MethodCallContext call = ctx.methodCall();
        if (call == null || call.identifier() == null || ctx.expression() == null) {
            return;
        }
        String method = call.identifier().getText();
        String receiver = ctx.expression().getText();
        if ((receiver.equals("System.out") || receiver.equals("System.err")) && PRINT_METHODS.contains(method)) {
            report(ctx, String.format("Salida de depuración con %s.%s: usa un logger o elimínala", receiver, method));
        } else if (method.equals("printStackTrace") && call.arguments().expressionList() == null) {
            report(ctx, "printStackTrace() imprime la traza en consola: registra la excepción con un logger");
        }
    }
}
