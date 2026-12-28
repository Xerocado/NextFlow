package com.nextflow;

import java.time.*;
import java.util.UUID;
import com.nextflow.estabelecimento.*;
import com.nextflow.lancamento.*;
import com.nextflow.movimento.MovimentoService;
import com.nextflow.usuario.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
@Testcontainers
class LancamentoRapidoIT {
    @Container @ServiceConnection
    static final PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");
    @Autowired LancamentoRapidoService lancamentos;
    @Autowired MovimentoService movimento;
    @Autowired EstabelecimentoService empresas;
    @Autowired UsuarioRepository usuarios;

    @Test void gravaOLoteInteiroUmaVezSoOuNada() {
        var dono = usuarios.saveAndFlush(new Usuario("Exemplo", UUID.randomUUID() + "@example.test", "hash-ficticio", Instant.EPOCH)).getId();
        var empresa = empresas.criar(dono, "Agua ficticia").id();
        var barbearia = empresas.criar(dono, "Barbearia ficticia", Segmento.BARBEARIA).id();
        var hoje = LocalDate.now(ZoneId.of("America/Sao_Paulo"));
        var lote = new LoteEntrada("LOJA FICTICIA 200\nOUTRA 100 NPG\ngasto diesel 50", 10000);
        var chave = UUID.randomUUID();

        assertThat(lancamentos.confirmar(dono, empresa, lote, chave).repetido()).isFalse();
        assertThat(lancamentos.confirmar(dono, empresa, lote, chave).repetido()).isTrue();

        var dia = movimento.consultar(dono, empresa, hoje, 0, 20);
        assertThat(dia.quantidadeEntregas()).isEqualTo(2);
        assertThat(dia.totalRecebido()).isEqualByComparingTo("200");
        assertThat(dia.totalGasto()).isEqualByComparingTo("50");
        // O ramo sem entregas recusa na segunda linha: o gasto da primeira tambem nao fica.
        assertThatIllegalArgumentException().isThrownBy(() -> lancamentos.confirmar(dono, barbearia,
                new LoteEntrada("gasto diesel 50\nLOJA 200", 1), UUID.randomUUID()));
        assertThat(movimento.consultar(dono, barbearia, hoje, 0, 20).totalGasto()).isEqualByComparingTo("0");
    }
}
