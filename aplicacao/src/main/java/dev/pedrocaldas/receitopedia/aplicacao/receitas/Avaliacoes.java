package dev.pedrocaldas.receitopedia.aplicacao.receitas;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public interface Avaliacoes {
    record Resumo(BigDecimal media, long total, long[] distribuicao, Integer minhaNota) {}
    record Item(UUID id, String titulo, BigDecimal media, long total) {}
    record Ranking(List<Item> receitas, boolean temProxima) {}
    record Avaliacao(UUID id, String titulo, int nota, OffsetDateTime data) {}
    enum Periodo { MES, ANO, TODO }

    Resumo resumo(UUID receita, UUID ator);
    void avaliar(UUID receita, UUID ator, int nota);
    void remover(UUID receita, UUID ator);
    Ranking ranking(Periodo periodo, int pagina, UUID visitante);
    List<Avaliacao> minhas(UUID ator);
}
