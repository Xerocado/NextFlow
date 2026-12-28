package com.nextflow.compartilhado.estorno;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Quem estornou, quando e por que. Nulo enquanto o lancamento vale. */
@Embeddable
public class Estorno {
    @Column(name = "estornado_em") private Instant em;
    @Column(name = "estorno_motivo", length = 500) private String motivo;
    @Column(name = "estornado_por") private UUID por;

    protected Estorno() { }

    public Estorno(Instant em, String motivo, UUID por) {
        this.em = em;
        this.motivo = motivo.strip();
        this.por = por;
    }

    public static Resposta resposta(Estorno estorno) {
        return estorno == null ? null : new Resposta(estorno.em, estorno.motivo);
    }

    public record Resposta(Instant em, String motivo) { }
}
