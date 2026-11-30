package dev.pedrocaldas.receitopedia.infraestrutura.eventos;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Component
@ConditionalOnProperty(name = "receitopedia.eventos.ativo", havingValue = "true")
class PublicadorOutbox {
    private static final Logger LOG = LoggerFactory.getLogger(PublicadorOutbox.class);
    @PersistenceContext
    private EntityManager entidades;
    private final TransactionTemplate transacoes;
    private final PublicacaoRabbit publicacao;

    PublicadorOutbox(TransactionTemplate transacoes, PublicacaoRabbit publicacao) {
        this.transacoes = transacoes;
        this.publicacao = publicacao;
    }

    @Scheduled(fixedDelay = 500)
    void publicar() {
        try {
            transacoes.executeWithoutResult(status -> {
                @SuppressWarnings("unchecked")
                List<EventoOutboxJpa> pendentes = entidades.createNativeQuery("""
                        select * from evento_outbox
                        where publicado_em is null order by criado_em, id limit 25 for update skip locked
                        """, EventoOutboxJpa.class).getResultList();
                for (var registro : pendentes) {
                    var evento = registro.evento();
                    try {
                        publicacao.confirmar(TopologiaEventos.EVENTOS, TopologiaEventos.CHAVE, publicacao.mensagem(evento));
                        registro.marcarPublicado();
                    } catch (Exception e) {
                        throw new IllegalStateException("Evento " + evento.id() + " continua no outbox", e);
                    }
                }
            });
        } catch (RuntimeException erro) {
            LOG.warn("Publicação será tentada novamente: {}", erro.getMessage());
        }
    }
}
