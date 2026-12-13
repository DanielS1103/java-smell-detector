package co.edu.unal.smelllens;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Configuración del análisis: umbrales, reglas desactivadas y rutas a analizar.
 * Se construye a partir de los argumentos de línea de comandos.
 */
public final class Config {

    /** Umbrales con sus valores por defecto (los de la tabla del documento de reparto). */
    public static final Map<String, Integer> DEFAULT_THRESHOLDS;

    static {
        Map<String, Integer> d = new LinkedHashMap<>();
        d.put("maxMethodLines", 30);
        d.put("maxParams", 4);
        d.put("maxNesting", 3);
        d.put("maxComplexity", 10);
        d.put("maxMethods", 20);
        d.put("maxFields", 15);
        DEFAULT_THRESHOLDS = Map.copyOf(d);
    }

    private final Map<String, Integer> thresholds = new LinkedHashMap<>(DEFAULT_THRESHOLDS);
    /** Ids (R1...) o nombres (LongMethod...) de reglas desactivadas, en minúsculas. */
    private final Set<String> disabled = new TreeSet<>();
    private final List<String> paths = new ArrayList<>();
    private boolean pretty;
    private boolean help;
    private boolean listRules;

    public static Config defaults() {
        return new Config();
    }

    /**
     * Interpreta los argumentos. Acepta {@code --opcion valor} y {@code --opcion=valor}.
     *
     * @throws IllegalArgumentException si un argumento es inválido
     */
    public static Config parse(String[] args) {
        Config c = new Config();
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (!arg.startsWith("--")) {
                c.paths.add(arg);
                continue;
            }
            String name = arg.substring(2);
            String value = null;
            int eq = name.indexOf('=');
            if (eq >= 0) {
                value = name.substring(eq + 1);
                name = name.substring(0, eq);
            }
            switch (name) {
                case "help", "h" -> c.help = true;
                case "pretty" -> c.pretty = true;
                case "list-rules" -> c.listRules = true;
                case "disable" -> {
                    if (value == null) {
                        value = next(args, ++i, name);
                    }
                    for (String r : value.split(",")) {
                        if (!r.isBlank()) {
                            c.disabled.add(r.trim().toLowerCase(Locale.ROOT));
                        }
                    }
                }
                default -> {
                    if (!c.thresholds.containsKey(name)) {
                        throw new IllegalArgumentException("Opción desconocida: --" + name);
                    }
                    if (value == null) {
                        value = next(args, ++i, name);
                    }
                    try {
                        int n = Integer.parseInt(value.trim());
                        if (n < 0) {
                            throw new NumberFormatException();
                        }
                        c.thresholds.put(name, n);
                    } catch (NumberFormatException e) {
                        throw new IllegalArgumentException(
                                "El valor de --" + name + " debe ser un entero no negativo: " + value);
                    }
                }
            }
        }
        return c;
    }

    private static String next(String[] args, int i, String name) {
        if (i >= args.length) {
            throw new IllegalArgumentException("Falta el valor de --" + name);
        }
        return args[i];
    }

    public int threshold(String name) {
        Integer v = thresholds.get(name);
        if (v == null) {
            throw new IllegalArgumentException("Umbral desconocido: " + name);
        }
        return v;
    }

    public Config with(String threshold, int value) {
        threshold(threshold); // valida el nombre
        thresholds.put(threshold, value);
        return this;
    }

    public Config disable(String rule) {
        disabled.add(rule.toLowerCase(Locale.ROOT));
        return this;
    }

    public boolean isEnabled(String id, String name) {
        return !disabled.contains(id.toLowerCase(Locale.ROOT)) && !disabled.contains(name.toLowerCase(Locale.ROOT));
    }

    public Set<String> disabled() {
        return disabled;
    }

    public List<String> paths() {
        return paths;
    }

    public boolean pretty() {
        return pretty;
    }

    public boolean help() {
        return help;
    }

    public boolean listRules() {
        return listRules;
    }
}
