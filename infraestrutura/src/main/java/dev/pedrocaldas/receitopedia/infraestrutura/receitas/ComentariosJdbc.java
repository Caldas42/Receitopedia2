package dev.pedrocaldas.receitopedia.infraestrutura.receitas;

import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

import dev.pedrocaldas.receitopedia.aplicacao.receitas.Comentarios;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import dev.pedrocaldas.receitopedia.dominio.comunicacao.ConversaIndisponivel;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.OperacaoProibida;

@Service
public class ComentariosJdbc implements Comentarios {
    private static final int TAMANHO = 10;
    private static final String CONSULTA = """
            select c.*, u.nome_usuario,
                (select count(*) from receita_comentario_curtida l where l.comentario_id = c.id) as curtidas,
                exists (select 1 from receita_comentario_curtida l where l.comentario_id = c.id
                    and l.usuario_id = :ator) as curtido
            from receita_comentario c join usuario u on u.id = c.autor_id
            where c.receita_id = :receita and
            """;

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate consultas;
    private final AcessoReceita acesso;

    ComentariosJdbc(JdbcTemplate jdbc, NamedParameterJdbcTemplate consultas, AcessoReceita acesso) {
        this.jdbc = jdbc;
        this.consultas = consultas;
        this.acesso = acesso;
    }


    private static final RowMapper<Comentario> COMENTARIO = (rs, i) -> new Comentario(
            rs.getObject("id", UUID.class), rs.getObject("pai_id", UUID.class), rs.getObject("autor_id", UUID.class),
            rs.getString("nome_usuario"), rs.getString("texto"), rs.getObject("criado_em", OffsetDateTime.class),
            rs.getObject("editado_em", OffsetDateTime.class), rs.getLong("curtidas"), rs.getBoolean("curtido"));

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Pagina listar(UUID receita, UUID ator, int pagina, Ordem ordem) {
        if (pagina < 0) {
            throw new IllegalArgumentException("Informe uma página válida.");
        }
        acesso.exigir(receita, ator, false);
        var parametros = new HashMap<String, Object>();
        parametros.put("receita", receita);
        parametros.put("ator", ator);
        parametros.put("limite", TAMANHO + 1);
        parametros.put("inicio", (long) pagina * TAMANHO);
        String prioridade = ordem == Ordem.CURTIDOS ? "curtidas desc, " : "";
        var raizes = consultas.query(CONSULTA + "c.pai_id is null order by " + prioridade
                + "c.criado_em desc, c.id desc limit :limite offset :inicio", parametros, COMENTARIO);
        boolean temProxima = raizes.size() > TAMANHO;
        var escolhidos = temProxima ? raizes.subList(0, TAMANHO) : raizes;
        if (escolhidos.isEmpty()) {
            return new Pagina(List.of(), false);
        }
        parametros.put("pais", escolhidos.stream().map(Comentario::id).toList());
        var respostas = consultas.query(CONSULTA + "c.pai_id in (:pais) order by c.criado_em, c.id",
                parametros, COMENTARIO).stream().collect(Collectors.groupingBy(Comentario::pai));
        return new Pagina(escolhidos.stream()
                .map(c -> new Topico(c, respostas.getOrDefault(c.id(), List.of()))).toList(), temProxima);
    }

    private record Referencia(UUID autor, UUID pai) {}

    private Referencia comentario(UUID receita, UUID id) {
        return jdbc.query("select autor_id, pai_id from receita_comentario where receita_id = ? and id = ?",
                (rs, i) -> new Referencia(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class)), receita, id)
                .stream().findFirst().orElseThrow(ConversaIndisponivel::new);
    }

    @Transactional
    public UUID criar(UUID receita, UUID ator, UUID pai, String texto) {
        acesso.exigir(receita, ator, true);
        if (pai != null && comentario(receita, pai).pai() != null) {
            throw new IllegalArgumentException("Você só pode responder a um comentário principal.");
        }
        UUID id = UUID.randomUUID();
        jdbc.update("insert into receita_comentario (id, receita_id, autor_id, pai_id, texto) values (?, ?, ?, ?, ?)",
                id, receita, ator, pai, validar(texto));
        return id;
    }

    @Transactional
    public void editar(UUID receita, UUID ator, UUID id, String texto) {
        acesso.exigir(receita, ator, true);
        exigirAutor(ator.equals(comentario(receita, id).autor()));
        jdbc.update("update receita_comentario set texto = ?, editado_em = current_timestamp where id = ?",
                validar(texto), id);
    }

    @Transactional
    public void excluir(UUID receita, UUID ator, UUID id) {
        var registro = acesso.exigir(receita, ator, true);
        exigirAutor(ator.equals(comentario(receita, id).autor()) || ator.equals(registro.dono()));
        jdbc.update("delete from receita_comentario where id = ?", id);
    }

    @Transactional
    public void curtir(UUID receita, UUID ator, UUID id) {
        acesso.exigir(receita, ator, true);
        if (ator.equals(comentario(receita, id).autor())) {
            throw new OperacaoProibida("Você não pode curtir seu próprio comentário.");
        }
        if (jdbc.update("delete from receita_comentario_curtida where comentario_id = ? and usuario_id = ?",
                id, ator) == 0) {
            jdbc.update("insert into receita_comentario_curtida (comentario_id, usuario_id) values (?, ?)", id, ator);
        }
    }

    private static void exigirAutor(boolean permitido) {
        if (!permitido) {
            throw new OperacaoProibida("Você não tem permissão para alterar este comentário.");
        }
    }

    private static String validar(String texto) {
        if (texto == null || texto.isBlank() || texto.length() > 500) {
            throw new IllegalArgumentException("Escreva um comentário de até 500 caracteres.");
        }
        return texto.strip();
    }
}
