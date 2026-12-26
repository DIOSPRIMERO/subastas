package cr.ac.cenfotec.subastas.datos;

import cr.ac.cenfotec.subastas.dominio.Coleccionista;
import cr.ac.cenfotec.subastas.dominio.EstadoSubasta;
import cr.ac.cenfotec.subastas.dominio.Objeto;
import cr.ac.cenfotec.subastas.dominio.Oferta;
import cr.ac.cenfotec.subastas.dominio.Participante;
import cr.ac.cenfotec.subastas.dominio.Subasta;
import cr.ac.cenfotec.subastas.dominio.Usuario;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Subastas con sus objetos y ofertas. */
public class SubastaDAO {

    private final BaseDatos base;
    private final UsuarioDAO usuarios;

    public SubastaDAO(BaseDatos base, UsuarioDAO usuarios) {
        this.base = base;
        this.usuarios = usuarios;
    }

    /** Todas las subastas, primero las que vencen antes. */
    public List<Subasta> listar() {
        Map<Integer, Usuario> personas = new HashMap<>();
        for (Usuario usuario : usuarios.listar()) personas.put(usuario.getId(), usuario);

        List<Subasta> subastas = base.consultar("SELECT * FROM Subasta ORDER BY vencimiento, id", fila -> leer(fila, personas));
        for (Subasta subasta : subastas) {
            subasta.getObjetos().addAll(base.consultar("SELECT " + ObjetoDAO.COLUMNAS + """
                    FROM SubastaObjeto so
                    JOIN Objeto o ON o.id = so.idObjeto
                    JOIN Categoria c ON c.id = o.idCategoria
                    WHERE so.idSubasta = ? ORDER BY o.nombre""", ObjetoDAO::leer, subasta.getId()));
            subasta.getOfertas().addAll(base.consultar(
                    "SELECT id, idOferente, monto, fecha FROM Oferta WHERE idSubasta = ? ORDER BY monto DESC",
                    fila -> new Oferta(fila.getInt("id"), (Coleccionista) personas.get(fila.getInt("idOferente")),
                            fila.getBigDecimal("monto"), fila.getObject("fecha", LocalDateTime.class)),
                    subasta.getId()));
        }
        return subastas;
    }

    public Subasta buscar(int id) {
        return listar().stream().filter(subasta -> subasta.getId() == id).findFirst().orElse(null);
    }

    public int insertar(Participante creador, Coleccionista moderador, BigDecimal precioMinimo,
                        LocalDateTime vencimiento, List<Objeto> objetos) {
        return base.enTransaccion(conexion -> {
            int id = BaseDatos.insertar(conexion,
                    "INSERT INTO Subasta (idCreador, idModerador, precioMinimo, vencimiento) VALUES (?, ?, ?, ?)",
                    creador.getId(), moderador == null ? null : moderador.getId(), precioMinimo, vencimiento);
            for (Objeto objeto : objetos) {
                BaseDatos.ejecutar(conexion, "INSERT INTO SubastaObjeto (idSubasta, idObjeto) VALUES (?, ?)", id, objeto.id());
            }
            return id;
        });
    }

    /** Guarda la oferta si la subasta sigue activa y nadie ofertó más mientras tanto. Devuelve false si no la guardó. */
    public boolean insertarOferta(int idSubasta, Coleccionista oferente, BigDecimal monto) {
        return base.enTransaccion(conexion -> {
            // este cambio no modifica nada: aparta la subasta para que las ofertas pasen de una en una
            boolean activa = BaseDatos.ejecutar(conexion,
                    "UPDATE Subasta SET estado = estado WHERE id = ? AND estado = ?",
                    idSubasta, EstadoSubasta.ACTIVA.name()) == 1;
            return activa && BaseDatos.ejecutar(conexion, """
                    INSERT INTO Oferta (idSubasta, idOferente, monto, fecha)
                    SELECT s.id, ?, ?, ? FROM Subasta s
                    WHERE s.id = ? AND NOT EXISTS (SELECT 1 FROM Oferta o WHERE o.idSubasta = s.id AND o.monto >= ?)""",
                    oferente.getId(), monto, LocalDateTime.now(), idSubasta, monto) == 1;
        });
    }

    public void actualizar(Subasta subasta) {
        base.ejecutar("""
                UPDATE Subasta SET estado = ?, fechaOrden = ?, calificacionAlCreador = ?, calificacionAlGanador = ?
                WHERE id = ?""",
                subasta.getEstado().name(), subasta.getFechaOrden(), subasta.getCalificacionAlCreador(),
                subasta.getCalificacionAlGanador(), subasta.getId());
    }

    /** Marca la entrega y pasa los objetos al ganador. */
    public void entregar(Subasta subasta) {
        base.enTransaccion(conexion -> {
            BaseDatos.ejecutar(conexion, "UPDATE Subasta SET estado = ? WHERE id = ?",
                    EstadoSubasta.ENTREGADA.name(), subasta.getId());
            return BaseDatos.ejecutar(conexion,
                    "UPDATE Objeto SET idDueno = ? WHERE id IN (SELECT idObjeto FROM SubastaObjeto WHERE idSubasta = ?)",
                    subasta.getGanador().getId(), subasta.getId());
        });
    }

    private static Subasta leer(ResultSet fila, Map<Integer, Usuario> personas) throws SQLException {
        Subasta subasta = new Subasta(fila.getInt("id"), (Participante) personas.get(fila.getInt("idCreador")),
                fila.getBigDecimal("precioMinimo"), fila.getObject("vencimiento", LocalDateTime.class));
        subasta.setEstado(EstadoSubasta.valueOf(fila.getString("estado")));
        subasta.setModerador((Coleccionista) personas.get(fila.getInt("idModerador")));
        subasta.setFechaOrden(fila.getObject("fechaOrden", LocalDateTime.class));
        subasta.setCalificacionAlCreador(fila.getInt("calificacionAlCreador"));
        subasta.setCalificacionAlGanador(fila.getInt("calificacionAlGanador"));
        return subasta;
    }
}
