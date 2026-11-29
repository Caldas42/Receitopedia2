package dev.pedrocaldas.receitopedia.aplicacao.receitas;

import java.util.UUID;

public interface AcessoReceitas {
    record Registro(UUID dono, boolean privada) {}

    Registro exigir(UUID receita, UUID ator, boolean travar);
}
