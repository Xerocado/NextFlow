package com.nextflow.relatorio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import com.nextflow.entrega.EntregaRepository;
import com.nextflow.entrega.PagamentoRepository;
import com.nextflow.estabelecimento.EstabelecimentoNaoEncontradoException;
import com.nextflow.estabelecimento.EstabelecimentoRepository;
import com.nextflow.gasto.GastoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/** Totais de um periodo. Somente leitura; usa as mesmas regras do movimento diario. */
@Service
public class RelatorioService {
    private static final long MAXIMO_DIAS = 366;

    private final EstabelecimentoRepository empresas;
    private final EntregaRepository entregas;
    private final PagamentoRepository pagamentos;
    private final GastoRepository gastos;

    public RelatorioService(EstabelecimentoRepository empresas, EntregaRepository entregas,
            PagamentoRepository pagamentos, GastoRepository gastos) {
        this.empresas = empresas;
        this.entregas = entregas;
        this.pagamentos = pagamentos;
        this.gastos = gastos;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Periodo consultar(UUID usuario, UUID empresa, LocalDate inicio, LocalDate fim) {
        empresas.buscarDoUsuario(usuario, empresa).orElseThrow(EstabelecimentoNaoEncontradoException::new);
        if (inicio == null || fim == null || inicio.isAfter(fim)
                || ChronoUnit.DAYS.between(inicio, fim) >= MAXIMO_DIAS) {
            throw new IllegalArgumentException("Informe um periodo valido de ate 366 dias.");
        }
        var resumo = entregas.resumirPeriodo(empresa, inicio, fim);
        var recebido = pagamentos.totalDoPeriodo(empresa, inicio, fim);
        var categorias = gastos.totaisPorCategoria(empresa, inicio, fim);
        var gasto = categorias.stream().map(GastoRepository.TotalCategoria::getValor)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Periodo(inicio, fim, resumo.getQuantidade(), resumo.getLitros(), texto(resumo.getValor()),
                texto(recebido), texto(gasto), texto(recebido.subtract(gasto)),
                texto(entregas.totalSaldoPendente(empresa, inicio, fim)),
                categorias.stream().map(c -> new Categoria(c.getCategoria(), texto(c.getValor()))).toList());
    }

    private static String texto(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.UNNECESSARY).toPlainString();
    }

    public record Categoria(String categoria, String valor) { }

    public record Periodo(LocalDate inicio, LocalDate fim, long quantidadeEntregas, long totalLitros,
            String totalEntregas, String totalRecebido, String totalGasto, String saldo, String saldoPendente,
            List<Categoria> gastosPorCategoria) { }
}
