package dev.pedrocaldas.receitopedia.aplicacao.pessoas;

import java.util.List;
import java.util.UUID;

import dev.pedrocaldas.receitopedia.dominio.pessoas.PessoasRepositorio.EstadoSeguimento;

public interface PessoasRepositorioAplicacao {
    Perfil perfil(UUID visitante, UUID dono, boolean administrador);

    List<IdentidadePerfil> buscarPerfis(String nomeExato, String trecho, int limite);

    List<Pessoa> solicitacoes(UUID dono, String cursor, int limite);

    List<Pessoa> buscar(UUID ator, Lista lista, String trecho, String cursor, int limite);

    enum Lista { SEGUINDO, TODOS, AMIGOS }

    record Pessoa(UUID id, String nomeUsuario, String cursor, boolean perfilPrivado, boolean solicitado) {}

    record IdentidadePerfil(UUID id, String nomeUsuario, boolean perfilPrivado) {}

    record Perfil(UUID id, String nomeUsuario, boolean perfilPrivado, boolean visivel, EstadoSeguimento seguimento,
            String nomeExibicao, String biografia, String fotoPerfil) {}
}
