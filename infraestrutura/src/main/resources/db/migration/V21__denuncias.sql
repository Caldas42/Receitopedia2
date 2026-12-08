CREATE TABLE denuncia (
    id UUID PRIMARY KEY,
    denunciante UUID NOT NULL REFERENCES usuario(id),
    tipo VARCHAR(10) NOT NULL CHECK (tipo IN ('RECEITA', 'PERFIL')),
    alvo UUID NOT NULL,
    nome_alvo VARCHAR(120) NOT NULL,
    motivo VARCHAR(25) NOT NULL CHECK (motivo IN ('CONTEUDO_OFENSIVO', 'SPAM', 'CONTEUDO_IMPROPRIO', 'PERFIL_FALSO', 'OUTROS')),
    descricao VARCHAR(500) NOT NULL,
    estado VARCHAR(15) NOT NULL CHECK (estado IN ('PENDENTE', 'PROCEDENTE', 'IMPROCEDENTE')),
    criada_em TIMESTAMP WITH TIME ZONE NOT NULL,
    moderador UUID REFERENCES usuario(id),
    analisada_em TIMESTAMP WITH TIME ZONE,
    UNIQUE (denunciante, tipo, alvo),
    CHECK ((estado = 'PENDENTE' AND moderador IS NULL AND analisada_em IS NULL) OR
           (estado <> 'PENDENTE' AND moderador IS NOT NULL AND analisada_em IS NOT NULL))
);
CREATE INDEX ix_denuncia_estado_data ON denuncia (estado, criada_em DESC);
