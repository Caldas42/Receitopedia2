package dev.pedrocaldas.receitopedia.infraestrutura.comunicacao;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import org.hibernate.annotations.DynamicUpdate;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@DynamicUpdate
@Table(name = "chat_mensagem")
class MensagemJpa {
    @Id
    private UUID id;
    private UUID conversaId;
    private UUID autorId;
    private long sequencia;
    private String texto;
    private String textoChave;
    private OffsetDateTime enviadaEm;
    private boolean editada;
    private boolean apagada;
    private boolean processada;

    @Version
    private long versao;

    protected MensagemJpa() {
    }

    MensagemJpa(UUID id, UUID conversa, UUID autor, long sequencia, String texto, String chave) {
        this.id = id;
        conversaId = conversa;
        autorId = autor;
        this.sequencia = sequencia;
        this.texto = texto;
        textoChave = chave;
        enviadaEm = OffsetDateTime.now(ZoneOffset.UTC);
    }

    UUID conversaId() { return conversaId; }
    UUID autorId() { return autorId; }
    OffsetDateTime enviadaEm() { return enviadaEm; }
    boolean apagada() { return apagada; }
    boolean temTexto() { return !texto.isBlank(); }
    long versao() { return versao; }

    void editar(String texto, String chave) {
        this.texto = texto;
        textoChave = chave;
        editada = true;
    }

    void apagar() {
        texto = "";
        textoChave = "";
        apagada = true;
    }
}
