// Um so sistema, adaptado pelo ramo da empresa. Para um novo ramo, acrescente
// um item aqui e o valor correspondente em Segmento.java (mais uma migracao).
export const segmentos = {
  CAMINHAO_PIPA: {
    nome: 'Entrega de água (caminhão-pipa)',
    secoes: ['empresa', 'dashboard', 'clientes', 'rapido', 'historico', 'pendentes', 'despesas', 'relatorios'],
    entregas: true,
    aviso: '',
  },
  BARBEARIA: {
    nome: 'Barbearia',
    secoes: ['empresa', 'clientes', 'despesas', 'relatorios'],
    entregas: false,
    aviso: 'Os atendimentos da barbearia ainda estão em preparação. Por enquanto, use clientes, gastos e relatórios.',
  },
  OUTRO: {
    nome: 'Outro ramo',
    secoes: ['empresa', 'clientes', 'despesas', 'relatorios'],
    entregas: false,
    aviso: 'Este ramo ainda não tem um fluxo próprio. Por enquanto, use clientes, gastos e relatórios.',
  },
} as const

export type Segmento = keyof typeof segmentos

// Empresa sem ramo informado (ou nenhuma selecionada) usa o fluxo original.
export function configuracaoDoSegmento(segmento?: string | null) {
  return segmentos[segmento && segmento in segmentos ? segmento as Segmento : 'CAMINHAO_PIPA']
}
