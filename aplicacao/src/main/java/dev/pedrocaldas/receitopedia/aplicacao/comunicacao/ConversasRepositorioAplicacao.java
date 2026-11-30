package dev.pedrocaldas.receitopedia.aplicacao.comunicacao;

import java.util.List;
import java.util.UUID;

import dev.pedrocaldas.receitopedia.dominio.comunicacao.DadosChat;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.DadosChat.Conversa;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.DadosChat.Mensagem;

public interface ConversasRepositorioAplicacao {
    List<Conversa> listar(UUID ator);

    List<Mensagem> historico(UUID ator, UUID conversa, String trecho, long antes);

    List<Mensagem> receitasRecebidas(UUID ator, UUID conversa, long antes);

    DadosChat.Grupo grupo(UUID ator, UUID conversa);

    DadosChat.Arquivo anexo(UUID ator, UUID conversa, UUID id, boolean miniatura);

    List<UUID> participantes(UUID conversa);
}
