CREATE TABLE receita_preparada (
    receita_id UUID NOT NULL REFERENCES receita(id) ON DELETE CASCADE,
    usuario_id UUID NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
    preparada_em TIMESTAMP WITH TIME ZONE NOT NULL,
    PRIMARY KEY (receita_id, usuario_id)
);
CREATE INDEX ix_preparada_usuario ON receita_preparada (usuario_id, preparada_em DESC);
