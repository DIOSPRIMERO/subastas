package cr.ac.cenfotec.subastas.dominio;

/**
 * Etapas de una subasta:
 * ACTIVA, CERRADA (o DESIERTA si nadie ofertó), ADJUDICADA, ACEPTADA por el ganador y ENTREGADA.
 */
public enum EstadoSubasta {
    ACTIVA("Activa"),
    CERRADA("Cerrada"),
    DESIERTA("Desierta"),
    ADJUDICADA("Adjudicada"),
    ACEPTADA("Aceptada"),
    ENTREGADA("Entregada");

    private final String texto;

    EstadoSubasta(String texto) {
        this.texto = texto;
    }

    @Override
    public String toString() {
        return texto;
    }
}
