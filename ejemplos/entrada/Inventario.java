package ejemplos;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Ejemplo con smells de calidad: catch vacío (R5), números mágicos (R6),
 * salida de depuración (R9) y switch sin default (R10).
 */
public class Inventario {

    private static final int STOCK_MINIMO = 5; // constante static final: no es número mágico
    private final Map<String, Integer> existencias = new HashMap<>();

    public void cargar(String ruta) {
        try (BufferedReader lector = new BufferedReader(new FileReader(ruta))) {
            String linea;
            while ((linea = lector.readLine()) != null) {
                String[] partes = linea.split(";");
                existencias.put(partes[0], Integer.parseInt(partes[1]));
            }
        } catch (IOException e) { // ESPERADO: EmptyCatch
        }
    }

    public double valorConImpuesto(double valor) {
        return valor * 1.19; // ESPERADO: MagicNumber
    }

    public boolean necesitaReposicion(String producto) {
        int cantidad = existencias.getOrDefault(producto, 0);
        return cantidad < STOCK_MINIMO;
    }

    public int diasDeEntrega(String ciudad) {
        int dias = 1;
        switch (ciudad) { // ESPERADO: SwitchWithoutDefault
            case "Bogota":
                dias = 2; // ESPERADO: MagicNumber
                break;
            case "Medellin":
                dias = 3; // ESPERADO: MagicNumber
                break;
        }
        return dias;
    }

    public void reportar() {
        for (Map.Entry<String, Integer> entrada : existencias.entrySet()) {
            System.out.println(entrada.getKey() + ": " + entrada.getValue()); // ESPERADO: DebugOutput
        }
    }

    public int ejecutar(Runnable tarea) {
        int resultado = 0;
        try {
            tarea.run();
        } catch (RuntimeException ex) {
            ex.printStackTrace(); // ESPERADO: DebugOutput
            resultado = -1; // -1 está permitido
        }
        return resultado;
    }

    public String nivel(int cantidad) {
        // Una switch expresión no se reporta: el compilador ya exige que sea exhaustiva.
        return switch (cantidad) {
            case 0 -> "agotado";
            default -> "disponible";
        };
    }
}
