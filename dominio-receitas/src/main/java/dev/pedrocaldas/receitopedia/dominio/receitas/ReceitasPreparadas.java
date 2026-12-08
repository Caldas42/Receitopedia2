package dev.pedrocaldas.receitopedia.dominio.receitas;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public interface ReceitasPreparadas {
    record Resumo(long total, boolean preparada) {}
    record Item(UUID id, String titulo, OffsetDateTime data) {}
    record Historico(List<Item> receitas, boolean temProxima) {}

    Resumo resumo(UUID receita, UUID ator);
    Resumo alterar(UUID receita, UUID ator, boolean preparada);
    Historico minhas(UUID ator, int pagina);
}
