package cr.ac.cenfotec.subastas.dominio;

import java.time.LocalDate;

/** Oferta, subasta objetos de su colección y puede moderar subastas ajenas. */
public class Coleccionista extends Participante {

    private boolean moderaSubastas;

    public Coleccionista(int id, String identificacion, String nombre, String correo,
                         LocalDate fechaNacimiento, String direccion) {
        super(id, identificacion, nombre, correo, fechaNacimiento, direccion);
    }

    @Override
    public String getRol() {
        return moderaSubastas ? "Coleccionista y moderador" : "Coleccionista";
    }

    public boolean isModeraSubastas() { return moderaSubastas; }
    public void setModeraSubastas(boolean moderaSubastas) { this.moderaSubastas = moderaSubastas; }
}
