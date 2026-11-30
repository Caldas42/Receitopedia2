package dev.pedrocaldas.receitopedia.dominio.comunicacao;

import java.util.List;
import java.util.UUID;

public final class RegrasCompartilhamento {
    private RegrasCompartilhamento() {
    }

    public static String validarEnvio(List<UUID> destinatarios, String mensagem) {
        if (destinatarios == null || destinatarios.isEmpty()) {
            throw new IllegalArgumentException("Selecione pelo menos um amigo.");
        }
        String texto = mensagem == null ? "" : mensagem.strip();
        if (texto.length() > 200) {
            throw new IllegalArgumentException("A mensagem deve ter até 200 caracteres.");
        }
        return texto;
    }

    public static void conferirReceitaPublica(boolean privada) {
        if (privada) {
            throw new OperacaoProibida("Receitas privadas só podem ser vistas pelo autor.");
        }
    }
}
