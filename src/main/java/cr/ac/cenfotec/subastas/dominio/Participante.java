package cr.ac.cenfotec.subastas.dominio;

import java.time.LocalDate;

/** Usuario que puede crear subastas y recibe calificaciones. */
public abstract class Participante extends Usuario {

    private String direccion;
    /** Promedio de las calificaciones recibidas, o 0 si todavía no tiene. */
    private double puntuacion;

    protected Participante(int id, String identificacion, String nombre, String correo,
                           LocalDate fechaNacimiento, String direccion) {
        super(id, identificacion, nombre, correo, fechaNacimiento);
        this.direccion = direccion;
    }

    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }
    public double getPuntuacion() { return puntuacion; }
    public void setPuntuacion(double puntuacion) { this.puntuacion = puntuacion; }
}
