package dev.pedrocaldas.receitopedia.aplicacao.comunicacao;

import java.util.List;
import java.util.UUID;

public interface Compartilhamentos {
    record Resultado(UUID destinatario, String erro) {}
    enum Acao { VER, REMOVER, REVOGAR }

    List<Resultado> enviar(UUID receita, UUID ator, List<UUID> destinatarios, String mensagem);
    void alterar(UUID ator, UUID id, Acao acao);
}
