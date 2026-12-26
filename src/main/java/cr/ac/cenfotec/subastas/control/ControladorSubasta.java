package cr.ac.cenfotec.subastas.control;

import cr.ac.cenfotec.subastas.datos.CategoriaDAO;
import cr.ac.cenfotec.subastas.datos.ObjetoDAO;
import cr.ac.cenfotec.subastas.datos.SubastaDAO;
import cr.ac.cenfotec.subastas.dominio.Categoria;
import cr.ac.cenfotec.subastas.dominio.Coleccionista;
import cr.ac.cenfotec.subastas.dominio.EstadoSubasta;
import cr.ac.cenfotec.subastas.dominio.Moderador;
import cr.ac.cenfotec.subastas.dominio.Objeto;
import cr.ac.cenfotec.subastas.dominio.Participante;
import cr.ac.cenfotec.subastas.dominio.Subasta;
import cr.ac.cenfotec.subastas.dominio.Usuario;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

import static cr.ac.cenfotec.subastas.control.ReglaIncumplida.exigir;

/** Reglas de las subastas: creación, ofertas, cierre, adjudicación, entrega y calificaciones. */
public class ControladorSubasta {

    /** Lo que cabe en la columna DECIMAL(12,2). */
    private static final BigDecimal MONTO_MAXIMO = new BigDecimal("9999999999.99");

    private final SubastaDAO subastas;
    private final ObjetoDAO objetos;
    private final CategoriaDAO categorias;
    private final ControladorUsuario usuarios;
    private final Random azar = new Random();

    public ControladorSubasta(SubastaDAO subastas, ObjetoDAO objetos, CategoriaDAO categorias, ControladorUsuario usuarios) {
        this.subastas = subastas;
        this.objetos = objetos;
        this.categorias = categorias;
        this.usuarios = usuarios;
    }

    // ── categorías y objetos ────────────────────────────────────

    public List<Categoria> listarCategorias() {
        return categorias.listar();
    }

    public void crearCategoria(Usuario solicitante, String nombre, String descripcion) {
        ControladorUsuario.exigirModerador(solicitante);
        exigir(!nombre.isBlank(), "Ingrese el nombre de la categoría.");
        exigir(categorias.listar().stream().noneMatch(otra -> otra.nombre().equalsIgnoreCase(nombre.trim())),
                "Ya existe una categoría con ese nombre.");
        categorias.insertar(nombre.trim(), descripcion.trim());
    }

    /** Objetos que la persona puede poner en subasta. */
    public List<Objeto> listarObjetos(Participante dueno) {
        return objetos.listarDisponibles(dueno.getId());
    }

    public void registrarObjeto(Participante dueno, Objeto objeto) {
        exigir(!objeto.nombre().isBlank(), "Ingrese el nombre del objeto.");
        exigir(objeto.categoria() != null, "Elija la categoría.");
        exigir(objeto.estado() != null, "Elija el estado del objeto.");
        exigir(objeto.fechaCompra() != null, "Elija la fecha de compra.");
        exigir(!objeto.fechaCompra().isAfter(LocalDate.now()), "La fecha de compra no puede ser futura.");
        objetos.insertar(dueno.getId(), objeto);
    }

    // ── subastas ────────────────────────────────────────────────

    /** Todas las subastas; antes cierra las que ya vencieron. */
    public List<Subasta> listar() {
        List<Subasta> lista = subastas.listar();
        for (Subasta subasta : lista) {
            if (subasta.getEstado() == EstadoSubasta.ACTIVA && subasta.estaVencida()) cerrar(subasta);
        }
        return lista;
    }

    /** Crea la subasta y le asigna un moderador al azar, si hay alguno disponible. */
    public Subasta crear(Usuario creador, List<Objeto> elegidos, BigDecimal precioMinimo, LocalDateTime vencimiento) {
        exigir(creador instanceof Participante, "El moderador no puede crear subastas.");
        Participante participante = (Participante) creador;
        exigir(!elegidos.isEmpty(), "Elija al menos un objeto.");
        exigir(listarObjetos(participante).containsAll(elegidos), "Solo puede subastar objetos suyos que no estén en otra subasta.");
        exigir(precioMinimo != null && precioMinimo.signum() > 0, "El precio mínimo debe ser mayor que cero.");
        exigirMontoGuardable(precioMinimo);
        exigir(vencimiento != null && vencimiento.isAfter(LocalDateTime.now()), "El vencimiento debe ser una fecha futura.");

        List<Coleccionista> moderadores = usuarios.moderadoresPara(participante);
        Coleccionista moderador = moderadores.isEmpty() ? null : moderadores.get(azar.nextInt(moderadores.size()));
        return subastas.buscar(subastas.insertar(participante, moderador, precioMinimo, vencimiento, elegidos));
    }

    public void ofertar(int idSubasta, Usuario oferente, BigDecimal monto) {
        exigir(oferente instanceof Coleccionista, "Solo los coleccionistas pueden ofertar.");
        Subasta subasta = buscar(idSubasta);
        exigir(subasta.getEstado() == EstadoSubasta.ACTIVA, "La subasta ya no recibe ofertas.");
        exigir(!subasta.getCreador().equals(oferente), "No puede ofertar en su propia subasta.");
        exigir(!oferente.equals(subasta.getModerador()), "No puede ofertar en una subasta que modera.");
        exigir(monto != null && monto.compareTo(subasta.getPrecioMinimo()) >= 0, "La oferta debe ser de al menos el precio mínimo.");
        exigirMontoGuardable(monto);
        exigir(subasta.getMejorOferta() == null || monto.compareTo(subasta.getMejorOferta().monto()) > 0,
                "La oferta debe superar a la más alta.");
        exigir(subastas.insertarOferta(idSubasta, (Coleccionista) oferente, monto),
                "Otra persona ofertó antes o la subasta se cerró. Revise la oferta más alta.");
    }

    /** Cierra la subasta antes de su vencimiento. */
    public void cerrar(int idSubasta, Usuario solicitante) {
        Subasta subasta = buscar(idSubasta);
        exigirQueModera(subasta, solicitante);
        exigir(subasta.getEstado() == EstadoSubasta.ACTIVA, "La subasta ya está cerrada.");
        cerrar(subasta);
    }

    /** Le asigna la subasta a la oferta más alta. */
    public void adjudicar(int idSubasta, Usuario solicitante) {
        Subasta subasta = buscar(idSubasta);
        exigirQueModera(subasta, solicitante);
        exigir(subasta.getEstado() == EstadoSubasta.CERRADA, "Solo se adjudican subastas cerradas con ofertas.");
        subasta.setEstado(EstadoSubasta.ADJUDICADA);
        subastas.actualizar(subasta);
    }

    /** El ganador acepta y queda la orden de compra. */
    public void aceptar(int idSubasta, Usuario solicitante) {
        Subasta subasta = buscar(idSubasta);
        exigir(subasta.getEstado() == EstadoSubasta.ADJUDICADA, "La subasta no está pendiente de aceptar.");
        exigir(solicitante.equals(subasta.getGanador()), "Solo el ganador puede aceptar la adjudicación.");
        subasta.setEstado(EstadoSubasta.ACEPTADA);
        subasta.setFechaOrden(LocalDateTime.now());
        subastas.actualizar(subasta);
    }

    /** El ganador confirma que recibió los objetos, que pasan a su colección. */
    public void confirmarEntrega(int idSubasta, Usuario solicitante) {
        Subasta subasta = buscar(idSubasta);
        exigir(subasta.getEstado() == EstadoSubasta.ACEPTADA, "La subasta no está pendiente de entrega.");
        exigir(solicitante.equals(subasta.getGanador()), "Solo el ganador puede confirmar la entrega.");
        subastas.entregar(subasta);
    }

    /** El creador y el ganador se califican una vez después de la entrega. */
    public void calificar(int idSubasta, Usuario solicitante, int calificacion) {
        Subasta subasta = buscar(idSubasta);
        exigir(calificacion >= 1 && calificacion <= 5, "La calificación va de 1 a 5.");
        exigir(puedeCalificar(subasta, solicitante), "No tiene una calificación pendiente en esta subasta.");
        if (solicitante.equals(subasta.getGanador())) subasta.setCalificacionAlCreador(calificacion);
        else subasta.setCalificacionAlGanador(calificacion);
        subastas.actualizar(subasta);
    }

    // ── qué puede hacer cada persona (la interfaz muestra solo esos botones) ──

    public boolean puedeOfertar(Subasta subasta, Usuario usuario) {
        return usuario instanceof Coleccionista && subasta.getEstado() == EstadoSubasta.ACTIVA
                && !subasta.getCreador().equals(usuario) && !usuario.equals(subasta.getModerador());
    }

    public boolean modera(Subasta subasta, Usuario usuario) {
        return usuario instanceof Moderador || usuario.equals(subasta.getModerador());
    }

    public boolean puedeCalificar(Subasta subasta, Usuario usuario) {
        if (subasta.getEstado() != EstadoSubasta.ENTREGADA) return false;
        return usuario.equals(subasta.getGanador()) && subasta.getCalificacionAlCreador() == 0
                || usuario.equals(subasta.getCreador()) && subasta.getCalificacionAlGanador() == 0;
    }

    /** Subastas que esperan una acción de esa persona. */
    public List<Subasta> listarPendientes(Usuario usuario) {
        return listar().stream().filter(subasta -> switch (subasta.getEstado()) {
            case CERRADA -> modera(subasta, usuario);
            case ADJUDICADA, ACEPTADA -> usuario.equals(subasta.getGanador());
            case ENTREGADA -> puedeCalificar(subasta, usuario);
            default -> false;
        }).toList();
    }

    private Subasta buscar(int id) {
        return listar().stream().filter(subasta -> subasta.getId() == id).findFirst()
                .orElseThrow(() -> new ReglaIncumplida("La subasta no existe."));
    }

    private void cerrar(Subasta subasta) {
        subasta.setEstado(subasta.getOfertas().isEmpty() ? EstadoSubasta.DESIERTA : EstadoSubasta.CERRADA);
        subastas.actualizar(subasta);
    }

    /** Con más decimales la base redondea, y dos ofertas distintas quedarían iguales. */
    private static void exigirMontoGuardable(BigDecimal monto) {
        exigir(monto.stripTrailingZeros().scale() <= 2, "El monto lleva dos decimales como máximo.");
        exigir(monto.compareTo(MONTO_MAXIMO) <= 0, "El monto es demasiado alto.");
    }

    private void exigirQueModera(Subasta subasta, Usuario usuario) {
        exigir(modera(subasta, usuario), "Solo quien modera la subasta puede hacer esto.");
    }
}
