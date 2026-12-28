package com.nextflow.estabelecimento;

/** Ramo de negocio da empresa. Define quais fluxos operacionais ela usa. */
public enum Segmento {
    CAMINHAO_PIPA(true),
    BARBEARIA(false),
    OUTRO(false);

    private final boolean entregas;

    Segmento(boolean entregas) { this.entregas = entregas; }

    public boolean permiteEntregas() { return entregas; }
}
