package cr.ac.cenfotec.subastas.dominio;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Monto que un coleccionista ofrece en una subasta. */
public record Oferta(int id, Coleccionista oferente, BigDecimal monto, LocalDateTime fecha) {
}
