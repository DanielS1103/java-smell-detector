package co.edu.unal.smelllens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/**
 * Prueba de validación: analiza cada archivo de {@code ejemplos/entrada} y compara los
 * hallazgos obtenidos con los esperados, anotados en el propio archivo con comentarios
 * {@code // ESPERADO: Regla1, Regla2} en la línea donde debe salir cada hallazgo.
 */
class ExpectedFindingsTest {

    private static final Path EJEMPLOS = Path.of("..", "ejemplos", "entrada");
    private static final Pattern EXPECTED = Pattern.compile("//\\s*ESPERADO:\\s*(.+)$");

    @TestFactory
    Stream<DynamicTest> cadaEjemploProduceLosHallazgosEsperados() throws IOException {
        assertTrue(Files.isDirectory(EJEMPLOS), "No se encontró " + EJEMPLOS.toAbsolutePath());
        try (Stream<Path> files = Files.list(EJEMPLOS)) {
            List<Path> javaFiles = files.filter(p -> p.toString().endsWith(".java")).sorted().toList();
            return javaFiles.stream().map(p -> DynamicTest.dynamicTest(p.getFileName().toString(), () -> check(p)));
        }
    }

    private static void check(Path file) throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        List<String> expected = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            Matcher m = EXPECTED.matcher(lines.get(i));
            if (m.find()) {
                for (String rule : m.group(1).split(",")) {
                    expected.add((i + 1) + ":" + rule.trim());
                }
            }
        }
        List<String> actual = new ArrayList<>();
        for (Finding f : new Analyzer(Config.defaults()).analyzeFile(file)) {
            actual.add(f.line() + ":" + f.rule());
        }
        expected.sort(null);
        actual.sort(null);
        assertEquals(expected, actual, "Hallazgos (línea:regla) de " + file.getFileName());
    }
}
