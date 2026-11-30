package dev.pedrocaldas.receitopedia.dominio.comunicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

public class ConteudoMensagemPassos {
    private String texto;
    private int anexos;
    private ConteudoMensagem conteudo;
    private IllegalArgumentException erro;

    @Dado("uma mensagem com o texto {string}( e sem anexos)")
    public void informarTexto(String texto) {
        this.texto = texto;
    }

    @Dado("uma mensagem com {int} repetições do caractere {string} e sem anexos")
    public void informarTextoRepetido(int repeticoes, String caractere) {
        texto = caractere.repeat(repeticoes);
    }

    @Dado("a mensagem tem {int} anexo(s)")
    public void informarAnexos(int anexos) {
        this.anexos = anexos;
    }

    @Quando("validar o conteúdo da mensagem")
    public void validarConteudo() {
        try {
            conteudo = new ConteudoMensagem(texto, anexos);
        } catch (IllegalArgumentException falha) {
            erro = falha;
        }
    }

    @Então("o conteúdo é aceito com o texto {string}")
    public void verificarTexto(String textoEsperado) {
        assertNotNull(conteudo);
        assertEquals(textoEsperado, conteudo.texto());
    }

    @Então("o conteúdo é aceito com {int} caracteres de texto")
    public void verificarTamanhoDoTexto(int tamanhoEsperado) {
        assertNotNull(conteudo);
        String textoValidado = conteudo.texto();
        assertEquals(tamanhoEsperado, textoValidado.codePointCount(0, textoValidado.length()));
    }

    @Então("o conteúdo é rejeitado com {string}")
    public void verificarRejeicaoDoConteudo(String mensagemEsperada) {
        assertNotNull(erro);
        assertEquals(mensagemEsperada, erro.getMessage());
    }
}
