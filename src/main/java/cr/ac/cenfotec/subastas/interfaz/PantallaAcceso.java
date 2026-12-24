package cr.ac.cenfotec.subastas.interfaz;

import cr.ac.cenfotec.subastas.control.Plataforma;
import cr.ac.cenfotec.subastas.dominio.Coleccionista;
import cr.ac.cenfotec.subastas.dominio.Moderador;
import cr.ac.cenfotec.subastas.dominio.Usuario;
import cr.ac.cenfotec.subastas.dominio.Vendedor;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import static cr.ac.cenfotec.subastas.interfaz.Elementos.aviso;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.boton;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.botonPrincipal;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.campo;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.conClase;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.intentar;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.texto;
import static cr.ac.cenfotec.subastas.interfaz.Elementos.titulo;

/** Inicio de sesión y registro. Si no hay moderador, lo primero es registrarlo. */
class PantallaAcceso extends StackPane {

    private final Plataforma plataforma;
    private final Aplicacion aplicacion;

    PantallaAcceso(Plataforma plataforma, Aplicacion aplicacion) {
        this.plataforma = plataforma;
        this.aplicacion = aplicacion;
        if (plataforma.usuarios.existeModerador()) mostrarIngreso("");
        else mostrarRegistro(true);
    }

    private void mostrarIngreso(String mensaje) {
        TextField identificacion = new TextField();
        PasswordField clave = new PasswordField();
        Label aviso = aviso();
        if (!mensaje.isEmpty()) intentar(aviso, () -> mensaje);

        Button ingresar = botonPrincipal("Ingresar", () -> intentar(aviso, "", () ->
                aplicacion.entrar(plataforma.usuarios.ingresar(identificacion.getText().trim(), clave.getText()))));
        ingresar.setDefaultButton(true);

        mostrarTarjeta(titulo("Subastas"), texto("Compra y venta de objetos de colección."), aviso,
                campo("Identificación", identificacion), campo("Clave", clave), ingresar,
                boton("Crear una cuenta", () -> mostrarRegistro(false)));
    }

    private void mostrarRegistro(boolean esModerador) {
        ChoiceBox<String> tipo = new ChoiceBox<>();
        tipo.getItems().addAll("Coleccionista", "Vendedor");
        tipo.setValue("Coleccionista");
        TextField identificacion = new TextField();
        TextField nombre = new TextField();
        TextField correo = new TextField();
        TextField direccion = new TextField();
        DatePicker nacimiento = new DatePicker();
        PasswordField clave = new PasswordField();
        Label aviso = aviso();

        Button registrar = botonPrincipal("Registrar", () -> intentar(aviso, "", () -> {
            String id = identificacion.getText().trim();
            String completo = nombre.getText().trim();
            String email = correo.getText().trim();
            String domicilio = direccion.getText().trim();
            Usuario usuario;
            if (esModerador) usuario = new Moderador(0, id, completo, email, nacimiento.getValue());
            else if (tipo.getValue().equals("Vendedor")) {
                usuario = new Vendedor(0, id, completo, email, nacimiento.getValue(), domicilio);
            } else {
                usuario = new Coleccionista(0, id, completo, email, nacimiento.getValue(), domicilio);
            }
            plataforma.usuarios.registrar(usuario, clave.getText());
            mostrarIngreso("Cuenta creada. Ya puede ingresar.");
        }));
        registrar.setDefaultButton(true);

        if (esModerador) {
            mostrarTarjeta(titulo("Registrar moderador"), texto("La plataforma necesita un moderador antes de empezar."), aviso,
                    campo("Identificación", identificacion), campo("Nombre completo", nombre), campo("Correo", correo),
                    campo("Fecha de nacimiento", nacimiento), campo("Clave (8 caracteres o más)", clave), registrar);
        } else {
            mostrarTarjeta(titulo("Crear una cuenta"), aviso, campo("Tipo de cuenta", tipo),
                    campo("Identificación", identificacion), campo("Nombre completo", nombre), campo("Correo", correo),
                    campo("Dirección", direccion), campo("Fecha de nacimiento", nacimiento),
                    campo("Clave (8 caracteres o más)", clave), registrar, boton("Volver", () -> mostrarIngreso("")));
        }
    }

    private void mostrarTarjeta(Node... contenido) {
        VBox tarjeta = conClase(new VBox(12, contenido), "tarjeta");
        tarjeta.setMaxSize(380, VBox.USE_PREF_SIZE);
        tarjeta.setFillWidth(true);
        StackPane.setAlignment(tarjeta, Pos.CENTER);
        getChildren().setAll(tarjeta);
    }
}
