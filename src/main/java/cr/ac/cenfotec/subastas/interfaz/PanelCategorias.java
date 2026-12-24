package cr.ac.cenfotec.subastas.interfaz;

import cr.ac.cenfotec.subastas.control.ControladorSubasta;
import cr.ac.cenfotec.subastas.dominio.Categoria;
import cr.ac.cenfotec.subastas.dominio.Usuario;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import static cr.ac.cenfotec.subastas.interfaz.Elementos.aviso;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.botonPrincipal;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.campo;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.columna;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.conClase;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.intentar;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.subtitulo;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.titulo;

/** Categorías con las que se clasifican los objetos. */
class PanelCategorias extends HBox {

    PanelCategorias(ControladorSubasta control, Usuario moderador) {
        super(20);
        TableView<Categoria> tabla = new TableView<>();
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tabla.getColumns().add(columna("Categoría", 200, Categoria::nombre));
        tabla.getColumns().add(columna("Descripción", 340, Categoria::descripcion));
        tabla.getItems().setAll(control.listarCategorias());

        Label aviso = aviso();
        TextField nombre = new TextField();
        TextField descripcion = new TextField();
        VBox formulario = conClase(new VBox(12, subtitulo("Nueva categoría"),
                campo("Nombre", nombre), campo("Descripción", descripcion),
                botonPrincipal("Crear", () -> intentar(aviso, "Categoría creada.", () -> {
                    control.crearCategoria(moderador, nombre.getText(), descripcion.getText());
                    tabla.getItems().setAll(control.listarCategorias());
                    nombre.clear();
                    descripcion.clear();
                }))), "tarjeta");
        formulario.setMinWidth(320);
        formulario.setPrefWidth(320);
        formulario.setMaxHeight(VBox.USE_PREF_SIZE);

        VBox lista = new VBox(14, titulo("Categorías"), aviso, tabla);
        VBox.setVgrow(tabla, Priority.ALWAYS);
        HBox.setHgrow(lista, Priority.ALWAYS);
        getChildren().addAll(lista, formulario);
    }
}
