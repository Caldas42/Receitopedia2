package dev.pedrocaldas.receitopedia.dominio.pessoas;

import java.util.UUID;

public interface PessoasRepositorio {
    EstadoSeguimento estado(UUID seguidor, UUID seguido);

    void alterarPrivacidade(UUID dono, boolean privado);

    void responderSolicitacao(UUID dono, UUID solicitante, boolean aceitar);

    void alterarSeguimento(UUID seguidor, UUID seguido, boolean seguir);

    record EstadoSeguimento(boolean seguindo, boolean solicitado) {}
}
