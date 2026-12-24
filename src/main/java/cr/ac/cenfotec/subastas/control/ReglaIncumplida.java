package cr.ac.cenfotec.subastas.control;

/** La acción no cumple una regla de la plataforma. El mensaje es para la persona que usa el sistema. */
public class ReglaIncumplida extends RuntimeException {

    public ReglaIncumplida(String mensaje) {
        super(mensaje);
    }

    static void exigir(boolean condicion, String mensaje) {
        if (!condicion) throw new ReglaIncumplida(mensaje);
    }
}
