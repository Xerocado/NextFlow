import { useRef, useState } from 'react'
import type { FormEvent } from 'react'

export interface EstornoRegistrado { em: string; motivo: string }

/** Botão que pede o motivo antes de estornar. O lançamento continua visível no histórico. */
export default function Estorno({ rotulo, desabilitado = false, onConfirmar }: {
  rotulo: string; desabilitado?: boolean; onConfirmar: (motivo: string) => Promise<void>
}) {
  const [aberto, setAberto] = useState(false)
  const [enviando, setEnviando] = useState(false)
  const [erro, setErro] = useState('')
  const trava = useRef(false)

  async function confirmar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault()
    if (trava.current) return
    const motivo = String(new FormData(evento.currentTarget).get('motivo') ?? '').trim()
    if (!motivo) { setErro('Informe o motivo do estorno.'); return }
    trava.current = true; setEnviando(true); setErro('')
    try { await onConfirmar(motivo); setAberto(false) }
    catch (falha) { setErro(falha instanceof Error ? falha.message : 'Não foi possível estornar.') }
    finally { trava.current = false; setEnviando(false) }
  }

  if (!aberto) return <button type="button" className="botao-secundario" disabled={desabilitado} aria-label={rotulo} onClick={() => setAberto(true)}>Estornar</button>
  return <form onSubmit={confirmar} aria-label={rotulo}>
    <label>Motivo do estorno<input name="motivo" required maxLength={500} autoFocus disabled={enviando} /></label>
    <div className="formulario-acoes">
      <button type="button" className="botao-secundario" disabled={enviando} onClick={() => { setAberto(false); setErro('') }}>Cancelar</button>
      <button className="botao-principal" disabled={enviando || desabilitado}>{enviando ? 'Estornando…' : 'Confirmar estorno'}</button>
    </div>
    {erro ? <p role="alert">{erro}</p> : null}
  </form>
}
