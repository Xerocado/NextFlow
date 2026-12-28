import { useRef, useState } from 'react'
import type { FormEvent } from 'react'
import { concluirChaveIdempotencia, obterChaveIdempotencia } from './api/idempotencia'
import { gravarLote, prepararLote, previaDoLote } from './api/lancamentos'
import type { ItemLido, Lote } from './api/lancamentos'

const reais = (valor: number) => valor.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })
const dataTexto = (data: string) => data.split('-').reverse().join('/')
const situacoes = { PG: 'Pago', DPG: 'Paga depois', NPG: 'Em aberto' }

export default function LancamentoRapido({ empresaId }: { empresaId: string }) {
  const [texto, setTexto] = useState('')
  const [litros, setLitros] = useState('')
  const [previa, setPrevia] = useState<{ lote: Lote; itens: ItemLido[] } | null>(null)
  const [ocupado, setOcupado] = useState(false)
  const [erro, setErro] = useState('')
  const [aviso, setAviso] = useState('')
  const trava = useRef(false)

  async function executar(acao: () => Promise<void>) {
    if (trava.current) return
    trava.current = true; setOcupado(true); setErro(''); setAviso('')
    try { await acao() }
    catch (falha) { setErro(falha instanceof Error ? falha.message : 'Não foi possível concluir.') }
    finally { trava.current = false; setOcupado(false) }
  }
  function conferir(evento: FormEvent) {
    evento.preventDefault()
    void executar(async () => {
      const lote = prepararLote(texto, litros)
      setPrevia({ lote, itens: await previaDoLote(empresaId, lote) })
    })
  }
  function gravar() {
    if (!previa) return
    void executar(async () => {
      const chave = await obterChaveIdempotencia(empresaId, 'LOTE', previa.lote)
      const resultado = await gravarLote(empresaId, previa.lote, chave)
      await concluirChaveIdempotencia(empresaId, 'LOTE', previa.lote, chave)
      setPrevia(null); setTexto('')
      setAviso(resultado.repetido ? 'Este envio já tinha sido gravado antes; nada foi duplicado.' : `${resultado.gravados} lançamentos gravados.`)
    })
  }
  const comErro = previa?.itens.filter(item => item.erro).length ?? 0

  return <>
    <section className="painel formulario-preview"><div className="painel-titulo"><div><h2>Escreva um lançamento por linha</h2>
      <p>Exemplos: LOJA DO LAGO 200 · RUA 24 555/1 1.250,50 DPG 28/12 · OFICINA 150 NPG · gasto diesel 120,35 #TRANSPORTE</p>
      <p>Sem situação, a entrega entra como paga. Uma data sozinha numa linha vale para as linhas de baixo.</p></div></div>
      <form onSubmit={conferir}><fieldset className="empresa-grupo" disabled={ocupado}>
        <div className="grade-formulario">
          <div><label htmlFor="lote-texto">Lançamentos</label><textarea id="lote-texto" rows={10} maxLength={10000} required value={texto} onChange={e => { setTexto(e.target.value); setPrevia(null) }} /></div>
          <div><label htmlFor="lote-litros">Litros padrão</label><input id="lote-litros" inputMode="numeric" placeholder="Ex.: 10000" value={litros} onChange={e => { setLitros(e.target.value); setPrevia(null) }} />
            <p>Usado quando a linha não informa os litros (ex.: 8000L).</p></div>
        </div>
        <div className="formulario-acoes"><p>Nada é gravado nesta etapa.</p><button className="botao-principal">Conferir</button></div>
      </fieldset></form></section>
    {erro ? <div className="erro" role="alert">{erro}</div> : null}
    {aviso ? <div className="aviso" role="status">{aviso}</div> : null}
    {previa ? <section className="painel"><div className="painel-titulo"><div><h2>Confira antes de gravar</h2>
      <p>{previa.itens.length} linhas · {comErro ? `${comErro} com erro` : 'todas entendidas'}</p></div></div>
      <div className="tabela-scroll" tabIndex={0} role="region" aria-label="Prévia dos lançamentos"><table><caption className="sr-only">Prévia dos lançamentos</caption>
        <thead><tr>{['Linha', 'Tipo', 'Data', 'Cliente ou gasto', 'Valor', 'Detalhes'].map(t => <th key={t} scope="col">{t}</th>)}</tr></thead><tbody>
          {previa.itens.map(item => item.erro
            ? <tr key={item.linha}><td>{item.linha}</td><td colSpan={4} className="texto-historico">{item.texto}</td><td className="texto-historico"><span className="badge badge-alerta">Erro</span> {item.erro}</td></tr>
            : <tr key={item.linha}><td>{item.linha}</td><td>{item.tipo === 'GASTO' ? 'Gasto' : 'Entrega'}</td><td>{dataTexto(item.data!)}</td><td className="texto-historico">{item.descricao}</td><td>{reais(item.valor!)}</td>
              <td>{item.tipo === 'GASTO' ? item.categoria ?? '—' : `${item.litros} L · ${item.situacao ? situacoes[item.situacao] : 'Sem cobrança'}${item.previsao ? ` até ${dataTexto(item.previsao)}` : ''}`}</td></tr>)}
        </tbody></table></div>
      <div className="formulario-acoes"><p>{comErro ? 'Corrija as linhas com erro e confira de novo.' : 'Grava tudo de uma vez.'}</p>
        <button type="button" className="botao-principal" disabled={ocupado || comErro > 0} onClick={gravar}>Gravar {previa.itens.length} lançamentos</button></div>
    </section> : null}
  </>
}
