-- Exclusao logica de clientes, com preservacao de predios, usuarios, chamados e historico.
-- Registros antigos e dados DEMO continuam ativos por padrao.
ALTER TABLE clientes ADD COLUMN ativo BOOLEAN NOT NULL DEFAULT TRUE;
CREATE INDEX ix_clientes_ativo ON clientes(ativo);
