package ejemplos;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Caso de control: código limpio que NO debe producir ningún hallazgo.
 * Incluye a propósito los casos borde que podrían dar falsos positivos.
 */
public class Limpio {

    private static final int LIMITE = 42;
    private static final double TASA = 0.05;

    interface Umbrales {
        int MAXIMO = 99; // constante de interfaz (implícitamente static final)
    }

    enum Nivel {
        BAJO(10), ALTO(90); // argumentos de constantes de enum

        private final int valor;

        Nivel(int valor) {
            this.valor = valor;
        }

        int valor() {
            return valor;
        }
    }

    private final List<? extends Number> numeros = new ArrayList<>(); // '?' de genéricos: no es ternario

    // Cadena de else-if: no cuenta como anidamiento
    public String clasificar(int puntaje) {
        if (puntaje < 0) {
            return "invalido";
        } else if (puntaje == 0) {
            return "cero";
        } else if (puntaje < LIMITE) {
            return "bajo";
        } else if (puntaje < Umbrales.MAXIMO) {
            return "medio";
        } else {
            return "alto";
        }
    }

    public int indiceDe(List<String> lista, String valor) {
        final int NO_ENCONTRADO = -1; // -1 permitido; local final en mayúsculas permitido
        for (int i = 0; i < lista.size(); i++) {
            if (lista.get(i).equals(valor)) {
                return i;
            }
        }
        return NO_ENCONTRADO;
    }

    public long contarPositivos() {
        long total = 0L;
        for (Number n : numeros) {
            total += n.longValue() > 0 ? 1 : 0;
        }
        return total;
    }

    public double aplicarTasa(double monto) {
        return monto * (1.0 + TASA);
    }

    public Optional<String> describir(Nivel nivel) {
        switch (nivel) {
            case BAJO:
                return Optional.of("bajo");
            default:
                return Optional.empty();
        }
    }

    @Override
    public String toString() {
        return "Limpio";
    }
}
