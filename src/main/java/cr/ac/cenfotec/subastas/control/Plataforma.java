package cr.ac.cenfotec.subastas.control;

import cr.ac.cenfotec.subastas.datos.BaseDatos;
import cr.ac.cenfotec.subastas.datos.CategoriaDAO;
import cr.ac.cenfotec.subastas.datos.ObjetoDAO;
import cr.ac.cenfotec.subastas.datos.SubastaDAO;
import cr.ac.cenfotec.subastas.datos.UsuarioDAO;

/** Une las capas: con una base de datos arma los controladores que usa la interfaz. */
public class Plataforma {

    public final ControladorUsuario usuarios;
    public final ControladorSubasta subastas;

    public Plataforma(BaseDatos base) {
        UsuarioDAO usuarioDAO = new UsuarioDAO(base);
        usuarios = new ControladorUsuario(usuarioDAO);
        subastas = new ControladorSubasta(new SubastaDAO(base, usuarioDAO), new ObjetoDAO(base), new CategoriaDAO(base), usuarios);
    }
}
