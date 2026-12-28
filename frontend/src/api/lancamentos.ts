import { fetchAutenticado } from './sessao.ts'

export interface ItemLido {
  linha: number; texto: string; tipo: 'ENTREGA' | 'GASTO'; data: string | null; descricao: string | null
  valor: number | null; litros: number | null; situacao: 'PG' | 'DPG' | 'NPG' | null
  previsao: string | null; categoria: string | null; erro: string | null
}
export interface Lote { texto: string; litrosPadrao: number | null }

export function prepararLote(texto: string, litros: string): Lote {
  if (!texto.trim()) throw new Error('Escreva pelo menos um lançamento.')
  if (texto.length > 10000) throw new Error('O texto passou de 10.000 caracteres. Envie em partes.')
  const padrao = litros.trim()
  if (padrao && !/^[1-9]\d{0,8}$/.test(padrao)) throw new Error('Os litros padrão devem ser um número inteiro positivo.')
  return { texto, litrosPadrao: padrao ? Number(padrao) : null }
}

async function requisitar(url: string, init: RequestInit = {}) {
  let resposta: Response
  try {
    resposta = await fetchAutenticado(url, { ...init, credentials: 'same-origin', cache: 'no-store', signal: AbortSignal.timeout(30000) })
  } catch { throw new Error('Não foi possível conectar. Tente de novo: o mesmo texto não é gravado duas vezes.') }
  if (!resposta.ok) {
    const problema = await resposta.json().catch(() => null) as { detail?: string } | null
    throw new Error(resposta.status === 401 ? 'Sua sessão expirou. Entre novamente.'
      : resposta.status === 400 && problema?.detail ? problema.detail : 'Não foi possível concluir. Confira os registros antes de repetir.')
  }
  return resposta.json()
}

async function enviar(url: string, lote: Lote, chave?: string) {
  const csrf = await requisitar('/api/auth/csrf') as { headerName: string; token: string }
  return requisitar(url, { method: 'POST', body: JSON.stringify(lote),
    headers: { [csrf.headerName]: csrf.token, 'Content-Type': 'application/json', ...(chave ? { 'Idempotency-Key': chave } : {}) } })
}

const caminho = (empresa: string) => `/api/estabelecimentos/${encodeURIComponent(empresa)}/lancamentos-rapidos`
export function previaDoLote(empresa: string, lote: Lote): Promise<ItemLido[]> { return enviar(`${caminho(empresa)}/previa`, lote) }
export function gravarLote(empresa: string, lote: Lote, chave: string): Promise<{ gravados: number; repetido: boolean }> {
  return enviar(caminho(empresa), lote, chave)
}
