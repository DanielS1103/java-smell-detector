package co.edu.unal.smelllens;

import co.edu.unal.smelllens.rules.Rule;
import co.edu.unal.smelllens.rules.RuleRegistry;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * Punto de entrada del CLI.
 *
 * <pre>
 * java -jar analyzer.jar &lt;archivo|carpeta&gt;... [opciones]
 * </pre>
 *
 * Imprime por la salida estándar un arreglo JSON con los hallazgos.
 * Código de salida: 0 si el análisis se hizo (con o sin hallazgos), 2 si hubo un error de uso o de E/S.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        // UTF-8 explícito: en Windows la consola no usa UTF-8 por defecto y los acentos se dañarían.
        PrintStream out = new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8);
        PrintStream err = new PrintStream(new FileOutputStream(FileDescriptor.err), true, StandardCharsets.UTF_8);
        System.exit(run(args, out, err));
    }

    static int run(String[] args, PrintStream out, PrintStream err) {
        Config config;
        try {
            config = Config.parse(args);
        } catch (IllegalArgumentException e) {
            err.println("Error: " + e.getMessage());
            err.println("Usa --help para ver las opciones.");
            return 2;
        }
        if (config.help()) {
            out.print(usage());
            return 0;
        }
        if (config.listRules()) {
            for (Rule r : RuleRegistry.all(config, "")) {
                out.printf("%-4s %-22s %s%n", r.id(), r.name(), r.severity());
            }
            return 0;
        }
        for (String d : config.disabled()) {
            if (!RuleRegistry.exists(d)) {
                err.println("Error: regla desconocida en --disable: " + d + " (usa --list-rules)");
                return 2;
            }
        }
        if (config.paths().isEmpty()) {
            err.println("Error: indica al menos un archivo o carpeta .java");
            err.print(usage());
            return 2;
        }
        try {
            List<Finding> findings = new Analyzer(config).analyzePaths(config.paths());
            out.println(toJson(findings, config.pretty()));
            return 0;
        } catch (Exception e) {
            err.println("Error: " + e.getMessage());
            return 2;
        }
    }

    public static String toJson(List<Finding> findings, boolean pretty) {
        GsonBuilder b = new GsonBuilder().disableHtmlEscaping();
        if (pretty) {
            b.setPrettyPrinting();
        }
        Gson gson = b.create();
        return gson.toJson(findings);
    }

    static String usage() {
        StringBuilder sb = new StringBuilder();
        sb.append("SmellLens · detector de code smells para Java (ANTLR v4)\n\n");
        sb.append("Uso: java -jar analyzer.jar <archivo|carpeta>... [opciones]\n\n");
        sb.append("Opciones:\n");
        for (Map.Entry<String, Integer> t : Config.DEFAULT_THRESHOLDS.entrySet()) {
            sb.append(String.format("  --%-16s <n>   umbral (por defecto %d)%n", t.getKey(), t.getValue()));
        }
        sb.append("  --disable <r1,r2,...>   desactiva reglas por id (R6) o nombre (MagicNumber)\n");
        sb.append("  --pretty                JSON con sangría\n");
        sb.append("  --list-rules            lista las reglas disponibles\n");
        sb.append("  --help                  muestra esta ayuda\n");
        return sb.toString();
    }
}
