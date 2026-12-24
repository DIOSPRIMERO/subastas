package cr.ac.cenfotec.subastas.dominio;

public enum EstadoObjeto {
    NUEVO("Nuevo"),
    USADO("Usado"),
    SIN_ABRIR("Antiguo sin abrir");

    private final String texto;

    EstadoObjeto(String texto) {
        this.texto = texto;
    }

    @Override
    public String toString() {
        return texto;
    }
}
