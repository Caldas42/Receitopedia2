package dev.pedrocaldas.receitopedia.infraestrutura.pessoas;

import java.util.Collection;
import java.util.UUID;

import org.hibernate.dialect.PostgreSQLDialect;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.springframework.stereotype.Component;

import dev.pedrocaldas.receitopedia.dominio.comunicacao.ConversaIndisponivel;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.OperacaoProibida;
import dev.pedrocaldas.receitopedia.infraestrutura.persistencia.jpa.usuarios.SeguimentoJpa;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Component
public class SeguimentosJpa {
    @PersistenceContext
    private EntityManager entidades;

    public void travarUsuarios(Collection<UUID> usuarios) {
        var dialeto = entidades.getEntityManagerFactory().unwrap(SessionFactoryImplementor.class)
                .getJdbcServices().getDialect();
        // No PostgreSQL, o lock mais fraco permite que outros fluxos verifiquem as FKs de usuário.
        String bloqueio = dialeto instanceof PostgreSQLDialect ? " for no key update" : " for update";
        var travados = entidades.createNativeQuery("select id from usuario where id in (:ids) order by id" + bloqueio)
                .setParameter("ids", usuarios).getResultList();
        if (travados.size() != usuarios.size()) {
            throw new ConversaIndisponivel();
        }
    }

    public boolean segue(UUID seguidor, UUID seguido) {
        return entidades.find(SeguimentoJpa.class, new SeguimentoJpa.Chave(seguidor, seguido)) != null;
    }

    public boolean amigos(UUID primeira, UUID segunda) {
        return segue(primeira, segunda) && segue(segunda, primeira);
    }

    public record Par(UUID primeiro, UUID segundo) {
        public static Par de(UUID a, UUID b) {
            return a.toString().compareTo(b.toString()) < 0 ? new Par(a, b) : new Par(b, a);
        }
    }

    public void exigirAmigos(UUID ator, Collection<UUID> convidados) {
        if (convidados.isEmpty()) {
            return;
        }
        long amigos = entidades.createQuery("""
                select count(s) from SeguimentoJpa s where s.id.seguidorId = :ator and s.id.seguidoId in (:ids)
                and exists (select 1 from SeguimentoJpa volta where volta.id.seguidorId = s.id.seguidoId
                    and volta.id.seguidoId = :ator)
                """, Long.class).setParameter("ator", ator).setParameter("ids", convidados).getSingleResult();
        if (amigos != convidados.size()) {
            throw new OperacaoProibida("Você só pode adicionar amigos ao grupo.");
        }
    }
}
