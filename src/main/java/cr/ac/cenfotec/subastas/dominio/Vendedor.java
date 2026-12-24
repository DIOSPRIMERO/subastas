package cr.ac.cenfotec.subastas.dominio;

import java.time.LocalDate;

/** Crea subastas, pero no oferta. */
public class Vendedor extends Participante {

    public Vendedor(int id, String identificacion, String nombre, String correo,
                    LocalDate fechaNacimiento, String direccion) {
        super(id, identificacion, nombre, correo, fechaNacimiento, direccion);
    }

    @Override
    public String getRol() {
        return "Vendedor";
    }
}
