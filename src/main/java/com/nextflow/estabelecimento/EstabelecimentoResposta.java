package com.nextflow.estabelecimento;

import java.util.UUID;

public record EstabelecimentoResposta(UUID id, String nome, boolean ativo, String moeda, String fuso, DadosEmpresa dados, Segmento segmento) {
    public EstabelecimentoResposta(UUID id, String nome, boolean ativo, String moeda, String fuso) {
        this(id, nome, ativo, moeda, fuso, null, Segmento.CAMINHAO_PIPA);
    }
    public EstabelecimentoResposta(UUID id, String nome, boolean ativo, String moeda, String fuso, DadosEmpresa dados) {
        this(id, nome, ativo, moeda, fuso, dados, Segmento.CAMINHAO_PIPA);
    }
    static EstabelecimentoResposta de(Estabelecimento estabelecimento) {
        return new EstabelecimentoResposta(estabelecimento.getId(), estabelecimento.getNome(),
                estabelecimento.isAtivo(), estabelecimento.getMoeda(), estabelecimento.getFuso(), estabelecimento.getDados(), estabelecimento.getSegmento());
    }
}
