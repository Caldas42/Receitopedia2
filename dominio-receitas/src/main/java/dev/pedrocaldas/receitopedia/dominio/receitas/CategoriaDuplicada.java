package dev.pedrocaldas.receitopedia.dominio.receitas;

public class CategoriaDuplicada extends RuntimeException {
    public CategoriaDuplicada() {
        super("Já existe uma categoria com esse nome.");
    }
}
