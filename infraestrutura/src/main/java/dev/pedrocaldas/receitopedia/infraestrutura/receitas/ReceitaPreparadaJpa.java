package dev.pedrocaldas.receitopedia.infraestrutura.receitas;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import jakarta.persistence.*;

@Entity
@Table(name = "receita_preparada")
class ReceitaPreparadaJpa {
    @EmbeddedId private Chave id;
    @Column(nullable = false) private OffsetDateTime preparadaEm;

    @Embeddable
    public record Chave(UUID receitaId, UUID usuarioId) implements Serializable {}

    protected ReceitaPreparadaJpa() {}

    ReceitaPreparadaJpa(UUID receita, UUID ator) {
        id = new Chave(receita, ator);
        preparadaEm = OffsetDateTime.now(ZoneOffset.UTC);
    }
}
