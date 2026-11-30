package dev.pedrocaldas.receitopedia.dominio.receitas;

import java.util.UUID;

public final class RegrasAvaliacao {
    private RegrasAvaliacao() {
    }

    public static void conferirNota(int nota) {
        if (nota < 1 || nota > 5) {
            throw new IllegalArgumentException("A nota deve ser um número inteiro entre 1 e 5.");
        }
    }

    public static void conferirAvaliador(UUID ator, UUID donoReceita) {
        if (ator.equals(donoReceita)) {
            throw new InteracaoReceitaProibida("Você não pode avaliar sua própria receita.");
        }
    }
}
