package dev.pedrocaldas.receitopedia.infraestrutura.eventos;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.pedrocaldas.receitopedia.aplicacao.eventos.Evento;
import dev.pedrocaldas.receitopedia.aplicacao.eventos.ProcessadorEvento;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Service
class ProcessamentoEvento {
    @PersistenceContext
    private EntityManager entidades;
    private final List<ProcessadorEvento> processadores;

    ProcessamentoEvento(List<ProcessadorEvento> processadores) {
        this.processadores = processadores;
    }

    @Transactional
    public void processar(Evento evento) {
        int novo = entidades.createNativeQuery("insert into evento_processado (id) values (:id) on conflict do nothing")
                .setParameter("id", evento.id()).executeUpdate();
        if (novo != 0) {
            processadores.stream().filter(processador -> processador.atende(evento.tipo())).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Tipo de evento desconhecido"))
                    .processar(evento);
        }
    }
}
