package cr.ac.cenfotec.subastas.interfaz;

import cr.ac.cenfotec.subastas.control.ControladorUsuario;
import cr.ac.cenfotec.subastas.dominio.Coleccionista;
import cr.ac.cenfotec.subastas.dominio.Moderador;
import cr.ac.cenfotec.subastas.dominio.Participante;
import cr.ac.cenfotec.subastas.dominio.Usuario;
import javafx.scene.control.CheckBox;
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
import static cr.ac.cenfotec.subastas.interfaz.Elementos.puntuacion;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.subtitulo;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.texto;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.titulo;

/** Lista de cuentas y edición de la elegida. Solo para el moderador de la plataforma. */
class PanelUsuarios extends HBox {

    private final ControladorUsuario control;
    private final Usuario moderador;
    private final TableView<Usuario> tabla = new TableView<>();
    private final VBox detalle = conClase(new VBox(12), "tarjeta");
    private final Label aviso = aviso();

    PanelUsuarios(ControladorUsuario control, Usuario moderador) {
        super(20);
        this.control = control;
        this.moderador = moderador;

        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tabla.getColumns().add(columna("Nombre", 150, Usuario::getNombre));
        tabla.getColumns().add(columna("Rol", 165, Usuario::getRol));
        tabla.getColumns().add(columna("Edad", 55, usuario -> String.valueOf(usuario.calcularEdad())));
        tabla.getColumns().add(columna("Puntuación", 125,
                usuario -> usuario instanceof Participante participante ? puntuacion(participante.getPuntuacion()) : ""));
        tabla.getColumns().add(columna("Cuenta", 75, usuario -> usuario.isActivo() ? "Activa" : "Inactiva"));
        tabla.getSelectionModel().selectedItemProperty().addListener((valor, anterior, elegido) -> mostrarDetalle(elegido));

        VBox lista = new VBox(14, titulo("Usuarios"), aviso, tabla);
        VBox.setVgrow(tabla, Priority.ALWAYS);
        HBox.setHgrow(lista, Priority.ALWAYS);
        detalle.setMinWidth(320);
        detalle.setPrefWidth(320);
        detalle.setMaxHeight(VBox.USE_PREF_SIZE);
        getChildren().addAll(lista, detalle);
        cargar(null);
    }

    private void cargar(Usuario elegido) {
        tabla.getItems().setAll(control.listar(moderador));
        int posicion = elegido == null ? 0 : tabla.getItems().indexOf(elegido);
        tabla.getSelectionModel().select(posicion);
    }

    private void mostrarDetalle(Usuario usuario) {
        detalle.getChildren().clear();
        if (usuario == null) return;

        TextField nombre = new TextField(usuario.getNombre());
        TextField correo = new TextField(usuario.getCorreo());
        TextField direccion = new TextField();
        CheckBox activo = new CheckBox("Cuenta activa");
        activo.setSelected(usuario.isActivo());
        activo.setDisable(usuario instanceof Moderador);
        CheckBox modera = new CheckBox("Puede moderar subastas");

        detalle.getChildren().addAll(subtitulo("Editar cuenta"),
                campo("Identificación", texto(usuario.getIdentificacion())), campo("Nombre completo", nombre), campo("Correo", correo));
        if (usuario instanceof Participante participante) {
            direccion.setText(participante.getDireccion());
            detalle.getChildren().add(campo("Dirección", direccion));
        }
        detalle.getChildren().add(activo);
        if (usuario instanceof Coleccionista coleccionista) {
            modera.setSelected(coleccionista.isModeraSubastas());
            detalle.getChildren().add(modera);
        }

        detalle.getChildren().add(botonPrincipal("Guardar cambios", () -> {
            usuario.setNombre(nombre.getText().trim());
            usuario.setCorreo(correo.getText().trim());
            usuario.setActivo(activo.isSelected());
            if (usuario instanceof Participante participante) participante.setDireccion(direccion.getText().trim());
            if (usuario instanceof Coleccionista coleccionista) coleccionista.setModeraSubastas(modera.isSelected());
            intentar(aviso, "Cambios guardados.", () -> {
                control.actualizar(moderador, usuario);
                cargar(usuario);
            });
        }));
    }
}
