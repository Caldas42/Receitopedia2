package dev.pedrocaldas.receitopedia.dominio.receitas;

public class CategoriaNaoEncontrada extends RuntimeException {
    public CategoriaNaoEncontrada() {
        super("Categoria não encontrada.");
    }
}
