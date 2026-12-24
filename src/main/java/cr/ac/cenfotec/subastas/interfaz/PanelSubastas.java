package cr.ac.cenfotec.subastas.interfaz;

import cr.ac.cenfotec.subastas.control.ControladorSubasta;
import cr.ac.cenfotec.subastas.dominio.EstadoSubasta;
import cr.ac.cenfotec.subastas.dominio.Objeto;
import cr.ac.cenfotec.subastas.dominio.Oferta;
import cr.ac.cenfotec.subastas.dominio.Subasta;
import cr.ac.cenfotec.subastas.dominio.Usuario;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.util.List;
import java.util.stream.Collectors;

import static cr.ac.cenfotec.subastas.interfaz.Elementos.aviso;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.boton;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.botonPrincipal;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.campo;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.columna;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.conClase;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.fecha;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.intentar;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.leerMonto;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.monto;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.puntuacion;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.subtitulo;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.texto;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.titulo;

/** Lista de subastas y, a la derecha, el detalle con las acciones que le tocan a la persona. */
class PanelSubastas extends HBox {

    private static final String ACTIVAS = "Activas";
    private static final String PENDIENTES = "Esperan una acción mía";
    private static final String MIAS = "Las que creé";
    private static final String OFERTADAS = "En las que oferté";
    private static final String TODAS = "Todas";

    private final ControladorSubasta control;
    private final Usuario usuario;

    private final ChoiceBox<String> filtro = new ChoiceBox<>();
    private final TableView<Subasta> tabla = new TableView<>();
    private final VBox detalle = conClase(new VBox(12), "tarjeta");
    private final Label contador = conClase(new Label(), "contador");
    private final Label aviso = aviso();

    PanelSubastas(ControladorSubasta control, Usuario usuario) {
        super(20);
        this.control = control;
        this.usuario = usuario;

        filtro.getItems().addAll(ACTIVAS, PENDIENTES, MIAS, OFERTADAS, TODAS);
        filtro.setValue(control.listarPendientes(usuario).isEmpty() ? ACTIVAS : PENDIENTES);
        filtro.setOnAction(evento -> cargar());

        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tabla.getColumns().add(columna("Objetos", 230, PanelSubastas::nombres));
        tabla.getColumns().add(columna("Mejor oferta", 110,
                subasta -> subasta.getMejorOferta() == null ? "Sin ofertas" : monto(subasta.getMejorOferta().monto())));
        tabla.getColumns().add(columna("Vence", 130, subasta -> fecha(subasta.getVencimiento())));
        tabla.getColumns().add(columna("Estado", 95, subasta -> subasta.getEstado().toString()));
        tabla.setPlaceholder(new Label("No hay subastas en esta lista."));
        tabla.getSelectionModel().selectedItemProperty().addListener((valor, anterior, elegida) -> mostrarDetalle(elegida));

        HBox barra = new HBox(8, filtro, boton("Actualizar", this::cargar));
        barra.setAlignment(Pos.CENTER_LEFT);
        VBox lista = new VBox(14, titulo("Subastas"), barra, aviso, tabla);
        VBox.setVgrow(tabla, Priority.ALWAYS);
        HBox.setHgrow(lista, Priority.ALWAYS);

        ScrollPane desplazable = new ScrollPane(detalle);
        desplazable.setFitToWidth(true);
        desplazable.setMinWidth(340);
        desplazable.setPrefWidth(340);
        getChildren().addAll(lista, desplazable);

        cargar();
        iniciarContador();
    }

    private static String nombres(Subasta subasta) {
        return subasta.getObjetos().stream().map(Objeto::nombre).collect(Collectors.joining(", "));
    }

    private void cargar() {
        Subasta elegida = tabla.getSelectionModel().getSelectedItem();
        List<Subasta> subastas = switch (filtro.getValue()) {
            case PENDIENTES -> control.listarPendientes(usuario);
            case ACTIVAS -> control.listar().stream().filter(s -> s.getEstado() == EstadoSubasta.ACTIVA).toList();
            case MIAS -> control.listar().stream().filter(s -> s.getCreador().equals(usuario)).toList();
            case OFERTADAS -> control.listar().stream().filter(s -> s.participoComoOferente(usuario)).toList();
            default -> control.listar();
        };
        tabla.getItems().setAll(subastas);

        // conserva la elegida; si ya no está, muestra la primera
        Subasta mostrar = subastas.stream().filter(s -> elegida != null && s.getId() == elegida.getId())
                .findFirst().orElse(subastas.isEmpty() ? null : subastas.get(0));
        tabla.getSelectionModel().select(mostrar);
        mostrarDetalle(mostrar);
    }

    /** Actualiza cada segundo el tiempo restante mientras el panel esté en pantalla. */
    private void iniciarContador() {
        Timeline reloj = new Timeline(new KeyFrame(Duration.seconds(1), evento -> {
            Subasta elegida = tabla.getSelectionModel().getSelectedItem();
            if (elegida == null) return;
            contador.setText(elegida.getTiempoRestante());
            if (elegida.getEstado() == EstadoSubasta.ACTIVA && elegida.estaVencida()) cargar();
        }));
        reloj.setCycleCount(Animation.INDEFINITE);
        sceneProperty().addListener((valor, anterior, escena) -> {
            if (escena == null) reloj.stop();
            else reloj.play();
        });
    }

    private void mostrarDetalle(Subasta subasta) {
        detalle.getChildren().clear();
        if (subasta == null) {
            detalle.getChildren().add(texto("Elija una subasta para ver el detalle."));
            return;
        }

        contador.setText(subasta.getTiempoRestante());
        detalle.getChildren().addAll(subtitulo("Subasta " + subasta.getId() + ": " + subasta.getEstado()), contador);
        for (Objeto objeto : subasta.getObjetos()) {
            VBox ficha = new VBox(2, conClase(texto(objeto.nombre()), "etiqueta"), texto(objeto.descripcion()),
                    conClase(texto(objeto.categoria() + ", " + objeto.estado().toString().toLowerCase()
                            + ", comprado hace " + objeto.getAntiguedad()), "suave"));
            detalle.getChildren().add(ficha);
        }

        detalle.getChildren().addAll(
                campo("Creador", texto(subasta.getCreador() + " (" + puntuacion(subasta.getCreador().getPuntuacion()) + ")")),
                campo("Moderador", texto(subasta.getModerador() == null ? "El de la plataforma" : subasta.getModerador().getNombre())),
                campo("Precio mínimo", texto(monto(subasta.getPrecioMinimo()))),
                campo("Ofertas", ofertas(subasta)));
        if (subasta.getFechaOrden() != null) {
            detalle.getChildren().add(campo("Orden de compra", texto(subasta.getGanador() + " paga "
                    + monto(subasta.getMejorOferta().monto()) + ". Aceptada el " + fecha(subasta.getFechaOrden()) + ".")));
        }
        agregarAcciones(subasta);
    }

    private static VBox ofertas(Subasta subasta) {
        VBox lista = new VBox(2);
        for (Oferta oferta : subasta.getOfertas()) {
            lista.getChildren().add(texto(monto(oferta.monto()) + "  " + oferta.oferente() + ", " + fecha(oferta.fecha())));
        }
        if (subasta.getOfertas().isEmpty()) lista.getChildren().add(texto("Todavía no hay ofertas."));
        return lista;
    }

    /** Solo aparecen los botones que esa persona puede usar en ese estado. */
    private void agregarAcciones(Subasta subasta) {
        int id = subasta.getId();
        boolean modera = control.modera(subasta, usuario);
        boolean gano = usuario.equals(subasta.getGanador());

        if (control.puedeOfertar(subasta, usuario)) {
            TextField monto = new TextField();
            detalle.getChildren().addAll(campo("Su oferta en dólares", monto),
                    botonPrincipal("Ofertar", () -> hacer("Oferta registrada.",
                            () -> control.ofertar(id, usuario, leerMonto(monto.getText())))));
        }
        if (modera && subasta.getEstado() == EstadoSubasta.ACTIVA) {
            detalle.getChildren().add(boton("Cerrar ahora", () -> hacer("Subasta cerrada.", () -> control.cerrar(id, usuario))));
        }
        if (modera && subasta.getEstado() == EstadoSubasta.CERRADA) {
            detalle.getChildren().add(botonPrincipal("Adjudicar a la oferta más alta",
                    () -> hacer("Subasta adjudicada a " + subasta.getMejorOferta().oferente() + ".", () -> control.adjudicar(id, usuario))));
        }
        if (gano && subasta.getEstado() == EstadoSubasta.ADJUDICADA) {
            detalle.getChildren().add(botonPrincipal("Aceptar la adjudicación",
                    () -> hacer("Adjudicación aceptada. Ya está la orden de compra.", () -> control.aceptar(id, usuario))));
        }
        if (gano && subasta.getEstado() == EstadoSubasta.ACEPTADA) {
            detalle.getChildren().add(botonPrincipal("Confirmar que recibí los objetos",
                    () -> hacer("Entrega confirmada. Los objetos ya están en su colección.", () -> control.confirmarEntrega(id, usuario))));
        }
        if (control.puedeCalificar(subasta, usuario)) {
            ChoiceBox<Integer> nota = new ChoiceBox<>();
            nota.getItems().addAll(5, 4, 3, 2, 1);
            nota.setValue(5);
            Usuario otro = gano ? subasta.getCreador() : subasta.getGanador();
            detalle.getChildren().addAll(campo("Califique a " + otro + " de 1 a 5", nota),
                    botonPrincipal("Calificar", () -> hacer("Calificación registrada.",
                            () -> control.calificar(id, usuario, nota.getValue()))));
        }
    }

    private void hacer(String mensaje, Runnable accion) {
        intentar(aviso, mensaje, () -> {
            accion.run();
            cargar();
        });
    }
}
