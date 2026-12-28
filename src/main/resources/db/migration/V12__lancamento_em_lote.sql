-- Um lote de lancamentos rapidos usa uma unica chave de repeticao.
ALTER TABLE operacoes_idempotentes DROP CONSTRAINT operacoes_idempotentes_operacao_check;
ALTER TABLE operacoes_idempotentes ADD CONSTRAINT operacoes_idempotentes_operacao_check
    CHECK (operacao IN ('ENTREGA', 'PAGAMENTO', 'GASTO', 'LOTE'));
