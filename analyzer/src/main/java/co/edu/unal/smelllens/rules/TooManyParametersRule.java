package co.edu.unal.smelllens.rules;

import co.edu.unal.smelllens.Config;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.Token;

/** R2 · Demasiados parámetros: más de {@code maxParams} parámetros formales. */
public final class TooManyParametersRule extends MethodRule {

    public TooManyParametersRule(Config config, String file) {
        super(config, file);
    }

    @Override
    public String id() {
        return "R2";
    }

    @Override
    public String name() {
        return "TooManyParameters";
    }

    @Override
    public String severity() {
        return "warning";
    }

    @Override
    protected void enterMethod(ParserRuleContext method) {
        int max = config.threshold("maxParams");
        int count = Methods.countParameters(Methods.parameters(method));
        if (count > max) {
            Token name = Methods.nameToken(method);
            report(name, String.format("%s '%s' tiene %d parámetros (máx. %d); agrúpalos en un objeto",
                    Methods.kind(method), name.getText(), count, max));
        }
    }
}
