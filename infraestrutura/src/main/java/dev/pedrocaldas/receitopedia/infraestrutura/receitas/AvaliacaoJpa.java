package dev.pedrocaldas.receitopedia.infraestrutura.receitas;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "receita_avaliacao")
class AvaliacaoJpa {
    @EmbeddedId
    private Chave id;
    private short nota;

    @Column(insertable = false)
    private OffsetDateTime avaliadaEm;

    @Embeddable
    public record Chave(UUID receitaId, UUID usuarioId) implements Serializable {}

    protected AvaliacaoJpa() {
    }

    AvaliacaoJpa(UUID receita, UUID ator, int nota) {
        id = new Chave(receita, ator);
        this.nota = (short) nota;
    }
}
