package dev.pedrocaldas.receitopedia.dominio.receitas;

public class ReceitaNaoEncontrada extends RuntimeException {
    public ReceitaNaoEncontrada() {
        super("Receita não encontrada.");
    }
}
