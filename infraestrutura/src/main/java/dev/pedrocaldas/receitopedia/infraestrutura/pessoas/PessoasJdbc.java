package dev.pedrocaldas.receitopedia.infraestrutura.pessoas;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import dev.pedrocaldas.receitopedia.aplicacao.comunicacao.DadosChat;
import dev.pedrocaldas.receitopedia.aplicacao.eventos.Evento;
import dev.pedrocaldas.receitopedia.aplicacao.eventos.RegistroEventos;
import dev.pedrocaldas.receitopedia.aplicacao.pessoas.PessoasRepositorioAplicacao;
import dev.pedrocaldas.receitopedia.dominio.pessoas.PessoasRepositorio;
import dev.pedrocaldas.receitopedia.dominio.pessoas.PessoasServico;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.ConversaIndisponivel;

@Repository
class PessoasJdbc implements PessoasRepositorio, PessoasRepositorioAplicacao {
    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate consultas;
    private final SeguimentosJdbc seguimentos;
    private final RegistroEventos eventos;

    PessoasJdbc(JdbcTemplate jdbc, NamedParameterJdbcTemplate consultas, SeguimentosJdbc seguimentos,
            RegistroEventos eventos) {
        this.jdbc = jdbc;
        this.consultas = consultas;
        this.seguimentos = seguimentos;
        this.eventos = eventos;
    }

    @Override
    @Transactional(readOnly = true)
    public EstadoSeguimento estado(UUID seguidor, UUID seguido) {
        return jdbc.queryForObject("""
                select exists (select 1 from seguimento where seguidor_id = ? and seguido_id = ?) as seguindo,
                    exists (select 1 from solicitacao_seguimento where solicitante_id = ? and destino_id = ?) as solicitado
                """, (rs, linha) -> new EstadoSeguimento(rs.getBoolean("seguindo"), rs.getBoolean("solicitado")),
                seguidor, seguido, seguidor, seguido);
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Perfil perfil(UUID visitante, UUID dono) {
        var registros = jdbc.query("select nome_usuario, perfil_privado from usuario where id = ?",
                (rs, linha) -> new IdentidadePerfil(dono, rs.getString(1), rs.getBoolean(2)), dono);
        if (registros.isEmpty()) {
            throw new ConversaIndisponivel();
        }
        var perfil = registros.get(0);
        var estado = visitante == null ? new EstadoSeguimento(false, false) : estado(visitante, dono);
        return new Perfil(dono, perfil.nomeUsuario(), perfil.perfilPrivado(),
                !perfil.perfilPrivado() || Objects.equals(visitante, dono) || estado.seguindo(), estado);
    }

    @Override
    public List<IdentidadePerfil> buscarPerfis(String nomeExato, String trecho, int limite) {
        return jdbc.query("""
                select id, nome_usuario, perfil_privado from usuario where nome_chave like ? escape '!'
                order by case when nome_chave = ? then 0 else 1 end, nome_chave limit ?
                """, (rs, linha) -> new IdentidadePerfil(rs.getObject(1, UUID.class), rs.getString(2), rs.getBoolean(3)),
                trecho, nomeExato, limite);
    }

    @Override
    @Transactional
    public void alterarPrivacidade(UUID dono, boolean privado) {
        seguimentos.travarUsuarios(List.of(dono));
        jdbc.update("update usuario set perfil_privado = ? where id = ?", privado, dono);
    }

    @Override
    public List<Pessoa> solicitacoes(UUID dono, String cursor, int limite) {
        return jdbc.query("""
                select u.id, u.nome_usuario, u.nome_chave, u.perfil_privado, false as solicitado
                from solicitacao_seguimento p join usuario u on u.id = p.solicitante_id
                where p.destino_id = ? and u.nome_chave > ? order by u.nome_chave limit ?
                """, PessoasJdbc::pessoa, dono, cursor, limite);
    }

    @Override
    @Transactional
    public void responderSolicitacao(UUID dono, UUID solicitante, boolean aceitar) {
        seguimentos.travarUsuarios(List.of(dono, solicitante));
        if (cancelarSolicitacao(solicitante, dono) && aceitar) {
            aplicarSeguimento(solicitante, dono, true);
        }
    }

    @Override
    @Transactional
    public void alterarSeguimento(UUID seguidor, UUID seguido, boolean seguir) {
        seguimentos.travarUsuarios(List.of(seguidor, seguido));
        if (seguir && perfilPrivado(seguido)) {
            if (!seguimentos.segue(seguidor, seguido)) {
                jdbc.update("""
                        insert into solicitacao_seguimento (solicitante_id, destino_id) values (?, ?) on conflict do nothing
                        """, seguidor, seguido);
            }
            return;
        }
        cancelarSolicitacao(seguidor, seguido);
        aplicarSeguimento(seguidor, seguido, seguir);
    }

    private boolean perfilPrivado(UUID dono) {
        return Boolean.TRUE.equals(jdbc.queryForObject("select perfil_privado from usuario where id = ?", Boolean.class, dono));
    }

    private boolean cancelarSolicitacao(UUID solicitante, UUID destino) {
        return jdbc.update("delete from solicitacao_seguimento where solicitante_id = ? and destino_id = ?",
                solicitante, destino) > 0;
    }

    private void aplicarSeguimento(UUID seguidor, UUID seguido, boolean seguir) {
        int alterados = seguir
                ? jdbc.update("insert into seguimento (seguidor_id, seguido_id) values (?, ?) on conflict do nothing",
                        seguidor, seguido)
                : jdbc.update("delete from seguimento where seguidor_id = ? and seguido_id = ?", seguidor, seguido);
        if (alterados == 0) {
            return;
        }
        eventos.registrar(Evento.novo(PessoasServico.SEGUIMENTO_ALTERADO, seguidor, seguido));
        if (!seguimentos.segue(seguido, seguidor)) {
            return;
        }
        var par = SeguimentosJdbc.Par.de(seguidor, seguido);
        if (seguir) {
            ativarDm(par.primeiro(), par.segundo());
        } else {
            desativarDm(par.primeiro(), par.segundo());
        }
    }

    private void desativarDm(UUID primeiro, UUID segundo) {
        var ids = jdbc.queryForList("select id from chat_conversa where dm_primeiro = ? and dm_segundo = ?",
                UUID.class, primeiro, segundo);
        for (UUID id : ids) {
            jdbc.update("update chat_conversa set dm_ativa = false where id = ?", id);
            eventos.registrar(Evento.novo(DadosChat.DM_DESATIVADA, id, null));
        }
    }

    private void ativarDm(UUID primeiro, UUID segundo) {
        UUID novoId = UUID.randomUUID();
        int inserida = jdbc.update("""
                insert into chat_conversa (id, tipo, dm_primeiro, dm_segundo, dm_ativa)
                values (?, 'DM', ?, ?, true) on conflict do nothing
                """, novoId, primeiro, segundo);
        UUID id = novoId;
        if (inserida == 1) {
            jdbc.batchUpdate("insert into chat_membro (conversa_id, usuario_id) values (?, ?)",
                    List.of(new Object[]{id, primeiro}, new Object[]{id, segundo}));
        } else {
            id = jdbc.queryForObject("select id from chat_conversa where dm_primeiro = ? and dm_segundo = ?",
                    UUID.class, primeiro, segundo);
            jdbc.update("update chat_conversa set dm_ativa = true where id = ?", id);
        }
        eventos.registrar(Evento.novo(inserida == 1 ? DadosChat.DM_CRIADA : DadosChat.DM_REATIVADA, id, null));
    }

    @Override
    public List<Pessoa> buscar(UUID ator, Lista lista, String trecho, String cursor, int limite) {
        String seguida = """
                exists (select 1 from seguimento s where s.seguidor_id = :ator and s.seguido_id = u.id)
                """;
        String filtro = switch (lista) {
            case SEGUINDO -> seguida;
            case TODOS -> "not " + seguida;
            case AMIGOS -> seguida + """
                    and exists (select 1 from seguimento s where s.seguidor_id = u.id and s.seguido_id = :ator)
                    """;
        };
        return consultas.query("""
                select u.id, u.nome_usuario, u.nome_chave, u.perfil_privado,
                    exists (select 1 from solicitacao_seguimento p where p.solicitante_id = :ator and p.destino_id = u.id) as solicitado
                from usuario u
                where u.id <> :ator and u.nome_chave > :cursor and u.nome_chave like :trecho escape '!'
                  and (%s)
                order by u.nome_chave limit :limite
                """.formatted(filtro), Map.of("ator", ator, "cursor", cursor, "trecho", trecho, "limite", limite),
                PessoasJdbc::pessoa);
    }

    private static Pessoa pessoa(ResultSet rs, int linha) throws SQLException {
        return new Pessoa(rs.getObject("id", UUID.class), rs.getString("nome_usuario"), rs.getString("nome_chave"),
                rs.getBoolean("perfil_privado"), rs.getBoolean("solicitado"));
    }
}
