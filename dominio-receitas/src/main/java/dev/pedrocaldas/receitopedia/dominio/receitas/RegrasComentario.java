package dev.pedrocaldas.receitopedia.dominio.receitas;

import java.util.UUID;

public final class RegrasComentario {
    private RegrasComentario() {
    }

    public static String validarTexto(String texto) {
        if (texto == null || texto.isBlank() || texto.length() > 500) {
            throw new IllegalArgumentException("Escreva um comentário de até 500 caracteres.");
        }
        return texto.strip();
    }

    public static void conferirResposta(UUID paiDoComentario) {
        if (paiDoComentario != null) {
            throw new IllegalArgumentException("Você só pode responder a um comentário principal.");
        }
    }

    public static void conferirEdicao(UUID ator, UUID autor) {
        exigirPermissao(ator.equals(autor));
    }

    public static void conferirExclusao(UUID ator, UUID autor, UUID donoReceita) {
        exigirPermissao(ator.equals(autor) || ator.equals(donoReceita));
    }

    private static void exigirPermissao(boolean permitido) {
        if (!permitido) {
            throw new InteracaoReceitaProibida("Você não tem permissão para alterar este comentário.");
        }
    }
}
