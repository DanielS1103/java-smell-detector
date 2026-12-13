package co.edu.unal.smelllens;

import static co.edu.unal.smelllens.TestSupport.analyze;
import static co.edu.unal.smelllens.TestSupport.inMethod;
import static co.edu.unal.smelllens.TestSupport.ofRule;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Pruebas unitarias de cada regla, incluidos los casos borde. */
class RulesTest {

    @Nested
    class R1LongMethod {
        private String methodWithLines(int bodyLines) {
            StringBuilder sb = new StringBuilder("class A {\n  void largo() {\n");
            for (int i = 0; i < bodyLines; i++) {
                sb.append("    int x").append(i).append(" = 0;\n");
            }
            return sb.append("  }\n}\n").toString();
        }

        @Test
        void reportaMetodoQueSuperaElUmbral() {
            // 29 líneas de cuerpo + firma + llave de cierre = 31 líneas
            List<Finding> f = ofRule(analyze(methodWithLines(29)), "LongMethod");
            assertEquals(1, f.size());
            assertEquals(2, f.get(0).line());
            assertEquals(32, f.get(0).endLine());
            assertTrue(f.get(0).message().contains("'largo' tiene 31 líneas (máx. 30)"));
        }

        @Test
        void noReportaMetodoEnElLimite() {
            assertTrue(ofRule(analyze(methodWithLines(28)), "LongMethod").isEmpty());
        }

        @Test
        void respetaElUmbralConfigurado() {
            Config c = Config.defaults().with("maxMethodLines", 10);
            assertEquals(1, ofRule(analyze(methodWithLines(9), c), "LongMethod").size());
        }

        @Test
        void ignoraMetodosAbstractos() {
            assertTrue(ofRule(analyze("abstract class A { abstract void m(); }"), "LongMethod").isEmpty());
        }
    }

    @Nested
    class R2TooManyParameters {
        @Test
        void reportaCincoParametros() {
            List<Finding> f = ofRule(analyze("class A { void m(int a, int b, int c, int d, int e) {} }"),
                    "TooManyParameters");
            assertEquals(1, f.size());
            assertTrue(f.get(0).message().contains("5 parámetros"));
        }

        @Test
        void aceptaCuatroParametrosYVarargs() {
            assertTrue(ofRule(analyze("class A { void m(int a, int b, int c, String... d) {} }"),
                    "TooManyParameters").isEmpty());
        }

        @Test
        void incluyeConstructores() {
            assertEquals(1, ofRule(analyze("class A { A(int a, int b, int c, int d, int e) {} }"),
                    "TooManyParameters").size());
        }
    }

    @Nested
    class R3DeepNesting {
        @Test
        void reportaCuartoNivelUnaSolaVez() {
            String src = inMethod("""
                    for (;;) {
                      if (true) {
                        while (true) {
                          if (false) {
                            try { } finally { }
                          }
                        }
                      }
                    }""");
            List<Finding> f = ofRule(analyze(src), "DeepNesting");
            assertEquals(1, f.size());
            assertEquals(6, f.get(0).line());
            assertTrue(f.get(0).message().contains("5 niveles"));
        }

        @Test
        void elseIfNoSumaNivel() {
            String src = inMethod("""
                    if (a) { } else if (b) { } else if (c) { } else if (d) { } else if (e) { }""");
            assertTrue(ofRule(analyze(src), "DeepNesting").isEmpty());
        }

        @Test
        void tresNivelesEstaPermitido() {
            String src = inMethod("for (;;) { if (a) { while (b) { x(); } } }");
            assertTrue(ofRule(analyze(src), "DeepNesting").isEmpty());
        }
    }

    @Nested
    class R4CyclomaticComplexity {
        @Test
        void cuentaDecisiones() {
            // 1 + if + && + || + ?: + for + while + 2 case + catch = 10 -> no se reporta
            String body = """
                    if (a && b || c) { x = d ? 1 : 0; }
                    for (;;) { }
                    while (e) { }
                    switch (y) { case 1: break; case 2: break; default: break; }
                    try { } catch (Exception ex) { }""";
            assertTrue(ofRule(analyze(inMethod(body)), "CyclomaticComplexity").isEmpty());
            // una decisión más (11) sí se reporta
            List<Finding> f = ofRule(analyze(inMethod(body + "\nif (z) { }")), "CyclomaticComplexity");
            assertEquals(1, f.size());
            assertTrue(f.get(0).message().contains("complejidad ciclomática 11"));
        }

        @Test
        void elComodinDeGenericosNoCuentaComoTernario() {
            Config c = Config.defaults().with("maxComplexity", 1);
            String src = "class A { void m(java.util.List<? extends Number> l) { java.util.List<?> x = l; } }";
            assertTrue(ofRule(analyze(src, c), "CyclomaticComplexity").isEmpty());
        }
    }

    @Nested
    class R5EmptyCatch {
        @Test
        void reportaCatchVacio() {
            List<Finding> f = ofRule(analyze(inMethod("try { x(); } catch (Exception e) { }")), "EmptyCatch");
            assertEquals(1, f.size());
            assertTrue(f.get(0).message().contains("Exception"));
        }

        @Test
        void noReportaCatchConSentencias() {
            assertTrue(ofRule(analyze(inMethod("try { x(); } catch (Exception e) { log(e); }")),
                    "EmptyCatch").isEmpty());
        }
    }

    @Nested
    class R6MagicNumber {
        @Test
        void reportaLiteralesEnCodigo() {
            List<Finding> f = ofRule(analyze(inMethod("int a = 42; double b = 3.14; int c = -7;")), "MagicNumber");
            assertEquals(3, f.size());
            assertTrue(f.get(2).message().contains("-7"));
        }

        @Test
        void excluyeCeroUnoYMenosUno() {
            String src = inMethod("int a = 0; int b = 1; int c = -1; long d = 0L; double e = 1.0; int f = 0x1;");
            assertTrue(ofRule(analyze(src), "MagicNumber").isEmpty());
        }

        @Test
        void excluyeConstantes() {
            String src = """
                    class A {
                      static final int MAX = 50;
                      interface I { int LIMITE = 7; }
                      enum E { X(3) ; E(int v) { } }
                      @SuppressWarnings(value = "x") void m() { }
                    }""";
            assertTrue(ofRule(analyze(src), "MagicNumber").isEmpty());
        }

        @Test
        void atributoNoConstanteSiCuenta() {
            assertEquals(1, ofRule(analyze("class A { private int max = 50; }"), "MagicNumber").size());
        }
    }

    @Nested
    class R7GodClass {
        @Test
        void reportaPorAtributos() {
            StringBuilder sb = new StringBuilder("class Grande {\n");
            for (int i = 0; i < 16; i++) {
                sb.append("  int a").append(i).append(";\n");
            }
            List<Finding> f = ofRule(analyze(sb.append("}").toString()), "GodClass");
            assertEquals(1, f.size());
            assertTrue(f.get(0).message().contains("16 atributos"));
        }

        @Test
        void reportaPorMetodos() {
            StringBuilder sb = new StringBuilder("class Grande {\n");
            for (int i = 0; i < 21; i++) {
                sb.append("  void m").append(i).append("() { }\n");
            }
            assertEquals(1, ofRule(analyze(sb.append("}").toString()), "GodClass").size());
        }

        @Test
        void noCuentaMiembrosDeClasesInternas() {
            StringBuilder sb = new StringBuilder("class Externa {\n  class Interna {\n");
            for (int i = 0; i < 16; i++) {
                sb.append("    int a").append(i).append(";\n");
            }
            List<Finding> f = ofRule(analyze(sb.append("  }\n}").toString()), "GodClass");
            assertEquals(1, f.size());
            assertTrue(f.get(0).message().contains("'Interna'"));
        }
    }

    @Nested
    class R8NamingConvention {
        @Test
        void reportaNombresIncorrectos() {
            String src = """
                    class mala_clase {
                      static final int maximo = 3;
                      int Contador;
                      void Hacer(int Valor) { int Local_x = 0; }
                    }""";
            List<Finding> f = ofRule(analyze(src), "NamingConvention");
            assertEquals(6, f.size());
        }

        @Test
        void aceptaNombresCorrectos() {
            String src = """
                    class BuenaClase {
                      static final int MAXIMO_PERMITIDO = 3;
                      private static final long serialVersionUID = 1L;
                      private static final java.util.logging.Logger logger = null;
                      int contador;
                      void hacerAlgo(int valor) { final int LIMITE = 2; int x = 0; }
                      @Override public String toString() { return ""; }
                    }""";
            assertTrue(ofRule(analyze(src), "NamingConvention").isEmpty());
        }
    }

    @Nested
    class R9DebugOutput {
        @Test
        void reportaSystemOutYPrintStackTrace() {
            String src = inMethod("""
                    System.out.println("a");
                    System.err.printf("%d", 1);
                    try { } catch (Exception e) { e.printStackTrace(); }""");
            assertEquals(3, ofRule(analyze(src), "DebugOutput").size());
        }

        @Test
        void noReportaOtrasLlamadas() {
            String src = inMethod("logger.info(\"a\"); out.println(\"b\"); e.printStackTrace(writer);");
            assertTrue(ofRule(analyze(src), "DebugOutput").isEmpty());
        }
    }

    @Nested
    class R10SwitchWithoutDefault {
        @Test
        void reportaSwitchSinDefault() {
            List<Finding> f = ofRule(analyze(inMethod("switch (x) { case 1: y(); break; }")), "SwitchWithoutDefault");
            assertEquals(1, f.size());
            assertEquals("switch (x)".length(), f.get(0).length());
        }

        @Test
        void reportaSwitchConFlechaUsadoComoSentencia() {
            assertEquals(1, ofRule(analyze(inMethod("switch (x) { case 1 -> y(); }")), "SwitchWithoutDefault").size());
        }

        @Test
        void noReportaConDefaultNiSwitchExpresion() {
            String src = inMethod("""
                    switch (x) { case 1: break; default: break; }
                    int r = switch (x) { case 1 -> 2; default -> 3; };""");
            assertTrue(ofRule(analyze(src), "SwitchWithoutDefault").isEmpty());
        }
    }

    @Test
    void reglaDesactivadaNoReporta() {
        Config c = Config.defaults().disable("MagicNumber");
        assertTrue(ofRule(analyze(inMethod("int a = 42;"), c), "MagicNumber").isEmpty());
        Config c2 = Config.defaults().disable("r6");
        assertTrue(ofRule(analyze(inMethod("int a = 42;"), c2), "MagicNumber").isEmpty());
    }

    @Test
    void errorDeSintaxisSeReportaComoHallazgo() {
        List<Finding> f = analyze("class A { void m( { }");
        List<Finding> errors = ofRule(f, "ParseError");
        assertTrue(!errors.isEmpty());
        assertEquals("error", errors.get(0).severity());
    }
}
