package cr.ac.cenfotec.subastas.dominio;

import java.time.LocalDate;
import java.time.Period;

/** Objeto de una persona, que puede poner en subasta. */
public record Objeto(int id, String nombre, String descripcion, Categoria categoria,
                     EstadoObjeto estado, LocalDate fechaCompra) {

    /** Tiempo desde la compra, con años y meses. */
    public String getAntiguedad() {
        Period tiempo = Period.between(fechaCompra, LocalDate.now());
        if (tiempo.toTotalMonths() == 0) return "menos de un mes";

        String anios = tiempo.getYears() == 0 ? "" : tiempo.getYears() + (tiempo.getYears() == 1 ? " año" : " años");
        String meses = tiempo.getMonths() == 0 ? "" : tiempo.getMonths() + (tiempo.getMonths() == 1 ? " mes" : " meses");
        return anios.isEmpty() || meses.isEmpty() ? anios + meses : anios + " y " + meses;
    }

    @Override
    public String toString() {
        return nombre;
    }
}
