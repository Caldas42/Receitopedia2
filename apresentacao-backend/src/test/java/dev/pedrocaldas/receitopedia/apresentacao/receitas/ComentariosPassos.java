package dev.pedrocaldas.receitopedia.apresentacao.receitas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.NO_CONTENT;

import java.util.List;
import java.util.Map;

import org.springframework.boot.test.web.server.LocalServerPort;

import dev.pedrocaldas.receitopedia.apresentacao.ClienteReceitopedia;
import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

public class ComentariosPassos {
    @LocalServerPort
    private int porta;

    private ClienteReceitopedia autora;
    private ClienteReceitopedia leitora;
    private String rota;
    private String comentario;

    @Dado("que a autora publicou um comentário em sua receita")
    public void publicar() {
        autora = new ClienteReceitopedia(porta);
        leitora = new ClienteReceitopedia(porta);
        autora.criarContaESessao();
        leitora.criarContaESessao();
        var receita = autora.escrever("/backend/receitas", POST, Map.of(
                "titulo", "Torta de legumes", "ingredientes", List.of("Legumes"), "etapas", List.of("Assar")));
        assertThat(receita.getStatusCode()).isEqualTo(CREATED);
        rota = "/backend/social/receitas/" + receita.getBody().path("id").asText() + "/comentarios";
        var publicado = autora.escrever(rota, POST, Map.of("texto", "Use os legumes da estação."));
        assertThat(publicado.getStatusCode()).isEqualTo(CREATED);
        comentario = publicado.getBody().path("id").asText();
    }

    @Quando("a leitora responde {string} ao comentário")
    public void responder(String texto) {
        assertThat(leitora.escrever(rota, POST, Map.of("pai", comentario, "texto", texto)).getStatusCode())
                .isEqualTo(CREATED);
    }

    @Quando("a autora edita o comentário para {string} e o curte")
    public void editarECurtir(String texto) {
        assertThat(autora.escrever(rota + "/" + comentario, PUT, Map.of("texto", texto)).getStatusCode())
                .isEqualTo(NO_CONTENT);
        assertThat(autora.escrever(rota + "/" + comentario + "/curtida", POST, null).getStatusCode())
                .isEqualTo(NO_CONTENT);
    }

    @Então("a receita mostra o comentário {string} com uma curtida e a resposta {string}")
    public void conferir(String texto, String resposta) {
        var topicos = leitora.ler(rota).getBody().path("topicos");
        assertThat(topicos).hasSize(1);
        var topico = topicos.get(0);
        assertThat(topico.path("comentario").path("texto").asText()).isEqualTo(texto);
        assertThat(topico.path("comentario").path("curtidas").asInt()).isEqualTo(1);
        assertThat(topico.path("respostas")).hasSize(1);
        assertThat(topico.path("respostas").get(0).path("texto").asText()).isEqualTo(resposta);
    }
}
