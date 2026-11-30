package dev.pedrocaldas.receitopedia.infraestrutura.pessoas;

import java.io.Serializable;
import java.util.UUID;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "solicitacao_seguimento")
class SolicitacaoSeguimentoJpa {
    @EmbeddedId
    private Chave id;

    @Embeddable
    public record Chave(UUID solicitanteId, UUID destinoId) implements Serializable {}

    protected SolicitacaoSeguimentoJpa() {
    }

    SolicitacaoSeguimentoJpa(Chave id) {
        this.id = id;
    }
}
