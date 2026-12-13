package ejemplos;

import java.util.List;

/**
 * Ejemplo con smells estructurales: demasiados parámetros (R2), método largo (R1),
 * complejidad ciclomática alta (R4) y anidamiento profundo (R3).
 */
public class Pedido {

    private static final int DESCUENTO_MAYORISTA = 10;
    private static final int MINIMO_MAYORISTA = 50;
    private static final int CIEN = 100;
    private static final double IVA = 0.19;
    private static final double ENVIO_NORMAL = 8000;
    private static final double ENVIO_URGENTE = 15000;

    private final List<Item> items;
    private String estado = "NUEVO";

    public Pedido(List<Item> items) {
        this.items = items;
    }

    // R2: seis parámetros (máx. 4)
    public static Pedido crear(String cliente, String direccion, String ciudad, // ESPERADO: TooManyParameters
                               String telefono, String correo, List<Item> items) {
        return new Pedido(items);
    }

    // R1: más de 30 líneas · R4: complejidad 12 (máx. 10)
    public double procesar(boolean urgente, boolean mayorista) { // ESPERADO: LongMethod, CyclomaticComplexity
        double total = 0;
        int unidades = 0;
        for (Item item : items) {
            if (item == null || item.cantidad() <= 0) {
                continue;
            }
            total += item.precio() * item.cantidad();
            unidades += item.cantidad();
        }

        if (mayorista && unidades >= MINIMO_MAYORISTA) {
            total -= total * DESCUENTO_MAYORISTA / CIEN;
        } else if (unidades == 0) {
            estado = "VACIO";
            return 0;
        }

        double envio;
        switch (estado) {
            case "NUEVO":
                envio = urgente ? ENVIO_URGENTE : ENVIO_NORMAL;
                break;
            case "PAGADO":
                envio = ENVIO_NORMAL;
                break;
            default:
                envio = 0;
        }

        try {
            total = redondear(total + envio);
        } catch (ArithmeticException e) {
            estado = "ERROR";
            throw e;
        }

        total += total * IVA;
        estado = total > 0 ? "PROCESADO" : "VACIO";
        return total;
    }

    // R3: cuatro niveles de anidamiento (máx. 3)
    public void validar() {
        for (Item item : items) {
            if (item != null) {
                while (item.cantidad() > 0) {
                    if (item.precio() < 0) { // ESPERADO: DeepNesting
                        throw new IllegalStateException("Precio negativo en " + item.nombre());
                    }
                    break;
                }
            }
        }
    }

    private double redondear(double valor) {
        return Math.round(valor);
    }

    public record Item(String nombre, int cantidad, double precio) {
    }
}
