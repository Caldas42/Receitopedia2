package dev.pedrocaldas.receitopedia.infraestrutura.comunicacao;

import java.io.Serializable;
import java.util.UUID;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "chat_membro")
public class MembroJpa {
    @EmbeddedId
    private Chave id;
    private boolean admin;
    private boolean ativo;

    @Embeddable
    public record Chave(UUID conversaId, UUID usuarioId) implements Serializable {}

    protected MembroJpa() {
    }

    void promover() {
        admin = true;
    }

    void desativar() {
        ativo = false;
        admin = false;
    }

    void reativar() {
        ativo = true;
    }

    public MembroJpa(UUID conversa, UUID usuario, boolean admin) {
        id = new Chave(conversa, usuario);
        this.admin = admin;
        ativo = true;
    }
}
