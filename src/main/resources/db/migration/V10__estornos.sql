-- Estorno: o lancamento continua registrado, mas deixa de contar nos totais.
ALTER TABLE gastos
    ADD COLUMN estornado_em TIMESTAMP WITH TIME ZONE,
    ADD COLUMN estorno_motivo VARCHAR(500),
    ADD COLUMN estornado_por UUID REFERENCES usuarios(id),
    ADD CONSTRAINT ck_gastos_estorno CHECK (
        (estornado_em IS NULL AND estorno_motivo IS NULL AND estornado_por IS NULL)
        OR (estornado_em IS NOT NULL AND length(trim(estorno_motivo)) > 0 AND estornado_por IS NOT NULL));
ALTER TABLE entregas
    ADD COLUMN estornado_em TIMESTAMP WITH TIME ZONE,
    ADD COLUMN estorno_motivo VARCHAR(500),
    ADD COLUMN estornado_por UUID REFERENCES usuarios(id),
    ADD CONSTRAINT ck_entregas_estorno CHECK (
        (estornado_em IS NULL AND estorno_motivo IS NULL AND estornado_por IS NULL)
        OR (estornado_em IS NOT NULL AND length(trim(estorno_motivo)) > 0 AND estornado_por IS NOT NULL));
ALTER TABLE pagamentos_entrega
    ADD COLUMN estornado_em TIMESTAMP WITH TIME ZONE,
    ADD COLUMN estorno_motivo VARCHAR(500),
    ADD COLUMN estornado_por UUID REFERENCES usuarios(id),
    ADD CONSTRAINT ck_pagamentos_entrega_estorno CHECK (
        (estornado_em IS NULL AND estorno_motivo IS NULL AND estornado_por IS NULL)
        OR (estornado_em IS NOT NULL AND length(trim(estorno_motivo)) > 0 AND estornado_por IS NOT NULL));
-- Entrega so pode ser estornada depois dos recebimentos dela.
ALTER TABLE entregas
    ADD CONSTRAINT ck_entregas_estorno_sem_recebimento CHECK (estornado_em IS NULL OR valor_pago = 0);
