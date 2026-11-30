package dev.pedrocaldas.receitopedia.aplicacao.receitas;

import java.util.UUID;

public interface ReceitaRepositorioAplicacao {
    PaginaReceitas buscar(UUID donoId, UUID visitante, boolean incluirPrivadas, BuscaReceitas busca);
}
