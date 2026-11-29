ALTER TABLE receita ADD COLUMN privada BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE amizade (
    primeiro UUID NOT NULL REFERENCES usuario (id),
    segundo UUID NOT NULL REFERENCES usuario (id),
    solicitante UUID NOT NULL REFERENCES usuario (id),
    aceita BOOLEAN NOT NULL DEFAULT FALSE,
    PRIMARY KEY (primeiro, segundo),
    CHECK (primeiro < segundo),
    CHECK (solicitante IN (primeiro, segundo))
);
CREATE INDEX ix_amizade_segundo ON amizade (segundo, primeiro);

CREATE TABLE receita_compartilhada (
    mensagem_id UUID PRIMARY KEY REFERENCES chat_mensagem (id),
    receita_id UUID REFERENCES receita (id) ON DELETE SET NULL,
    remetente UUID NOT NULL REFERENCES usuario (id),
    destinatario UUID NOT NULL REFERENCES usuario (id),
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    removido BOOLEAN NOT NULL DEFAULT FALSE,
    visto BOOLEAN NOT NULL DEFAULT FALSE,
    CHECK (remetente <> destinatario)
);
CREATE INDEX ix_compartilhamento_acesso ON receita_compartilhada (receita_id, destinatario, ativo, removido);
CREATE INDEX ix_compartilhamento_par ON receita_compartilhada (remetente, destinatario, ativo);

CREATE TABLE receita_comentario (
    id UUID PRIMARY KEY,
    receita_id UUID NOT NULL REFERENCES receita (id) ON DELETE CASCADE,
    autor_id UUID NOT NULL REFERENCES usuario (id),
    pai_id UUID,
    texto VARCHAR(500) NOT NULL,
    criado_em TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    editado_em TIMESTAMP WITH TIME ZONE,
    UNIQUE (receita_id, id),
    FOREIGN KEY (receita_id, pai_id) REFERENCES receita_comentario (receita_id, id) ON DELETE CASCADE
);
CREATE INDEX ix_comentario_receita ON receita_comentario (receita_id, pai_id, criado_em);

CREATE TABLE receita_comentario_curtida (
    comentario_id UUID NOT NULL REFERENCES receita_comentario (id) ON DELETE CASCADE,
    usuario_id UUID NOT NULL REFERENCES usuario (id),
    PRIMARY KEY (comentario_id, usuario_id)
);

CREATE TABLE receita_avaliacao (
    receita_id UUID NOT NULL REFERENCES receita (id) ON DELETE CASCADE,
    usuario_id UUID NOT NULL REFERENCES usuario (id),
    nota SMALLINT NOT NULL CHECK (nota BETWEEN 1 AND 5),
    avaliada_em TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (receita_id, usuario_id)
);
CREATE INDEX ix_avaliacao_usuario ON receita_avaliacao (usuario_id, avaliada_em);
