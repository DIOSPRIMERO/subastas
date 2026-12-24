package cr.ac.cenfotec.subastas.interfaz;

import cr.ac.cenfotec.subastas.control.DatosDemo;
import cr.ac.cenfotec.subastas.control.Plataforma;
import cr.ac.cenfotec.subastas.datos.BaseDatos;
import cr.ac.cenfotec.subastas.datos.ErrorDatos;
import cr.ac.cenfotec.subastas.dominio.Usuario;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.util.Locale;

/** Ventana principal: pasa del acceso a la plataforma y de vuelta. */
public class Aplicacion extends javafx.application.Application {

    private Plataforma plataforma;
    private Scene escena;

    @Override
    public void start(Stage ventana) {
        Locale.setDefault(new Locale("es", "CR"));
        escena = new Scene(new StackPane(), 1240, 760);
        escena.getStylesheets().add(getClass().getResource("/estilos.css").toExternalForm());

        try {
            BaseDatos base = BaseDatos.desdeConfiguracion();
            boolean nueva = base.preparar();
            plataforma = new Plataforma(base);
            if (nueva && base.esLocal()) new DatosDemo(plataforma).cargar();
            mostrarAcceso();
        } catch (ErrorDatos e) {
            e.printStackTrace();
            mostrar(new StackPane(new Label("No se pudo abrir la base de datos. Revise db.properties y que el servidor esté encendido.")));
        }

        ventana.setTitle("Subastas");
        ventana.setMinWidth(1120);
        ventana.setMinHeight(640);
        ventana.setScene(escena);
        ventana.show();
    }

    void mostrarAcceso() {
        mostrar(new PantallaAcceso(plataforma, this));
    }

    void entrar(Usuario usuario) {
        mostrar(new PantallaPrincipal(plataforma, usuario, this));
    }

    private void mostrar(Parent pantalla) {
        escena.setRoot(pantalla);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
