package dev.pedrocaldas.receitopedia.apresentacao.receitas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.http.HttpStatus.*;

import java.util.Map;
import java.util.UUID;
import org.springframework.boot.test.web.server.LocalServerPort;
import dev.pedrocaldas.receitopedia.apresentacao.ClienteReceitopedia;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import io.cucumber.java.en.Then;

public class EdicaoContaPassos {
    @LocalServerPort private int porta;
    private ClienteReceitopedia dono, outraSessao, visitante;
    private String nome, email, novoNome, novoEmail, id;
    private final String novaSenha = "Outra-Senha2!";

    @Given("uma conta autenticada para edição de credenciais")
    public void conta() {
        dono = new ClienteReceitopedia(porta);
        nome = dono.criarContaESessao();
        email = nome.toLowerCase(java.util.Locale.ROOT) + "@example.com";
        id = dono.ler("/backend/sessao").getBody().path("id").asText();
        novoNome = "Novo_" + UUID.randomUUID().toString().substring(0, 12);
        novoEmail = novoNome.toLowerCase(java.util.Locale.ROOT) + "@example.com";
        outraSessao = new ClienteReceitopedia(porta);
        assertThat(outraSessao.entrar(email, ClienteReceitopedia.SENHA_TESTE).getStatusCode()).isEqualTo(NO_CONTENT);
        visitante = new ClienteReceitopedia(porta);
    }

    private Map<String, String> dados(String email, String nome, String atual, String nova) {
        return Map.of("email", email, "nomeUsuario", nome, "senhaAtual", atual, "novaSenha", nova);
    }

    @When("o titular altera e-mail nome e senha da conta")
    public void alterar() {
        var conta = dono.ler("/backend/conta").getBody();
        assertThat(conta.path("email").asText()).isEqualTo(email);
        assertThat(conta.has("senhaHash")).isFalse();
        assertThat(dono.escrever("/backend/conta", PUT, dados(novoEmail, novoNome,
                ClienteReceitopedia.SENHA_TESTE, novaSenha)).getStatusCode()).isEqualTo(NO_CONTENT);
    }

    @Then("as sessões anteriores são encerradas e as novas credenciais funcionam")
    public void novasCredenciais() {
        assertThat(dono.ler("/backend/sessao").getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(outraSessao.ler("/backend/sessao").getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(dono.entrar(email, ClienteReceitopedia.SENHA_TESTE).getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(dono.entrar(novoEmail, ClienteReceitopedia.SENHA_TESTE).getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(dono.entrar(novoEmail, novaSenha).getStatusCode()).isEqualTo(NO_CONTENT);
        var sessao = dono.ler("/backend/sessao").getBody();
        assertThat(sessao.path("id").asText()).isEqualTo(id);
        assertThat(sessao.path("nomeUsuario").asText()).isEqualTo(novoNome);
    }

    @When("o titular tenta alterar a conta com senha atual incorreta")
    public void senhaIncorreta() {
        assertThat(dono.escrever("/backend/conta", PUT, dados(novoEmail, novoNome,
                "Senha-Errada2!", novaSenha)).getStatusCode()).isEqualTo(BAD_REQUEST);
    }

    @When("o titular tenta utilizar e-mail ou nome de outra conta")
    public void duplicados() {
        String outroNome = visitante.criarContaESessao();
        String outroEmail = outroNome.toLowerCase(java.util.Locale.ROOT) + "@example.com";
        assertThat(dono.escrever("/backend/conta", PUT, dados(outroEmail, novoNome,
                ClienteReceitopedia.SENHA_TESTE, "")).getStatusCode()).isEqualTo(CONFLICT);
        assertThat(dono.escrever("/backend/conta", PUT, dados(novoEmail, outroNome.toUpperCase(java.util.Locale.ROOT),
                ClienteReceitopedia.SENHA_TESTE, "")).getStatusCode()).isEqualTo(CONFLICT);
    }

    @Then("as credenciais originais permanecem inalteradas")
    public void inalteradas() {
        var conta = dono.ler("/backend/conta").getBody();
        assertThat(conta.path("email").asText()).isEqualTo(email);
        assertThat(conta.path("nomeUsuario").asText()).isEqualTo(nome);
    }

    @When("o titular altera apenas o nome de usuário")
    public void apenasNome() {
        assertThat(dono.escrever("/backend/conta", PUT, dados(email, novoNome,
                ClienteReceitopedia.SENHA_TESTE, "")).getStatusCode()).isEqualTo(NO_CONTENT);
    }

    @Then("a senha anterior continua funcionando")
    public void mesmaSenha() {
        assertThat(dono.entrar(email, ClienteReceitopedia.SENHA_TESTE).getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(dono.ler("/backend/sessao").getBody().path("nomeUsuario").asText()).isEqualTo(novoNome);
    }

    @Then("um visitante não autenticado não pode consultar nem editar a conta")
    public void visitante() {
        assertThat(visitante.ler("/backend/conta").getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(visitante.escrever("/backend/conta", PUT, dados(novoEmail, novoNome,
                ClienteReceitopedia.SENHA_TESTE, novaSenha)).getStatusCode()).isEqualTo(UNAUTHORIZED);
    }
}
