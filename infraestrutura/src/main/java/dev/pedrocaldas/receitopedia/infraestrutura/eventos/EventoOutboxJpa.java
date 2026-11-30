package dev.pedrocaldas.receitopedia.infraestrutura.eventos;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import dev.pedrocaldas.receitopedia.aplicacao.eventos.Evento;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "evento_outbox")
class EventoOutboxJpa {
    @Id
    private UUID id;
    private String tipo;
    private UUID agregado;
    private UUID referencia;
    @Column(insertable = false, updatable = false)
    private OffsetDateTime criadoEm;
    private OffsetDateTime publicadoEm;

    protected EventoOutboxJpa() {
    }

    EventoOutboxJpa(Evento evento) {
        id = evento.id();
        tipo = evento.tipo();
        agregado = evento.agregado();
        referencia = evento.referencia();
    }

    Evento evento() {
        return new Evento(id, tipo, agregado, referencia);
    }

    void marcarPublicado() {
        publicadoEm = OffsetDateTime.now(ZoneOffset.UTC);
    }
}
