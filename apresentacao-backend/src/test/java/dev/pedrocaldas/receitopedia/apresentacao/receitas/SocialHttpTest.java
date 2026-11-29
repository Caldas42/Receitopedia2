package dev.pedrocaldas.receitopedia.apresentacao.receitas;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.*;
import static org.springframework.http.HttpStatus.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import dev.pedrocaldas.receitopedia.BackendAplicacao;
import dev.pedrocaldas.receitopedia.aplicacao.comunicacao.DadosChat;
import dev.pedrocaldas.receitopedia.aplicacao.eventos.Evento;
import dev.pedrocaldas.receitopedia.aplicacao.eventos.ProcessadorEvento;
import dev.pedrocaldas.receitopedia.apresentacao.ClienteReceitopedia;

@SpringBootTest(classes = BackendAplicacao.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=${SOCIAL_TEST_DB_URL:jdbc:h2:mem:social;MODE=PostgreSQL}",
                "spring.datasource.username=${SOCIAL_TEST_DB_USER:sa}",
                "spring.datasource.password=${SOCIAL_TEST_DB_PASSWORD:}"
        })
class SocialHttpTest {
    private static final String SOCIAL = "/backend/social";
    private static final String RECEITAS = "/backend/receitas";
    private static final String CONVERSAS = "/backend/chat/conversas";

    @LocalServerPort
    private int porta;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate transacoes;

    @Autowired
    private List<ProcessadorEvento> processadores;

    @Test
    void compartilhaComSeguimentoMutuoEPreservaHistorico() {
        var autor = conta();
        var amiga = conta();
        var outra = conta();
        var seguidor = conta();
        amigos(autor, amiga);
        amigos(outra, autor);
        amigos(amiga, outra);
        assertThat(autor.cliente.escrever("/backend/pessoas/" + seguidor.id + "/seguimento", PUT, null)
                .getStatusCode()).isEqualTo(NO_CONTENT);
        String receita = receita(autor, true);
        String detalhe = RECEITAS + "/" + receita;
        String rota = SOCIAL + "/receitas/" + receita;
        assertThat(seguidor.cliente.ler(detalhe).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(autor.cliente.escrever(rota + "/compartilhamentos", POST,
                Map.of("destinatarios", List.of(amiga.id))).getStatusCode()).isEqualTo(FORBIDDEN);
        receita = receita(autor, false);
        detalhe = RECEITAS + "/" + receita;
        rota = SOCIAL + "/receitas/" + receita;

        var dadosEnvio = Map.of("id", UUID.randomUUID(), "destinatarios",
                List.of(amiga.id, outra.id, seguidor.id, autor.id, UUID.randomUUID()), "mensagem", "Vamos cozinhar?");
        var envio = autor.cliente.escrever(rota + "/compartilhamentos", POST, dadosEnvio);
        assertThat(envio.getStatusCode()).isEqualTo(OK);
        assertThat(envio.getBody()).hasSize(5);
        assertThat(envio.getBody().get(0).path("erro").isNull()).isTrue();
        assertThat(envio.getBody().get(1).path("erro").isNull()).isTrue();
        for (int i = 2; i < 5; i++) {
            assertThat(envio.getBody().get(i).path("erro").isTextual()).isTrue();
        }
        assertThat(autor.cliente.escrever(rota + "/compartilhamentos", POST, dadosEnvio).getBody())
                .isEqualTo(envio.getBody());
        var duplicado = autor.cliente.escrever(rota + "/compartilhamentos", POST, Map.of("destinatarios", List.of(amiga.id)));
        assertThat(duplicado.getBody().get(0).path("erro").asText()).contains("já foi compartilhada");
        assertThat(amiga.cliente.ler(detalhe).getStatusCode()).isEqualTo(OK);

        String conversa = autor.cliente.ler(CONVERSAS).getBody().valueStream()
                .filter(item -> item.path("outroId").asText().equals(amiga.id))
                .findFirst().orElseThrow().path("id").asText();
        String dm = CONVERSAS + "/" + conversa + "/mensagens";
        var enviado = autor.cliente.ler(dm).getBody().get(0);
        String id = enviado.path("id").asText();
        assertThat(enviado.path("compartilhamento").path("receitaId").asText()).isEqualTo(receita);
        assertThat(enviado.path("texto").asText()).isEqualTo("Vamos cozinhar?");
        assertThat(autor.cliente.ler(dm).getBody()).hasSize(1);
        assertThat(amiga.cliente.ler(dm).getBody()).isEmpty();
        assertThat(jdbc.queryForObject("select count(*) from evento_outbox where tipo = ? and referencia = ?",
                Integer.class, DadosChat.ENVIADA, UUID.fromString(id))).isEqualTo(1);
        var evento = jdbc.queryForObject("""
                select id, tipo, agregado, referencia from evento_outbox where tipo = ? and referencia = ?
                """, (rs, i) -> new Evento(rs.getObject(1, UUID.class), rs.getString(2),
                rs.getObject(3, UUID.class), rs.getObject(4, UUID.class)), DadosChat.ENVIADA, UUID.fromString(id));
        transacoes.executeWithoutResult(status -> processadores.stream().filter(p -> p.atende(evento.tipo()))
                .findFirst().orElseThrow().processar(evento));
        assertThat(amiga.cliente.ler(dm).getBody().get(0).path("compartilhamento").path("visto").asBoolean()).isFalse();
        String operacao = SOCIAL + "/compartilhamentos/" + id;
        assertThat(amiga.cliente.escrever(operacao + "/VER", PUT, null).getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(autor.cliente.ler(dm).getBody().get(0).path("compartilhamento").path("visto").asBoolean()).isTrue();
        String mensagem = dm + "/" + id;
        long versao = enviado.path("versao").asLong();
        assertThat(amiga.cliente.escrever(mensagem, PUT, Map.of("versao", versao, "texto", "Outro texto"))
                .getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(amiga.cliente.escrever(mensagem + "?versao=" + versao, DELETE, null)
                .getStatusCode()).isEqualTo(FORBIDDEN);

        var editada = autor.cliente.escrever(mensagem, PUT, Map.of("versao", versao, "texto", "Vamos amanhã?"));
        assertThat(editada.getStatusCode()).isEqualTo(OK);
        assertThat(editada.getBody().path("editada").asBoolean()).isTrue();
        assertThat(amiga.cliente.ler(dm).getBody().get(0).path("texto").asText()).isEqualTo("Vamos amanhã?");
        assertThat(amiga.cliente.ler(dm).getBody().get(0).path("compartilhamento").path("receitaId").asText()).isEqualTo(receita);
        assertThat(autor.cliente.escrever(mensagem + "?versao=" + versao, DELETE, null)
                .getStatusCode()).isEqualTo(CONFLICT);
        var apagada = autor.cliente.escrever(mensagem + "?versao=" + editada.getBody().path("versao").asLong(), DELETE, null);
        assertThat(apagada.getStatusCode()).isEqualTo(OK);
        var historico = amiga.cliente.ler(dm).getBody();
        assertThat(historico.get(0).path("apagada").asBoolean()).isTrue();
        assertThat(historico.get(0).path("texto").asText()).isEmpty();
        assertThat(historico.get(0).path("compartilhamento").isNull()).isTrue();
        assertThat(amiga.cliente.escrever(operacao + "/VER", PUT, null).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(amiga.cliente.ler(detalhe).getStatusCode()).isEqualTo(OK);
        assertThat(autor.cliente.escrever(rota + "/compartilhamentos", POST, dadosEnvio).getBody())
                .isEqualTo(envio.getBody());
        assertThat(autor.cliente.ler(dm).getBody()).hasSize(1);

        assertThat(autor.cliente.escrever(rota + "/compartilhamentos", POST, Map.of("destinatarios", List.of(amiga.id)))
                .getBody().get(0).path("erro").isNull()).isTrue();
        var nova = autor.cliente.ler(dm).getBody().get(0);
        String novoId = nova.path("id").asText();
        String novoCaminho = dm + "/" + novoId;
        assertThat(autor.cliente.escrever(novoCaminho, PUT, Map.of("versao", nova.path("versao").asLong(), "texto", "Oi"))
                .getStatusCode()).isEqualTo(FORBIDDEN);
        jdbc.update("update chat_mensagem set enviada_em = ? where id = ?",
                OffsetDateTime.now().minusMinutes(16), UUID.fromString(novoId));
        assertThat(autor.cliente.escrever(novoCaminho + "?versao=" + nova.path("versao").asLong(), DELETE, null)
                .getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(amiga.cliente.escrever("/backend/pessoas/" + autor.id + "/seguimento", DELETE, null)
                .getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(amiga.cliente.ler(dm).getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(autor.cliente.escrever(rota + "/compartilhamentos", POST,
                Map.of("destinatarios", List.of(amiga.id))).getBody().get(0).path("erro").isTextual()).isTrue();
        seguir(amiga, autor);
        assertThat(autor.cliente.ler(dm).getBody()).hasSize(2);

        String bloqueio = "/backend/chat/bloqueios/" + autor.id;
        assertThat(amiga.cliente.escrever(bloqueio, PUT, null).getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(autor.cliente.escrever(rota + "/compartilhamentos", POST,
                Map.of("destinatarios", List.of(amiga.id))).getBody().get(0).path("erro").asText())
                .contains("bloqueado");
    }

    @Test
    void listaSomenteReceitasRecebidasEmOrdemDecrescenteDentroDaDm() {
        var autor = conta();
        var destinataria = conta();
        var visitante = conta();
        amigos(autor, destinataria);
        String conversa = destinataria.cliente.ler(CONVERSAS).getBody().get(0).path("id").asText();
        String rota = CONVERSAS + "/" + conversa + "/receitas-recebidas";
        String primeira = receita(autor, false);
        String segunda = receita(autor, false);
        UUID fotoPrincipal = UUID.randomUUID();
        jdbc.update("insert into receita_foto (receita_id, posicao, foto_id, tipo) values (?, 0, ?, 'PNG')",
                UUID.fromString(segunda), fotoPrincipal);
        for (String id : List.of(primeira, segunda)) {
            assertThat(autor.cliente.escrever(SOCIAL + "/receitas/" + id + "/compartilhamentos", POST,
                    Map.of("destinatarios", List.of(destinataria.id))).getBody().get(0).path("erro").isNull()).isTrue();
        }
        jdbc.update("update chat_mensagem set processada = true where conversa_id = ?", UUID.fromString(conversa));
        var recebidas = destinataria.cliente.ler(rota).getBody();
        assertThat(recebidas).extracting(item -> item.path("compartilhamento").path("receitaId").asText())
                .containsExactly(segunda, primeira);
        assertThat(recebidas.get(0).path("compartilhamento").path("fotoPrincipalId").asText())
                .isEqualTo(fotoPrincipal.toString());
        assertThat(recebidas.get(1).path("compartilhamento").path("fotoPrincipalId").isNull()).isTrue();
        assertThat(destinataria.cliente.ler(rota + "?antes=2").getBody()).hasSize(1);
        assertThat(autor.cliente.ler(rota).getBody()).isEmpty();
        assertThat(visitante.cliente.ler(rota).getStatusCode()).isEqualTo(NOT_FOUND);

        assertThat(autor.cliente.escrever(RECEITAS + "/" + segunda, PUT, Map.of(
                "titulo", "Pão caseiro", "ingredientes", List.of("Farinha"), "etapas", List.of("Assar"),
                "versao", autor.cliente.ler(RECEITAS + "/" + segunda).getBody().path("versao").asLong(), "privada", true))
                .getStatusCode()).isEqualTo(OK);
        var oculta = destinataria.cliente.ler(rota).getBody().get(0).path("compartilhamento");
        assertThat(oculta.path("titulo").isNull()).isTrue();
        assertThat(oculta.path("receitaId").isNull()).isTrue();
        assertThat(oculta.path("fotoPrincipalId").isNull()).isTrue();
        assertThat(destinataria.cliente.ler(RECEITAS + "/" + segunda).getStatusCode()).isEqualTo(NOT_FOUND);
        var removida = recebidas.get(0);
        String apagar = CONVERSAS + "/" + conversa + "/mensagens/" + removida.path("id").asText()
                + "?versao=" + removida.path("versao").asLong();
        assertThat(autor.cliente.escrever(apagar, DELETE, null).getStatusCode()).isEqualTo(OK);
        assertThat(destinataria.cliente.ler(rota).getBody()).hasSize(1);
    }

    @Test
    void comentaComRespostasCurtidasModeracaoEPaginacao() {
        var autor = conta();
        var leitora = conta();
        var outra = conta();
        String id = receita(autor, false);
        String rota = SOCIAL + "/receitas/" + id + "/comentarios";
        assertThat(leitora.cliente.escrever(rota, POST, Map.of("texto", "  ")).getStatusCode()).isEqualTo(BAD_REQUEST);
        assertThat(leitora.cliente.escrever(rota, POST, Map.of("texto", "a".repeat(501))).getStatusCode())
                .isEqualTo(BAD_REQUEST);
        String raiz = comentar(leitora, rota, Map.of("texto", "Ótima receita"));
        String resposta = comentar(autor, rota, Map.of("texto", "Obrigado!", "pai", raiz));
        assertThat(outra.cliente.escrever(rota, POST, Map.of("texto", "Outra", "pai", resposta))
                .getStatusCode()).isEqualTo(BAD_REQUEST);
        String outraRota = SOCIAL + "/receitas/" + receita(autor, false) + "/comentarios";
        assertThat(outra.cliente.escrever(outraRota, POST, Map.of("texto", "Outra", "pai", raiz))
                .getStatusCode()).isEqualTo(NOT_FOUND);
        assertThat(autor.cliente.escrever(rota + "/" + raiz, PUT, Map.of("texto", "Moderado"))
                .getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(leitora.cliente.escrever(rota + "/" + raiz, PUT, Map.of("texto", "Receita ótima!"))
                .getStatusCode()).isEqualTo(NO_CONTENT);
        String curtida = rota + "/" + raiz + "/curtida";
        assertThat(leitora.cliente.escrever(curtida, POST, null).getStatusCode()).isEqualTo(NO_CONTENT);
        var curtidoPelaAutora = leitora.cliente.ler(rota).getBody().path("topicos").get(0).path("comentario");
        assertThat(curtidoPelaAutora.path("curtidas").asInt()).isEqualTo(1);
        assertThat(curtidoPelaAutora.path("curtido").asBoolean()).isTrue();
        assertThat(leitora.cliente.escrever(curtida, POST, null).getStatusCode()).isEqualTo(NO_CONTENT);
        var semCurtida = leitora.cliente.ler(rota).getBody().path("topicos").get(0).path("comentario");
        assertThat(semCurtida.path("curtidas").asInt()).isZero();
        assertThat(semCurtida.path("curtido").asBoolean()).isFalse();
        assertThat(autor.cliente.escrever(curtida, POST, null).getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(autor.cliente.escrever(curtida, POST, null).getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(autor.cliente.escrever(curtida, POST, null).getStatusCode()).isEqualTo(NO_CONTENT);
        for (int i = 0; i < 10; i++) comentar(outra, rota, Map.of("texto", "Comentário " + i));
        var pagina = autor.cliente.ler(rota + "?ordem=CURTIDOS").getBody();
        assertThat(pagina.path("topicos")).hasSize(10);
        assertThat(pagina.path("temProxima").asBoolean()).isTrue();
        var topico = pagina.path("topicos").get(0);
        assertThat(topico.path("comentario").path("id").asText()).isEqualTo(raiz);
        assertThat(topico.path("comentario").path("curtidas").asInt()).isEqualTo(1);
        assertThat(topico.path("comentario").path("curtido").asBoolean()).isTrue();
        assertThat(topico.path("comentario").path("editadoEm").isTextual()).isTrue();
        assertThat(topico.path("respostas").get(0).path("id").asText()).isEqualTo(resposta);
        assertThat(new ClienteReceitopedia(porta).ler(rota + "?pagina=1").getBody().path("topicos")).hasSize(1);
        assertThat(outra.cliente.escrever(rota + "/" + raiz, DELETE, null).getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(autor.cliente.escrever(rota + "/" + raiz, DELETE, null).getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(jdbc.queryForObject("select count(*) from receita_comentario where id = ?", Integer.class,
                UUID.fromString(resposta))).isZero();
        assertThat(jdbc.queryForObject("select count(*) from receita_comentario_curtida where comentario_id = ?",
                Integer.class, UUID.fromString(raiz))).isZero();
    }

    @Test
    void avaliaComNotaUnicaDistribuicaoERankingPorPeriodo() {
        var autor = conta();
        var a = conta();
        var b = conta();
        var c = conta();
        String id = receita(autor, false);
        String rota = SOCIAL + "/receitas/" + id + "/avaliacoes";
        assertThat(autor.cliente.escrever(rota, PUT, Map.of("nota", 5)).getStatusCode()).isEqualTo(FORBIDDEN);
        assertThat(a.cliente.escrever(rota, PUT, Map.of("nota", 3.5)).getStatusCode()).isEqualTo(BAD_REQUEST);
        assertThat(a.cliente.escrever(rota, PUT, Map.of("nota", 0)).getStatusCode()).isEqualTo(BAD_REQUEST);
        assertThat(a.cliente.ler(rota).getBody().path("media").isNull()).isTrue();
        assertThat(a.cliente.escrever(rota, PUT, Map.of("nota", 1)).getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(a.cliente.escrever(rota, PUT, Map.of("nota", 5)).getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(b.cliente.escrever(rota, PUT, Map.of("nota", 4)).getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(c.cliente.escrever(rota, PUT, Map.of("nota", 4)).getStatusCode()).isEqualTo(NO_CONTENT);
        var resumo = a.cliente.ler(rota).getBody();
        assertThat(resumo.path("media").asDouble()).isEqualTo(4.3);
        assertThat(resumo.path("total").asInt()).isEqualTo(3);
        assertThat(resumo.path("distribuicao")).extracting(n -> n.asInt()).containsExactly(0, 0, 0, 2, 1);
        assertThat(resumo.path("minhaNota").asInt()).isEqualTo(5);
        assertThat(a.cliente.ler(SOCIAL + "/minhas-avaliacoes").getBody().get(0).path("id").asText()).isEqualTo(id);
        jdbc.update("update receita_avaliacao set avaliada_em = ? where receita_id = ? and usuario_id = ?",
                OffsetDateTime.now().minusMonths(2), UUID.fromString(id), UUID.fromString(c.id));
        assertThat(a.cliente.ler(SOCIAL + "/ranking?periodo=MES").getBody().path("receitas")).isEmpty();
        assertThat(a.cliente.ler(SOCIAL + "/ranking?periodo=ANO").getBody().path("receitas").get(0).path("id").asText())
                .isEqualTo(id);
        assertThat(a.cliente.escrever(rota, DELETE, null).getStatusCode()).isEqualTo(NO_CONTENT);
        assertThat(a.cliente.ler(rota).getBody().path("total").asInt()).isEqualTo(2);
        assertThat(a.cliente.ler(SOCIAL + "/ranking").getBody().path("receitas")).isEmpty();
    }

    private String comentar(Conta conta, String rota, Map<String, String> dados) {
        var resposta = conta.cliente.escrever(rota, POST, dados);
        assertThat(resposta.getStatusCode()).isEqualTo(CREATED);
        return resposta.getBody().path("id").asText();
    }

    private String receita(Conta conta, boolean privada) {
        var resposta = conta.cliente.escrever(RECEITAS, POST, Map.of("titulo", "Pão caseiro",
                "ingredientes", List.of("Farinha"), "etapas", List.of("Assar"), "privada", privada));
        assertThat(resposta.getStatusCode()).isEqualTo(CREATED);
        return resposta.getBody().path("id").asText();
    }

    private void amigos(Conta autor, Conta destinatario) {
        seguir(autor, destinatario);
        seguir(destinatario, autor);
    }

    private void seguir(Conta ator, Conta alvo) {
        assertThat(ator.cliente.escrever("/backend/pessoas/" + alvo.id + "/seguimento", PUT, null)
                .getStatusCode()).isEqualTo(NO_CONTENT);
    }

    private Conta conta() {
        var cliente = new ClienteReceitopedia(porta);
        cliente.criarContaESessao();
        return new Conta(cliente, cliente.ler("/backend/sessao").getBody().path("id").asText());
    }

    private record Conta(ClienteReceitopedia cliente, String id) {}
}
