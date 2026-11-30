package dev.pedrocaldas.receitopedia.infraestrutura.comunicacao;

import java.util.UUID;

import dev.pedrocaldas.receitopedia.dominio.receitas.FotoReceita;
import dev.pedrocaldas.receitopedia.dominio.receitas.TipoFoto;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "chat_anexo")
class AnexoJpa {
    @Id
    private UUID id;
    private UUID mensagemId;
    @Enumerated(EnumType.STRING)
    private TipoFoto tipo;
    private boolean miniatura;

    protected AnexoJpa() {
    }

    AnexoJpa(UUID mensagem, FotoReceita foto) {
        id = foto.id();
        mensagemId = mensagem;
        tipo = foto.tipo();
    }

    UUID id() { return id; }
    UUID mensagemId() { return mensagemId; }
    TipoFoto tipo() { return tipo; }
    boolean miniatura() { return miniatura; }
}
