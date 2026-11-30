package dev.pedrocaldas.receitopedia.infraestrutura.eventos;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Component
@ConditionalOnProperty(name = "receitopedia.eventos.worker", havingValue = "true")
class SaudeWorker {
    @PersistenceContext
    private EntityManager entidades;
    private final RabbitTemplate rabbit;

    SaudeWorker(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    @Scheduled(fixedDelay = 5000)
    void atualizar() throws IOException {
        entidades.createNativeQuery("select 1").getSingleResult();
        Long ativos = rabbit.execute(canal -> canal.consumerCount(TopologiaEventos.TRABALHO));
        if (ativos != null && ativos > 0) {
            Files.writeString(Path.of("/tmp/receitopedia-worker"), Long.toString(System.currentTimeMillis()));
        }
    }
}
