package cr.ac.cenfotec.subastas.control;

import cr.ac.cenfotec.subastas.datos.UsuarioDAO;
import cr.ac.cenfotec.subastas.dominio.Coleccionista;
import cr.ac.cenfotec.subastas.dominio.Moderador;
import cr.ac.cenfotec.subastas.dominio.Participante;
import cr.ac.cenfotec.subastas.dominio.Usuario;
import org.mindrot.jbcrypt.BCrypt;

import java.util.List;

import static cr.ac.cenfotec.subastas.control.ReglaIncumplida.exigir;

/** Registro, acceso y administración de usuarios. */
public class ControladorUsuario {

    private static final int LARGO_MINIMO_CLAVE = 8;

    private final UsuarioDAO usuarios;

    public ControladorUsuario(UsuarioDAO usuarios) {
        this.usuarios = usuarios;
    }

    public boolean existeModerador() {
        return usuarios.listar().stream().anyMatch(usuario -> usuario instanceof Moderador);
    }

    public void registrar(Usuario usuario, String clave) {
        validarDatos(usuario);
        exigir(!usuario.getIdentificacion().isBlank(), "Ingrese la identificación.");
        exigir(clave.length() >= LARGO_MINIMO_CLAVE, "La clave debe tener al menos " + LARGO_MINIMO_CLAVE + " caracteres.");
        exigir(usuario.getFechaNacimiento() != null, "Elija la fecha de nacimiento.");
        exigir(usuario.esMayorDeEdad(), "Debe ser mayor de edad para registrarse.");
        exigir(!(usuario instanceof Moderador) || !existeModerador(), "Ya existe un moderador en la plataforma.");
        exigir(usuarios.buscarPorIdentificacion(usuario.getIdentificacion()) == null,
                "Ya existe una cuenta con esa identificación.");

        usuarios.insertar(usuario, BCrypt.hashpw(clave, BCrypt.gensalt()));
    }

    /** Devuelve la cuenta si los datos son correctos y está activa. */
    public Usuario ingresar(String identificacion, String clave) {
        Usuario usuario = usuarios.buscarPorIdentificacion(identificacion);
        boolean correcta = usuario != null && BCrypt.checkpw(clave, usuarios.obtenerClaveHash(usuario.getId()));
        exigir(correcta, "La identificación o la clave no son correctas.");
        exigir(usuario.isActivo(), "La cuenta está inactiva. Consulte al moderador.");
        return usuario;
    }

    public List<Usuario> listar(Usuario solicitante) {
        exigirModerador(solicitante);
        return usuarios.listar();
    }

    /** Guarda los cambios de una cuenta: nombre, correo, dirección, estado y si modera subastas. */
    public void actualizar(Usuario solicitante, Usuario usuario) {
        exigirModerador(solicitante);
        validarDatos(usuario);
        exigir(!(usuario instanceof Moderador) || usuario.isActivo(), "No se puede inactivar al moderador de la plataforma.");
        usuarios.actualizar(usuario);
    }

    /** Coleccionistas activos que pueden moderar una subasta de esa persona. */
    List<Coleccionista> moderadoresPara(Participante creador) {
        return usuarios.listar().stream()
                .filter(Coleccionista.class::isInstance)
                .map(Coleccionista.class::cast)
                .filter(posible -> posible.isModeraSubastas() && posible.isActivo() && !posible.equals(creador))
                .toList();
    }

    static void exigirModerador(Usuario usuario) {
        exigir(usuario instanceof Moderador, "Solo el moderador puede hacer esto.");
    }

    private static void validarDatos(Usuario usuario) {
        exigir(!usuario.getNombre().isBlank(), "Ingrese el nombre completo.");
        exigir(usuario.getCorreo().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"), "Ingrese un correo válido.");
        exigir(!(usuario instanceof Participante participante) || !participante.getDireccion().isBlank(), "Ingrese la dirección.");
    }
}
