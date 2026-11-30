package dev.pedrocaldas.receitopedia.aplicacao.comunicacao;

import java.util.List;
import java.util.UUID;

import dev.pedrocaldas.receitopedia.dominio.comunicacao.DadosChat;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.DadosChat.Conversa;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.DadosChat.Mensagem;
import dev.pedrocaldas.receitopedia.dominio.receitas.TextosReceitas;

public class ChatServicoAplicacao {
    public static final int PAGINA = 30;
    private final ConversasRepositorioAplicacao repositorio;

    public ChatServicoAplicacao(ConversasRepositorioAplicacao repositorio) {
        this.repositorio = repositorio;
    }

    public List<Conversa> listar(UUID ator) {
        return repositorio.listar(ator);
    }

    public List<Mensagem> historico(UUID ator, UUID conversa, String busca, long antes) {
        String termo = busca.strip();
        if (termo.codePointCount(0, termo.length()) > 100 || antes <= 0) {
            throw new IllegalArgumentException("Informe uma busca de até 100 caracteres e uma página válida.");
        }
        String literal = TextosReceitas.normalizar(termo).replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return repositorio.historico(ator, conversa, "%" + literal + "%", antes);
    }

    public List<Mensagem> receitasRecebidas(UUID ator, UUID conversa, long antes) {
        if (antes <= 0) {
            throw new IllegalArgumentException("Informe uma página válida.");
        }
        return repositorio.receitasRecebidas(ator, conversa, antes);
    }

    public DadosChat.Grupo grupo(UUID ator, UUID conversa) {
        return repositorio.grupo(ator, conversa);
    }

    public DadosChat.Arquivo anexo(UUID ator, UUID conversa, UUID id, boolean miniatura) {
        return repositorio.anexo(ator, conversa, id, miniatura);
    }
}
