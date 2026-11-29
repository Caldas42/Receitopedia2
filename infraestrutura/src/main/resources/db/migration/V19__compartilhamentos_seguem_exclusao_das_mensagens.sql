UPDATE chat_mensagem
SET apagada = TRUE, texto = '', texto_chave = '', versao = versao + 1
WHERE NOT apagada AND id IN (SELECT mensagem_id FROM receita_compartilhada WHERE NOT ativo);

DROP INDEX ix_compartilhamento_acesso;
DROP INDEX ix_compartilhamento_par;
ALTER TABLE receita_compartilhada DROP COLUMN ativo;

CREATE INDEX ix_compartilhamento_envio ON receita_compartilhada (remetente, destinatario, receita_id);
