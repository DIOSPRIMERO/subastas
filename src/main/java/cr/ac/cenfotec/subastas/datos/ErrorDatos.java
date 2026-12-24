package cr.ac.cenfotec.subastas.datos;

/** Fallo de la base de datos. La interfaz muestra un mensaje general y el detalle queda en la consola. */
public class ErrorDatos extends RuntimeException {

    public ErrorDatos(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
