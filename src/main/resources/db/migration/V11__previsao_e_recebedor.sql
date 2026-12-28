-- Entrega "paga depois" pode ter data prevista; cada recebimento pode dizer quem recebeu.
ALTER TABLE entregas
    ADD COLUMN previsao_pagamento DATE,
    ADD CONSTRAINT ck_entregas_previsao CHECK (
        previsao_pagamento IS NULL OR (previsao_pagamento >= data AND NOT sem_cobranca));
ALTER TABLE pagamentos_entrega ADD COLUMN recebido_por VARCHAR(60);
