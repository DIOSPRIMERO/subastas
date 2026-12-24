package cr.ac.cenfotec.subastas.dominio;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Uno o más objetos ofrecidos por un participante hasta una fecha. */
public class Subasta {

    private final int id;
    private final Participante creador;
    private final BigDecimal precioMinimo;
    private final LocalDateTime vencimiento;
    private EstadoSubasta estado = EstadoSubasta.ACTIVA;
    private Coleccionista moderador;
    private LocalDateTime fechaOrden;
    /** Calificación que el ganador le da al creador, y al revés. 0: todavía no califica. */
    private int calificacionAlCreador;
    private int calificacionAlGanador;

    private final List<Objeto> objetos = new ArrayList<>();
    /** De la más alta a la más baja. */
    private final List<Oferta> ofertas = new ArrayList<>();

    public Subasta(int id, Participante creador, BigDecimal precioMinimo, LocalDateTime vencimiento) {
        this.id = id;
        this.creador = creador;
        this.precioMinimo = precioMinimo;
        this.vencimiento = vencimiento;
    }

    /** La oferta más alta, o null si no hay ofertas. */
    public Oferta getMejorOferta() {
        return ofertas.isEmpty() ? null : ofertas.get(0);
    }

    /** Quien ganó, o null mientras no se adjudique. */
    public Coleccionista getGanador() {
        boolean adjudicada = estado == EstadoSubasta.ADJUDICADA || estado == EstadoSubasta.ACEPTADA
                || estado == EstadoSubasta.ENTREGADA;
        return adjudicada ? getMejorOferta().oferente() : null;
    }

    public boolean estaVencida() {
        return !LocalDateTime.now().isBefore(vencimiento);
    }

    /** Días, horas, minutos y segundos que faltan para el vencimiento. */
    public String getTiempoRestante() {
        if (estado != EstadoSubasta.ACTIVA) return "Terminada";
        if (estaVencida()) return "Vencida";

        Duration falta = Duration.between(LocalDateTime.now(), vencimiento);
        return String.format("%d d %02d h %02d min %02d s",
                falta.toDays(), falta.toHoursPart(), falta.toMinutesPart(), falta.toSecondsPart());
    }

    public boolean participoComoOferente(Usuario usuario) {
        return ofertas.stream().anyMatch(oferta -> oferta.oferente().equals(usuario));
    }

    public int getId() { return id; }
    public Participante getCreador() { return creador; }
    public BigDecimal getPrecioMinimo() { return precioMinimo; }
    public LocalDateTime getVencimiento() { return vencimiento; }
    public EstadoSubasta getEstado() { return estado; }
    public void setEstado(EstadoSubasta estado) { this.estado = estado; }
    public Coleccionista getModerador() { return moderador; }
    public void setModerador(Coleccionista moderador) { this.moderador = moderador; }
    public LocalDateTime getFechaOrden() { return fechaOrden; }
    public void setFechaOrden(LocalDateTime fechaOrden) { this.fechaOrden = fechaOrden; }
    public int getCalificacionAlCreador() { return calificacionAlCreador; }
    public void setCalificacionAlCreador(int calificacion) { this.calificacionAlCreador = calificacion; }
    public int getCalificacionAlGanador() { return calificacionAlGanador; }
    public void setCalificacionAlGanador(int calificacion) { this.calificacionAlGanador = calificacion; }
    public List<Objeto> getObjetos() { return objetos; }
    public List<Oferta> getOfertas() { return ofertas; }
}
