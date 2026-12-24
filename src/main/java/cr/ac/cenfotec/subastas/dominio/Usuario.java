package cr.ac.cenfotec.subastas.dominio;

import java.time.LocalDate;
import java.time.Period;

/** Persona con acceso a la plataforma. Cada subclase es un rol. */
public abstract class Usuario {

    public static final int EDAD_MINIMA = 18;

    private int id;
    private final String identificacion;
    private String nombre;
    private String correo;
    private final LocalDate fechaNacimiento;
    private boolean activo = true;

    protected Usuario(int id, String identificacion, String nombre, String correo, LocalDate fechaNacimiento) {
        this.id = id;
        this.identificacion = identificacion;
        this.nombre = nombre;
        this.correo = correo;
        this.fechaNacimiento = fechaNacimiento;
    }

    /** Nombre del rol para mostrar en pantalla. */
    public abstract String getRol();

    public int calcularEdad() {
        return Period.between(fechaNacimiento, LocalDate.now()).getYears();
    }

    public boolean esMayorDeEdad() {
        return calcularEdad() >= EDAD_MINIMA;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getIdentificacion() { return identificacion; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public LocalDate getFechaNacimiento() { return fechaNacimiento; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    /** Dos usuarios son el mismo si comparten la identificación. */
    @Override
    public boolean equals(Object otro) {
        return otro instanceof Usuario && identificacion.equals(((Usuario) otro).identificacion);
    }

    @Override
    public int hashCode() {
        return identificacion.hashCode();
    }

    @Override
    public String toString() {
        return nombre;
    }
}
