package dev.pedrocaldas.receitopedia.infraestrutura.comunicacao;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import dev.pedrocaldas.receitopedia.aplicacao.comunicacao.Compartilhamentos;
import dev.pedrocaldas.receitopedia.aplicacao.receitas.ReceitaNaoEncontrada;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import dev.pedrocaldas.receitopedia.aplicacao.comunicacao.ChatServico;
import dev.pedrocaldas.receitopedia.aplicacao.comunicacao.DadosChat;
import dev.pedrocaldas.receitopedia.aplicacao.eventos.Evento;
import dev.pedrocaldas.receitopedia.aplicacao.eventos.RegistroEventos;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.ConversaIndisponivel;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.OperacaoProibida;
import dev.pedrocaldas.receitopedia.infraestrutura.pessoas.SeguimentosJdbc;
import dev.pedrocaldas.receitopedia.infraestrutura.receitas.AcessoReceita;

@Service
public class CompartilhamentosJdbc implements Compartilhamentos {
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transacoes;
    private final SeguimentosJdbc seguimentos;
    private final AcessoReceita acesso;
    private final ChatServico chat;
    private final RegistroEventos eventos;

    CompartilhamentosJdbc(JdbcTemplate jdbc, TransactionTemplate transacoes, SeguimentosJdbc seguimentos,
            AcessoReceita acesso, ChatServico chat, RegistroEventos eventos) {
        this.jdbc = jdbc;
        this.transacoes = transacoes;
        this.seguimentos = seguimentos;
        this.acesso = acesso;
        this.chat = chat;
        this.eventos = eventos;
    }


    @Override
    public List<Resultado> enviar(UUID receita, UUID ator, UUID envio, List<UUID> destinatarios, String mensagem) {
        if (destinatarios == null || destinatarios.isEmpty()) {
            throw new IllegalArgumentException("Selecione pelo menos um amigo.");
        }
        String texto = mensagem == null ? "" : mensagem.strip();
        if (texto.length() > 200) {
            throw new IllegalArgumentException("A mensagem deve ter até 200 caracteres.");
        }
        validarReceita(receita, ator, false);
        // Um UUID de envio mantém a mesma mensagem para cada destinatário nas retentativas.
        UUID tentativa = envio == null ? UUID.randomUUID() : envio;
        return destinatarios.stream().distinct().map(alvo ->
                transacoes.execute(status -> enviarPara(receita, ator, alvo, tentativa, texto))).toList();
    }

    private void validarReceita(UUID receita, UUID ator, boolean travar) {
        var registro = acesso.exigir(receita, ator, travar);
        if (registro.privada()) {
            throw new OperacaoProibida("Receitas privadas só podem ser vistas pelo autor.");
        }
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
        var par = SeguimentosJdbc.Par.de(ator, alvo);
        var conversa = jdbc.queryForObject("""
                select id from chat_conversa where dm_primeiro = ? and dm_segundo = ?
                """, UUID.class, par.primeiro(), par.segundo());
        if (Boolean.TRUE.equals(jdbc.queryForObject("""
                select exists (select 1 from chat_bloqueio where
                    (autor_id = ? and alvo_id = ?) or (autor_id = ? and alvo_id = ?))
                """, Boolean.class, ator, alvo, alvo, ator))) {
            return new Resultado(alvo, "O envio está bloqueado nesta conversa.");
        }
        UUID id = UUID.nameUUIDFromBytes((ator + "/" + envio + "/" + alvo).getBytes(StandardCharsets.UTF_8));
        var anterior = jdbc.queryForList("""
                select receita_id from receita_compartilhada where mensagem_id = ? and remetente = ? and destinatario = ?
                """, UUID.class, id, ator, alvo);
        if (!anterior.isEmpty()) {
            return new Resultado(alvo, receita.equals(anterior.get(0)) ? null : "Identificador de envio já utilizado.");
        }
        if (Boolean.TRUE.equals(jdbc.queryForObject("""
                select exists (select 1 from receita_compartilhada s join chat_mensagem m on m.id = s.mensagem_id
                    where s.receita_id = ? and s.remetente = ? and s.destinatario = ? and not m.apagada)
                """, Boolean.class, receita, ator, alvo))) {
            return new Resultado(alvo, "A receita já foi compartilhada com este amigo.");
        }
        chat.enviarReceita(ator, conversa, id, texto);
        jdbc.update("""
                insert into receita_compartilhada (mensagem_id, receita_id, remetente, destinatario)
                values (?, ?, ?, ?)
                """, id, receita, ator, alvo);
        return new Resultado(alvo, null);
    }


    @Override
    public void marcarVisto(UUID ator, UUID id) {
        transacoes.executeWithoutResult(status -> {
            var conversas = jdbc.queryForList("""
                    select m.conversa_id
                    from receita_compartilhada s join chat_mensagem m on m.id = s.mensagem_id
                    join chat_conversa c on c.id = m.conversa_id
                    where s.mensagem_id = ? and s.destinatario = ? and not s.removido
                        and s.receita_id is not null and m.processada and not m.apagada and c.dm_ativa
                    """, UUID.class, id, ator);
            if (conversas.isEmpty()) {
                throw new ConversaIndisponivel();
            }
            if (jdbc.update("update receita_compartilhada set visto = true where mensagem_id = ? and not visto", id) != 0) {
                eventos.registrar(Evento.novo(DadosChat.ALTERADA, conversas.get(0), null));
            }
        });
    }
}
