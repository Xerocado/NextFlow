package com.nextflow;

import java.math.BigDecimal;
import java.time.*;
import java.util.UUID;
import com.nextflow.entrega.*;
import com.nextflow.estabelecimento.*;
import com.nextflow.gasto.*;
import com.nextflow.relatorio.RelatorioService;
import com.nextflow.usuario.*;
import com.nextflow.autenticacao.UsuarioAutenticado;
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
class RelatorioIT {
    @Container @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");
    @Autowired RelatorioService relatorios;
    @Autowired EntregaService entregas;
    @Autowired GastoService gastos;
    @Autowired EstabelecimentoService empresas;
    @Autowired UsuarioRepository usuarios;
    @Autowired MockMvc mvc;

    private Usuario usuario() {
        return usuarios.saveAndFlush(new Usuario("Exemplo", UUID.randomUUID() + "@example.test", "hash-ficticio", Instant.EPOCH));
    }

    @Test void somaOPeriodoSemMisturarDatasNemEmpresas() {
        var dono = usuario();
        var empresa = empresas.criar(dono.getId(), "Agua ficticia");
        var outra = empresas.criar(dono.getId(), "Outra ficticia");
        var inicio = LocalDate.of(2026, 10, 1);
        var fim = LocalDate.of(2026, 10, 31);
        var entrega = entregas.criar(dono.getId(), empresa.id(),
                new EntregaEntrada(inicio, null, null, new BigDecimal("1000"), new BigDecimal("150.30"), false, null));
        entregas.criar(dono.getId(), empresa.id(),
                new EntregaEntrada(inicio.minusDays(1), null, null, new BigDecimal("500"), new BigDecimal("80.00"), false, null));
        entregas.receber(dono.getId(), empresa.id(), entrega.id(), new PagamentoEntrada(fim, new BigDecimal("50.10")));
        gastos.criar(dono.getId(), empresa.id(), new GastoEntrada("Diesel", new BigDecimal("70.00"), inicio, "Combustivel", null));
        gastos.criar(dono.getId(), empresa.id(), new GastoEntrada("Lanche", new BigDecimal("0.20"), fim, null, null));
        gastos.criar(dono.getId(), empresa.id(), new GastoEntrada("Depois", BigDecimal.TEN, fim.plusDays(1), null, null));
        gastos.criar(dono.getId(), outra.id(), new GastoEntrada("Alheio", BigDecimal.TEN, inicio, null, null));

        var total = relatorios.consultar(dono.getId(), empresa.id(), inicio, fim);

        assertThat(total.quantidadeEntregas()).isEqualTo(1);
        assertThat(total.totalLitros()).isEqualTo(1000);
        assertThat(total.totalEntregas()).isEqualTo("150.30");
        assertThat(total.totalRecebido()).isEqualTo("50.10");
        assertThat(total.totalGasto()).isEqualTo("70.20");
        assertThat(total.saldo()).isEqualTo("-20.10");
        assertThat(total.saldoPendente()).isEqualTo("100.20");
        assertThat(total.gastosPorCategoria()).extracting(RelatorioService.Categoria::valor).containsExactly("70.00", "0.20");
    }

    @Test void httpGuardaORamoEIsolaRelatorio() throws Exception {
        var dono = usuario();
        var outro = usuario();
        var barbearia = empresas.criar(dono.getId(), "Barbearia ficticia", Segmento.BARBEARIA);
        assertThat(empresas.consultar(dono.getId(), barbearia.id()).segmento()).isEqualTo(Segmento.BARBEARIA);
        assertThatIllegalArgumentException().isThrownBy(() -> entregas.criar(dono.getId(), barbearia.id(),
                new EntregaEntrada(LocalDate.of(2026, 10, 1), null, null, BigDecimal.ONE, BigDecimal.ONE, false, null)));
        var caminho = "/api/estabelecimentos/" + barbearia.id() + "/relatorios";
        mvc.perform(get(caminho).with(user(new UsuarioAutenticado(outro))).param("inicio", "2026-10-01").param("fim", "2026-10-31"))
                .andExpect(status().isNotFound());
        mvc.perform(get(caminho).with(user(new UsuarioAutenticado(dono))).param("inicio", "2026-10-31").param("fim", "2026-10-01"))
                .andExpect(status().isBadRequest());
        mvc.perform(get(caminho).with(user(new UsuarioAutenticado(dono))).param("inicio", "2026-10-01").param("fim", "2026-10-31"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalGasto").value("0.00"));
        mvc.perform(post("/api/estabelecimentos").with(user(new UsuarioAutenticado(dono))).with(csrf())
                .contentType("application/json").content("{\"nome\":\"Invalida\",\"segmento\":\"PADARIA\"}"))
                .andExpect(status().isBadRequest());
    }
}
