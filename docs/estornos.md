# Estornos

Lançamento errado não é apagado nem editado: é **estornado**, com motivo
obrigatório (até 500 caracteres). Ele continua no histórico, marcado, e deixa de
contar em totais, pendências, movimento do dia e relatórios.

- Só o proprietário da empresa estorna.
- Entrega com recebimento válido: estorne os recebimentos antes.
- Estornar um recebimento devolve o valor ao saldo pendente.
- O valor sai da **data original** do lançamento, não da data do estorno.
- Não há como desfazer um estorno: lance novamente.
- Repetir um estorno não muda nada e mantém o primeiro motivo.

## API

`POST`, com sessão e CSRF, corpo `{"motivo": "..."}`:

- `/api/estabelecimentos/{empresa}/gastos/{id}/estorno`
- `/api/estabelecimentos/{empresa}/entregas/{id}/estorno`
- `/api/estabelecimentos/{empresa}/entregas/{id}/pagamentos/{pagamento}/estorno`

A migração V10 acrescenta data, motivo e autor do estorno às três tabelas.
