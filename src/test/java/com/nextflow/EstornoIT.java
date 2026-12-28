package com.nextflow;

import java.math.BigDecimal;
import java.time.*;
import java.util.UUID;
import com.nextflow.autenticacao.UsuarioAutenticado;
import com.nextflow.compartilhado.estorno.EstornoEntrada;
import com.nextflow.entrega.*;
import com.nextflow.estabelecimento.*;
import com.nextflow.gasto.*;
import com.nextflow.movimento.MovimentoService;
import com.nextflow.relatorio.RelatorioService;
import com.nextflow.usuario.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class EstornoIT {
    @Container @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");
    @Autowired EntregaService entregas;
    @Autowired GastoService gastos;
    @Autowired MovimentoService movimento;
    @Autowired RelatorioService relatorios;
    @Autowired EstabelecimentoService empresas;
    @Autowired UsuarioRepository usuarios;
    @Autowired MockMvc mvc;

    private static final LocalDate DIA = LocalDate.of(2026, 10, 5);
    private static final EstornoEntrada MOTIVO = new EstornoEntrada("Valor digitado errado");

    private Usuario usuario() {
        return usuarios.saveAndFlush(new Usuario("Exemplo", UUID.randomUUID() + "@example.test", "hash-ficticio", Instant.EPOCH));
    }

    @Test void estornoSaiDosTotaisEContinuaNoHistorico() {
        var dono = usuario().getId();
        var empresa = empresas.criar(dono, "Agua ficticia").id();
        var entrega = entregas.criar(dono, empresa,
                new EntregaEntrada(DIA, null, null, new BigDecimal("1000"), new BigDecimal("150.00"), false, null));
        var pagamento = entregas.receber(dono, empresa, entrega.id(), new PagamentoEntrada(DIA, new BigDecimal("50.00")));
        var gasto = gastos.criar(dono, empresa, new GastoEntrada("Diesel", new BigDecimal("70.00"), DIA, null, null));

        assertThatIllegalArgumentException().isThrownBy(() -> entregas.estornar(dono, empresa, entrega.id(), MOTIVO));
        entregas.estornarPagamento(dono, empresa, entrega.id(), pagamento.id(), MOTIVO);
        entregas.estornarPagamento(dono, empresa, entrega.id(), pagamento.id(), new EstornoEntrada("de novo"));

        var detalhe = entregas.consultar(dono, empresa, entrega.id());
        assertThat(detalhe.entrega().valorPago()).isEqualByComparingTo("0");
        assertThat(detalhe.entrega().saldoPendente()).isEqualByComparingTo("150.00");
        assertThat(detalhe.pagamentos()).singleElement()
                .satisfies(p -> assertThat(p.estorno().motivo()).isEqualTo("Valor digitado errado"));

        entregas.estornar(dono, empresa, entrega.id(), MOTIVO);
        gastos.estornar(dono, empresa, gasto.id(), MOTIVO);

        var dia = movimento.consultar(dono, empresa, DIA, 0, 20);
        assertThat(dia.quantidadeEntregas()).isZero();
        assertThat(dia.totalRecebido()).isEqualByComparingTo("0");
        assertThat(dia.totalGasto()).isEqualByComparingTo("0");
        assertThat(dia.recebimentos().total()).isZero();
        var periodo = relatorios.consultar(dono, empresa, DIA, DIA);
        assertThat(periodo.totalEntregas()).isEqualTo("0.00");
        assertThat(periodo.saldoPendente()).isEqualTo("0.00");
        assertThat(periodo.gastosPorCategoria()).isEmpty();
        assertThat(entregas.listar(dono, empresa, null, null, true, 0, 20).total()).isZero();
        assertThat(entregas.listar(dono, empresa, DIA, DIA, false, 0, 20).itens()).singleElement()
                .satisfies(e -> assertThat(e.estorno()).isNotNull());
        assertThat(gastos.listar(dono, empresa, DIA, 0, 20).itens()).singleElement()
                .satisfies(g -> assertThat(g.estorno()).isNotNull());
        assertThatIllegalArgumentException().isThrownBy(() ->
                entregas.receber(dono, empresa, entrega.id(), new PagamentoEntrada(DIA, BigDecimal.ONE)));
    }

    @Test void guardaDataPrevistaEQuemRecebeu() {
        var dono = usuario().getId();
        var empresa = empresas.criar(dono, "Agua ficticia").id();
        var entrega = entregas.criar(dono, empresa, new EntregaEntrada(DIA, null, null, BigDecimal.TEN,
                new BigDecimal("100.00"), false, null, DIA.plusDays(7)));
        entregas.receber(dono, empresa, entrega.id(), new PagamentoEntrada(DIA, BigDecimal.TEN, "  Pessoa ficticia "));

        var detalhe = entregas.consultar(dono, empresa, entrega.id());
        assertThat(detalhe.entrega().previsaoPagamento()).isEqualTo(DIA.plusDays(7));
        assertThat(detalhe.pagamentos()).singleElement()
                .satisfies(p -> assertThat(p.recebidoPor()).isEqualTo("Pessoa ficticia"));
        assertThat(movimento.consultar(dono, empresa, DIA, 0, 20).recebimentos().itens()).singleElement()
                .satisfies(r -> assertThat(r.recebidoPor()).isEqualTo("Pessoa ficticia"));
        assertThatIllegalArgumentException().isThrownBy(() -> entregas.criar(dono, empresa, new EntregaEntrada(
                DIA, null, null, BigDecimal.TEN, BigDecimal.TEN, false, null, DIA.minusDays(1))));
    }

    @Test void httpExigeDonoCsrfEMotivo() throws Exception {
        var dono = usuario();
        var outro = usuario();
        var empresa = empresas.criar(dono.getId(), "Agua ficticia").id();
        var gasto = gastos.criar(dono.getId(), empresa, new GastoEntrada("Diesel", BigDecimal.TEN, DIA, null, null));
        var caminho = "/api/estabelecimentos/" + empresa + "/gastos/" + gasto.id() + "/estorno";
        var corpo = "{\"motivo\":\"Lancado em dobro\"}";
        mvc.perform(post(caminho).with(user(new UsuarioAutenticado(dono))).contentType("application/json").content(corpo))
                .andExpect(status().isForbidden());
        mvc.perform(post(caminho).with(user(new UsuarioAutenticado(outro))).with(csrf()).contentType("application/json").content(corpo))
                .andExpect(status().isNotFound());
        mvc.perform(post(caminho).with(user(new UsuarioAutenticado(dono))).with(csrf()).contentType("application/json").content("{\"motivo\":\" \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(caminho).with(user(new UsuarioAutenticado(dono))).with(csrf()).contentType("application/json").content(corpo))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estorno.motivo").value("Lancado em dobro"));
    }
}
