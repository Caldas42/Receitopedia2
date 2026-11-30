package dev.pedrocaldas.receitopedia.infraestrutura.eventos;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import dev.pedrocaldas.receitopedia.aplicacao.eventos.Evento;
import dev.pedrocaldas.receitopedia.aplicacao.eventos.RegistroEventos;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Repository
class OutboxJpa implements RegistroEventos {
    @PersistenceContext
    private EntityManager entidades;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void registrar(Evento evento) {
        entidades.persist(new EventoOutboxJpa(evento));
    }
}
