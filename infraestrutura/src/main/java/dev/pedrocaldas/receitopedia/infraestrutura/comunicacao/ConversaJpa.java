package dev.pedrocaldas.receitopedia.infraestrutura.comunicacao;

import java.util.UUID;

import org.hibernate.annotations.DynamicUpdate;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@DynamicUpdate
@Table(name = "chat_conversa")
public class ConversaJpa {
    @Id
    private UUID id;
    private String tipo;
    private String nome;
    private UUID dmPrimeiro;
    private UUID dmSegundo;
    private boolean dmAtiva;
    private long ultimaSeq;

    protected ConversaJpa() {
    }

    public static ConversaJpa dm(UUID primeiro, UUID segundo) {
        var conversa = new ConversaJpa();
        conversa.id = UUID.randomUUID();
        conversa.tipo = "DM";
        conversa.dmPrimeiro = primeiro;
        conversa.dmSegundo = segundo;
        conversa.dmAtiva = true;
        return conversa;
    }

    public UUID id() { return id; }

    public void alterarAtividadeDm(boolean ativa) {
        dmAtiva = ativa;
    }
}
