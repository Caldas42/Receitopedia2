package dev.pedrocaldas.receitopedia.infraestrutura.fotos;

import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "foto_exclusao_pendente")
class ExclusaoFotoJpa {
    @Id
    private UUID id;

    protected ExclusaoFotoJpa() {
    }

    ExclusaoFotoJpa(UUID id) {
        this.id = id;
    }
}
