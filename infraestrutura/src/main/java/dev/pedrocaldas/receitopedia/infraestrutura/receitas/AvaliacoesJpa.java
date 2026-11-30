package dev.pedrocaldas.receitopedia.infraestrutura.receitas;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import dev.pedrocaldas.receitopedia.dominio.receitas.Avaliacoes;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import dev.pedrocaldas.receitopedia.dominio.receitas.RegrasAvaliacao;

import dev.pedrocaldas.receitopedia.infraestrutura.persistencia.jpa.ProjecoesSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Service
public class AvaliacoesJpa implements Avaliacoes {
    private static final int TAMANHO = 10;
    @PersistenceContext
    private EntityManager entidades;
    private final AcessoReceita acesso;

    AvaliacoesJpa(AcessoReceita acesso) {
        this.acesso = acesso;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Resumo resumo(UUID receita, UUID ator) {
        acesso.exigir(receita, ator, false);
        long[] distribuicao = new long[5];
        Integer minhaNota = null;
        var consulta = entidades.createQuery("""
                select a.nota, count(a), count(case when a.id.usuarioId = :ator then 1 end)
                from AvaliacaoJpa a where a.id.receitaId = :receita group by a.nota
                """, Object[].class).setParameter("ator", ator).setParameter("receita", receita);
        for (Object[] linha : consulta.getResultList()) {
            int nota = ((Number) linha[0]).intValue();
            distribuicao[nota - 1] = ((Number) linha[1]).longValue();
            if (((Number) linha[2]).longValue() > 0) {
                minhaNota = nota;
            }
        }
        long total = Arrays.stream(distribuicao).sum();
        long soma = 0;
        for (int i = 0; i < distribuicao.length; i++) {
            soma += (i + 1) * distribuicao[i];
        }
        BigDecimal media = total == 0 ? null : BigDecimal.valueOf(soma)
                .divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP);
        return new Resumo(media, total, distribuicao, minhaNota);
    }

    @Transactional
    public void avaliar(UUID receita, UUID ator, int nota) {
        RegrasAvaliacao.conferirNota(nota);
        var registro = acesso.exigir(receita, ator, true);
        RegrasAvaliacao.conferirAvaliador(ator, registro.dono());
        int alteradas = entidades.createQuery("""
                update AvaliacaoJpa a set a.nota = :nota, a.avaliadaEm = :agora
                where a.id.receitaId = :receita and a.id.usuarioId = :ator
                """).setParameter("nota", (short) nota).setParameter("receita", receita)
                .setParameter("ator", ator).setParameter("agora", OffsetDateTime.now(ZoneOffset.UTC)).executeUpdate();
        if (alteradas == 0) {
            entidades.persist(new AvaliacaoJpa(receita, ator, nota));
        }
    }

    @Transactional
    public void remover(UUID receita, UUID ator) {
        entidades.createQuery("delete from AvaliacaoJpa a where a.id.receitaId = :receita and a.id.usuarioId = :ator")
                .setParameter("receita", receita).setParameter("ator", ator).executeUpdate();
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
        var parametros = new HashMap<String, Object>();
        parametros.put("visitante", visitante);
        if (desde != null) {
            parametros.put("desde", desde);
        }
        parametros.put("limite", TAMANHO + 1);
        parametros.put("inicio", (long) pagina * TAMANHO);
        var itens = ProjecoesSql.listar(entidades, """
                select r.id as receita_id, r.titulo, avg(cast(a.nota as decimal(20,10))) as media, count(*) as total
                from receita_avaliacao a join receita r on r.id = a.receita_id
                where not r.privada and (%s) %s
                group by r.id, r.titulo having count(*) >= 3
                order by media desc, total desc, r.id limit :limite offset :inicio
                """.formatted(AcessoReceita.autorVisivelSql("r.dono_id", ":visitante"), periodoSql), parametros)
                .stream().map(linha -> new Item(ProjecoesSql.uuid(linha, "receita_id"), linha.get(1, String.class),
                        linha.get(2, BigDecimal.class).setScale(1, RoundingMode.HALF_UP),
                        linha.get(3, Number.class).longValue())).toList();
        boolean temProxima = itens.size() > TAMANHO;
        return new Ranking(temProxima ? itens.subList(0, TAMANHO) : itens, temProxima);
    }

    public List<Avaliacao> minhas(UUID ator) {
        return ProjecoesSql.listar(entidades, """
                select r.id as receita_id, case when not r.privada and (%s) then r.titulo end, a.nota, a.avaliada_em
                from receita_avaliacao a join receita r on r.id = a.receita_id
                where a.usuario_id = :ator order by a.avaliada_em desc, r.id
                """.formatted(AcessoReceita.autorVisivelSql("r.dono_id", ":ator")), Map.of("ator", ator))
                .stream().map(linha -> new Avaliacao(ProjecoesSql.uuid(linha, "receita_id"), linha.get(1, String.class),
                        linha.get(2, Number.class).intValue(), ProjecoesSql.dataHora(linha, "avaliada_em"))).toList();
    }
}
