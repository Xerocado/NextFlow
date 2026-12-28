import { useEffect, useState } from 'react'
import { consultarRelatorio } from './api/relatorios'
import type { Relatorio } from './api/relatorios'
import { hoje } from './api/entregas'
import { reaisExatos } from './formatacao'

const reais = (valor: string) => valor.startsWith('-') ? `- ${reaisExatos(valor.slice(1))}` : reaisExatos(valor)

export default function Relatorios({ empresaId, comEntregas }: { empresaId: string; comEntregas: boolean }) {
  const [inicio, setInicio] = useState(() => `${hoje().slice(0, 8)}01`)
  const [fim, setFim] = useState(hoje)
  const [versao, setVersao] = useState(0)
  const [resultado, setResultado] = useState<{ chave: string; valor?: Relatorio; erro?: string } | null>(null)
  const chave = `${empresaId}|${inicio}|${fim}|${versao}`
  const atual = resultado?.chave === chave ? resultado : null

  useEffect(() => {
    const controle = new AbortController()
    consultarRelatorio(empresaId, inicio, fim, controle.signal).then(valor => {
      if (!controle.signal.aborted) setResultado({ chave, valor })
    }).catch(e => {
      if (!controle.signal.aborted) setResultado({ chave, erro: e instanceof Error ? e.message : 'Não foi possível consultar o relatório.' })
    })
    return () => controle.abort()
  }, [chave, empresaId, inicio, fim])

  const dados = atual?.valor
  const metricas = !dados ? [] : [
    ...(comEntregas ? [
      ['Entregas com cobrança', reais(dados.totalEntregas), `${dados.quantidadeEntregas} entregas · ${dados.totalLitros} litros`],
      ['Recebido no período', reais(dados.totalRecebido), 'Pela data efetiva do pagamento'],
    ] : []),
    ['Gastos no período', reais(dados.totalGasto), 'Saídas registradas'],
    ...(comEntregas ? [
      ['Saldo do período', reais(dados.saldo), 'Recebimentos menos gastos; não é lucro'],
      ['Ainda a receber', reais(dados.saldoPendente), 'Saldo atual das entregas feitas no período'],
    ] : []),
  ]

  return <>
    <div className="barra-pagina">
      <label>De<input type="date" required value={inicio} onChange={e => { if (e.target.value) setInicio(e.target.value) }} /></label>
      <label>Até<input type="date" required value={fim} onChange={e => { if (e.target.value) setFim(e.target.value) }} /></label>
      <button className="botao-secundario" onClick={() => setVersao(n => n + 1)}>Atualizar relatório</button>
    </div>
    {atual?.erro ? <p className="erro" role="alert">{atual.erro}</p> : !dados ? <p role="status">Carregando relatório…</p> : <>
      <div className="metricas">{metricas.map(([titulo, valor, texto]) => <section className="metrica" key={titulo}><h2>{titulo}</h2><strong>{valor}</strong><p>{texto}</p></section>)}</div>
      <section className="painel"><div className="painel-titulo"><div><h2>Gastos por categoria</h2><p>Do maior para o menor</p></div></div>
        <div className="tabela-scroll" tabIndex={0} role="region" aria-label="Gastos por categoria"><table><caption className="sr-only">Gastos por categoria</caption><thead><tr><th scope="col">Categoria</th><th scope="col">Total</th></tr></thead><tbody>
          {dados.gastosPorCategoria.length ? dados.gastosPorCategoria.map(g => <tr key={g.categoria ?? ''}><td className="texto-historico">{g.categoria || 'Sem categoria'}</td><td>{reais(g.valor)}</td></tr>) : <tr><td colSpan={2}>Nenhum gasto neste período.</td></tr>}
        </tbody></table></div>
      </section>
    </>}
  </>
}
