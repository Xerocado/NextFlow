import { test } from 'node:test'
import assert from 'node:assert/strict'
import { configuracaoDoSegmento, segmentos } from '../src/segmentos.ts'
import { salvarNomeEmpresa } from '../src/api/estabelecimentos.ts'
import { consultarRelatorio, validarPeriodo } from '../src/api/relatorios.ts'

test('somente caminhão-pipa usa entregas; ramo ausente mantém o fluxo original', () => {
  assert.equal(configuracaoDoSegmento(undefined), segmentos.CAMINHAO_PIPA)
  assert.equal(configuracaoDoSegmento('DESCONHECIDO'), segmentos.CAMINHAO_PIPA)
  for (const ramo of ['BARBEARIA', 'OUTRO']) {
    const config = configuracaoDoSegmento(ramo)
    assert.equal(config.entregas, false)
    for (const secao of ['dashboard', 'historico', 'pendentes']) assert.equal(config.secoes.includes(secao), false)
  }
})

test('ramo é enviado no cadastro e nunca ao renomear', async () => {
  const original = globalThis.fetch
  const corpos = []
  globalThis.fetch = async (url, init) => {
    if (url === '/api/auth/csrf') return new Response(JSON.stringify({ headerName: 'X-CSRF-TOKEN', token: 't' }))
    corpos.push(JSON.parse(init.body))
    return new Response('{}')
  }
  try {
    await salvarNomeEmpresa('Exemplo', undefined, 'BARBEARIA')
    await salvarNomeEmpresa('Exemplo', 'id', 'BARBEARIA')
  } finally { globalThis.fetch = original }
  assert.deepEqual(corpos, [{ nome: 'Exemplo', segmento: 'BARBEARIA' }, { nome: 'Exemplo' }])
})

test('relatório recusa período invertido, incompleto ou longo demais sem consultar', async () => {
  for (const [inicio, fim] of [['2026-10-02', '2026-10-01'], ['', '2026-10-01'], ['2025-01-01', '2026-10-01']]) {
    assert.throws(() => validarPeriodo(inicio, fim), /período/)
    await assert.rejects(consultarRelatorio('empresa', inicio, fim), /período/)
  }
  assert.doesNotThrow(() => validarPeriodo('2026-10-01', '2026-10-01'))
})
