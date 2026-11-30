package dev.pedrocaldas.receitopedia.dominio.comunicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.Instant;
import java.util.UUID;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

public class PermissoesMensagemPassos {
    private static final Instant ENVIO = Instant.parse("2026-01-01T12:00:00Z");

    private final UUID autor = UUID.randomUUID();
    private boolean apagada;
    private boolean bloqueada;
    private OperacaoProibida erro;

    @Given("uma conversa direta bloqueada")
    public void prepararBloqueio() {
        bloqueada = true;
    }

    @Given("uma mensagem enviada")
    public void prepararMensagemEnviada() {
        apagada = false;
    }

    @Given("uma mensagem já apagada")
    public void prepararMensagemApagada() {
        apagada = true;
    }

    @When("verificar a permissão de envio da mensagem direta")
    public void verificarPermissaoDeEnvio() {
        try {
            RegrasConversa.conferirBloqueio(bloqueada);
        } catch (OperacaoProibida falha) {
            erro = falha;
        }
    }

    @When("o autor tentar alterar a mensagem {int} segundos após o envio")
    public void verificarAlteracaoPeloAutor(int segundos) {
        verificarAlteracao(autor, segundos);
    }

    @When("outro participante tentar alterar a mensagem logo após o envio")
    public void verificarAlteracaoPorOutroParticipante() {
        verificarAlteracao(UUID.randomUUID(), 0);
    }

    @Then("a alteração da mensagem é permitida")
    public void verificarAlteracaoPermitida() {
        assertNull(erro);
    }

    @Then("a ação é proibida com {string}")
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
