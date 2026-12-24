package cr.ac.cenfotec.subastas.interfaz;

import cr.ac.cenfotec.subastas.control.Plataforma;
import cr.ac.cenfotec.subastas.dominio.Moderador;
import cr.ac.cenfotec.subastas.dominio.Participante;
import cr.ac.cenfotec.subastas.dominio.Usuario;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.function.Supplier;

import static cr.ac.cenfotec.subastas.interfaz.Elementos.boton;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.conClase;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.texto;

/** Menú a la izquierda con las opciones del rol y el panel elegido al centro. */
class PantallaPrincipal extends BorderPane {

    private final VBox menu = conClase(new VBox(4), "menu");
    private final ToggleGroup opciones = new ToggleGroup();

    PantallaPrincipal(Plataforma plataforma, Usuario usuario, Aplicacion aplicacion) {
        Label nombre = conClase(texto(usuario.getNombre()), "menu-nombre");
        menu.getChildren().addAll(nombre, conClase(texto(usuario.getRol()), "menu-rol"));

        ToggleButton inicial = agregar("Subastas", () -> new PanelSubastas(plataforma.subastas, usuario));
        if (usuario instanceof Participante participante) {
            agregar("Mi colección", () -> new PanelColeccion(plataforma.subastas, participante));
        }
        if (usuario instanceof Moderador) {
            agregar("Usuarios", () -> new PanelUsuarios(plataforma.usuarios, usuario));
            agregar("Categorías", () -> new PanelCategorias(plataforma.subastas, usuario));
        }

        Region espacio = new Region();
        VBox.setVgrow(espacio, Priority.ALWAYS);
        menu.getChildren().addAll(espacio, boton("Cerrar sesión", aplicacion::mostrarAcceso));

        setLeft(menu);
        inicial.fire();
    }

    private ToggleButton agregar(String nombre, Supplier<Node> panel) {
        ToggleButton opcion = new ToggleButton(nombre);
        opcion.setMaxWidth(Double.MAX_VALUE);
        opcion.setToggleGroup(opciones);
        opcion.setOnAction(evento -> {
            opcion.setSelected(true);
            setCenter(conClase(panel.get(), "panel"));
        });
        menu.getChildren().add(opcion);
        return opcion;
    }
}
