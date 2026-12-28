# Para revisar — 28/12/2026

Branch `feat/ramos-de-negocio`. A `main` não foi alterada.

## O que foi feito

- Ramo de negócio por empresa ([detalhes](ramos-de-negocio.md)).
- Tela de Relatórios por período, com gastos por categoria.
- Testes automáticos no GitHub (frontend, Java com PostgreSQL e navegador).
- Removida a demonstração antiga, que a aplicação já não usava.
- Dependabot configurado (passa a valer quando chegar à `main`).

No GitHub passaram 68 testes do frontend e o build, 72 testes rápidos e 38
integrados em Java e 21 de 21 cenários de navegador.

## Como ver

Rode a API e a interface (ver README) e cadastre uma empresa nova escolhendo o
ramo. A migração V9 é aplicada ao iniciar a API: se o banco tiver dados reais,
faça uma cópia antes.

## Decisões que são suas

1. Barbearia: o que um atendimento registra? (serviço, preço, profissional,
   forma de pagamento, agenda?)
2. Correção de lançamentos: decidido **estornar com histórico** e implementado
   na branch `feat/estornos` ([regras](estornos.md)). Confira se o valor deve sair
   da data original, como está.
3. Caminhão-pipa: o fluxo atual do negócio tem itens que o NextFlow ainda não
   cobre:
   - situação "paga depois" com **data prevista**;
   - registrar **quem recebeu** o pagamento;
   - **acerto de participação** com sócio e **repasses** de quem recebe por fora;
   - lançamento rápido por mensagem, inclusive em lote;
   - exportação em PDF e importação do histórico da planilha.
4. Trocar o ramo de uma empresa deve ser permitido? Quando?

## Documentação a atualizar

O `AGENTS.md` está desatualizado (migrações, relatórios, idempotência, testes
automáticos e caminho do projeto). Não foi alterado: revise e ajuste as regras
dele como preferir.

## Foco atual

Só o caminhão-pipa. Barbearia fica para depois da conversa com o barbeiro.

## Próximos passos sugeridos

Data prevista de pagamento e quem recebeu estão na branch `feat/recebimentos`.

1. Acerto com sócio e repasses (precisa confirmar as regras).
2. Importação do histórico da planilha.
3. Alterar a data prevista de uma entrega já lançada.
4. Caminhões e equipes (regras já descritas no `AGENTS.md`).
