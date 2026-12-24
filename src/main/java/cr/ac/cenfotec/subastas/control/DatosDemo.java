package cr.ac.cenfotec.subastas.control;

import cr.ac.cenfotec.subastas.dominio.Categoria;
import cr.ac.cenfotec.subastas.dominio.Coleccionista;
import cr.ac.cenfotec.subastas.dominio.EstadoObjeto;
import cr.ac.cenfotec.subastas.dominio.Moderador;
import cr.ac.cenfotec.subastas.dominio.Objeto;
import cr.ac.cenfotec.subastas.dominio.Participante;
import cr.ac.cenfotec.subastas.dominio.Usuario;
import cr.ac.cenfotec.subastas.dominio.Vendedor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** Datos inventados para que la base local no arranque vacía. */
public class DatosDemo {

    public static final String CLAVE = "Subastas2026!";

    private final Plataforma plataforma;

    public DatosDemo(Plataforma plataforma) {
        this.plataforma = plataforma;
    }

    public void cargar() {
        Usuario moderador = registrar(new Moderador(0, "admin", "Laura Campos", "laura@example.com", nacio(1985)));
        Participante vendedor = (Participante) registrar(
                new Vendedor(0, "vendedor", "Mario Rojas", "mario@example.com", nacio(1979), "Heredia, San Joaquín"));
        Coleccionista ana = (Coleccionista) registrar(
                new Coleccionista(0, "ana", "Ana Solís", "ana@example.com", nacio(1992), "San José, Escazú"));
        Coleccionista diego = (Coleccionista) registrar(
                new Coleccionista(0, "diego", "Diego Mora", "diego@example.com", nacio(1990), "Cartago, Paraíso"));
        Coleccionista sofia = (Coleccionista) registrar(
                new Coleccionista(0, "sofia", "Sofía Vega", "sofia@example.com", nacio(1988), "Alajuela, Grecia"));

        sofia.setModeraSubastas(true);
        plataforma.usuarios.actualizar(moderador, sofia);

        plataforma.subastas.crearCategoria(moderador, "Monedas y billetes", "Numismática de cualquier época");
        plataforma.subastas.crearCategoria(moderador, "Música", "Vinilos, instrumentos y afiches");
        plataforma.subastas.crearCategoria(moderador, "Juguetes", "Figuras, carros y juegos de mesa");

        objeto(vendedor, "Música", "Radio de tubos 1956", "Funciona; caja de madera restaurada", EstadoObjeto.USADO, 2009);
        objeto(vendedor, "Música", "Vinilo de marimba", "Primera edición, con funda original", EstadoObjeto.USADO, 2015);
        objeto(vendedor, "Juguetes", "Tren de lata", "En su caja, nunca se ha usado", EstadoObjeto.SIN_ABRIR, 2012);
        objeto(ana, "Monedas y billetes", "Moneda de 1897", "Plata, muy buen estado", EstadoObjeto.USADO, 2018);
        objeto(ana, "Monedas y billetes", "Álbum de billetes", "24 billetes de los años setenta", EstadoObjeto.USADO, 2020);
        objeto(diego, "Juguetes", "Juego de mesa 1984", "Completo, con instrucciones", EstadoObjeto.USADO, 2016);

        int radio = subasta(vendedor, "85.00", 3, "Radio de tubos 1956", "Vinilo de marimba");
        subasta(vendedor, "40.00", 6, "Tren de lata");
        int moneda = subasta(ana, "120.00", 1, "Moneda de 1897");

        plataforma.subastas.ofertar(radio, ana, new BigDecimal("90.00"));
        plataforma.subastas.ofertar(radio, diego, new BigDecimal("110.00"));
        plataforma.subastas.ofertar(moneda, diego, new BigDecimal("135.00"));

        // una terminada, para que haya puntuaciones
        int juego = subasta(diego, "25.00", 2, "Juego de mesa 1984");
        plataforma.subastas.ofertar(juego, ana, new BigDecimal("32.50"));
        plataforma.subastas.cerrar(juego, sofia);
        plataforma.subastas.adjudicar(juego, sofia);
        plataforma.subastas.aceptar(juego, ana);
        plataforma.subastas.confirmarEntrega(juego, ana);
        plataforma.subastas.calificar(juego, ana, 5);
        plataforma.subastas.calificar(juego, diego, 4);
    }

    private static LocalDate nacio(int anio) {
        return LocalDate.of(anio, 4, 12);
    }

    private Usuario registrar(Usuario usuario) {
        plataforma.usuarios.registrar(usuario, CLAVE);
        return usuario;
    }

    private void objeto(Participante dueno, String categoria, String nombre, String descripcion, EstadoObjeto estado, int anio) {
        Categoria elegida = plataforma.subastas.listarCategorias().stream()
                .filter(una -> una.nombre().equals(categoria)).findFirst().orElseThrow();
        plataforma.subastas.registrarObjeto(dueno,
                new Objeto(0, nombre, descripcion, elegida, estado, LocalDate.of(anio, 6, 3)));
    }

    private int subasta(Participante creador, String precioMinimo, int dias, String... nombres) {
        List<Objeto> elegidos = plataforma.subastas.listarObjetos(creador).stream()
                .filter(objeto -> List.of(nombres).contains(objeto.nombre())).toList();
        LocalDateTime vencimiento = LocalDate.now().plusDays(dias).atTime(20, 0);
        return plataforma.subastas.crear(creador, elegidos, new BigDecimal(precioMinimo), vencimiento).getId();
    }
}
