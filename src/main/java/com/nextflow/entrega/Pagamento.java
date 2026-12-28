package com.nextflow.entrega;
import jakarta.persistence.Embedded;
import com.nextflow.compartilhado.estorno.Estorno;
import java.math.BigDecimal;
import java.time.*;
import java.util.UUID;
import jakarta.persistence.*;
@Entity @Table(name="pagamentos_entrega")
public class Pagamento {
    @Id private UUID id;
    @Column(name="estabelecimento_id", nullable=false) private UUID estabelecimentoId;
    @Column(name="entrega_id", nullable=false) private UUID entregaId;
    @Column(nullable=false) private LocalDate data;
    @Column(nullable=false, precision=14, scale=2) private BigDecimal valor;
    @Column(name="criado_em", nullable=false) private Instant criadoEm;
    @Column(name="recebido_por", length=60) private String recebidoPor;
    @Embedded private Estorno estorno;
    protected Pagamento() { }
    Pagamento(UUID empresa, UUID entrega, PagamentoEntrada e, Instant agora) {
        this(UUID.randomUUID(), empresa, entrega, e, agora);
    }
    Pagamento(UUID id, UUID empresa, UUID entrega, PagamentoEntrada e, Instant agora) {
        this.id=id; estabelecimentoId=empresa; entregaId=entrega;
        data=e.data(); valor=e.valor().setScale(2); criadoEm=agora;
        recebidoPor=e.recebidoPor()==null || e.recebidoPor().isBlank()?null:e.recebidoPor().strip();
    }
    public Resposta resposta() { return new Resposta(id, entregaId, data, valor, recebidoPor, Estorno.resposta(estorno)); }
    UUID entregaId() { return entregaId; }
    BigDecimal valor() { return valor; }
    boolean estornado() { return estorno!=null; }
    void estornar(Estorno novo) { estorno=novo; }
    public record Resposta(UUID id, UUID entregaId, LocalDate data, BigDecimal valor, String recebidoPor, Estorno.Resposta estorno) {
        public Resposta(UUID id, UUID entregaId, LocalDate data, BigDecimal valor) { this(id, entregaId, data, valor, null, null); }
    }
}
