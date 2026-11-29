package dev.pedrocaldas.receitopedia.infraestrutura.receitas;

import java.util.Objects;
import java.util.UUID;

import dev.pedrocaldas.receitopedia.aplicacao.receitas.AcessoReceitas;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import dev.pedrocaldas.receitopedia.aplicacao.receitas.ReceitaNaoEncontrada;

@Component
public class AcessoReceita implements AcessoReceitas {
    private final JdbcTemplate jdbc;

    private final NamedParameterJdbcTemplate consultas;

    public AcessoReceita(JdbcTemplate jdbc, NamedParameterJdbcTemplate consultas) {
        this.jdbc = jdbc;
        this.consultas = consultas;
    }


    private Registro buscar(UUID receita, boolean travar) {
        return jdbc.query("select dono_id, privada from receita where id = ?" + (travar ? " for update" : ""),
                (rs, i) -> new Registro(rs.getObject(1, UUID.class), rs.getBoolean(2)), receita)
                .stream().findFirst().orElseThrow(ReceitaNaoEncontrada::new);
    }

    public Registro exigir(UUID receita, UUID ator, boolean travar) {
        var registro = buscar(receita, travar);
        if ((ator == null || !Objects.equals(ator, registro.dono())) && (registro.privada() || !autorVisivel(registro.dono(), ator))) {
            throw new ReceitaNaoEncontrada();
        }
        return registro;
    }

    private boolean autorVisivel(UUID dono, UUID visitante) {
        return Boolean.TRUE.equals(consultas.queryForObject("""
                select not exists (select 1 from usuario u where u.id = :dono and not (%s))
                """.formatted(autorVisivelSql("u.id", ":visitante")),
                new MapSqlParameterSource("dono", dono).addValue("visitante", visitante), Boolean.class));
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
