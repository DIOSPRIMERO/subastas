package cr.ac.cenfotec.subastas.interfaz;

import cr.ac.cenfotec.subastas.control.ControladorSubasta;
import cr.ac.cenfotec.subastas.dominio.Categoria;
import cr.ac.cenfotec.subastas.dominio.EstadoObjeto;
import cr.ac.cenfotec.subastas.dominio.Objeto;
import cr.ac.cenfotec.subastas.dominio.Participante;
import cr.ac.cenfotec.subastas.dominio.Subasta;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SelectionMode;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static cr.ac.cenfotec.subastas.interfaz.Elementos.aviso;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.botonPrincipal;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.campo;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.columna;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.conClase;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.fecha;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.intentar;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.leerMonto;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.subtitulo;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.texto;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.titulo;

/** Objetos disponibles de la persona, con los formularios para agregar uno y para subastarlos. */
class PanelColeccion extends HBox {

    private final ControladorSubasta control;
    private final Participante dueno;
    private final TableView<Objeto> tabla = new TableView<>();
    private final Label aviso = aviso();

    PanelColeccion(ControladorSubasta control, Participante dueno) {
        super(20);
        this.control = control;
        this.dueno = dueno;

        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tabla.getColumns().add(columna("Objeto", 160, Objeto::nombre));
        tabla.getColumns().add(columna("Categoría", 130, objeto -> objeto.categoria().nombre()));
        tabla.getColumns().add(columna("Estado", 120, objeto -> objeto.estado().toString()));
        tabla.getColumns().add(columna("Antigüedad", 120, Objeto::getAntiguedad));
        tabla.setPlaceholder(new Label("No tiene objetos disponibles. Agregue uno a la derecha."));
        tabla.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);

        VBox lista = new VBox(14, titulo("Mi colección"),
                texto("Elija uno o varios objetos para subastarlos juntos (Cmd o Ctrl para elegir varios)."), aviso, tabla);
        VBox.setVgrow(tabla, Priority.ALWAYS);
        HBox.setHgrow(lista, Priority.ALWAYS);

        ScrollPane formularios = new ScrollPane(new VBox(16, formularioSubasta(), formularioObjeto()));
        formularios.setFitToWidth(true);
        formularios.setMinWidth(340);
        formularios.setPrefWidth(340);
        getChildren().addAll(lista, formularios);
        cargar();
    }

    private void cargar() {
        tabla.getItems().setAll(control.listarObjetos(dueno));
    }

    private VBox formularioSubasta() {
        TextField precio = new TextField();
        DatePicker dia = new DatePicker(LocalDate.now().plusDays(7));
        ChoiceBox<LocalTime> hora = new ChoiceBox<>();
        for (int i = 6; i < 24; i++) hora.getItems().add(LocalTime.of(i, 0));
        hora.setValue(LocalTime.of(20, 0));

        return conClase(new VBox(12, subtitulo("Subastar lo elegido"),
                campo("Precio mínimo en dólares", precio), campo("Vence el día", dia), campo("A las", hora),
                botonPrincipal("Crear subasta", () -> {
                    List<Objeto> elegidos = List.copyOf(tabla.getSelectionModel().getSelectedItems());
                    intentar(aviso, () -> {
                        Subasta nueva = control.crear(dueno, elegidos, leerMonto(precio.getText()),
                                dia.getValue() == null ? null : dia.getValue().atTime(hora.getValue()));
                        precio.clear();
                        cargar();
                        String moderador = nueva.getModerador() == null ? "" : " La modera " + nueva.getModerador() + ".";
                        return "Subasta creada; vence el " + fecha(nueva.getVencimiento()) + "." + moderador;
                    });
                })), "tarjeta");
    }

    private VBox formularioObjeto() {
        TextField nombre = new TextField();
        TextField descripcion = new TextField();
        ChoiceBox<Categoria> categoria = new ChoiceBox<>();
        categoria.getItems().addAll(control.listarCategorias());
        ChoiceBox<EstadoObjeto> estado = new ChoiceBox<>();
        estado.getItems().addAll(EstadoObjeto.values());
        DatePicker compra = new DatePicker();

        return conClase(new VBox(12, subtitulo("Agregar un objeto"),
                campo("Nombre", nombre), campo("Descripción", descripcion), campo("Categoría", categoria),
                campo("Estado", estado), campo("Fecha de compra", compra),
                botonPrincipal("Agregar", () -> intentar(aviso, "Objeto agregado a su colección.", () -> {
                    control.registrarObjeto(dueno, new Objeto(0, nombre.getText().trim(), descripcion.getText().trim(),
                            categoria.getValue(), estado.getValue(), compra.getValue()));
                    nombre.clear();
                    descripcion.clear();
                    compra.setValue(null);
                    cargar();
                }))), "tarjeta");
    }
}
