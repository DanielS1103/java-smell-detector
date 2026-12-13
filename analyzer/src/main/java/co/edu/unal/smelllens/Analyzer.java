package co.edu.unal.smelllens;

import co.edu.unal.smelllens.parser.JavaLexer;
import co.edu.unal.smelllens.parser.JavaParser;
import co.edu.unal.smelllens.rules.Rule;
import co.edu.unal.smelllens.rules.RuleRegistry;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.antlr.v4.runtime.BailErrorStrategy;
import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.DefaultErrorStrategy;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;
import org.antlr.v4.runtime.Token;
import org.antlr.v4.runtime.atn.PredictionMode;
import org.antlr.v4.runtime.misc.ParseCancellationException;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.ParseTreeWalker;

/**
 * Orquesta el análisis: encuentra los .java, los parsea con ANTLR y recorre el árbol con
 * cada regla activa (patrón Listener), juntando todos los hallazgos.
 */
public final class Analyzer {

    /** Máximo de errores de sintaxis que se reportan por archivo (los demás suelen ser consecuencia del primero). */
    private static final int MAX_SYNTAX_ERRORS = 5;

    private final Config config;
    private final Path baseDir;

    public Analyzer(Config config) {
        this(config, Path.of("").toAbsolutePath());
    }

    public Analyzer(Config config, Path baseDir) {
        this.config = config;
        this.baseDir = baseDir.toAbsolutePath().normalize();
    }

    /** Analiza archivos y/o carpetas (recursivamente). */
    public List<Finding> analyzePaths(List<String> paths) throws IOException {
        List<Finding> findings = new ArrayList<>();
        for (Path file : collectJavaFiles(paths)) {
            findings.addAll(analyzeFile(file));
        }
        findings.sort(Comparator.comparing(Finding::file)
                .thenComparingInt(Finding::line)
                .thenComparingInt(Finding::column)
                .thenComparing(Finding::rule));
        return findings;
    }

    List<Path> collectJavaFiles(List<String> paths) throws IOException {
        List<Path> files = new ArrayList<>();
        for (String p : paths) {
            Path path = baseDir.resolve(p).normalize();
            if (Files.isRegularFile(path)) {
                files.add(path);
            } else if (Files.isDirectory(path)) {
                try (Stream<Path> walk = Files.walk(path)) {
                    walk.filter(f -> Files.isRegularFile(f) && f.toString().endsWith(".java"))
                            .filter(f -> !isIgnored(path.relativize(f)))
                            .sorted()
                            .forEach(files::add);
                }
            } else {
                throw new IOException("No existe el archivo o carpeta: " + p);
            }
        }
        return files;
    }

    /** Ignora carpetas ocultas y de dependencias/compilación. */
    private static boolean isIgnored(Path relative) {
        for (Path part : relative) {
            String s = part.toString();
            if (s.startsWith(".") || s.equals("node_modules") || s.equals("target") || s.equals("build")) {
                return true;
            }
        }
        return false;
    }

    public List<Finding> analyzeFile(Path file) throws IOException {
        String source = Files.readString(file, StandardCharsets.UTF_8);
        return analyzeSource(label(file), source);
    }

    /** Ruta que se muestra en el JSON: relativa a la carpeta base si es posible, con '/'. */
    String label(Path file) {
        Path abs = file.toAbsolutePath().normalize();
        Path shown = abs.startsWith(baseDir) ? baseDir.relativize(abs) : abs;
        return shown.toString().replace('\\', '/');
    }

    /** Analiza un código fuente ya cargado en memoria. */
    public List<Finding> analyzeSource(String fileLabel, String source) {
        CharStream input = CharStreams.fromString(source, fileLabel);
        SyntaxErrorCollector errors = new SyntaxErrorCollector(fileLabel);

        JavaLexer lexer = new JavaLexer(input);
        lexer.removeErrorListeners();
        lexer.addErrorListener(errors);
        CommonTokenStream tokens = new CommonTokenStream(lexer);
        JavaParser parser = new JavaParser(tokens);
        parser.removeErrorListeners();

        // Etapa 1: SLL, rápida; si falla, etapa 2: LL completa con recuperación de errores.
        ParseTree tree;
        parser.getInterpreter().setPredictionMode(PredictionMode.SLL);
        parser.setErrorHandler(new BailErrorStrategy());
        try {
            tree = parser.compilationunit();
        } catch (ParseCancellationException e) {
            tokens.seek(0);
            parser.reset();
            parser.addErrorListener(errors);
            parser.setErrorHandler(new DefaultErrorStrategy());
            parser.getInterpreter().setPredictionMode(PredictionMode.LL);
            tree = parser.compilationunit();
        }

        List<Finding> findings = new ArrayList<>(errors.findings);
        ParseTreeWalker walker = ParseTreeWalker.DEFAULT;
        for (Rule rule : RuleRegistry.active(config, fileLabel)) {
            try {
                walker.walk(rule, tree);
                findings.addAll(rule.findings());
            } catch (RuntimeException ex) {
                // Con errores de sintaxis el árbol puede quedar incompleto; una regla que falla
                // no debe tumbar el análisis completo.
                if (errors.findings.isEmpty()) {
                    System.err.printf("[SmellLens] La regla %s falló en %s: %s%n", rule.name(), fileLabel, ex);
                }
            }
        }
        return findings;
    }

    /** Convierte los errores de sintaxis de ANTLR en hallazgos "ParseError". */
    private static final class SyntaxErrorCollector extends BaseErrorListener {
        private final String file;
        private final List<Finding> findings = new ArrayList<>();

        SyntaxErrorCollector(String file) {
            this.file = file;
        }

        @Override
        public void syntaxError(Recognizer<?, ?> recognizer, Object offendingSymbol, int line,
                                int charPositionInLine, String msg, RecognitionException e) {
            if (findings.size() >= MAX_SYNTAX_ERRORS) {
                return;
            }
            int length = 1;
            if (offendingSymbol instanceof Token t && t.getType() != Token.EOF
                    && t.getStopIndex() >= t.getStartIndex()) {
                length = t.getStopIndex() - t.getStartIndex() + 1;
            }
            // Las listas de "expecting {...}" de ANTLR pueden ser enormes; se recortan.
            int expecting = msg.indexOf(" expecting {");
            if (expecting >= 0 && msg.length() > 100) {
                msg = msg.substring(0, expecting);
            }
            findings.add(new Finding("ParseError", "error", "Error de sintaxis: " + msg,
                    file, line, charPositionInLine, line, length));
        }
    }
}
