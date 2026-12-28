package com.nextflow.entrega;
import com.nextflow.compartilhado.estorno.Estorno;
import com.nextflow.compartilhado.estorno.EstornoEntrada;
import java.time.*;
import java.math.RoundingMode;
import java.util.*;
import java.util.function.Function;
import com.nextflow.cliente.*;
import com.nextflow.estabelecimento.*;
import com.nextflow.compartilhado.idempotencia.OperacaoIdempotente;
import jakarta.validation.Validator;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class EntregaService {
    private final EntregaRepository entregas;
    private final PagamentoRepository pagamentos;
    private final ClienteRepository clientes;
    private final EstabelecimentoRepository empresas;
    private final Validator validator;
    private final Clock clock;
    private final OperacaoIdempotente operacoes;
    public EntregaService(EntregaRepository entregas, PagamentoRepository pagamentos, ClienteRepository clientes,
            EstabelecimentoRepository empresas, Validator validator, Clock clock, OperacaoIdempotente operacoes) {
        this.entregas=entregas; this.pagamentos=pagamentos; this.clientes=clientes;
        this.empresas=empresas; this.validator=validator; this.clock=clock; this.operacoes=operacoes;
    }
    private Estabelecimento autorizar(UUID usuario, UUID empresa, boolean escrita) {
        var encontrada = escrita
                ? empresas.buscarDoProprietario(usuario, empresa, VinculoEstabelecimento.Papel.PROPRIETARIO)
                : empresas.buscarDoUsuario(usuario, empresa);
        return encontrada.orElseThrow(EstabelecimentoNaoEncontradoException::new);
    }
    private void validar(Object entrada) {
        if(entrada==null || !validator.validate(entrada).isEmpty()) throw new IllegalArgumentException("Verifique os campos informados.");
    }
    @Transactional
    public Entrega.Resposta criar(UUID usuario, UUID empresa, EntregaEntrada e) {
        return criar(usuario, empresa, e, null);
    }
    @Transactional
    public Entrega.Resposta criar(UUID usuario, UUID empresa, EntregaEntrada e, UUID chave) {
        var negocio = autorizar(usuario, empresa, true);
        if(negocio.getSegmento() != null && !negocio.getSegmento().permiteEntregas())
            throw new IllegalArgumentException("O ramo desta empresa nao usa entregas.");
        validar(e);
        if(!e.semCobranca() && e.valorTotal().signum()==0) throw new IllegalArgumentException("Informe valor positivo ou selecione sem cobranca.");
        if(e.clienteId()!=null && e.identificacaoAvulso()!=null && !e.identificacaoAvulso().isBlank())
            throw new IllegalArgumentException("Escolha cliente cadastrado ou identificacao avulsa.");
        if(e.previsaoPagamento()!=null && (e.semCobranca() || e.previsaoPagamento().isBefore(e.data())))
            throw new IllegalArgumentException("A data prevista vale so para entrega com cobranca e nao pode ser antes da entrega.");
        Function<UUID, Entrega.Resposta> criar = resultadoId -> {
            String nome=e.identificacaoAvulso()==null || e.identificacaoAvulso().isBlank()?null:e.identificacaoAvulso().strip();
            if(e.clienteId()!=null) nome=clientes.findByIdAndEstabelecimentoId(e.clienteId(), empresa)
                    .orElseThrow(ClienteNaoEncontradoException::new).resposta().nome();
            return entregas.save(new Entrega(resultadoId, empresa, e, nome, clock.instant())).resposta();
        };
        if (chave == null) return criar.apply(UUID.randomUUID());
        return operacoes.executar(empresa, "ENTREGA", chave, null, e, criar,
                resultadoId -> entregas.findByIdAndEstabelecimentoId(resultadoId, empresa).map(Entrega::resposta).orElse(null));
    }
    @Transactional
    public Pagamento.Resposta receber(UUID usuario, UUID empresa, UUID id, PagamentoEntrada e) {
        return receber(usuario, empresa, id, e, null);
    }
    @Transactional
    public Pagamento.Resposta receber(UUID usuario, UUID empresa, UUID id, PagamentoEntrada e, UUID chave) {
        autorizar(usuario,empresa,true); validar(e);
        Function<UUID, Pagamento.Resposta> criar = resultadoId -> {
            var entrega=entregas.bloquear(id,empresa).orElseThrow(EntregaNaoEncontradaException::new);
            entrega.receber(e,LocalDate.now(clock.withZone(ZoneId.of("America/Sao_Paulo"))));
            return pagamentos.save(new Pagamento(resultadoId, empresa, id, e, clock.instant())).resposta();
        };
        if (chave == null) return criar.apply(UUID.randomUUID());
        return operacoes.executar(empresa, "PAGAMENTO", chave, id, e, criar,
                resultadoId -> pagamentos.findByIdAndEstabelecimentoId(resultadoId, empresa).map(Pagamento::resposta).orElse(null));
    }
    @Transactional
    public Entrega.Resposta estornar(UUID usuario, UUID empresa, UUID id, EstornoEntrada e) {
        autorizar(usuario,empresa,true); validar(e);
        var entrega=entregas.bloquear(id,empresa).orElseThrow(EntregaNaoEncontradaException::new);
        entrega.estornar(new Estorno(clock.instant(), e.motivo(), usuario));
        return entrega.resposta();
    }
    @Transactional
    public Pagamento.Resposta estornarPagamento(UUID usuario, UUID empresa, UUID id, UUID pagamentoId, EstornoEntrada e) {
        autorizar(usuario,empresa,true); validar(e);
        var entrega=entregas.bloquear(id,empresa).orElseThrow(EntregaNaoEncontradaException::new);
        var pagamento=pagamentos.findByIdAndEstabelecimentoId(pagamentoId,empresa)
                .filter(p -> p.entregaId().equals(id)).orElseThrow(EntregaNaoEncontradaException::new);
        if(!pagamento.estornado()) {
            pagamento.estornar(new Estorno(clock.instant(), e.motivo(), usuario));
            entrega.devolver(pagamento.valor());
        }
        return pagamento.resposta();
    }
    @Transactional(readOnly=true)
    public Detalhe consultar(UUID usuario, UUID empresa, UUID id) {
        autorizar(usuario,empresa,false);
        var entrega=entregas.findByIdAndEstabelecimentoId(id,empresa).orElseThrow(EntregaNaoEncontradaException::new);
        return new Detalhe(entrega.resposta(),pagamentos.findByEstabelecimentoIdAndEntregaIdOrderByDataAscCriadoEmAscIdAsc(empresa,id)
                .stream().map(Pagamento::resposta).toList());
    }
    @Transactional(readOnly=true)
    public Pagina listar(UUID usuario, UUID empresa, LocalDate inicio, LocalDate fim, boolean pendentes, int pagina, int tamanho) {
        autorizar(usuario,empresa,false);
        if((!pendentes && (inicio==null || fim==null)) || (inicio!=null && fim!=null && inicio.isAfter(fim))
                || pagina<0 || tamanho<1 || tamanho>100)
            throw new IllegalArgumentException("Informe um periodo valido, pagina a partir de zero e tamanho entre 1 e 100.");
        var itens=entregas.listar(empresa,inicio,fim,pendentes,PageRequest.of(pagina,tamanho));
        var saldoPendente=entregas.totalSaldoPendente(empresa,inicio,fim).setScale(2, RoundingMode.UNNECESSARY);
        return new Pagina(itens.map(Entrega::resposta).getContent(),pagina,tamanho,itens.getTotalElements(),saldoPendente.toPlainString());
    }
    public record Detalhe(Entrega.Resposta entrega,List<Pagamento.Resposta> pagamentos) { }
    public record Pagina(List<Entrega.Resposta> itens,int pagina,int tamanho,long total,String totalSaldoPendente) { }
}
