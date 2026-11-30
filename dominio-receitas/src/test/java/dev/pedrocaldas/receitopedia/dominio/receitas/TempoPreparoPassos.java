package dev.pedrocaldas.receitopedia.dominio.receitas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.cucumber.java.ParameterType;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

public class TempoPreparoPassos {
    private Integer horas;
    private Integer minutos;
    private TempoPreparo tempo;
    private IllegalArgumentException erro;

    @ParameterType("ausente|-?\\d+")
    public Integer componenteTempo(String valor) {
        return "ausente".equals(valor) ? null : Integer.valueOf(valor);
    }

    @Given("que informei horas como {componenteTempo} e minutos como {componenteTempo}")
    public void informarHorasEMinutos(Integer horas, Integer minutos) {
        this.horas = horas;
        this.minutos = minutos;
    }

    @When("calcular o tempo de preparo")
    public void calcularTempo() {
        try {
            tempo = TempoPreparo.informado(horas, minutos);
        } catch (IllegalArgumentException falha) {
            erro = falha;
        }
    }

    @Then("a receita fica sem tempo de preparo informado")
    public void verificarTempoAusente() {
        assertNull(erro);
        assertNull(tempo);
    }

    @Then("o tempo de preparo é de {int} minutos")
    public void verificarMinutosTotais(int minutosEsperados) {
        assertNotNull(tempo);
        assertEquals(minutosEsperados, tempo.minutosTotais());
    }

    @Then("o tempo de preparo é rejeitado com {string}")
    public void verificarRejeicaoDoTempo(String mensagemEsperada) {
        assertNotNull(erro);
        assertEquals(mensagemEsperada, erro.getMessage());
    }
}
