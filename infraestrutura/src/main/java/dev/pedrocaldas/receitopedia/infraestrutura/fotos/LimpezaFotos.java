package dev.pedrocaldas.receitopedia.infraestrutura.fotos;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import dev.pedrocaldas.receitopedia.dominio.receitas.FotoReceita;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Component
public class LimpezaFotos {
    private static final Logger LOG = LoggerFactory.getLogger(LimpezaFotos.class);
    @PersistenceContext
    private EntityManager entidades;
    private final FotosEmDisco disco;
    private final TransactionTemplate novaTransacao;

    public LimpezaFotos(FotosEmDisco disco, PlatformTransactionManager transacoes) {
        this.disco = disco;
        novaTransacao = new TransactionTemplate(transacoes);
        novaTransacao.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public void removerAposCommit(List<FotoReceita> removidas) {
        if (removidas.isEmpty()) {
            return;
        }
        for (FotoReceita foto : removidas) {
            entidades.persist(new ExclusaoFotoJpa(foto.id()));
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                limparPendentes();
            }
        });
    }

    @EventListener(ApplicationReadyEvent.class)
    public void limparPendentes() {
        try {
            novaTransacao.executeWithoutResult(status -> {
                var pendentes = entidades.createQuery("select f.id from ExclusaoFotoJpa f", UUID.class).getResultList();
                for (UUID id : pendentes) {
                    try {
                        disco.apagar(id);
                        entidades.createQuery("delete from ExclusaoFotoJpa f where f.id = :id")
                                .setParameter("id", id).executeUpdate();
                    } catch (IOException e) {
                        LOG.warn("A exclusão da foto {} continua pendente", id, e);
                    }
                }
            });
        } catch (RuntimeException e) {
            LOG.warn("Não foi possível processar as exclusões pendentes de fotos", e);
        }
    }
}
