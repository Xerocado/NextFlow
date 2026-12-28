package com.nextflow.gasto;

import com.nextflow.compartilhado.estorno.Estorno;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record GastoResposta(UUID id, String descricao, BigDecimal valor, LocalDate data,
        String categoria, String observacao, Estorno.Resposta estorno) {
    public GastoResposta(UUID id, String descricao, BigDecimal valor, LocalDate data, String categoria, String observacao) {
        this(id, descricao, valor, data, categoria, observacao, null);
    }
}
