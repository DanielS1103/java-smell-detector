package co.edu.unal.smelllens;

import java.util.List;

/** Utilidades compartidas por las pruebas. */
final class TestSupport {

    private TestSupport() {
    }

    static List<Finding> analyze(String source) {
        return analyze(source, Config.defaults());
    }

    static List<Finding> analyze(String source, Config config) {
        return new Analyzer(config).analyzeSource("Prueba.java", source);
    }

    static List<Finding> ofRule(List<Finding> findings, String rule) {
        return findings.stream().filter(f -> f.rule().equals(rule)).toList();
    }

    /** Envuelve un cuerpo de método en una clase mínima. */
    static String inMethod(String body) {
        return "class A {\n  void m() {\n" + body + "\n  }\n}\n";
    }
}
