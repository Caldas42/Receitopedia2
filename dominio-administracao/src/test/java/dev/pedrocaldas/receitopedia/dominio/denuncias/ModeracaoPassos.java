package dev.pedrocaldas.receitopedia.dominio.denuncias;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

public class ModeracaoPassos {
    private final UUID moderador = UUID.randomUUID();
    private Denuncia denuncia;

    @Given("uma denúncia pendente do tipo {string}")
    public void preparar(String tipo) {
        denuncia = Denuncia.nova(UUID.randomUUID(), Denuncia.Tipo.valueOf(tipo), UUID.randomUUID(),
                "Alvo da denúncia", Denuncia.Motivo.SPAM, "");
    }

    @When("o moderador decide {string}")
    public void decidir(String estado) {
        denuncia = denuncia.analisar(moderador, Denuncia.Estado.valueOf(estado));
    }

    @Then("a decisão {string} exige a exclusão da receita")
    public void conferirRemocao(String resultado) {
        assertEquals("sim".equals(resultado), denuncia.exigeRemocaoReceita());
    }

    @Then("uma nova decisão sobre a mesma denúncia é recusada")
    public void recusarNovaDecisao() {
        assertThrows(IllegalStateException.class, () -> denuncia.analisar(moderador, Denuncia.Estado.IMPROCEDENTE));
    }
}
