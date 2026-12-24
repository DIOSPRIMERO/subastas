package cr.ac.cenfotec.subastas.datos;

import cr.ac.cenfotec.subastas.dominio.Coleccionista;
import cr.ac.cenfotec.subastas.dominio.Moderador;
import cr.ac.cenfotec.subastas.dominio.Participante;
import cr.ac.cenfotec.subastas.dominio.Usuario;
import cr.ac.cenfotec.subastas.dominio.Vendedor;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Usuarios de los tres roles. */
public class UsuarioDAO {

    // la puntuación es el promedio de lo que le calificaron como creador y como ganador
    private static final String CONSULTA = """
            SELECT u.*, (
                SELECT AVG(CAST(c.valor AS DECIMAL(5,2))) FROM (
                    SELECT s.idCreador AS idUsuario, s.calificacionAlCreador AS valor FROM Subasta s
                    UNION ALL
                    SELECT o.idOferente, s.calificacionAlGanador FROM Subasta s
                    JOIN Oferta o ON o.idSubasta = s.id
                    WHERE o.monto = (SELECT MAX(m.monto) FROM Oferta m WHERE m.idSubasta = s.id)
                ) c WHERE c.idUsuario = u.id AND c.valor > 0
            ) AS puntuacion
            FROM Usuario u
            """;

    private final BaseDatos base;

    public UsuarioDAO(BaseDatos base) {
        this.base = base;
    }

    public List<Usuario> listar() {
        return base.consultar(CONSULTA + "ORDER BY u.nombre", UsuarioDAO::leer);
    }

    public Usuario buscarPorIdentificacion(String identificacion) {
        List<Usuario> encontrados = base.consultar(CONSULTA + "WHERE u.identificacion = ?", UsuarioDAO::leer, identificacion);
        return encontrados.isEmpty() ? null : encontrados.get(0);
    }

    public String obtenerClaveHash(int idUsuario) {
        return base.consultar("SELECT claveHash FROM Usuario WHERE id = ?", fila -> fila.getString(1), idUsuario).get(0);
    }

    public void insertar(Usuario usuario, String claveHash) {
        String direccion = usuario instanceof Participante participante ? participante.getDireccion() : null;
        usuario.setId(base.insertar("""
                INSERT INTO Usuario (rol, identificacion, nombre, correo, fechaNacimiento, claveHash, direccion)
                VALUES (?, ?, ?, ?, ?, ?, ?)""",
                nombreRol(usuario), usuario.getIdentificacion(), usuario.getNombre(), usuario.getCorreo(),
                usuario.getFechaNacimiento(), claveHash, direccion));
    }

    public void actualizar(Usuario usuario) {
        base.ejecutar("UPDATE Usuario SET nombre = ?, correo = ?, activo = ? WHERE id = ?",
                usuario.getNombre(), usuario.getCorreo(), usuario.isActivo(), usuario.getId());
        if (usuario instanceof Participante participante) {
            base.ejecutar("UPDATE Usuario SET direccion = ? WHERE id = ?", participante.getDireccion(), usuario.getId());
        }
        if (usuario instanceof Coleccionista coleccionista) {
            base.ejecutar("UPDATE Usuario SET moderaSubastas = ? WHERE id = ?", coleccionista.isModeraSubastas(), usuario.getId());
        }
    }

    private static String nombreRol(Usuario usuario) {
        if (usuario instanceof Moderador) return "MODERADOR";
        return usuario instanceof Vendedor ? "VENDEDOR" : "COLECCIONISTA";
    }

    private static Usuario leer(ResultSet fila) throws SQLException {
        int id = fila.getInt("id");
        String identificacion = fila.getString("identificacion");
        String nombre = fila.getString("nombre");
        String correo = fila.getString("correo");
        String direccion = fila.getString("direccion");
        LocalDate nacimiento = fila.getObject("fechaNacimiento", LocalDate.class);

        Usuario usuario;
        switch (fila.getString("rol")) {
            case "MODERADOR" -> usuario = new Moderador(id, identificacion, nombre, correo, nacimiento);
            case "VENDEDOR" -> usuario = new Vendedor(id, identificacion, nombre, correo, nacimiento, direccion);
            default -> {
                Coleccionista coleccionista = new Coleccionista(id, identificacion, nombre, correo, nacimiento, direccion);
                coleccionista.setModeraSubastas(fila.getBoolean("moderaSubastas"));
                usuario = coleccionista;
            }
        }
        usuario.setActivo(fila.getBoolean("activo"));
        if (usuario instanceof Participante participante) participante.setPuntuacion(fila.getDouble("puntuacion"));
        return usuario;
    }
}
