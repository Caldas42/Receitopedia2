package dev.pedrocaldas.receitopedia.infraestrutura.receitas;

import java.util.UUID;

import dev.pedrocaldas.receitopedia.aplicacao.receitas.AcessoReceitas;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import dev.pedrocaldas.receitopedia.aplicacao.receitas.ReceitaNaoEncontrada;

@Component
public class AcessoReceita implements AcessoReceitas {
    private final JdbcTemplate jdbc;

    public AcessoReceita(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }


    public Registro buscar(UUID receita, boolean travar) {
        return jdbc.query("select dono_id, privada from receita where id = ?" + (travar ? " for update" : ""),
                (rs, i) -> new Registro(rs.getObject(1, UUID.class), rs.getBoolean(2)), receita)
                .stream().findFirst().orElseThrow(ReceitaNaoEncontrada::new);
    }

    public Registro exigir(UUID receita, UUID ator, boolean travar) {
        var registro = buscar(receita, travar);
        if (registro.privada() && !java.util.Objects.equals(ator, registro.dono())) {
            throw new ReceitaNaoEncontrada();
        }
        return registro;
    }
}
