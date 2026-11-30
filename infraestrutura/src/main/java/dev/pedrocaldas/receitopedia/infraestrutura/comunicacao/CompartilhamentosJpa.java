package dev.pedrocaldas.receitopedia.infraestrutura.comunicacao;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import dev.pedrocaldas.receitopedia.dominio.comunicacao.Compartilhamentos;
import dev.pedrocaldas.receitopedia.dominio.receitas.ReceitaNaoEncontrada;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import dev.pedrocaldas.receitopedia.dominio.comunicacao.ChatServico;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.DadosChat;
import dev.pedrocaldas.receitopedia.aplicacao.eventos.Evento;
import dev.pedrocaldas.receitopedia.aplicacao.eventos.RegistroEventos;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.ConversaIndisponivel;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.RegrasCompartilhamento;
import dev.pedrocaldas.receitopedia.infraestrutura.pessoas.SeguimentosJpa;
import dev.pedrocaldas.receitopedia.infraestrutura.receitas.AcessoReceita;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Service
public class CompartilhamentosJpa implements Compartilhamentos {
    @PersistenceContext
    private EntityManager entidades;
    private final TransactionTemplate transacoes;
    private final SeguimentosJpa seguimentos;
    private final AcessoReceita acesso;
    private final ChatServico chat;
    private final RegistroEventos eventos;

    CompartilhamentosJpa(TransactionTemplate transacoes, SeguimentosJpa seguimentos,
            AcessoReceita acesso, ChatServico chat, RegistroEventos eventos) {
        this.transacoes = transacoes;
        this.seguimentos = seguimentos;
        this.acesso = acesso;
        this.chat = chat;
        this.eventos = eventos;
    }


    @Override
    public List<Resultado> enviar(UUID receita, UUID ator, UUID envio, List<UUID> destinatarios, String mensagem) {
        String texto = RegrasCompartilhamento.validarEnvio(destinatarios, mensagem);
        validarReceita(receita, ator, false);
        // Um UUID de envio mantém a mesma mensagem para cada destinatário nas retentativas.
        UUID tentativa = envio == null ? UUID.randomUUID() : envio;
        return destinatarios.stream().distinct().map(alvo ->
                transacoes.execute(status -> enviarPara(receita, ator, alvo, tentativa, texto))).toList();
    }

    private void validarReceita(UUID receita, UUID ator, boolean travar) {
        var registro = acesso.exigir(receita, ator, travar);
        RegrasCompartilhamento.conferirReceitaPublica(registro.privada());
    }

    private Resultado enviarPara(UUID receita, UUID ator, UUID alvo, UUID envio, String texto) {
        if (alvo == null || ator.equals(alvo)) {
            return new Resultado(alvo, "Selecione outro usuário.");
        }
        try {
            seguimentos.travarUsuarios(List.of(ator, alvo));
        } catch (ConversaIndisponivel erro) {
            return new Resultado(alvo, "Usuário indisponível.");
        }
        if (!seguimentos.amigos(ator, alvo)) {
            return new Resultado(alvo, "O destinatário precisa ser seu amigo.");
        }
        validarReceita(receita, ator, true);
        try {
            acesso.exigir(receita, alvo, false);
        } catch (ReceitaNaoEncontrada erro) {
            return new Resultado(alvo, "A receita não está disponível para este amigo.");
        }
        var par = SeguimentosJpa.Par.de(ator, alvo);
        var conversa = entidades.createQuery(
                "select c.id from ConversaJpa c where c.dmPrimeiro = :primeiro and c.dmSegundo = :segundo", UUID.class)
                .setParameter("primeiro", par.primeiro()).setParameter("segundo", par.segundo()).getSingleResult();
        if (entidades.find(BloqueioJpa.class, new BloqueioJpa.Chave(ator, alvo)) != null
                || entidades.find(BloqueioJpa.class, new BloqueioJpa.Chave(alvo, ator)) != null) {
            return new Resultado(alvo, "O envio está bloqueado nesta conversa.");
        }
        UUID id = UUID.nameUUIDFromBytes((ator + "/" + envio + "/" + alvo).getBytes(StandardCharsets.UTF_8));
        var anterior = entidades.createQuery("""
                select s.receitaId from ReceitaCompartilhadaJpa s where s.id = :id and s.remetente = :ator and s.destinatario = :alvo
                """, UUID.class).setParameter("id", id).setParameter("ator", ator).setParameter("alvo", alvo).getResultList();
        if (!anterior.isEmpty()) {
            return new Resultado(alvo, receita.equals(anterior.get(0)) ? null : "Identificador de envio já utilizado.");
        }
        long compartilhamentos = entidades.createQuery("""
                select count(s) from ReceitaCompartilhadaJpa s join MensagemJpa m on m.id = s.id
                where s.receitaId = :receita and s.remetente = :ator and s.destinatario = :alvo and not m.apagada
                """, Long.class).setParameter("receita", receita).setParameter("ator", ator)
                .setParameter("alvo", alvo).getSingleResult();
        if (compartilhamentos != 0) {
            return new Resultado(alvo, "A receita já foi compartilhada com este amigo.");
        }
        chat.enviarReceita(ator, conversa, id, texto);
        entidades.persist(new ReceitaCompartilhadaJpa(id, receita, ator, alvo));
        return new Resultado(alvo, null);
    }


    @Override
    public void marcarVisto(UUID ator, UUID id) {
        transacoes.executeWithoutResult(status -> {
            var conversas = entidades.createQuery("""
                    select m.conversaId from ReceitaCompartilhadaJpa s join MensagemJpa m on m.id = s.id
                    join ConversaJpa c on c.id = m.conversaId
                    where s.id = :id and s.destinatario = :ator and not s.removido
                        and s.receitaId is not null and m.processada and not m.apagada and c.dmAtiva
                    """, UUID.class).setParameter("id", id).setParameter("ator", ator).getResultList();
            if (conversas.isEmpty()) {
                throw new ConversaIndisponivel();
            }
            int alterados = entidades.createQuery("update ReceitaCompartilhadaJpa s set s.visto = true where s.id = :id and not s.visto")
                    .setParameter("id", id).executeUpdate();
            if (alterados != 0) {
                eventos.registrar(Evento.novo(DadosChat.ALTERADA, conversas.get(0), null));
            }
        });
    }
}
