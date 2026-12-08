package dev.pedrocaldas.receitopedia.apresentacao.receitas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.*;
import static org.springframework.http.HttpStatus.*;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import dev.pedrocaldas.receitopedia.apresentacao.ClienteReceitopedia;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import io.cucumber.java.en.Then;

public class ReceitasPreparadasPassos {
    private static final String URL = "/backend/preparadas";
    @LocalServerPort private int porta;
    @Autowired private JdbcTemplate jdbc;
    private ClienteReceitopedia autor, visitante;
    private String receita;

    @Given("duas contas e uma receita pública para registrar preparos")
    public void preparar() {
        autor = new ClienteReceitopedia(porta);
        visitante = new ClienteReceitopedia(porta);
        autor.criarContaESessao();
        visitante.criarContaESessao();
        var resposta = autor.escrever("/backend/receitas", POST, Map.of("titulo", "Receita preparada de teste",
                "descricao", "Receita de teste", "ingredientes", List.of("Farinha"), "etapas", List.of("Assar"), "privada", false));
        assertThat(resposta.getStatusCode()).isEqualTo(CREATED);
        receita = resposta.getBody().path("id").asText();
    }

    private String caminho() { return URL + "/" + receita; }

    @When("a visitante marca a receita como preparada")
    public void marcar() {
        var resposta = visitante.escrever(caminho(), PUT, Map.of("preparada", true));
        assertThat(resposta.getStatusCode()).isEqualTo(OK);
        assertThat(resposta.getBody().path("preparada").asBoolean()).isTrue();
        assertThat(resposta.getBody().path("total").asLong()).isEqualTo(1);
    }

    @Then("o preparo aparece uma única vez no histórico pessoal e pode ser desfeito")
    public void historico() {
        var lista = visitante.ler(URL);
        assertThat(lista.getStatusCode()).isEqualTo(OK);
        var item = lista.getBody().path("receitas").get(0);
        assertThat(item.path("id").asText()).isEqualTo(receita);
        assertThat(item.path("titulo").asText()).isEqualTo("Receita preparada de teste");
        String data = item.path("data").asText();
        assertThat(data).isNotBlank();
        marcar();
        var repetida = visitante.ler(URL).getBody().path("receitas");
        assertThat(repetida.size()).isEqualTo(1);
        assertThat(repetida.get(0).path("data").asText()).isEqualTo(data);
        assertThat(autor.ler(URL).getBody().path("receitas").size()).isZero();
        assertThat(autor.ler(caminho()).getBody().path("total").asLong()).isEqualTo(1);
        assertThat(autor.ler(caminho()).getBody().path("preparada").asBoolean()).isFalse();
        for (int i = 0; i < 2; i++) {
            var resposta = visitante.escrever(caminho(), PUT, Map.of("preparada", false));
            assertThat(resposta.getStatusCode()).isEqualTo(OK);
            assertThat(resposta.getBody().path("preparada").asBoolean()).isFalse();
            assertThat(resposta.getBody().path("total").asLong()).isZero();
        }
        assertThat(visitante.ler(URL).getBody().path("receitas").size()).isZero();
    }

    @Then("o histórico e as marcações exigem autenticação")
    public void autenticacao() {
        var anonimo = new ClienteReceitopedia(porta);
        assertThat(anonimo.ler(URL).getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(anonimo.ler(caminho()).getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(anonimo.escrever(caminho(), PUT, Map.of("preparada", true)).getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(visitante.escrever(caminho(), PUT, Map.of()).getStatusCode()).isEqualTo(BAD_REQUEST);
        assertThat(visitante.ler(URL + "?pagina=-1").getStatusCode()).isEqualTo(BAD_REQUEST);
    }

    private void privacidade(boolean privada) {
        long versao = autor.ler("/backend/receitas/" + receita).getBody().path("versao").asLong();
        assertThat(autor.escrever("/backend/receitas/" + receita + "/privacidade", PUT,
                Map.of("versao", versao, "privada", privada)).getStatusCode()).isEqualTo(OK);
    }

    @Then("receitas inacessíveis deixam de aparecer no histórico até recuperarem a visibilidade")
    public void visibilidade() {
        privacidade(true);
        assertThat(visitante.ler(caminho()).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(visitante.escrever(caminho(), PUT, Map.of("preparada", true)).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(visitante.ler(URL).getBody().path("receitas").size()).isZero();
        privacidade(false);
        assertThat(visitante.ler(URL).getBody().path("receitas").size()).isEqualTo(1);
        assertThat(autor.escrever("/backend/pessoas/privacidade", PUT, Map.of("privado", true)).getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(visitante.ler(URL).getBody().path("receitas").size()).isZero();
        assertThat(visitante.ler(caminho()).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(autor.escrever("/backend/pessoas/privacidade", PUT, Map.of("privado", false)).getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(visitante.ler(URL).getBody().path("receitas").size()).isEqualTo(1);
    }

    @Then("o contador respeita a privacidade de quem preparou a receita")
    public void contador() {
        assertThat(visitante.escrever("/backend/pessoas/privacidade", PUT, Map.of("privado", true)).getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(autor.ler(caminho()).getBody().path("total").asLong()).isZero();
        assertThat(visitante.ler(caminho()).getBody().path("total").asLong()).isEqualTo(1);
    }

    @Then("a remoção da receita exclui seus registros de preparo")
    public void remover() {
        long versao = autor.ler("/backend/receitas/" + receita).getBody().path("versao").asLong();
        assertThat(autor.escrever("/backend/receitas/" + receita + "?versao=" + versao, DELETE, null).getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(visitante.ler(URL).getBody().path("receitas").size()).isZero();
        assertThat(visitante.ler(caminho()).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(jdbc.queryForObject("select count(*) from receita_preparada where receita_id = cast(? as uuid)", Long.class, receita)).isZero();
    }
}
