package cr.ac.cenfotec.subastas.datos;

import cr.ac.cenfotec.subastas.dominio.Categoria;

import java.util.List;

public class CategoriaDAO {

    private final BaseDatos base;

    public CategoriaDAO(BaseDatos base) {
        this.base = base;
    }

    public List<Categoria> listar() {
        return base.consultar("SELECT id, nombre, descripcion FROM Categoria ORDER BY nombre",
                fila -> new Categoria(fila.getInt("id"), fila.getString("nombre"), fila.getString("descripcion")));
    }

    public void insertar(String nombre, String descripcion) {
        base.insertar("INSERT INTO Categoria (nombre, descripcion) VALUES (?, ?)", nombre, descripcion);
    }
}
