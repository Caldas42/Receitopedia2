package dev.pedrocaldas.receitopedia.dominio.comunicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

public class ConteudoMensagemPassos {
    private String texto;
    private int anexos;
    private ConteudoMensagem conteudo;
    private IllegalArgumentException erro;

    @Given("uma mensagem com o texto {string}( e sem anexos)")
    public void informarTexto(String texto) {
        this.texto = texto;
    }

    @Given("uma mensagem com {int} repetições do caractere {string} e sem anexos")
    public void informarTextoRepetido(int repeticoes, String caractere) {
        texto = caractere.repeat(repeticoes);
    }

    @Given("a mensagem tem {int} anexo(s)")
    public void informarAnexos(int anexos) {
        this.anexos = anexos;
    }

    @When("validar o conteúdo da mensagem")
    public void validarConteudo() {
        try {
            conteudo = new ConteudoMensagem(texto, anexos);
        } catch (IllegalArgumentException falha) {
            erro = falha;
        }
    }

    @Then("o conteúdo é aceito com o texto {string}")
    public void verificarTexto(String textoEsperado) {
        assertNotNull(conteudo);
        assertEquals(textoEsperado, conteudo.texto());
    }

    @Then("o conteúdo é aceito com {int} caracteres de texto")
    public void verificarTamanhoDoTexto(int tamanhoEsperado) {
        assertNotNull(conteudo);
        String textoValidado = conteudo.texto();
        assertEquals(tamanhoEsperado, textoValidado.codePointCount(0, textoValidado.length()));
    }

    @Then("o conteúdo é rejeitado com {string}")
    public void verificarRejeicaoDoConteudo(String mensagemEsperada) {
        assertNotNull(erro);
        assertEquals(mensagemEsperada, erro.getMessage());
    }
}
