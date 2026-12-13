package co.edu.unal.smelllens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** Pruebas del CLI: argumentos, códigos de salida y formato del JSON (el contrato con la extensión). */
class MainTest {

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final ByteArrayOutputStream err = new ByteArrayOutputStream();

    private int run(String... args) {
        return Main.run(args,
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));
    }

    @Test
    void produceJsonConLosCamposDelContrato() {
        assertEquals(0, run("../ejemplos/entrada/Pedido.java"));
        JsonArray arr = JsonParser.parseString(out.toString(StandardCharsets.UTF_8)).getAsJsonArray();
        assertTrue(arr.size() > 0);
        JsonObject f = arr.get(0).getAsJsonObject();
        for (String key : new String[] {"rule", "severity", "message", "file", "line", "column", "endLine"}) {
            assertTrue(f.has(key), "falta el campo " + key);
        }
        // Fuera de la carpeta actual la ruta sale absoluta; siempre con "/" como separador.
        assertTrue(f.get("file").getAsString().endsWith("ejemplos/entrada/Pedido.java"));
        assertTrue(!f.get("file").getAsString().contains("\\"));
    }

    @Test
    void archivoLimpioDaArregloVacio() {
        assertEquals(0, run("../ejemplos/entrada/Limpio.java"));
        assertEquals("[]", out.toString(StandardCharsets.UTF_8).trim());
    }

    @Test
    void umbralDesdeArgumentos() {
        assertEquals(0, run("../ejemplos/entrada/Pedido.java", "--maxMethodLines", "100", "--maxParams=10"));
        String json = out.toString(StandardCharsets.UTF_8);
        assertTrue(!json.contains("LongMethod") && !json.contains("TooManyParameters"));
        assertTrue(json.contains("DeepNesting"));
    }

    @Test
    void argumentosInvalidosDanCodigo2() {
        assertEquals(2, run("--maxParams", "muchos", "x.java"));
        assertEquals(2, run("--noExiste", "1", "x.java"));
        assertEquals(2, run("--disable", "ReglaInventada", "x.java"));
        assertEquals(2, run());
        assertEquals(2, run("no/existe.java"));
    }
}
