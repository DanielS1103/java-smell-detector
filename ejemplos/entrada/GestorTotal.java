package ejemplos;

/**
 * Ejemplo de clase dios (R7: 16 atributos, máx. 15) y de convenciones de nombres (R8).
 */
public class GestorTotal { // ESPERADO: GodClass

    private static final int maxUsuarios = 100; // ESPERADO: NamingConvention
    private static final String VERSION = "1.0";

    private String nombre;
    private String Direccion; // ESPERADO: NamingConvention
    private String telefono;
    private String correo;
    private String ciudad;
    private String pais;
    private int edad;
    private double saldo;
    private boolean activo;
    private String rol;
    private String usuario;
    private String clave;
    private long creadoEn;
    private long actualizadoEn;

    public void Guardar() { // ESPERADO: NamingConvention
        activo = true;
    }

    public double calcular_saldo(double Monto_Base) { // ESPERADO: NamingConvention, NamingConvention
        double saldoNuevo = saldo + Monto_Base;
        return saldoNuevo;
    }

    public String getNombre() {
        return nombre;
    }

    @Override
    public String toString() {
        return nombre + " (" + VERSION + ")";
    }
}

class reporte_ventas { // ESPERADO: NamingConvention
}
