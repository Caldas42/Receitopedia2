package dev.pedrocaldas.receitopedia.infraestrutura.receitas;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import dev.pedrocaldas.receitopedia.dominio.receitas.Comentarios;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import dev.pedrocaldas.receitopedia.dominio.comunicacao.ConversaIndisponivel;
import dev.pedrocaldas.receitopedia.dominio.receitas.RegrasComentario;

import dev.pedrocaldas.receitopedia.infraestrutura.persistencia.jpa.ProjecoesSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Tuple;

@Service
public class ComentariosJpa implements Comentarios {
    private static final int TAMANHO = 10;
    private static final String CONSULTA = """
            select c.*, u.nome_usuario,
                (select count(*) from receita_comentario_curtida l where l.comentario_id = c.id) as curtidas,
                exists (select 1 from receita_comentario_curtida l where l.comentario_id = c.id
                    and l.usuario_id = :ator) as curtido
            from receita_comentario c join usuario u on u.id = c.autor_id
            where c.receita_id = :receita and
            """;

    @PersistenceContext
    private EntityManager entidades;
    private final AcessoReceita acesso;

    ComentariosJpa(AcessoReceita acesso) {
        this.acesso = acesso;
    }

    private static Comentario comentario(Tuple linha) {
        return new Comentario(ProjecoesSql.uuid(linha, "id"), ProjecoesSql.uuid(linha, "pai_id"),
                ProjecoesSql.uuid(linha, "autor_id"), linha.get("nome_usuario", String.class),
                linha.get("texto", String.class), linha.get("criado_em", OffsetDateTime.class),
                linha.get("editado_em", OffsetDateTime.class), linha.get("curtidas", Number.class).longValue(),
                linha.get("curtido", Boolean.class));
    }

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
        var raizes = ProjecoesSql.listar(entidades, CONSULTA + "c.pai_id is null order by " + prioridade
                + "c.criado_em desc, c.id desc limit :limite offset :inicio", parametros).stream().map(ComentariosJpa::comentario).toList();
        boolean temProxima = raizes.size() > TAMANHO;
        var escolhidos = temProxima ? raizes.subList(0, TAMANHO) : raizes;
        if (escolhidos.isEmpty()) {
            return new Pagina(List.of(), false);
        }
        parametros.remove("limite");
        parametros.remove("inicio");
        parametros.put("pais", escolhidos.stream().map(Comentario::id).toList());
        var respostas = ProjecoesSql.listar(entidades, CONSULTA + "c.pai_id in (:pais) order by c.criado_em, c.id",
                parametros).stream().map(ComentariosJpa::comentario).collect(Collectors.groupingBy(Comentario::pai));
        return new Pagina(escolhidos.stream()
                .map(c -> new Topico(c, respostas.getOrDefault(c.id(), List.of()))).toList(), temProxima);
    }

    private ComentarioJpa comentario(UUID receita, UUID id) {
        var registro = entidades.find(ComentarioJpa.class, id);
        if (registro == null || !receita.equals(registro.receitaId())) {
            throw new ConversaIndisponivel();
        }
        return registro;
    }

    @Transactional
    public UUID criar(UUID receita, UUID ator, UUID pai, String texto) {
        acesso.exigir(receita, ator, true);
        if (pai != null) {
            RegrasComentario.conferirResposta(comentario(receita, pai).paiId());
        }
        var comentario = new ComentarioJpa(receita, ator, pai, RegrasComentario.validarTexto(texto));
        entidades.persist(comentario);
        return comentario.id();
    }

    @Transactional
    public void editar(UUID receita, UUID ator, UUID id, String texto) {
        acesso.exigir(receita, ator, true);
        var comentario = comentario(receita, id);
        RegrasComentario.conferirEdicao(ator, comentario.autorId());
        comentario.editar(RegrasComentario.validarTexto(texto));
    }

    @Transactional
    public void excluir(UUID receita, UUID ator, UUID id) {
        var registro = acesso.exigir(receita, ator, true);
        var comentario = comentario(receita, id);
        RegrasComentario.conferirExclusao(ator, comentario.autorId(), registro.dono());
        entidades.remove(comentario);
    }

    @Transactional
    public void curtir(UUID receita, UUID ator, UUID id) {
        acesso.exigir(receita, ator, true);
        comentario(receita, id);
        var chave = new CurtidaComentarioJpa.Chave(id, ator);
        var curtida = entidades.find(CurtidaComentarioJpa.class, chave);
        if (curtida == null) {
            entidades.persist(new CurtidaComentarioJpa(chave));
        } else {
            entidades.remove(curtida);
        }
    }
}
