package dev.pedrocaldas.receitopedia.infraestrutura.receitas;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "receita_comentario")
class ComentarioJpa {
    @Id
    private UUID id;
    private UUID receitaId;
    private UUID autorId;
    private UUID paiId;
    private String texto;

    @Column(insertable = false, updatable = false)
    private OffsetDateTime criadoEm;
    private OffsetDateTime editadoEm;

    protected ComentarioJpa() {
    }

    ComentarioJpa(UUID receita, UUID autor, UUID pai, String texto) {
        id = UUID.randomUUID();
        receitaId = receita;
        autorId = autor;
        paiId = pai;
        this.texto = texto;
    }

    UUID id() { return id; }
    UUID receitaId() { return receitaId; }
    UUID autorId() { return autorId; }
    UUID paiId() { return paiId; }

    void editar(String texto) {
        this.texto = texto;
        editadoEm = OffsetDateTime.now(ZoneOffset.UTC);
    }
}
