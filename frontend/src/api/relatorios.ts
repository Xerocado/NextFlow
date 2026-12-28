import { fetchAutenticado } from './sessao.ts'

export interface Relatorio {
  inicio: string
  fim: string
  quantidadeEntregas: number
  totalLitros: number
  totalEntregas: string
  totalRecebido: string
  totalGasto: string
  saldo: string
  saldoPendente: string
  gastosPorCategoria: { categoria: string | null; valor: string }[]
}

export function validarPeriodo(inicio: string, fim: string) {
  const dias = (Date.parse(fim) - Date.parse(inicio)) / 86_400_000
  if (!(dias >= 0 && dias < 366)) throw new Error('Escolha um período de até 366 dias, com o início antes do fim.')
}

export async function consultarRelatorio(empresa: string, inicio: string, fim: string, signal?: AbortSignal): Promise<Relatorio> {
  validarPeriodo(inicio, fim)
  const parametros = new URLSearchParams({ inicio, fim })
  let resposta: Response
  try {
    resposta = await fetchAutenticado(`/api/estabelecimentos/${encodeURIComponent(empresa)}/relatorios?${parametros}`, {
      credentials: 'same-origin', cache: 'no-store',
      signal: signal ? AbortSignal.any([signal, AbortSignal.timeout(10000)]) : AbortSignal.timeout(10000),
    })
  } catch { throw new Error('Não foi possível conectar. Atualize o relatório para tentar novamente.') }
  if (!resposta.ok) throw new Error(resposta.status === 401 ? 'Sua sessão expirou. Entre novamente.' :
    resposta.status === 403 || resposta.status === 404 ? 'Empresa não encontrada ou sem permissão.' :
    resposta.status === 400 ? 'Confira o período informado.' : 'Não foi possível consultar o relatório. Tente atualizar.')
  return resposta.json()
}
