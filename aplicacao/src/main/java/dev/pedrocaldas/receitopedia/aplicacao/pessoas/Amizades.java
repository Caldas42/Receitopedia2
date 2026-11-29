package dev.pedrocaldas.receitopedia.aplicacao.pessoas;

import java.util.List;
import java.util.UUID;

public interface Amizades {
    record Vinculo(UUID id, String nome, String estado) {}
    enum Acao { SOLICITAR, ACEITAR, RECUSAR, DESFAZER }

    List<Vinculo> listar(UUID ator);
    void alterar(UUID ator, UUID alvo, Acao acao);
}
