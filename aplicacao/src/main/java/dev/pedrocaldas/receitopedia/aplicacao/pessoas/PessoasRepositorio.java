package dev.pedrocaldas.receitopedia.aplicacao.pessoas;

import java.util.List;
import java.util.UUID;

public interface PessoasRepositorio {
    EstadoSeguimento estado(UUID seguidor, UUID seguido);

    Perfil perfil(UUID visitante, UUID dono);

    List<IdentidadePerfil> buscarPerfis(String nomeExato, String trecho, int limite);

    void alterarPrivacidade(UUID dono, boolean privado);

    List<Pessoa> solicitacoes(UUID dono, String cursor, int limite);

    void responderSolicitacao(UUID dono, UUID solicitante, boolean aceitar);

    void alterarSeguimento(UUID seguidor, UUID seguido, boolean seguir);

    List<Pessoa> buscar(UUID ator, Lista lista, String trecho, String cursor, int limite);

    enum Lista { SEGUINDO, TODOS, AMIGOS }

    record Pessoa(UUID id, String nomeUsuario, String cursor, boolean perfilPrivado, boolean solicitado) {}

    record EstadoSeguimento(boolean seguindo, boolean solicitado) {}

    record IdentidadePerfil(UUID id, String nomeUsuario, boolean perfilPrivado) {}

    record Perfil(UUID id, String nomeUsuario, boolean perfilPrivado, boolean visivel, EstadoSeguimento seguimento) {}
}
