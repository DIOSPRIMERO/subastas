package cr.ac.cenfotec.subastas.datos;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Conexión a la base y ejecución de consultas.
 * Los datos de conexión salen de db.properties; sin ese archivo se usa una base local en la carpeta datos.
 */
public class BaseDatos {

    private static final Path CONFIGURACION = Path.of("db.properties");

    private final String url;
    private final String usuario;
    private final String clave;

    public BaseDatos(String url, String usuario, String clave) {
        this.url = url;
        this.usuario = usuario;
        this.clave = clave;
    }

    public static BaseDatos desdeConfiguracion() {
        if (!Files.exists(CONFIGURACION)) return local("./datos/subastas");

        Properties datos = new Properties();
        try (InputStream archivo = Files.newInputStream(CONFIGURACION)) {
            datos.load(archivo);
        } catch (IOException e) {
            throw new ErrorDatos("No se pudo leer db.properties", e);
        }
        return new BaseDatos(datos.getProperty("url"), datos.getProperty("usuario"), datos.getProperty("clave"));
    }

    /** Base H2 en un archivo; no necesita servidor. */
    public static BaseDatos local(String ruta) {
        return new BaseDatos("jdbc:h2:" + ruta + ";MODE=MSSQLServer", "sa", "");
    }

    public boolean esLocal() {
        return url.startsWith("jdbc:h2:");
    }

    /** Crea las tablas la primera vez. Devuelve true si las creó. */
    public boolean preparar() {
        return enTransaccion(conexion -> {
            try (ResultSet tablas = conexion.getMetaData().getTables(conexion.getCatalog(), null, "%", new String[]{"TABLE"})) {
                while (tablas.next()) {
                    if (tablas.getString("TABLE_NAME").equalsIgnoreCase("SubastaObjeto")) return false;
                }
            }
            for (String sentencia : leerEsquema().split(";")) {
                if (sentencia.isBlank()) continue;
                try (Statement st = conexion.createStatement()) {
                    st.execute(sentencia);
                }
            }
            return true;
        });
    }

    private static String leerEsquema() {
        try (InputStream archivo = BaseDatos.class.getResourceAsStream("/esquema.sql")) {
            return new String(archivo.readAllBytes(), StandardCharsets.UTF_8).replaceAll("(?m)^--.*$", "");
        } catch (IOException e) {
            throw new ErrorDatos("No se pudo leer esquema.sql", e);
        }
    }

    // ── consultas ───────────────────────────────────────────────

    /** Convierte la fila actual del resultado en un objeto. */
    @FunctionalInterface
    public interface Lector<T> {
        T leer(ResultSet fila) throws SQLException;
    }

    /** Trabajo que usa una sola conexión: se guarda completo o no se guarda nada. */
    @FunctionalInterface
    public interface Trabajo<T> {
        T hacer(Connection conexion) throws SQLException;
    }

    public <T> List<T> consultar(String sql, Lector<T> lector, Object... parametros) {
        try (Connection conexion = conectar();
             PreparedStatement ps = conexion.prepareStatement(sql)) {
            asignar(ps, parametros);
            try (ResultSet filas = ps.executeQuery()) {
                List<T> lista = new ArrayList<>();
                while (filas.next()) lista.add(lector.leer(filas));
                return lista;
            }
        } catch (SQLException e) {
            throw new ErrorDatos("No se pudo consultar la base de datos", e);
        }
    }

    public int ejecutar(String sql, Object... parametros) {
        return enTransaccion(conexion -> ejecutar(conexion, sql, parametros));
    }

    public int insertar(String sql, Object... parametros) {
        return enTransaccion(conexion -> insertar(conexion, sql, parametros));
    }

    public <T> T enTransaccion(Trabajo<T> trabajo) {
        try (Connection conexion = conectar()) {
            conexion.setAutoCommit(false);
            try {
                T resultado = trabajo.hacer(conexion);
                conexion.commit();
                return resultado;
            } catch (SQLException | RuntimeException e) {
                conexion.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new ErrorDatos("No se pudieron guardar los datos", e);
        }
    }

    /** Ejecuta un INSERT, UPDATE o DELETE y devuelve cuántas filas cambió. */
    public static int ejecutar(Connection conexion, String sql, Object... parametros) throws SQLException {
        try (PreparedStatement ps = conexion.prepareStatement(sql)) {
            asignar(ps, parametros);
            return ps.executeUpdate();
        }
    }

    /** Ejecuta un INSERT y devuelve el id que generó la base. */
    public static int insertar(Connection conexion, String sql, Object... parametros) throws SQLException {
        try (PreparedStatement ps = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            asignar(ps, parametros);
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                return claves.getInt(1);
            }
        }
    }

    private static void asignar(PreparedStatement ps, Object... parametros) throws SQLException {
        for (int i = 0; i < parametros.length; i++) ps.setObject(i + 1, parametros[i]);
    }

    private Connection conectar() throws SQLException {
        return DriverManager.getConnection(url, usuario, clave);
    }
}
