package co.edu.unal.smelllens.rules;

import co.edu.unal.smelllens.Config;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;

/** R1 · Método largo: el método ocupa más líneas que {@code maxMethodLines}. */
public final class LongMethodRule extends MethodRule {

    public LongMethodRule(Config config, String file) {
        super(config, file);
    }

    @Override
    public String id() {
        return "R1";
    }

    @Override
    public String name() {
        return "LongMethod";
    }

    @Override
    public String severity() {
        return "warning";
    }

    @Override
    protected void enterMethod(ParserRuleContext method) {
        int max = config.threshold("maxMethodLines");
        int lines = lineSpan(method);
        if (lines > max) {
            Token name = Methods.nameToken(method);
            report(name, method.getStop().getLine(), tokenLength(name),
                    String.format("%s '%s' tiene %d líneas (máx. %d)",
                            Methods.kind(method), name.getText(), lines, max));
        }
    }
}
