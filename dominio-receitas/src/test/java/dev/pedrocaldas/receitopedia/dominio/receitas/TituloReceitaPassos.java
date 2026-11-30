package dev.pedrocaldas.receitopedia.dominio.receitas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.List;

import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

public class TituloReceitaPassos {
    private String titulo;
    private DadosReceita receita;
    private IllegalArgumentException erro;

    @Dado("uma receita com título {string}")
    public void informarTitulo(String titulo) {
        this.titulo = titulo;
    }

    @Dado("uma receita sem título")
    public void omitirTitulo() {
        titulo = null;
    }

    @Dado("uma receita com título formado apenas por espaços em branco")
    public void informarTituloEmBranco() {
        titulo = " \t ";
    }

    @Dado("uma receita com título de {int} caracteres")
    public void informarTituloComTamanho(int caracteres) {
        titulo = "a".repeat(caracteres);
    }

    @Quando("validar os dados da receita")
    public void validarReceita() {
        try {
            receita = new DadosReceita(titulo, null, List.of("Ingrediente"), List.of("Preparar"), null);
        } catch (IllegalArgumentException falha) {
            erro = falha;
        }
    }

    @Então("a receita é aceita com o título {string}")
    public void verificarTitulo(String tituloEsperado) {
        assertNotNull(receita);
        assertEquals(tituloEsperado, receita.titulo());
    }

    @Então("a receita é aceita com um título de {int} caracteres")
    public void verificarTamanhoDoTitulo(int tamanhoEsperado) {
        assertNotNull(receita);
        assertEquals(tamanhoEsperado, receita.titulo().length());
    }

    @Então("a receita é rejeitada porque o título deve ter entre 1 e 120 caracteres")
    public void verificarRejeicaoDoTitulo() {
        assertNotNull(erro);
        assertEquals("O título deve ter entre 1 e 120 caracteres.", erro.getMessage());
    }
}
