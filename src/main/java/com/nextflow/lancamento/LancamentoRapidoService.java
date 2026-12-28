package com.nextflow.lancamento;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import com.nextflow.compartilhado.idempotencia.OperacaoIdempotente;
import com.nextflow.entrega.EntregaEntrada;
import com.nextflow.entrega.EntregaService;
import com.nextflow.entrega.PagamentoEntrada;
import com.nextflow.estabelecimento.EstabelecimentoNaoEncontradoException;
import com.nextflow.estabelecimento.EstabelecimentoRepository;
import com.nextflow.estabelecimento.VinculoEstabelecimento;
import com.nextflow.gasto.GastoEntrada;
import com.nextflow.gasto.GastoService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Varias linhas de uma vez: ou entram todas, ou nenhuma. Usa as mesmas regras das telas. */
@Service
public class LancamentoRapidoService {
    private final EstabelecimentoRepository empresas;
    private final EntregaService entregas;
    private final GastoService gastos;
    private final OperacaoIdempotente operacoes;
    private final Clock clock;

    public LancamentoRapidoService(EstabelecimentoRepository empresas, EntregaService entregas, GastoService gastos,
            OperacaoIdempotente operacoes, Clock clock) {
        this.empresas = empresas;
        this.entregas = entregas;
        this.gastos = gastos;
        this.operacoes = operacoes;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<ItemLido> previa(UUID usuario, UUID empresa, LoteEntrada entrada) {
        autorizar(usuario, empresa);
        return LeitorDeLancamentos.ler(entrada.texto(), entrada.litrosPadrao(), hoje());
    }

    @Transactional
    public Resultado confirmar(UUID usuario, UUID empresa, LoteEntrada entrada, UUID chave) {
        autorizar(usuario, empresa);
        var itens = LeitorDeLancamentos.ler(entrada.texto(), entrada.litrosPadrao(), hoje());
        if (itens.stream().anyMatch(item -> item.erro() != null))
            throw new IllegalArgumentException("Corrija as linhas com erro antes de gravar.");
        Function<UUID, Resultado> gravar = ignorado -> {
            itens.forEach(item -> gravar(usuario, empresa, item));
            return new Resultado(itens.size(), false);
        };
        if (chave == null) return gravar.apply(null);
        return operacoes.executar(empresa, "LOTE", chave, null, entrada, gravar,
                ignorado -> new Resultado(itens.size(), true));
    }

    private void gravar(UUID usuario, UUID empresa, ItemLido item) {
        if (item.tipo() == ItemLido.Tipo.GASTO) {
            gastos.criar(usuario, empresa,
                    new GastoEntrada(item.descricao(), item.valor(), item.data(), item.categoria(), null));
            return;
        }
        boolean semCobranca = item.valor().signum() == 0;
        var entrega = entregas.criar(usuario, empresa, new EntregaEntrada(item.data(), null, item.descricao(),
                java.math.BigDecimal.valueOf(item.litros()), item.valor(), semCobranca, null, item.previsao()));
        if (item.situacao() == ItemLido.Situacao.PG)
            entregas.receber(usuario, empresa, entrega.id(), new PagamentoEntrada(item.data(), item.valor()));
    }

    private void autorizar(UUID usuario, UUID empresa) {
        empresas.buscarDoProprietario(usuario, empresa, VinculoEstabelecimento.Papel.PROPRIETARIO)
                .orElseThrow(EstabelecimentoNaoEncontradoException::new);
    }

    private LocalDate hoje() { return LocalDate.now(clock.withZone(ZoneId.of("America/Sao_Paulo"))); }

    public record Resultado(int gravados, boolean repetido) { }
}
