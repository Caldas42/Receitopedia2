package dev.pedrocaldas.receitopedia.aplicacao.comunicacao;

import java.util.List;
import java.util.UUID;

public interface Compartilhamentos {
    record Resultado(UUID destinatario, String erro) {}

    List<Resultado> enviar(UUID receita, UUID ator, UUID envio, List<UUID> destinatarios, String mensagem);
    void marcarVisto(UUID ator, UUID id);
}
