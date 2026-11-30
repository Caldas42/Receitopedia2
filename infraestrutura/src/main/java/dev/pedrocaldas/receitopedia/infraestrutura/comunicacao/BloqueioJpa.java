package dev.pedrocaldas.receitopedia.infraestrutura.comunicacao;

import java.io.Serializable;
import java.util.UUID;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "chat_bloqueio")
class BloqueioJpa {
    @EmbeddedId
    private Chave id;

    @Embeddable
    public record Chave(UUID autorId, UUID alvoId) implements Serializable {}

    protected BloqueioJpa() {
    }

    BloqueioJpa(Chave id) {
        this.id = id;
    }
}
