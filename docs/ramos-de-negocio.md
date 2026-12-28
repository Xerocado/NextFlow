# Ramos de negócio

O NextFlow é um sistema só, com uma interface só. Cada **empresa** tem um ramo,
escolhido no cadastro, que define os fluxos disponíveis. A mesma conta pode ter
empresas de ramos diferentes.

| Ramo | Telas | Situação |
| --- | --- | --- |
| `CAMINHAO_PIPA` | Empresa, movimento, clientes, histórico, pendências, gastos, relatórios | Completo para o escopo atual |
| `BARBEARIA` | Empresa, clientes, gastos, relatórios | Base pronta; atendimentos a definir |
| `OUTRO` | Empresa, clientes, gastos, relatórios | Base genérica |

- Empresas criadas antes da V9 são de caminhão-pipa.
- O ramo não muda depois do cadastro (trocar com dados existentes precisa de regra).
- O servidor recusa entregas em ramo que não as usa (HTTP 400).

## Acrescentar um ramo

1. Valor novo em `Segmento.java`.
2. Migração nova ampliando a restrição `ck_estabelecimentos_segmento`.
3. Item novo em `frontend/src/segmentos.ts` (nome, telas e aviso).
4. Telas e regras próprias do ramo, com testes.

## Relatórios

`GET /api/estabelecimentos/{id}/relatorios?inicio=AAAA-MM-DD&fim=AAAA-MM-DD`
(até 366 dias). Somente leitura. Valores em texto decimal. `saldo` é recebido
menos gastos no período (não é lucro); `saldoPendente` é o que ainda falta
receber hoje das entregas **feitas** no período.
