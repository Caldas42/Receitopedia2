package dev.pedrocaldas.receitopedia.infraestrutura.receitas;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import dev.pedrocaldas.receitopedia.aplicacao.receitas.Avaliacoes;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import dev.pedrocaldas.receitopedia.dominio.comunicacao.OperacaoProibida;

@Service
public class AvaliacoesJdbc implements Avaliacoes {
    private static final int TAMANHO = 10;
    private final JdbcTemplate jdbc;
    private final AcessoReceita acesso;
    private final NamedParameterJdbcTemplate consultas;

    AvaliacoesJdbc(JdbcTemplate jdbc, AcessoReceita acesso, NamedParameterJdbcTemplate consultas) {
        this.jdbc = jdbc;
        this.acesso = acesso;
        this.consultas = consultas;
    }


    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Resumo resumo(UUID receita, UUID ator) {
        acesso.exigir(receita, ator, false);
        long[] distribuicao = new long[5];
        Integer[] minhaNota = {null};
        jdbc.query("""
                select nota, count(*) as total, count(case when usuario_id = ? then 1 end) as minha
                from receita_avaliacao where receita_id = ? group by nota
                """, rs -> {
            int nota = rs.getInt("nota");
            distribuicao[nota - 1] = rs.getLong("total");
            if (rs.getLong("minha") > 0) {
                minhaNota[0] = nota;
            }
        }, ator, receita);
        long total = Arrays.stream(distribuicao).sum();
        long soma = 0;
        for (int i = 0; i < distribuicao.length; i++) {
            soma += (i + 1) * distribuicao[i];
        }
        BigDecimal media = total == 0 ? null : BigDecimal.valueOf(soma)
                .divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP);
        return new Resumo(media, total, distribuicao, minhaNota[0]);
    }

    @Transactional
    public void avaliar(UUID receita, UUID ator, int nota) {
        if (nota < 1 || nota > 5) {
            throw new IllegalArgumentException("A nota deve ser um número inteiro entre 1 e 5.");
        }
        var registro = acesso.exigir(receita, ator, true);
        if (ator.equals(registro.dono())) {
            throw new OperacaoProibida("Você não pode avaliar sua própria receita.");
        }
        if (jdbc.update("""
                update receita_avaliacao set nota = ?, avaliada_em = current_timestamp
                where receita_id = ? and usuario_id = ?
                """, nota, receita, ator) == 0) {
            jdbc.update("insert into receita_avaliacao (receita_id, usuario_id, nota) values (?, ?, ?)",
                    receita, ator, nota);
        }
    }

    public void remover(UUID receita, UUID ator) {
        jdbc.update("delete from receita_avaliacao where receita_id = ? and usuario_id = ?", receita, ator);
    }

    public Ranking ranking(Periodo periodo, int pagina, UUID visitante) {
        if (pagina < 0) {
            throw new IllegalArgumentException("Informe uma página válida.");
        }
        OffsetDateTime agora = OffsetDateTime.now(ZoneOffset.UTC);
        OffsetDateTime desde = switch (periodo) {
            case MES -> agora.minusMonths(1);
            case ANO -> agora.minusYears(1);
            case TODO -> null;
        };
        String periodoSql = desde == null ? "" : " and a.avaliada_em >= :desde";
        var parametros = new MapSqlParameterSource("visitante", visitante).addValue("desde", desde)
                .addValue("limite", TAMANHO + 1).addValue("inicio", (long) pagina * TAMANHO);
        var itens = consultas.query("""
                select r.id, r.titulo, avg(cast(a.nota as decimal(20,10))) as media, count(*) as total
                from receita_avaliacao a join receita r on r.id = a.receita_id
                where not r.privada and (%s) %s
                group by r.id, r.titulo having count(*) >= 3
                order by media desc, total desc, r.id limit :limite offset :inicio
                """.formatted(AcessoReceita.autorVisivelSql("r.dono_id", ":visitante"), periodoSql), parametros, (rs, i) -> new Item(rs.getObject(1, UUID.class), rs.getString(2),
                rs.getBigDecimal(3).setScale(1, RoundingMode.HALF_UP), rs.getLong(4)));
        boolean temProxima = itens.size() > TAMANHO;
        return new Ranking(temProxima ? itens.subList(0, TAMANHO) : itens, temProxima);
    }

    public List<Avaliacao> minhas(UUID ator) {
        return consultas.query("""
                select r.id, case when not r.privada and (%s) then r.titulo end, a.nota, a.avaliada_em
                from receita_avaliacao a join receita r on r.id = a.receita_id
                where a.usuario_id = :ator order by a.avaliada_em desc, r.id
                """.formatted(AcessoReceita.autorVisivelSql("r.dono_id", ":ator")), new MapSqlParameterSource("ator", ator),
                (rs, i) -> new Avaliacao(rs.getObject(1, UUID.class), rs.getString(2), rs.getInt(3),
                        rs.getObject(4, OffsetDateTime.class)));
    }
}
