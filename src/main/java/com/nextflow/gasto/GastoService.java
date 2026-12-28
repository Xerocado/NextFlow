package com.nextflow.gasto;

import com.nextflow.compartilhado.estorno.Estorno;
import com.nextflow.compartilhado.estorno.EstornoEntrada;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.function.Function;
import com.nextflow.estabelecimento.*;
import com.nextflow.compartilhado.idempotencia.OperacaoIdempotente;
import jakarta.validation.Validator;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GastoService {
    private final GastoRepository gastos;
    private final EstabelecimentoRepository empresas;
    private final Validator validator;
    private final Clock clock;
    private final OperacaoIdempotente operacoes;

    public GastoService(GastoRepository gastos, EstabelecimentoRepository empresas, Validator validator, Clock clock,
            OperacaoIdempotente operacoes) {
        this.gastos = gastos; this.empresas = empresas; this.validator = validator; this.clock = clock; this.operacoes = operacoes;
    }

    @Transactional
    public GastoResposta criar(UUID usuario, UUID empresa, GastoEntrada entrada) {
        return criar(usuario, empresa, entrada, null);
    }

    @Transactional
    public GastoResposta criar(UUID usuario, UUID empresa, GastoEntrada entrada, UUID chave) {
        empresas.buscarDoProprietario(usuario, empresa, VinculoEstabelecimento.Papel.PROPRIETARIO)
                .orElseThrow(EstabelecimentoNaoEncontradoException::new);
        if (!validator.validate(entrada).isEmpty()) throw new IllegalArgumentException("Verifique os campos do gasto.");
        Function<UUID, GastoResposta> criar = resultadoId ->
                gastos.save(new Gasto(resultadoId, empresa, entrada, clock.instant())).resposta();
        if (chave == null) return criar.apply(UUID.randomUUID());
        return operacoes.executar(empresa, "GASTO", chave, null, entrada, criar,
                resultadoId -> gastos.findByIdAndEstabelecimentoId(resultadoId, empresa).map(Gasto::resposta).orElse(null));
    }

    @Transactional
    public GastoResposta estornar(UUID usuario, UUID empresa, UUID id, EstornoEntrada entrada) {
        empresas.buscarDoProprietario(usuario, empresa, VinculoEstabelecimento.Papel.PROPRIETARIO)
                .orElseThrow(EstabelecimentoNaoEncontradoException::new);
        if (entrada == null || !validator.validate(entrada).isEmpty())
            throw new IllegalArgumentException("Informe o motivo do estorno (ate 500 caracteres).");
        var gasto = gastos.bloquear(id, empresa).orElseThrow(GastoNaoEncontradoException::new);
        gasto.estornar(new Estorno(clock.instant(), entrada.motivo(), usuario));
        return gasto.resposta();
    }

    @Transactional(readOnly = true)
    public Dia listar(UUID usuario, UUID empresa, LocalDate data, int pagina, int tamanho) {
        empresas.buscarDoUsuario(usuario, empresa).orElseThrow(EstabelecimentoNaoEncontradoException::new);
        if (data == null || pagina < 0 || tamanho < 1 || tamanho > 100) {
            throw new IllegalArgumentException("Informe data, pagina a partir de zero e tamanho entre 1 e 100.");
        }
        var resultado = gastos.findByEstabelecimentoIdAndDataOrderByCriadoEmDescIdDesc(empresa, data, PageRequest.of(pagina, tamanho));
        return new Dia(resultado.map(Gasto::resposta).getContent(), pagina, tamanho, resultado.getTotalElements(),
                gastos.totalDoDia(empresa, data));
    }

    public record Dia(List<GastoResposta> itens, int pagina, int tamanho, long total, BigDecimal totalGasto) { }
}
