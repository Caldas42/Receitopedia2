package dev.pedrocaldas.receitopedia.infraestrutura.persistencia.jpa.usuarios;

import java.io.Serializable;
import java.util.UUID;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Immutable
@Table(name = "seguimento")
public class SeguimentoJpa {
    @EmbeddedId
    private Chave id;

    protected SeguimentoJpa() {
    }

    public SeguimentoJpa(Chave id) {
        this.id = id;
    }

    @Embeddable
    public record Chave(UUID seguidorId, UUID seguidoId) implements Serializable {}
}
