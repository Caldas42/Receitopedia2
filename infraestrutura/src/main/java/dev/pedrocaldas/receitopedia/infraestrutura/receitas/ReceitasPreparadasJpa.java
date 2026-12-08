package dev.pedrocaldas.receitopedia.infraestrutura.receitas;

import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import dev.pedrocaldas.receitopedia.dominio.receitas.ReceitasPreparadas;
import dev.pedrocaldas.receitopedia.infraestrutura.persistencia.jpa.ProjecoesSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Service
public class ReceitasPreparadasJpa implements ReceitasPreparadas {
    private static final int TAMANHO = 20;
    @PersistenceContext private EntityManager entidades;
    private final AcessoReceita acesso;

    ReceitasPreparadasJpa(AcessoReceita acesso) { this.acesso = acesso; }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Resumo resumo(UUID receita, UUID ator) {
        acesso.exigir(receita, ator, false);
        return consultarResumo(receita, ator);
    }

    @Transactional
    public Resumo alterar(UUID receita, UUID ator, boolean preparada) {
        acesso.exigir(receita, ator, true);
        var chave = new ReceitaPreparadaJpa.Chave(receita, ator);
        var existente = entidades.find(ReceitaPreparadaJpa.class, chave);
        if (preparada && existente == null) entidades.persist(new ReceitaPreparadaJpa(receita, ator));
        if (!preparada && existente != null) entidades.remove(existente);
        entidades.flush();
        return consultarResumo(receita, ator);
    }

    private Resumo consultarResumo(UUID receita, UUID ator) {
        var linha = ProjecoesSql.listar(entidades, """
                select count(*) as total, count(case when p.usuario_id = :ator then 1 end) as minha
                from receita_preparada p
                where p.receita_id = :receita and (%s)
                """.formatted(AcessoReceita.autorVisivelSql("p.usuario_id", ":ator")),
                Map.of("receita", receita, "ator", ator)).get(0);
        return new Resumo(linha.get("total", Number.class).longValue(), linha.get("minha", Number.class).longValue() > 0);
    }

    @Transactional(readOnly = true)
    public Historico minhas(UUID ator, int pagina) {
        if (pagina < 0) throw new IllegalArgumentException("Informe uma página válida.");
        var itens = ProjecoesSql.listar(entidades, """
                select r.id as receita_id, r.titulo, p.preparada_em
                from receita_preparada p join receita r on r.id = p.receita_id
                where p.usuario_id = :ator and (r.dono_id = :ator or (not r.privada and (%s)))
                order by p.preparada_em desc, r.id limit :limite offset :inicio
                """.formatted(AcessoReceita.autorVisivelSql("r.dono_id", ":ator")),
                Map.of("ator", ator, "limite", TAMANHO + 1, "inicio", (long) pagina * TAMANHO))
                .stream().map(linha -> new Item(ProjecoesSql.uuid(linha, "receita_id"), linha.get("titulo", String.class),
                        ProjecoesSql.dataHora(linha, "preparada_em"))).toList();
        boolean temProxima = itens.size() > TAMANHO;
        return new Historico(temProxima ? itens.subList(0, TAMANHO) : itens, temProxima);
    }
}
