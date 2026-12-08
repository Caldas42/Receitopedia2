package dev.pedrocaldas.receitopedia.apresentacao.receitas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.http.HttpStatus.*;

import java.util.Map;
import org.springframework.boot.test.web.server.LocalServerPort;
import dev.pedrocaldas.receitopedia.apresentacao.ClienteReceitopedia;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import io.cucumber.java.en.Then;

public class EdicaoPerfilPassos {
    @LocalServerPort private int porta;
    private ClienteReceitopedia dono, visitante;
    private String id;

    @Given("uma conta com perfil editável e uma visitante")
    public void contas() {
        dono = new ClienteReceitopedia(porta);
        visitante = new ClienteReceitopedia(porta);
        dono.criarContaESessao();
        visitante.criarContaESessao();
        id = dono.ler("/backend/sessao").getBody().path("id").asText();
    }

    @When("o dono salva nome de exibição e biografia")
    public void salvar() {
        assertThat(dono.escrever("/backend/pessoas/meu-perfil", PUT,
                Map.of("nomeExibicao", "Cozinheiro", "biografia", "Gosto de pão", "fotoPerfil", "")).getStatusCode()).isEqualTo(NO_CONTENT);
    }

    @Then("a visitante consulta os novos dados do perfil")
    public void consultar() {
        var perfil = visitante.ler("/backend/pessoas/perfis/" + id).getBody();
        assertThat(perfil.path("nomeExibicao").asText()).isEqualTo("Cozinheiro");
        assertThat(perfil.path("biografia").asText()).isEqualTo("Gosto de pão");
        assertThat(perfil.has("email")).isFalse();
    }

    @When("o dono torna o perfil privado")
    public void privado() {
        assertThat(dono.escrever("/backend/pessoas/privacidade", PUT, Map.of("privado", true)).getStatusCode()).isEqualTo(NO_CONTENT);
    }

    @Then("a visitante não recebe os dados complementares")
    public void oculto() {
        var perfil = visitante.ler("/backend/pessoas/perfis/" + id).getBody();
        assertThat(perfil.path("nomeExibicao").asText()).isEmpty();
        assertThat(perfil.path("biografia").asText()).isEmpty();
        assertThat(perfil.path("fotoPerfil").asText()).isEmpty();
    }

    @Then("uma biografia com mais de 500 caracteres é recusada")
    public void invalido() {
        assertThat(dono.escrever("/backend/pessoas/meu-perfil", PUT,
                Map.of("nomeExibicao", "", "biografia", "a".repeat(501), "fotoPerfil", "")).getStatusCode()).isEqualTo(BAD_REQUEST);
    }
}
