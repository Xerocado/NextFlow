-- Empresas anteriores usavam somente o fluxo de entrega de agua.
ALTER TABLE estabelecimentos ADD COLUMN segmento VARCHAR(30) NOT NULL DEFAULT 'CAMINHAO_PIPA';
ALTER TABLE estabelecimentos ADD CONSTRAINT ck_estabelecimentos_segmento
    CHECK (segmento IN ('CAMINHAO_PIPA', 'BARBEARIA', 'OUTRO'));
