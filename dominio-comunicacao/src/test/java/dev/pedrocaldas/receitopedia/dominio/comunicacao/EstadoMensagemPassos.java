package dev.pedrocaldas.receitopedia.dominio.comunicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

public class EstadoMensagemPassos {
    private boolean processada;
    private boolean leituraPendente;
    private EstadoMensagem estado;

    @Dado("uma mensagem que aguarda processamento")
    public void prepararMensagemPendente() {
        processada = false;
    }

    @Dado("uma mensagem já processada")
    public void prepararMensagemProcessada() {
        processada = true;
    }

    @Dado("pelo menos um destinatário ativo ainda não leu a mensagem")
    public void prepararLeituraPendente() {
        leituraPendente = true;
    }

    @Dado("todos os destinatários ativos leram a mensagem")
    public void prepararLeiturasConcluidas() {
        leituraPendente = false;
    }

    @Quando("consultar o estado da mensagem no grupo")
    public void calcularEstado() {
        estado = EstadoMensagem.calcular(processada, leituraPendente);
    }

    @Então("o estado da mensagem é {word}")
    public void verificarEstado(String esperado) {
        assertEquals(EstadoMensagem.valueOf(esperado), estado);
    }
}
