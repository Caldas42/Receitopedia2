package dev.pedrocaldas.receitopedia.infraestrutura.comunicacao;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "chat_recibo")
class ReciboJpa {
    @EmbeddedId
    private Chave id;
    private OffsetDateTime entregueEm;
    private OffsetDateTime lidaEm;

    @Embeddable
    public record Chave(UUID mensagemId, UUID usuarioId) implements Serializable {}

    protected ReciboJpa() {
    }
}
