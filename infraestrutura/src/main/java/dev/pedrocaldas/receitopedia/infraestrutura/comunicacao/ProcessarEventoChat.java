package dev.pedrocaldas.receitopedia.infraestrutura.comunicacao;

import static dev.pedrocaldas.receitopedia.dominio.comunicacao.DadosChat.ALTERADA;
import static dev.pedrocaldas.receitopedia.dominio.comunicacao.DadosChat.ENVIADA;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

import dev.pedrocaldas.receitopedia.dominio.comunicacao.DadosChat;
import dev.pedrocaldas.receitopedia.aplicacao.eventos.Evento;
import dev.pedrocaldas.receitopedia.dominio.pessoas.PessoasServico;
import dev.pedrocaldas.receitopedia.aplicacao.eventos.ProcessadorEvento;

import dev.pedrocaldas.receitopedia.dominio.receitas.TipoFoto;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

@Component
class ProcessarEventoChat implements ProcessadorEvento {
    private static final List<TipoFoto> TIPOS_COM_MINIATURA = List.of(TipoFoto.JPEG, TipoFoto.PNG);
    @PersistenceContext
    private EntityManager entidades;

    private final MiniaturasChat miniaturas;

    ProcessarEventoChat(MiniaturasChat miniaturas) {
        this.miniaturas = miniaturas;
    }

    @Override
    public boolean atende(String tipo) {
        return ENVIADA.equals(tipo) || ALTERADA.equals(tipo) || DadosChat.eventoDm(tipo)
                || PessoasServico.SEGUIMENTO_ALTERADO.equals(tipo);
    }

    @Override
    public void processar(Evento evento) {
        if (!ENVIADA.equals(evento.tipo())) {
            return;
        }
        var pendentes = entidades.createQuery("""
                select m.id from MensagemJpa m where m.conversaId = :conversa and not m.processada
                  and m.sequencia <= (select r.sequencia from MensagemJpa r where r.id = :id and r.conversaId = :conversa)
                order by m.sequencia
                """, UUID.class).setParameter("conversa", evento.agregado()).setParameter("id", evento.referencia()).getResultList();
        for (UUID mensagem : pendentes) {
            var anexos = entidades.createQuery("""
                    select a.id from AnexoJpa a join MensagemJpa m on m.id = a.mensagemId
                    where m.id = :id and not m.apagada and a.tipo in (:tipos) order by a.id
                    """, UUID.class).setParameter("id", mensagem).setParameter("tipos", TIPOS_COM_MINIATURA).getResultList();
            for (UUID anexo : miniaturas.preparar(anexos)) {
                entidades.createQuery("update AnexoJpa a set a.miniatura = true where a.id = :id")
                        .setParameter("id", anexo).executeUpdate();
            }
        }
        entidades.find(ConversaJpa.class, evento.agregado(), LockModeType.PESSIMISTIC_WRITE);
        for (UUID mensagem : pendentes) {
            entidades.createNativeQuery("""
                    insert into chat_recibo (mensagem_id, usuario_id, entregue_em)
                    select m.id, p.usuario_id, current_timestamp
                    from chat_mensagem m join chat_membro p on p.conversa_id = m.conversa_id
                    where m.id = :id and p.ativo and p.usuario_id <> m.autor_id
                    on conflict do nothing
                    """).setParameter("id", mensagem).executeUpdate();
            entidades.createQuery("update MensagemJpa m set m.processada = true where m.id = :id")
                    .setParameter("id", mensagem).executeUpdate();
        }
    }
}
