package dev.pedrocaldas.receitopedia.dominio.comunicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

public class EstadoMensagemPassos {
    private boolean processada;
    private boolean leituraPendente;
    private EstadoMensagem estado;

    @Given("uma mensagem que aguarda processamento")
    public void prepararMensagemPendente() {
        processada = false;
    }

    @Given("uma mensagem já processada")
    public void prepararMensagemProcessada() {
        processada = true;
    }

    @Given("pelo menos um destinatário ativo ainda não leu a mensagem")
    public void prepararLeituraPendente() {
        leituraPendente = true;
    }

    @Given("todos os destinatários ativos leram a mensagem")
    public void prepararLeiturasConcluidas() {
        leituraPendente = false;
    }

    @When("consultar o estado da mensagem no grupo")
    public void calcularEstado() {
        estado = EstadoMensagem.calcular(processada, leituraPendente);
    }

    @Then("o estado da mensagem é {word}")
    public void verificarEstado(String esperado) {
        assertEquals(EstadoMensagem.valueOf(esperado), estado);
    }
}
