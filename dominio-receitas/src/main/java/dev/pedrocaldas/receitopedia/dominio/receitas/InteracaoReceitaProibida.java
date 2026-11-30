package dev.pedrocaldas.receitopedia.dominio.receitas;

public class InteracaoReceitaProibida extends RuntimeException {
    public InteracaoReceitaProibida(String mensagem) {
        super(mensagem);
    }
}
