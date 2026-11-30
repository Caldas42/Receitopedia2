package dev.pedrocaldas.receitopedia.infraestrutura.comunicacao;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "receita_compartilhada")
class ReceitaCompartilhadaJpa {
    @Id
    @Column(name = "mensagem_id")
    private UUID id;
    private UUID receitaId;
    private UUID remetente;
    private UUID destinatario;
    private boolean removido;
    private boolean visto;

    protected ReceitaCompartilhadaJpa() {
    }

    ReceitaCompartilhadaJpa(UUID mensagem, UUID receita, UUID remetente, UUID destinatario) {
        id = mensagem;
        receitaId = receita;
        this.remetente = remetente;
        this.destinatario = destinatario;
    }
}
