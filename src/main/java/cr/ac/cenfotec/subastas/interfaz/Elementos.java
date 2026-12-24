package cr.ac.cenfotec.subastas.interfaz;

import cr.ac.cenfotec.subastas.control.ReglaIncumplida;
import cr.ac.cenfotec.subastas.datos.ErrorDatos;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.layout.VBox;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Supplier;

/** Piezas que se repiten en las pantallas. */
final class Elementos {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private Elementos() {
    }

    static Label titulo(String texto) {
        return conClase(new Label(texto), "titulo");
    }

    static Label subtitulo(String texto) {
        return conClase(new Label(texto), "subtitulo");
    }

    static Label texto(String texto) {
        Label etiqueta = new Label(texto);
        etiqueta.setWrapText(true);
        etiqueta.setMinHeight(Label.USE_PREF_SIZE);
        return etiqueta;
    }

    static Label aviso() {
        Label aviso = conClase(texto(""), "aviso");
        aviso.managedProperty().bind(aviso.textProperty().isNotEmpty());
        aviso.visibleProperty().bind(aviso.managedProperty());
        return aviso;
    }

    /** Un control con su etiqueta encima. */
    static VBox campo(String etiqueta, Node control) {
        Label nombre = conClase(new Label(etiqueta), "etiqueta");
        nombre.setLabelFor(control);
        return new VBox(4, nombre, control);
    }

    static Button boton(String texto, Runnable accion) {
        Button boton = new Button(texto);
        boton.setOnAction(evento -> accion.run());
        return boton;
    }

    static Button botonPrincipal(String texto, Runnable accion) {
        return conClase(boton(texto, accion), "principal");
    }

    static <T> TableColumn<T, String> columna(String nombre, double ancho, Function<T, String> valor) {
        TableColumn<T, String> columna = new TableColumn<>(nombre);
        columna.setPrefWidth(ancho);
        columna.setMinWidth(ancho * 0.9);
        columna.setCellValueFactory(fila -> new SimpleStringProperty(valor.apply(fila.getValue())));
        return columna;
    }

    static <T extends Node> T conClase(T nodo, String clase) {
        nodo.getStyleClass().add(clase);
        return nodo;
    }

    static void intentar(Label aviso, String mensajeBueno, Runnable accion) {
        intentar(aviso, () -> {
            accion.run();
            return mensajeBueno;
        });
    }

    /** Hace la acción y muestra en el aviso el mensaje que devuelve, o qué falló. */
    static void intentar(Label aviso, Supplier<String> accion) {
        aviso.getStyleClass().removeAll("bien", "mal");
        try {
            aviso.setText(accion.get());
            aviso.getStyleClass().add("bien");
        } catch (ReglaIncumplida e) {
            aviso.setText(e.getMessage());
            aviso.getStyleClass().add("mal");
        } catch (ErrorDatos e) {
            e.printStackTrace();
            aviso.setText("No se pudo completar la acción. Revise la conexión con la base de datos.");
            aviso.getStyleClass().add("mal");
        }
    }

    /** Acepta 1500 o 1500.50; las comas se rechazan porque pueden ser miles o decimales. */
    static BigDecimal leerMonto(String texto) {
        if (!texto.trim().matches("\\d{1,10}(\\.\\d{1,2})?")) {
            throw new ReglaIncumplida("Escriba el monto solo con números, por ejemplo 1500.50.");
        }
        return new BigDecimal(texto.trim());
    }

    static String monto(BigDecimal valor) {
        return String.format(Locale.US, "$%,.2f", valor);
    }

    static String fecha(LocalDate valor) {
        return valor.format(FECHA);
    }

    static String fecha(LocalDateTime valor) {
        return valor.format(FECHA_HORA);
    }

    static String puntuacion(double valor) {
        return valor == 0 ? "sin calificaciones" : String.format(Locale.US, "%.1f de 5", valor);
    }
}
