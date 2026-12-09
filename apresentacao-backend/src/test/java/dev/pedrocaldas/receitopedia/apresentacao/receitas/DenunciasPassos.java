package dev.pedrocaldas.receitopedia.apresentacao.receitas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.http.HttpStatus.*;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import dev.pedrocaldas.receitopedia.apresentacao.ClienteReceitopedia;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import io.cucumber.java.en.Then;

public class DenunciasPassos {
    private static final String URL = "/backend/denuncias";
    @LocalServerPort private int porta;
    @Autowired private JdbcTemplate jdbc;
    private ClienteReceitopedia autor, visitante, admin;
    private String receita, perfil, denunciante;

    @Given("uma receita pública e duas contas para testar denúncias")
    public void preparar() {
        autor = new ClienteReceitopedia(porta);
        visitante = new ClienteReceitopedia(porta);
        autor.criarContaESessao();
        visitante.criarContaESessao();
        perfil = autor.ler("/backend/sessao").getBody().path("id").asText();
        denunciante = visitante.ler("/backend/sessao").getBody().path("id").asText();
        var resposta = autor.escrever("/backend/receitas", POST, Map.of("titulo", "Receita para denúncia",
                "descricao", "Receita de teste", "ingredientes", List.of("Farinha"), "etapas", List.of("Assar"), "privada", false));
        assertThat(resposta.getStatusCode()).isEqualTo(CREATED);
        receita = resposta.getBody().path("id").asText();
    }

    private Map<String, String> formulario(String tipo, String alvo) {
        return Map.of("tipo", tipo, "alvo", alvo, "motivo", "SPAM", "descricao", "Relato de teste");
    }

    @When("a visitante denuncia a receita e o perfil do autor")
    public void registrar() {
        assertThat(visitante.escrever(URL, POST, formulario("RECEITA", receita)).getStatusCode()).isEqualTo(CREATED);
        assertThat(visitante.escrever(URL, POST, formulario("PERFIL", perfil)).getStatusCode()).isEqualTo(CREATED);
    }

    @Then("as denúncias ficam pendentes e duplicidades são recusadas")
    public void pendentes() {
        assertThat(jdbc.queryForObject("select count(*) from denuncia where denunciante = cast(? as uuid) and estado = 'PENDENTE'", Integer.class, denunciante)).isEqualTo(2);
        assertThat(visitante.escrever(URL, POST, formulario("RECEITA", receita)).getStatusCode()).isEqualTo(CONFLICT);
        assertThat(visitante.escrever(URL, POST, formulario("PERFIL", perfil)).getStatusCode()).isEqualTo(CONFLICT);
    }

    @Then("denúncias do próprio conteúdo ou sem autenticação são recusadas")
    public void invalidas() {
        assertThat(autor.escrever(URL, POST, formulario("RECEITA", receita)).getStatusCode()).isEqualTo(BAD_REQUEST);
        assertThat(autor.escrever(URL, POST, formulario("PERFIL", perfil)).getStatusCode()).isEqualTo(BAD_REQUEST);
        assertThat(new ClienteReceitopedia(porta).escrever(URL, POST, formulario("RECEITA", receita)).getStatusCode()).isEqualTo(UNAUTHORIZED);
        assertThat(visitante.escrever(URL, POST, Map.of("tipo", "RECEITA", "alvo", receita, "motivo", "OUTROS", "descricao", "")).getStatusCode()).isEqualTo(BAD_REQUEST);
    }

    @When("o autor restringe a visibilidade de sua receita denunciável")
    public void restringir() {
        long versao = autor.ler("/backend/receitas/" + receita).getBody().path("versao").asLong();
        assertThat(autor.escrever("/backend/receitas/" + receita + "/privacidade", PUT, Map.of("versao", versao, "privada", true)).getStatusCode()).isEqualTo(OK);
    }

    @Then("a visitante não pode denunciar a receita que não pode acessar")
    public void acesso() {
        assertThat(visitante.escrever(URL, POST, formulario("RECEITA", receita)).getStatusCode()).isEqualTo(NOT_FOUND);
    }

    @Then("somente um administrador pode consultar e decidir as denúncias")
    public void moderar() {
        String id = jdbc.queryForObject("select id from denuncia where denunciante = cast(? as uuid) and tipo = 'RECEITA'", java.util.UUID.class, denunciante).toString();
        String idPerfil = jdbc.queryForObject("select id from denuncia where denunciante = cast(? as uuid) and tipo = 'PERFIL'", java.util.UUID.class, denunciante).toString();
        assertThat(visitante.ler(URL).getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(visitante.escrever(URL + "/" + id, PUT, Map.of("estado", "PROCEDENTE")).getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(new ClienteReceitopedia(porta).ler(URL).getStatusCode()).isEqualTo(UNAUTHORIZED);
        criarAdministrador();
        assertThat(admin.ler(URL).getStatusCode()).isEqualTo(OK);
        var decidida = admin.escrever(URL + "/" + id, PUT, Map.of("estado", "PROCEDENTE"));
        assertThat(decidida.getStatusCode()).isEqualTo(OK);
        assertThat(decidida.getBody().path("estado").asText()).isEqualTo("PROCEDENTE");
        assertThat(decidida.getBody().path("moderador").asText()).isEqualTo(admin.ler("/backend/sessao").getBody().path("id").asText());
        assertThat(admin.escrever(URL + "/" + idPerfil, PUT, Map.of("estado", "IMPROCEDENTE")).getStatusCode()).isEqualTo(OK);
        assertThat(admin.escrever(URL + "/" + id, PUT, Map.of("estado", "IMPROCEDENTE")).getStatusCode()).isEqualTo(CONFLICT);
        assertThat(admin.ler(URL + "?estado=PROCEDENTE").getBody()).anyMatch(d -> d.path("id").asText().equals(id));
        assertThat(admin.ler(URL + "?estado=IMPROCEDENTE").getBody()).anyMatch(d -> d.path("id").asText().equals(idPerfil));
        assertThat(autor.ler("/backend/receitas/" + receita).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(admin.ler("/backend/receitas/" + receita).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(autor.ler("/backend/receitas/minhas").getBody())
                .noneMatch(item -> item.path("id").asText().equals(receita));
        assertThat(autor.ler("/backend/pessoas/perfis/" + perfil).getStatusCode()).isEqualTo(OK);
    }

    @Then("uma denúncia improcedente preserva a receita")
    public void preservarReceita() {
        criarAdministrador();
        UUID id = jdbc.queryForObject("select id from denuncia where denunciante = cast(? as uuid) and tipo = 'RECEITA'",
                UUID.class, denunciante);
        assertThat(admin.escrever(URL + "/" + id, PUT, Map.of("estado", "IMPROCEDENTE")).getStatusCode()).isEqualTo(OK);
        assertThat(autor.ler("/backend/receitas/" + receita).getStatusCode()).isEqualTo(OK);
    }

    @When("o autor torna seu perfil privado e salva uma biografia")
    public void privatizarPerfil() {
        assertThat(autor.escrever("/backend/pessoas/meu-perfil", PUT, Map.of("biografia", "Perfil de teste")).getStatusCode())
                .isEqualTo(NO_CONTENT);
        assertThat(autor.escrever("/backend/pessoas/privacidade", PUT, Map.of("privado", true)).getStatusCode())
                .isEqualTo(NO_CONTENT);
    }

    @Then("o administrador pode consultar o perfil e a receita privada sem poder editá-los")
    public void consultarComoAdmin() {
        criarAdministrador();
        String detalhe = "/backend/receitas/" + receita;
        String urlPerfil = "/backend/pessoas/perfis/" + perfil;
        assertThat(visitante.ler(detalhe).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(visitante.ler(urlPerfil).getBody().path("biografia").asText()).isEmpty();
        assertThat(admin.ler(urlPerfil).getBody().path("biografia").asText()).isEqualTo("Perfil de teste");
        var visivel = admin.ler(detalhe);
        assertThat(visivel.getStatusCode()).isEqualTo(OK);
        assertThat(visivel.getHeaders().getFirst("X-Acesso-Moderacao")).isEqualTo("true");
        assertThat(admin.ler("/backend/receitas/perfil/" + perfil).getBody())
                .anyMatch(item -> item.path("id").asText().equals(receita));
        assertThat(admin.ler("/backend/receitas?busca={termo}", "Receita para denúncia").getBody())
                .anyMatch(item -> item.path("id").asText().equals(receita));
        long versao = visivel.getBody().path("versao").asLong();
        assertThat(admin.escrever(detalhe + "/privacidade", PUT, Map.of("versao", versao, "privada", false)).getStatusCode())
                .isEqualTo(FORBIDDEN);
        assertThat(admin.escrever(detalhe + "?versao=" + versao, DELETE, null).getStatusCode()).isEqualTo(FORBIDDEN);
    }

    private void criarAdministrador() {
        admin = new ClienteReceitopedia(porta);
        String nome = admin.criarContaESessao();
        String email = (nome + "@example.com").toLowerCase(Locale.ROOT);
        jdbc.update("update usuario set papel = 'ADMIN' where email = ?", email);
        assertThat(admin.escrever("/backend/logout", POST, null).getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(admin.entrar(email, ClienteReceitopedia.SENHA_TESTE).getStatusCode()).isEqualTo(NO_CONTENT);
    }
}
