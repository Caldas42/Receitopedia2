package dev.pedrocaldas.receitopedia.infraestrutura.receitas;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import dev.pedrocaldas.receitopedia.dominio.receitas.AcessoReceitas;

import org.springframework.stereotype.Component;

import dev.pedrocaldas.receitopedia.dominio.receitas.ReceitaNaoEncontrada;

import dev.pedrocaldas.receitopedia.infraestrutura.persistencia.jpa.ProjecoesSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@Component
public class AcessoReceita implements AcessoReceitas {
    @PersistenceContext
    private EntityManager entidades;

    private Registro buscar(UUID receita, boolean travar) {
        return ProjecoesSql.listar(entidades,
                "select dono_id, privada from receita where id = :id" + (travar ? " for update" : ""),
                Map.of("id", receita)).stream()
                .map(linha -> new Registro(ProjecoesSql.uuid(linha, "dono_id"), linha.get("privada", Boolean.class)))
                .findFirst().orElseThrow(ReceitaNaoEncontrada::new);
    }

    public Registro exigir(UUID receita, UUID ator, boolean travar) {
        var registro = buscar(receita, travar);
        if ((ator == null || !Objects.equals(ator, registro.dono())) && (registro.privada() || !autorVisivel(registro.dono(), ator))) {
            throw new ReceitaNaoEncontrada();
        }
        return registro;
    }

    private boolean autorVisivel(UUID dono, UUID visitante) {
        return Boolean.TRUE.equals(entidades.createNativeQuery("""
                select not exists (select 1 from usuario u where u.id = :dono and not (%s))
                """.formatted(autorVisivelSql("u.id", ":visitante")))
                .setParameter("dono", dono).setParameter("visitante", visitante).getSingleResult());
    }

    public static String autorVisivelSql(String autor, String visitante) {
        return """
                not exists (
                    select 1 from usuario perfil where perfil.id = %1$s and perfil.perfil_privado
                        and perfil.id is distinct from %2$s and not exists (
                            select 1 from seguimento s where s.seguidor_id = %2$s and s.seguido_id = perfil.id
                        )
                )
                """.formatted(autor, visitante);
    }
}
