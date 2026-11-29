ALTER TABLE usuario ADD COLUMN perfil_privado BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE solicitacao_seguimento (
    solicitante_id UUID NOT NULL REFERENCES usuario (id),
    destino_id UUID NOT NULL REFERENCES usuario (id),
    PRIMARY KEY (destino_id, solicitante_id),
    CHECK (solicitante_id <> destino_id)
);
