package com.nextflow.lancamento;

import java.math.BigDecimal;
import java.time.LocalDate;

/** O que foi entendido de uma linha. Com erro preenchido, nada do lote e gravado. */
public record ItemLido(int linha, String texto, Tipo tipo, LocalDate data, String descricao, BigDecimal valor,
        Integer litros, Situacao situacao, LocalDate previsao, String categoria, String erro) {
    public enum Tipo { ENTREGA, GASTO }
    public enum Situacao { PG, DPG, NPG }
}
