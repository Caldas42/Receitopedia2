package dev.pedrocaldas.receitopedia.apresentacao.receitas;

import static dev.pedrocaldas.receitopedia.apresentacao.ClienteReceitopedia.SENHA_TESTE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.NO_CONTENT;
import static org.springframework.http.HttpStatus.OK;

import java.util.List;
import java.util.Map;

import org.springframework.boot.test.web.server.LocalServerPort;

import dev.pedrocaldas.receitopedia.apresentacao.ClienteReceitopedia;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

public class PerfisPassos {
    private static final String PESSOAS = "/backend/pessoas";
    private static final String RECEITAS = "/backend/receitas";
    private static final String CONVERSAS = "/backend/chat/conversas";

    @LocalServerPort
    private int porta;
    private ClienteReceitopedia dona;
    private ClienteReceitopedia visitante;
    private String donaId;
    private String visitanteId;
    private String donaNome;
    private String receitaId;
    private String dmId;

    @Dado("que uma pessoa tem perfil privado, uma receita pública e segue a visitante")
    public void prepararPerfil() {
        dona = new ClienteReceitopedia(porta);
        visitante = new ClienteReceitopedia(porta);
        donaNome = dona.criarContaESessao();
        visitante.criarContaESessao();
        donaId = id(dona);
        visitanteId = id(visitante);
        assertThat(dona.escrever(PESSOAS + "/privacidade", PUT, Map.of("privado", true)).getStatusCode())
                .isEqualTo(NO_CONTENT);
        assertThat(dona.ler("/backend/sessao").getBody().path("perfilPrivado").asBoolean()).isTrue();
        assertThat(dona.escrever(seguimento(visitanteId), PUT, null).getStatusCode()).isEqualTo(NO_CONTENT);
        var receita = dona.escrever(RECEITAS, POST, Map.of("titulo", "Pão de batata",
                "ingredientes", List.of("Batata"), "etapas", List.of("Assar")));
        assertThat(receita.getStatusCode()).isEqualTo(CREATED);
        receitaId = receita.getBody().path("id").asText();
    }

    @Quando("a visitante pede para seguir duas vezes")
    public void solicitar() {
        for (int vez = 0; vez < 2; vez++) {
            assertThat(visitante.escrever(seguimento(donaId), PUT, null).getStatusCode()).isEqualTo(NO_CONTENT);
        }
        var pedidos = dona.ler(PESSOAS + "/solicitacoes").getBody().path("pessoas");
        assertThat(pedidos).hasSize(1);
        assertThat(pedidos.get(0).path("id").asText()).isEqualTo(visitanteId);
        assertThat(visitante.ler(PESSOAS + "/solicitacoes").getBody().path("pessoas")).isEmpty();
        assertThat(visitante.ler(seguimento(donaId)).getBody().path("solicitado").asBoolean()).isTrue();
    }

    @Então("a visitante pode encontrar o nome mas continua sem acesso ao perfil, à receita e à DM")
    public void continuaBloqueado() {
        var parecido = new ClienteReceitopedia(porta);
        assertThat(parecido.cadastrar(donaId + "@example.com", "A" + donaNome, SENHA_TESTE).getStatusCode())
                .isEqualTo(CREATED);
        var encontrados = visitante.ler(PESSOAS + "/perfis?busca={nome}", donaNome).getBody();
        assertThat(encontrados).hasSize(2);
        assertThat(encontrados.get(0).path("id").asText()).isEqualTo(donaId);
        assertThat(encontrados.get(0).path("perfilPrivado").asBoolean()).isTrue();
        assertThat(visitante.ler(PESSOAS + "/perfis/" + donaId).getBody().path("visivel").asBoolean()).isFalse();
        assertThat(visitante.ler(RECEITAS + "/perfil/" + donaId).getBody()).isEmpty();
        assertThat(visitante.ler(RECEITAS + "?busca={nome}", donaNome).getBody()).isEmpty();
        assertThat(visitante.ler(RECEITAS + "/" + receitaId).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(visitante.ler(CONVERSAS).getBody()).isEmpty();
    }

    @Quando("a dona aprova a solicitação")
    public void aprovar() {
        assertThat(dona.escrever(PESSOAS + "/solicitacoes/" + visitanteId, PUT, null).getStatusCode())
                .isEqualTo(NO_CONTENT);
        assertThat(dona.ler(PESSOAS + "/solicitacoes").getBody().path("pessoas")).isEmpty();
    }

    @Então("a visitante vê o perfil e a receita e a DM fica disponível")
    public void acessoAprovado() {
        assertThat(visitante.ler(PESSOAS + "/perfis/" + donaId).getBody().path("visivel").asBoolean()).isTrue();
        assertThat(visitante.ler(RECEITAS + "/perfil/" + donaId).getBody())
                .anyMatch(receita -> receita.path("id").asText().equals(receitaId));
        assertThat(visitante.ler(RECEITAS + "?busca={nome}", donaNome).getBody())
                .anyMatch(receita -> receita.path("id").asText().equals(receitaId));
        assertThat(visitante.ler(RECEITAS + "/" + receitaId).getStatusCode()).isEqualTo(OK);
        var conversas = visitante.ler(CONVERSAS).getBody();
        assertThat(conversas).hasSize(1);
        dmId = conversas.get(0).path("id").asText();
    }

    @Quando("a visitante deixa de seguir a dona")
    public void deixarDeSeguir() {
        assertThat(visitante.escrever(seguimento(donaId), DELETE, null).getStatusCode()).isEqualTo(NO_CONTENT);
    }

    @Então("a receita e a mesma DM ficam indisponíveis até nova aprovação")
    public void retiraERecuperaAcesso() {
        assertThat(visitante.ler(RECEITAS + "/" + receitaId).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(visitante.ler(CONVERSAS + "/" + dmId + "/mensagens").getStatusCode()).isEqualTo(NOT_FOUND);
        solicitar();
        aprovar();
        assertThat(visitante.ler(CONVERSAS).getBody().get(0).path("id").asText()).isEqualTo(dmId);
    }

    private static String id(ClienteReceitopedia cliente) {
        return cliente.ler("/backend/sessao").getBody().path("id").asText();
    }

    private static String seguimento(String id) {
        return PESSOAS + "/" + id + "/seguimento";
    }
}
