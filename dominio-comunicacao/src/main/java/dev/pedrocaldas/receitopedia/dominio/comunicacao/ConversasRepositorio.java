package dev.pedrocaldas.receitopedia.dominio.comunicacao;

import java.util.List;
import java.util.UUID;

import dev.pedrocaldas.receitopedia.dominio.comunicacao.DadosChat.Mensagem;
import dev.pedrocaldas.receitopedia.dominio.receitas.NovaFoto;

public interface ConversasRepositorio {
    Mensagem enviar(UUID ator, UUID conversa, UUID id, ConteudoMensagem conteudo, List<NovaFoto> anexos);

    void ler(UUID ator, UUID conversa, List<UUID> ids);

    void bloquear(UUID ator, UUID alvo, boolean bloquear);

    UUID criarGrupo(UUID ator, String nome, List<String> usuarios);

    void renomearGrupo(UUID ator, UUID conversa, String nome);

    void adicionarMembros(UUID ator, UUID conversa, List<String> usuarios);

    void membro(UUID ator, UUID conversa, DadosChat.AcaoGrupo acao, UUID alvo);

    Mensagem alterar(UUID ator, UUID conversa, UUID mensagem, long versao, String texto, boolean apagar);
}
