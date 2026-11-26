-- Evolução não destrutiva: preserva prédios e chamados já existentes.
ALTER TABLE predios ADD COLUMN nome_responsavel VARCHAR(160) NULL;
ALTER TABLE chamados ADD COLUMN confirmado_por_cliente_id VARCHAR(64) NULL;
ALTER TABLE chamados ADD COLUMN confirmado_em DATETIME(6) NULL;
ALTER TABLE chamados ADD CONSTRAINT fk_chamado_confirmacao_cliente
  FOREIGN KEY (confirmado_por_cliente_id) REFERENCES usuarios(id);
