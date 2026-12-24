package cr.ac.cenfotec.subastas.datos;

import cr.ac.cenfotec.subastas.dominio.Categoria;
import cr.ac.cenfotec.subastas.dominio.EstadoObjeto;
import cr.ac.cenfotec.subastas.dominio.Objeto;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class ObjetoDAO {

    static final String COLUMNAS = """
            o.id, o.nombre, o.descripcion, o.estado, o.fechaCompra,
            c.id AS idCategoria, c.nombre AS categoria, c.descripcion AS descripcionCategoria
            """;

    private final BaseDatos base;

    public ObjetoDAO(BaseDatos base) {
        this.base = base;
    }

    /** Objetos de una persona que no están en una subasta en curso. */
    public List<Objeto> listarDisponibles(int idDueno) {
        return base.consultar("SELECT " + COLUMNAS + """
                FROM Objeto o JOIN Categoria c ON c.id = o.idCategoria
                WHERE o.idDueno = ? AND NOT EXISTS (
                    SELECT 1 FROM SubastaObjeto so JOIN Subasta s ON s.id = so.idSubasta
                    WHERE so.idObjeto = o.id AND s.estado NOT IN ('DESIERTA', 'ENTREGADA'))
                ORDER BY o.nombre""", ObjetoDAO::leer, idDueno);
    }

    public void insertar(int idDueno, Objeto objeto) {
        base.insertar("""
                INSERT INTO Objeto (idDueno, idCategoria, nombre, descripcion, estado, fechaCompra)
                VALUES (?, ?, ?, ?, ?, ?)""",
                idDueno, objeto.categoria().id(), objeto.nombre(), objeto.descripcion(),
                objeto.estado().name(), objeto.fechaCompra());
    }

    static Objeto leer(ResultSet fila) throws SQLException {
        Categoria categoria = new Categoria(fila.getInt("idCategoria"), fila.getString("categoria"),
                fila.getString("descripcionCategoria"));
        return new Objeto(fila.getInt("id"), fila.getString("nombre"), fila.getString("descripcion"), categoria,
                EstadoObjeto.valueOf(fila.getString("estado")), fila.getObject("fechaCompra", LocalDate.class));
    }
}
