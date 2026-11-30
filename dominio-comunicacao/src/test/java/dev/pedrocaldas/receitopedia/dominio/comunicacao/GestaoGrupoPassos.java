package dev.pedrocaldas.receitopedia.dominio.comunicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

public class GestaoGrupoPassos {
    private int participantes;
    private int administradores;
    private boolean solicitanteAdmin;
    private RuntimeException erro;

    @Given("um grupo com {int} participantes")
    public void informarParticipantes(int participantes) {
        this.participantes = participantes;
    }

    @Given("que o grupo tem {int} administrador(es)")
    public void informarAdministradores(int administradores) {
        this.administradores = administradores;
    }

    @Given("que o solicitante é um membro comum do grupo")
    public void prepararMembroComum() {
        solicitanteAdmin = false;
    }

    @When("tentar adicionar mais uma pessoa")
    public void verificarCapacidade() {
        verificarRegra(() -> RegrasConversa.conferirCapacidade(participantes + 1));
    }

    @When("verificar a permissão para gerenciar o grupo")
    public void verificarPermissaoDoGrupo() {
        verificarRegra(() -> RegrasConversa.exigirAdmin(solicitanteAdmin));
    }

    @When("um administrador tentar sair do grupo")
    public void verificarSaidaDoAdministrador() {
        verificarRegra(() -> RegrasConversa.manterAdmin(true, administradores));
    }

    @Then("a entrada no grupo é permitida")
    @Then("a saída do administrador é permitida")
    public void verificarOperacaoPermitida() {
        assertNull(erro);
    }

    @Then("a entrada é recusada pelo limite de participantes")
    public void verificarGrupoCheio() {
        var conflito = assertInstanceOf(ConflitoMensagem.class, erro);
        assertEquals("O grupo já atingiu o limite de 256 participantes.", conflito.getMessage());
    }

    @Then("a gestão é proibida por falta de permissão de administrador")
    public void verificarGestaoProibida() {
        var proibicao = assertInstanceOf(OperacaoProibida.class, erro);
        assertEquals("Somente administradores do grupo podem fazer esta alteração.", proibicao.getMessage());
    }

    @Then("a saída é recusada porque o grupo ficaria sem administrador")
    public void verificarUltimoAdministrador() {
        var conflito = assertInstanceOf(ConflitoMensagem.class, erro);
        assertEquals("Promova outro administrador antes de remover o último.", conflito.getMessage());
    }

    private void verificarRegra(Runnable regra) {
        try {
            regra.run();
        } catch (ConflitoMensagem | OperacaoProibida falha) {
            erro = falha;
        }
    }
}
