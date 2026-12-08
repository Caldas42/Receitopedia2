package dev.pedrocaldas.receitopedia.apresentacao.receitas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.http.HttpStatus.*;

import java.util.List;
import java.util.Map;
import org.springframework.boot.test.web.server.LocalServerPort;
import dev.pedrocaldas.receitopedia.apresentacao.ClienteReceitopedia;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import io.cucumber.java.en.Then;

public class PrivacidadeReceitaPassos {
    @LocalServerPort private int porta;
    private ClienteReceitopedia dono, visitante, anonimo;
    private String caminho, id, donoId, nome;
    private long versao, inicial;

    @Given("um autor com receita pública e uma visitante autenticada")
    public void preparar() {
        dono = new ClienteReceitopedia(porta);
        visitante = new ClienteReceitopedia(porta);
        anonimo = new ClienteReceitopedia(porta);
        nome = dono.criarContaESessao();
        visitante.criarContaESessao();
        donoId = dono.ler("/backend/sessao").getBody().path("id").asText();
        var criada = dono.escrever("/backend/receitas", POST, Map.of("titulo", "Pão caseiro",
                "descricao", "Receita de teste", "ingredientes", List.of("Farinha"), "etapas", List.of("Assar"), "privada", false));
        assertThat(criada.getStatusCode()).isEqualTo(CREATED);
        id = criada.getBody().path("id").asText();
        caminho = "/backend/receitas/" + id;
        versao = inicial = criada.getBody().path("versao").asLong();
        assertThat(visitante.ler(caminho).getStatusCode()).isEqualTo(OK);
    }

    @When("o autor torna a receita privada pelo controle de privacidade")
    public void tornarPrivada() { alterar(true); }

    @When("o autor volta a tornar a receita pública pelo controle de privacidade")
    public void tornarPublica() { alterar(false); }

    private void alterar(boolean privada) {
        var resposta = dono.escrever(caminho + "/privacidade", PUT, Map.of("versao", versao, "privada", privada));
        assertThat(resposta.getStatusCode()).isEqualTo(OK);
        versao = resposta.getBody().path("versao").asLong();
        assertThat(resposta.getBody().path("dados").path("privada").asBoolean()).isEqualTo(privada);
    }

    @Then("a receita privada fica acessível apenas ao autor")
    public void acessoPrivado() {
        assertThat(visitante.ler(caminho).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(anonimo.ler(caminho).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(dono.ler(caminho).getStatusCode()).isEqualTo(OK);
        assertThat(visitante.ler("/backend/receitas?busca={nome}", nome).getBody()).isEmpty();
        assertThat(dono.ler("/backend/receitas/minhas").getBody()).anyMatch(r -> r.path("id").asText().equals(id) && r.path("privada").asBoolean());
    }

    @Then("a receita pública volta a ser visível sem perder seus dados")
    public void acessoPublico() {
        var resposta = visitante.ler(caminho);
        assertThat(resposta.getStatusCode()).isEqualTo(OK);
        var dados = resposta.getBody().path("dados");
        assertThat(dados.path("titulo").asText()).isEqualTo("Pão caseiro");
        assertThat(dados.path("descricao").asText()).isEqualTo("Receita de teste");
        assertThat(dados.path("ingredientes").get(0).asText()).isEqualTo("Farinha");
        assertThat(dados.path("etapas").get(0).asText()).isEqualTo("Assar");
        assertThat(anonimo.ler(caminho).getStatusCode()).isEqualTo(OK);
    }

    @Then("a alteração de privacidade por terceiros é recusada")
    public void terceiros() {
        assertThat(visitante.escrever(caminho + "/privacidade", PUT, Map.of("versao", versao, "privada", true)).getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(anonimo.escrever(caminho + "/privacidade", PUT, Map.of("versao", versao, "privada", true)).getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(dono.ler(caminho).getBody().path("dados").path("privada").asBoolean()).isFalse();
    }

    @Then("a alteração com versão antiga é recusada")
    public void versaoAntiga() {
        assertThat(dono.escrever(caminho + "/privacidade", PUT, Map.of("versao", inicial, "privada", false)).getStatusCode()).isEqualTo(CONFLICT);
        assertThat(dono.ler(caminho).getBody().path("dados").path("privada").asBoolean()).isTrue();
    }

    @When("o autor torna seu perfil privado e depois público novamente")
    public void alternarPerfil() {
        assertThat(dono.escrever("/backend/pessoas/privacidade", PUT, Map.of("privado", true)).getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(visitante.ler("/backend/pessoas/perfis/" + donoId).getBody().path("visivel").asBoolean()).isFalse();
        assertThat(visitante.ler(caminho).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(dono.escrever("/backend/pessoas/privacidade", PUT, Map.of("privado", false)).getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(visitante.ler("/backend/pessoas/perfis/" + donoId).getBody().path("visivel").asBoolean()).isTrue();
    }
}
