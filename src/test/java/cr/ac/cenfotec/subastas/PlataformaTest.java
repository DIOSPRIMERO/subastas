package cr.ac.cenfotec.subastas;

import cr.ac.cenfotec.subastas.control.Plataforma;
import cr.ac.cenfotec.subastas.control.ReglaIncumplida;
import cr.ac.cenfotec.subastas.datos.BaseDatos;
import cr.ac.cenfotec.subastas.dominio.Coleccionista;
import cr.ac.cenfotec.subastas.dominio.EstadoObjeto;
import cr.ac.cenfotec.subastas.dominio.EstadoSubasta;
import cr.ac.cenfotec.subastas.dominio.Moderador;
import cr.ac.cenfotec.subastas.dominio.Objeto;
import cr.ac.cenfotec.subastas.dominio.Participante;
import cr.ac.cenfotec.subastas.dominio.Subasta;
import cr.ac.cenfotec.subastas.dominio.Usuario;
import cr.ac.cenfotec.subastas.dominio.Vendedor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Reglas de la plataforma contra una base en memoria, nueva en cada prueba. */
class PlataformaTest {

    private static final String CLAVE = "Clave-de-prueba";

    private BaseDatos base;
    private Plataforma plataforma;
    private Moderador moderador;
    private Vendedor vendedor;
    private Coleccionista ana;
    private Coleccionista diego;

    @BeforeEach
    void preparar() {
        base = new BaseDatos("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MSSQLServer;DB_CLOSE_DELAY=-1", "sa", "");
        assertTrue(base.preparar());
        plataforma = new Plataforma(base);

        moderador = new Moderador(0, "1", "Laura", "laura@example.com", LocalDate.of(1985, 1, 1));
        vendedor = new Vendedor(0, "2", "Mario", "mario@example.com", LocalDate.of(1980, 1, 1), "Heredia");
        ana = new Coleccionista(0, "3", "Ana", "ana@example.com", LocalDate.of(1992, 1, 1), "Escazú");
        diego = new Coleccionista(0, "4", "Diego", "diego@example.com", LocalDate.of(1990, 1, 1), "Cartago");
        for (Usuario usuario : List.of(moderador, vendedor, ana, diego)) plataforma.usuarios.registrar(usuario, CLAVE);

        plataforma.subastas.crearCategoria(moderador, "Monedas", "");
        agregarObjeto(vendedor, "Moneda");
    }

    // ── usuarios ────────────────────────────────────────────────

    @Test
    void prepararNoVuelveACrearLasTablas() {
        assertFalse(base.preparar());
    }

    @Test
    void soloHayUnModerador() {
        Moderador otro = new Moderador(0, "9", "Otro", "otro@example.com", LocalDate.of(1990, 1, 1));
        falla("Ya existe un moderador en la plataforma.", () -> plataforma.usuarios.registrar(otro, CLAVE));
    }

    @Test
    void unMenorDeEdadNoSePuedeRegistrar() {
        Coleccionista menor = new Coleccionista(0, "9", "Luis", "luis@example.com",
                LocalDate.now().minusYears(18).plusDays(1), "Limón");
        falla("Debe ser mayor de edad para registrarse.", () -> plataforma.usuarios.registrar(menor, CLAVE));
    }

    @Test
    void laClaveSeGuardaComoHash() {
        String guardada = base.consultar("SELECT claveHash FROM Usuario WHERE identificacion = '3'", fila -> fila.getString(1)).get(0);
        assertFalse(guardada.contains(CLAVE));
        assertEquals("Ana", plataforma.usuarios.ingresar("3", CLAVE).getNombre());
        falla("La identificación o la clave no son correctas.", () -> plataforma.usuarios.ingresar("3", "otra"));
        falla("La identificación o la clave no son correctas.", () -> plataforma.usuarios.ingresar("nadie", CLAVE));
    }

    @Test
    void unaCuentaInactivaNoIngresa() {
        ana.setActivo(false);
        plataforma.usuarios.actualizar(moderador, ana);
        falla("La cuenta está inactiva. Consulte al moderador.", () -> plataforma.usuarios.ingresar("3", CLAVE));
    }

    @Test
    void soloElModeradorAdministra() {
        falla("Solo el moderador puede hacer esto.", () -> plataforma.usuarios.listar(ana));
        falla("Solo el moderador puede hacer esto.", () -> plataforma.subastas.crearCategoria(vendedor, "Otra", ""));
    }

    // ── subastas ────────────────────────────────────────────────

    @Test
    void crearExigeObjetosPropiosPrecioYFechaFutura() {
        List<Objeto> suyos = plataforma.subastas.listarObjetos(vendedor);
        LocalDateTime manana = LocalDateTime.now().plusDays(1);
        falla("Elija al menos un objeto.", () -> plataforma.subastas.crear(vendedor, List.of(), monto("10"), manana));
        falla("Solo puede subastar objetos suyos que no estén en otra subasta.",
                () -> plataforma.subastas.crear(ana, suyos, monto("10"), manana));
        falla("El precio mínimo debe ser mayor que cero.", () -> plataforma.subastas.crear(vendedor, suyos, monto("0"), manana));
        falla("El vencimiento debe ser una fecha futura.",
                () -> plataforma.subastas.crear(vendedor, suyos, monto("10"), LocalDateTime.now().minusMinutes(1)));
        falla("El moderador no puede crear subastas.", () -> plataforma.subastas.crear(moderador, suyos, monto("10"), manana));
    }

    @Test
    void unObjetoNoPuedeEstarEnDosSubastas() {
        List<Objeto> suyos = plataforma.subastas.listarObjetos(vendedor);
        crearSubasta(vendedor);
        assertTrue(plataforma.subastas.listarObjetos(vendedor).isEmpty());
        falla("Solo puede subastar objetos suyos que no estén en otra subasta.",
                () -> plataforma.subastas.crear(vendedor, suyos, monto("10"), LocalDateTime.now().plusDays(1)));
    }

    @Test
    void cadaOfertaSuperaALaAnterior() {
        int id = crearSubasta(vendedor);
        falla("La oferta debe ser de al menos el precio mínimo.", () -> plataforma.subastas.ofertar(id, ana, monto("99.99")));
        plataforma.subastas.ofertar(id, ana, monto("100"));
        falla("La oferta debe superar a la más alta.", () -> plataforma.subastas.ofertar(id, diego, monto("100")));
        plataforma.subastas.ofertar(id, diego, monto("100.50"));
        assertEquals("Diego", buscar(id).getMejorOferta().oferente().getNombre());
        assertEquals(2, buscar(id).getOfertas().size());
    }

    @Test
    void losMontosCabenEnLaBase() {
        int id = crearSubasta(vendedor);
        plataforma.subastas.ofertar(id, ana, monto("100"));
        falla("El monto lleva dos decimales como máximo.", () -> plataforma.subastas.ofertar(id, diego, monto("100.004")));
        falla("El monto es demasiado alto.", () -> plataforma.subastas.ofertar(id, diego, monto("10000000000")));
        assertEquals(1, buscar(id).getOfertas().size());
    }

    @Test
    void dosOfertasIgualesALaVezNoEmpatan() {
        int id = crearSubasta(vendedor);
        List.of(ana, diego, ana, diego, ana, diego).parallelStream().forEach(persona -> {
            try {
                plataforma.subastas.ofertar(id, persona, monto("150"));
            } catch (ReglaIncumplida esperada) {
                // solo una de las seis puede quedar
            }
        });
        assertEquals(1, buscar(id).getOfertas().size());
    }

    @Test
    void soloOfertanColeccionistasAjenosALaSubasta() {
        int id = crearSubasta(vendedor);
        falla("Solo los coleccionistas pueden ofertar.", () -> plataforma.subastas.ofertar(id, vendedor, monto("200")));
        falla("Solo los coleccionistas pueden ofertar.", () -> plataforma.subastas.ofertar(id, moderador, monto("200")));

        agregarObjeto(ana, "Billete");
        int deAna = crearSubasta(ana);
        falla("No puede ofertar en su propia subasta.", () -> plataforma.subastas.ofertar(deAna, ana, monto("200")));
    }

    @Test
    void quienModeraNoEsElCreadorNiOferta() {
        for (Coleccionista coleccionista : List.of(ana, diego)) {
            coleccionista.setModeraSubastas(true);
            plataforma.usuarios.actualizar(moderador, coleccionista);
        }
        agregarObjeto(ana, "Billete");
        int id = crearSubasta(ana);
        assertEquals(diego, buscar(id).getModerador());
        falla("No puede ofertar en una subasta que modera.", () -> plataforma.subastas.ofertar(id, diego, monto("200")));
        falla("Solo quien modera la subasta puede hacer esto.", () -> plataforma.subastas.cerrar(id, ana));
        plataforma.subastas.cerrar(id, diego);
    }

    @Test
    void unaSubastaVencidaSeCierraSola() {
        int conOferta = crearSubasta(vendedor);
        plataforma.subastas.ofertar(conOferta, ana, monto("150"));
        agregarObjeto(vendedor, "Medalla");
        int sinOferta = crearSubasta(vendedor);
        base.ejecutar("UPDATE Subasta SET vencimiento = ?", LocalDateTime.now().minusSeconds(1));

        falla("La subasta ya no recibe ofertas.", () -> plataforma.subastas.ofertar(conOferta, diego, monto("300")));
        assertEquals(EstadoSubasta.CERRADA, buscar(conOferta).getEstado());
        assertEquals(EstadoSubasta.DESIERTA, buscar(sinOferta).getEstado());
        // lo que no se vendió vuelve a estar disponible
        assertEquals(List.of("Medalla"), plataforma.subastas.listarObjetos(vendedor).stream().map(Objeto::nombre).toList());
    }

    @Test
    void recorridoCompletoHastaLaCalificacion() {
        int id = crearSubasta(vendedor);
        plataforma.subastas.ofertar(id, ana, monto("120"));
        plataforma.subastas.ofertar(id, diego, monto("180"));
        plataforma.subastas.cerrar(id, moderador);
        assertNull(buscar(id).getGanador());
        assertEquals(1, plataforma.subastas.listarPendientes(moderador).size());

        plataforma.subastas.adjudicar(id, moderador);
        falla("Solo el ganador puede aceptar la adjudicación.", () -> plataforma.subastas.aceptar(id, ana));
        plataforma.subastas.aceptar(id, diego);
        falla("Solo el ganador puede confirmar la entrega.", () -> plataforma.subastas.confirmarEntrega(id, vendedor));
        falla("No tiene una calificación pendiente en esta subasta.", () -> plataforma.subastas.calificar(id, diego, 5));
        plataforma.subastas.confirmarEntrega(id, diego);
        assertEquals("Moneda", plataforma.subastas.listarObjetos(diego).get(0).nombre());

        falla("La calificación va de 1 a 5.", () -> plataforma.subastas.calificar(id, diego, 6));
        falla("No tiene una calificación pendiente en esta subasta.", () -> plataforma.subastas.calificar(id, ana, 5));
        plataforma.subastas.calificar(id, diego, 4);
        plataforma.subastas.calificar(id, vendedor, 5);
        falla("No tiene una calificación pendiente en esta subasta.", () -> plataforma.subastas.calificar(id, diego, 1));

        assertEquals(4, ((Participante) plataforma.usuarios.ingresar("2", CLAVE)).getPuntuacion());
        assertEquals(5, ((Participante) plataforma.usuarios.ingresar("4", CLAVE)).getPuntuacion());
        assertEquals(0, ((Participante) plataforma.usuarios.ingresar("3", CLAVE)).getPuntuacion());
    }

    // ── ayudas ──────────────────────────────────────────────────

    private void agregarObjeto(Participante dueno, String nombre) {
        plataforma.subastas.registrarObjeto(dueno, new Objeto(0, nombre, "", plataforma.subastas.listarCategorias().get(0),
                EstadoObjeto.USADO, LocalDate.of(2020, 1, 1)));
    }

    private int crearSubasta(Participante creador) {
        return plataforma.subastas.crear(creador, plataforma.subastas.listarObjetos(creador), monto("100"),
                LocalDateTime.now().plusDays(1)).getId();
    }

    private Subasta buscar(int id) {
        return plataforma.subastas.listar().stream().filter(subasta -> subasta.getId() == id).findFirst().orElseThrow();
    }

    private static BigDecimal monto(String valor) {
        return new BigDecimal(valor);
    }

    private static void falla(String mensaje, Runnable accion) {
        assertEquals(mensaje, assertThrows(ReglaIncumplida.class, accion::run).getMessage());
    }
}
