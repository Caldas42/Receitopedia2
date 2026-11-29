package dev.pedrocaldas.receitopedia.infraestrutura.pessoas;

import java.util.List;
import java.util.UUID;

import dev.pedrocaldas.receitopedia.aplicacao.pessoas.Amizades;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import dev.pedrocaldas.receitopedia.dominio.comunicacao.ConflitoMensagem;

@Service
public class AmizadesJdbc implements Amizades {
    private final JdbcTemplate jdbc;
    private final SeguimentosJdbc seguimentos;
    private final PessoasJdbc pessoas;

    AmizadesJdbc(JdbcTemplate jdbc, SeguimentosJdbc seguimentos, PessoasJdbc pessoas) {
        this.jdbc = jdbc;
        this.seguimentos = seguimentos;
        this.pessoas = pessoas;
    }

    public record Par(UUID primeiro, UUID segundo) {
        public static Par de(UUID a, UUID b) {
            return a.toString().compareTo(b.toString()) < 0 ? new Par(a, b) : new Par(b, a);
        }
    }

    @Override
    public List<Vinculo> listar(UUID ator) {
        return jdbc.query("""
                select u.id, u.nome_usuario, case when a.aceita then 'AMIGO'
                    when a.solicitante = ? then 'ENVIADA' else 'RECEBIDA' end estado
                from amizade a join usuario u on u.id = case when a.primeiro = ? then a.segundo else a.primeiro end
                where a.primeiro = ? or a.segundo = ? order by u.nome_chave
                """, (rs, i) -> new Vinculo(rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3)),
                ator, ator, ator, ator);
    }

    public boolean amigos(UUID a, UUID b) {
        var par = Par.de(a, b);
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                select exists (select 1 from amizade where primeiro = ? and segundo = ? and aceita)
                """, Boolean.class, par.primeiro(), par.segundo()));
    }

    @Override
    @Transactional
    public void alterar(UUID ator, UUID alvo, Acao acao) {
        if (ator.equals(alvo)) {
            throw new IllegalArgumentException("Selecione outro usuário.");
        }
        seguimentos.travarUsuarios(List.of(ator, alvo));
        var par = Par.de(ator, alvo);
        var primeiro = par.primeiro();
        var segundo = par.segundo();
        int alteradas = switch (acao) {
            case SOLICITAR -> jdbc.update("""
                    insert into amizade (primeiro, segundo, solicitante) values (?, ?, ?) on conflict do nothing
                    """, primeiro, segundo, ator);
            case ACEITAR -> jdbc.update("""
                    update amizade set aceita = true where primeiro = ? and segundo = ? and not aceita and solicitante = ?
                    """, primeiro, segundo, alvo);
            case RECUSAR -> jdbc.update("""
                    delete from amizade where primeiro = ? and segundo = ? and not aceita and solicitante = ?
                    """, primeiro, segundo, alvo);
            case DESFAZER -> jdbc.update("delete from amizade where primeiro = ? and segundo = ? and aceita",
                    primeiro, segundo);
        };
        if (alteradas == 0) {
            throw new ConflitoMensagem("A amizade ou solicitação não permite esta ação.");
        }
        if (acao == Acao.ACEITAR) {
            pessoas.ativarDm(primeiro, segundo);
        }
        if (acao == Acao.DESFAZER) {
            jdbc.update("""
                    update receita_compartilhada set ativo = false where ativo and
                        ((remetente = ? and destinatario = ?) or (remetente = ? and destinatario = ?))
                    """, primeiro, segundo, segundo, primeiro);
            if (!(seguimentos.segue(ator, alvo) && seguimentos.segue(alvo, ator))) {
                pessoas.desativarDm(primeiro, segundo);
            }
        }
    }
}
