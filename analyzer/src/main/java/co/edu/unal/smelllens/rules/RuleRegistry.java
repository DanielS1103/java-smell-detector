package co.edu.unal.smelllens.rules;

import co.edu.unal.smelllens.Config;
import java.util.List;
import java.util.Locale;
import java.util.function.BiFunction;

/**
 * Registro de todas las reglas disponibles. Para agregar una regla nueva basta con crear la
 * clase (que extienda {@link Rule}) y añadir su constructor a {@link #FACTORIES}.
 */
public final class RuleRegistry {

    /** Cada fábrica recibe la configuración y el archivo que se va a analizar. */
    public static final List<BiFunction<Config, String, Rule>> FACTORIES = List.of(
            LongMethodRule::new,            // R1
            TooManyParametersRule::new,     // R2
            DeepNestingRule::new,           // R3
            CyclomaticComplexityRule::new,  // R4
            EmptyCatchRule::new,            // R5
            MagicNumberRule::new,           // R6
            GodClassRule::new,              // R7
            NamingConventionRule::new,      // R8
            DebugOutputRule::new,           // R9
            SwitchWithoutDefaultRule::new   // R10
    );

    private RuleRegistry() {
    }

    /** Instancia todas las reglas (activas o no); útil para listarlas. */
    public static List<Rule> all(Config config, String file) {
        return FACTORIES.stream().map(f -> f.apply(config, file)).toList();
    }

    /** Instancia las reglas activas según la configuración, para analizar un archivo. */
    public static List<Rule> active(Config config, String file) {
        return all(config, file).stream().filter(r -> config.isEnabled(r.id(), r.name())).toList();
    }

    /** ¿Existe una regla con ese id (R1) o nombre (LongMethod)? */
    public static boolean exists(String idOrName) {
        String key = idOrName.toLowerCase(Locale.ROOT);
        return all(Config.defaults(), "").stream()
                .anyMatch(r -> r.id().toLowerCase(Locale.ROOT).equals(key) || r.name().toLowerCase(Locale.ROOT).equals(key));
    }
}
