package com.nextflow.lancamento;

import java.time.LocalDate;
import com.nextflow.lancamento.ItemLido.Situacao;
import com.nextflow.lancamento.ItemLido.Tipo;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class LeitorDeLancamentosTest {
    private static final LocalDate HOJE = LocalDate.of(2026, 12, 20);

    @Test void leVendasEGastosNoFormatoDoDiaADia() {
        var itens = LeitorDeLancamentos.ler("""
                LOJA FICTICIA 200
                RUA 24 555/1 1.250,50 DPG 5/1
                18/12
                OFICINA FICTICIA 8000L 150 NPG
                gasto combustivel 120,35 #TRANSPORTE
                19/12 gasto lanche 20 17/12
                """, 10000, HOJE);

        assertThat(itens).allMatch(item -> item.erro() == null).hasSize(5);
        assertThat(itens.get(0)).extracting(ItemLido::descricao, ItemLido::litros, ItemLido::situacao, ItemLido::data)
                .containsExactly("LOJA FICTICIA", 10000, Situacao.PG, HOJE);
        assertThat(itens.get(1).descricao()).isEqualTo("RUA 24 555/1");
        assertThat(itens.get(1).valor()).isEqualByComparingTo("1250.50");
        assertThat(itens.get(1).previsao()).isEqualTo(LocalDate.of(2027, 1, 5));
        assertThat(itens.get(2)).extracting(ItemLido::litros, ItemLido::data)
                .containsExactly(8000, LocalDate.of(2026, 12, 18));
        assertThat(itens.get(3)).extracting(ItemLido::tipo, ItemLido::categoria, ItemLido::descricao)
                .containsExactly(Tipo.GASTO, "TRANSPORTE", "combustivel");
        assertThat(itens.get(4).data()).isEqualTo(LocalDate.of(2026, 12, 17));
    }

    @Test void naoAdivinhaQuandoALinhaEstaEstranha() {
        var itens = LeitorDeLancamentos.ler("""
                LOJA FICTICIA
                200
                LOJA FICTICIA 12.50
                LOJA FICTICIA 200 AMANHA
                LOJA FICTICIA 200 DPG 31/02
                gasto 50
                25/12 LOJA FICTICIA 200
                """, 10000, HOJE);

        assertThat(itens).hasSize(7).allMatch(item -> item.erro() != null);
        assertThat(LeitorDeLancamentos.ler("LOJA 200", null, HOJE).getFirst().erro()).contains("litros");
        assertThatIllegalArgumentException().isThrownBy(() -> LeitorDeLancamentos.ler("18/12", 1, HOJE));
        assertThatIllegalArgumentException().isThrownBy(() -> LeitorDeLancamentos.ler("A 1\n".repeat(101), 1, HOJE));
    }
}
