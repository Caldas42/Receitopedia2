package dev.pedrocaldas.receitopedia.dominio.comunicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Instant;
import java.util.UUID;

import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

public class PermissoesMensagemPassos {
    private static final Instant ENVIO = Instant.parse("2026-01-01T12:00:00Z");

    private final UUID autor = UUID.randomUUID();
    private boolean apagada;
    private boolean bloqueada;
    private OperacaoProibida erro;

    @Dado("uma conversa direta bloqueada")
    public void prepararBloqueio() {
        bloqueada = true;
    }

    @Dado("uma mensagem enviada")
    public void prepararMensagemEnviada() {
        apagada = false;
    }

    @Dado("uma mensagem já apagada")
    public void prepararMensagemApagada() {
        apagada = true;
    }

    @Quando("verificar a permissão de envio da mensagem direta")
    public void verificarPermissaoDeEnvio() {
        try {
            RegrasConversa.conferirBloqueio(bloqueada);
        } catch (OperacaoProibida falha) {
            erro = falha;
        }
    }

    @Quando("o autor tentar alterar a mensagem {int} segundos após o envio")
    public void verificarAlteracaoPeloAutor(int segundos) {
        verificarAlteracao(autor, segundos);
    }

    @Quando("outro participante tentar alterar a mensagem logo após o envio")
    public void verificarAlteracaoPorOutroParticipante() {
        verificarAlteracao(UUID.randomUUID(), 0);
    }

    @Então("a alteração da mensagem é permitida")
    public void verificarAlteracaoPermitida() {
        assertNull(erro);
    }

    @Então("a ação é proibida com {string}")
    public void verificarAcaoProibida(String mensagemEsperada) {
        assertNotNull(erro);
        assertEquals(mensagemEsperada, erro.getMessage());
    }

    private void verificarAlteracao(UUID solicitante, int segundos) {
        try {
            RegrasConversa.conferirAlteracao(solicitante, autor, ENVIO, ENVIO.plusSeconds(segundos), apagada);
        } catch (OperacaoProibida falha) {
            erro = falha;
        }
    }
}
