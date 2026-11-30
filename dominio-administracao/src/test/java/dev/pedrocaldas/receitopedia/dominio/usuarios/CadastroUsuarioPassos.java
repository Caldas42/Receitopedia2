package dev.pedrocaldas.receitopedia.dominio.usuarios;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.Map;
import java.util.Set;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

public class CadastroUsuarioPassos {
    private String email;
    private String nome;
    private String senha;
    private DadosCadastro dados;
    private CadastroInvalido erro;

    @Given("um cadastro com e-mail {string}, nome {string} e senha {string}")
    public void informarCadastro(String email, String nome, String senha) {
        this.email = email;
        this.nome = nome;
        this.senha = senha;
    }

    @Given("um cadastro com uma senha (válida )de {int} bytes em UTF-8")
    public void informarSenhaEmBytes(int bytes) {
        String senhaEmUtf8 = "Aa1!" + "é".repeat((bytes - 4) / 2) + "a".repeat((bytes - 4) % 2);
        informarCadastro("a@example.com", "nome", senhaEmUtf8);
    }

    @When("validar os dados do cadastro")
    public void validarCadastro() {
        try {
            dados = new DadosCadastro(email, nome, senha);
        } catch (CadastroInvalido falha) {
            erro = falha;
        }
    }

    @Then("os dados do cadastro são aceitos")
    public void verificarCadastroAceito() {
        assertNull(erro);
        assertNotNull(dados);
    }

    @Then("o cadastro contém o e-mail {string} e o nome {string}")
    public void verificarIdentificadores(String emailEsperado, String nomeEsperado) {
        verificarCadastroAceito();
        assertEquals(emailEsperado, dados.email());
        assertEquals(nomeEsperado, dados.nomeUsuario());
    }

    @Then("a chave do nome para comparação é {string}")
    public void verificarChave(String chaveEsperada) {
        assertEquals(chaveEsperada, Usuario.novo(dados.email(), dados.nomeUsuario(), "hash").nomeChave());
    }

    @Then("a senha permanece exatamente {string}")
    public void verificarSenha(String senhaEsperada) {
        assertEquals(senhaEsperada, dados.senha());
    }

    @Then("o cadastro indica erros nos campos:")
    public void verificarCamposInvalidos(List<String> campos) {
        assertNotNull(erro);
        assertEquals(Set.copyOf(campos), erro.erros().keySet());
    }

    @Then("a senha é rejeitada por faltar um tipo de caractere obrigatório")
    public void verificarTiposDaSenha() {
        assertNotNull(erro);
        assertEquals(Map.of("senha", "Inclua uma letra maiúscula, uma minúscula, um número e um caractere especial."),
                erro.erros());
    }

    @Then("a senha é rejeitada por exceder o limite em bytes")
    public void verificarLimiteDaSenha() {
        assertNotNull(erro);
        assertEquals(Map.of("senha", "Use no mínimo 8 caracteres e no máximo 72 bytes em UTF-8."), erro.erros());
    }
}
