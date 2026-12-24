package cr.ac.cenfotec.subastas.dominio;

/** Clasificación de los objetos. */
public record Categoria(int id, String nombre, String descripcion) {

    @Override
    public String toString() {
        return nombre;
    }
}
