import { fetchAutenticado } from './sessao.ts'

export interface EntregaEntrada { data: string; clienteId: string | null; identificacaoAvulso: string; litros: string; valorTotal: string; semCobranca: boolean; motivo: string; previsaoPagamento?: string }
export interface Entrega { id: string; clienteId: string | null; identificacao: string | null; data: string; litros: number; valorTotal: number; valorPago: number; saldoPendente: number; semCobranca: boolean; motivo: string | null; previsaoPagamento?: string | null; estorno?: EstornoRegistrado | null }
export interface Pagamento { id: string; entregaId: string; data: string; valor: number; recebidoPor?: string | null; estorno?: EstornoRegistrado | null }
interface EstornoRegistrado { em: string; motivo: string }
export interface DetalheEntrega { entrega: Entrega; pagamentos: Pagamento[] }
export interface EntregasPagina { itens: Entrega[]; pagina: number; tamanho: number; total: number; totalSaldoPendente: string }

export function hoje() {
  const partes = new Intl.DateTimeFormat('en-CA', { timeZone: 'America/Sao_Paulo', year: 'numeric', month: '2-digit', day: '2-digit' }).formatToParts(new Date())
  return ['year', 'month', 'day'].map(tipo => partes.find(p => p.type === tipo)!.value).join('-')
}
export function validarData(valor: string) {
  const data = new Date(`${valor}T12:00:00Z`)
  if (!/^\d{4}-\d{2}-\d{2}$/.test(valor) || valor.startsWith('0000') || Number.isNaN(data.getTime()) || data.toISOString().slice(0, 10) !== valor) throw new Error('Informe uma data válida.')
  return valor
}
export function centavos(entrada: string): bigint {
  const valor = entrada.trim().replace(',', '.')
  if (!/^\d{1,12}(?:\.\d{1,2})?$/.test(valor)) throw new Error('Informe um valor com até 12 dígitos inteiros e duas casas decimais.')
  const [inteiro, decimal = ''] = valor.split('.')
  return BigInt(inteiro) * 100n + BigInt(decimal.padEnd(2, '0'))
}
function prevista(e: EntregaEntrada) {
  if (!e.previsaoPagamento || e.semCobranca) return {}
  if (validarData(e.previsaoPagamento) < e.data) throw new Error('A data prevista não pode ser antes da entrega.')
  return { previsaoPagamento: e.previsaoPagamento }
}
export function prepararEntrega(e: EntregaEntrada) {
  validarData(e.data)
  if (!/^\d+$/.test(e.litros) || BigInt(e.litros) < 1n || BigInt(e.litros) > 2147483647n) throw new Error('Informe litros inteiros entre 1 e 2147483647.')
  const valor = centavos(e.valorTotal)
  if (!e.semCobranca && valor === 0n) throw new Error('Informe um valor positivo ou selecione sem cobrança.')
  const identificacaoAvulso = e.identificacaoAvulso.trim(), motivo = e.motivo.trim()
  if (identificacaoAvulso.length > 120 || motivo.length > 500 || (e.clienteId && identificacaoAvulso)) throw new Error('Escolha um cliente cadastrado ou use Não identificado com identificação opcional (até 120 caracteres); motivo até 500.')
  return { data: e.data, clienteId: e.clienteId || null, identificacaoAvulso, litros: Number(e.litros), valorTotal: e.valorTotal.trim().replace(',', '.'), semCobranca: e.semCobranca, motivo, ...prevista(e) }
}
export function prepararPagamento(data: string, valor: string, saldo?: string, recebidoPor = '') {
  const quem = recebidoPor.trim()
  if (quem.length > 60) throw new Error('Quem recebeu: até 60 caracteres.')
  validarData(data)
  if (data > hoje()) throw new Error('O recebimento não pode ter data futura.')
  const quantia = centavos(valor)
  if (quantia === 0n || (saldo !== undefined && quantia > centavos(saldo))) throw new Error('Informe um valor positivo que não ultrapasse o saldo pendente.')
  return { data, valor: valor.trim().replace(',', '.'), ...(quem ? { recebidoPor: quem } : {}) }
}
async function requisitar(url: string, init: RequestInit = {}) {
  let resposta: Response
  try { resposta = await fetchAutenticado(url, { ...init, credentials: 'same-origin', cache: 'no-store', signal: init.signal ? AbortSignal.any([init.signal, AbortSignal.timeout(10000)]) : AbortSignal.timeout(10000) }) }
  catch { throw new Error('Não foi possível conectar. Atualize e confira os registros antes de repetir uma operação.') }
  if (!resposta.ok) throw new Error(resposta.status === 401 ? 'Sua sessão expirou. Entre novamente.' : resposta.status === 403 ? 'A sessão de segurança expirou ou você não tem permissão.' : resposta.status === 404 ? 'Empresa, cliente ou entrega não encontrado, ou sem permissão.' : resposta.status === 400 ? 'Confira os campos, a data e o saldo atualizado da entrega.' : resposta.status === 409 ? 'A chave de repetição já foi usada com outros dados. Confira os registros e revise o formulário antes de tentar novamente.' : 'Não foi possível concluir. Atualize e confira os registros antes de repetir uma operação.')
  return resposta.json()
}
const caminho = (empresa: string) => `/api/estabelecimentos/${encodeURIComponent(empresa)}/entregas`
export async function listarEntregas(empresa: string, inicio?: string | null, fim?: string | null, pendentes = false, pagina = 0, signal?: AbortSignal): Promise<EntregasPagina> {
  if (inicio) validarData(inicio)
  if (fim) validarData(fim)
  if (!pendentes && (!inicio || !fim)) throw new Error('Informe o início e o fim do período para consultar o histórico.')
  if (inicio && fim && inicio > fim) throw new Error('O início do período deve ser anterior ou igual ao fim.')
  const parametros = new URLSearchParams()
  if (inicio) parametros.set('inicio', inicio)
  if (fim) parametros.set('fim', fim)
  parametros.set('pendentes', String(pendentes))
  parametros.set('pagina', String(pagina))
  parametros.set('tamanho', '20')
  return requisitar(`${caminho(empresa)}?${parametros}`, { signal })
}
export function consultarEntrega(empresa: string, id: string, signal?: AbortSignal): Promise<DetalheEntrega> { return requisitar(`${caminho(empresa)}/${encodeURIComponent(id)}`, { signal }) }
async function enviar(url: string, dados: unknown, chave?: string) {
  const csrf = await requisitar('/api/auth/csrf') as { headerName: string; token: string }
  return requisitar(url, { method: 'POST', headers: { [csrf.headerName]: csrf.token, 'Content-Type': 'application/json', ...(chave ? { 'Idempotency-Key': chave } : {}) }, body: JSON.stringify(dados) })
}
export function criarEntrega(empresa: string, entrada: EntregaEntrada, chave?: string): Promise<Entrega> { return enviar(caminho(empresa), prepararEntrega(entrada), chave) }
export function registrarPagamento(empresa: string, id: string, data: string, valor: string, saldo: string, chave?: string, recebidoPor?: string): Promise<Pagamento> { return enviar(`${caminho(empresa)}/${encodeURIComponent(id)}/pagamentos`, prepararPagamento(data, valor, saldo, recebidoPor), chave) }
export function estornarEntrega(empresa: string, id: string, motivo: string): Promise<Entrega> { return enviar(`${caminho(empresa)}/${encodeURIComponent(id)}/estorno`, { motivo }) }
export function estornarPagamento(empresa: string, id: string, pagamento: string, motivo: string): Promise<Pagamento> { return enviar(`${caminho(empresa)}/${encodeURIComponent(id)}/pagamentos/${encodeURIComponent(pagamento)}/estorno`, { motivo }) }
