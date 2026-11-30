package dev.pedrocaldas.receitopedia.infraestrutura.receitas;

import java.io.Serializable;
import java.util.UUID;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "receita_comentario_curtida")
class CurtidaComentarioJpa {
    @EmbeddedId
    private Chave id;

    @Embeddable
    public record Chave(UUID comentarioId, UUID usuarioId) implements Serializable {}

    protected CurtidaComentarioJpa() {
    }

    CurtidaComentarioJpa(Chave id) {
        this.id = id;
    }
}
