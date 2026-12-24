package cr.ac.cenfotec.subastas.dominio;

import java.time.LocalDate;

/** Administra la plataforma. Solo existe uno y no participa en subastas. */
public class Moderador extends Usuario {

    public Moderador(int id, String identificacion, String nombre, String correo, LocalDate fechaNacimiento) {
        super(id, identificacion, nombre, correo, fechaNacimiento);
    }

    @Override
    public String getRol() {
        return "Moderador";
    }
}
