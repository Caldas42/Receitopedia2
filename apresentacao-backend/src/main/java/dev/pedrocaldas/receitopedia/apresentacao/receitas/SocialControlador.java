package dev.pedrocaldas.receitopedia.apresentacao.receitas;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import dev.pedrocaldas.receitopedia.aplicacao.receitas.ReceitaNaoEncontrada;
import dev.pedrocaldas.receitopedia.apresentacao.usuarios.UsuarioPrincipal;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.ConflitoMensagem;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.ConversaIndisponivel;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.OperacaoProibida;
import dev.pedrocaldas.receitopedia.aplicacao.comunicacao.Compartilhamentos;
import dev.pedrocaldas.receitopedia.aplicacao.pessoas.Amizades;
import dev.pedrocaldas.receitopedia.aplicacao.receitas.Avaliacoes;
import dev.pedrocaldas.receitopedia.aplicacao.receitas.Comentarios;

@RestController
@RequestMapping("/backend/social")
class SocialControlador {
    private final Amizades amizades;
    private final Compartilhamentos compartilhamentos;
    private final Comentarios comentarios;
    private final Avaliacoes avaliacoes;

    SocialControlador(Amizades amizades, Compartilhamentos compartilhamentos,
            Comentarios comentarios, Avaliacoes avaliacoes) {
        this.amizades = amizades;
        this.compartilhamentos = compartilhamentos;
        this.comentarios = comentarios;
        this.avaliacoes = avaliacoes;
    }

    @GetMapping("/amizades")
    List<Amizades.Vinculo> amizades(@AuthenticationPrincipal UsuarioPrincipal ator) {
        return amizades.listar(ator.id());
    }

    @PutMapping("/amizades/{alvo}/{acao}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void amizade(@AuthenticationPrincipal UsuarioPrincipal ator, @PathVariable UUID alvo,
            @PathVariable Amizades.Acao acao) {
        amizades.alterar(ator.id(), alvo, acao);
    }

    record Envio(List<UUID> destinatarios, String mensagem) {}

    @PostMapping("/receitas/{receita}/compartilhamentos")
    List<Compartilhamentos.Resultado> enviar(@AuthenticationPrincipal UsuarioPrincipal ator,
            @PathVariable UUID receita, @RequestBody Envio envio) {
        return compartilhamentos.enviar(receita, ator.id(), envio.destinatarios(), envio.mensagem());
    }

    @PutMapping("/compartilhamentos/{id}/{acao}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void compartilhamento(@AuthenticationPrincipal UsuarioPrincipal ator, @PathVariable UUID id,
            @PathVariable Compartilhamentos.Acao acao) {
        compartilhamentos.alterar(ator.id(), id, acao);
    }

    @GetMapping("/receitas/{receita}/comentarios")
    Comentarios.Pagina comentarios(@AuthenticationPrincipal UsuarioPrincipal ator, @PathVariable UUID receita,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "RECENTES") Comentarios.Ordem ordem) {
        return comentarios.listar(receita, id(ator), pagina, ordem);
    }

    record Texto(UUID pai, String texto) {}

    @PostMapping("/receitas/{receita}/comentarios")
    @ResponseStatus(HttpStatus.CREATED)
    Map<String, UUID> comentar(@AuthenticationPrincipal UsuarioPrincipal ator, @PathVariable UUID receita,
            @RequestBody Texto dados) {
        return Map.of("id", comentarios.criar(receita, ator.id(), dados.pai(), dados.texto()));
    }

    @PutMapping("/receitas/{receita}/comentarios/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void editar(@AuthenticationPrincipal UsuarioPrincipal ator, @PathVariable UUID receita, @PathVariable UUID id,
            @RequestBody Texto dados) {
        comentarios.editar(receita, ator.id(), id, dados.texto());
    }

    @DeleteMapping("/receitas/{receita}/comentarios/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluir(@AuthenticationPrincipal UsuarioPrincipal ator, @PathVariable UUID receita, @PathVariable UUID id) {
        comentarios.excluir(receita, ator.id(), id);
    }

    @PostMapping("/receitas/{receita}/comentarios/{id}/curtida")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void curtir(@AuthenticationPrincipal UsuarioPrincipal ator, @PathVariable UUID receita, @PathVariable UUID id) {
        comentarios.curtir(receita, ator.id(), id);
    }

    @GetMapping("/receitas/{receita}/avaliacoes")
    Avaliacoes.Resumo resumo(@AuthenticationPrincipal UsuarioPrincipal ator, @PathVariable UUID receita) {
        return avaliacoes.resumo(receita, id(ator));
    }

    @PutMapping("/receitas/{receita}/avaliacoes")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void avaliar(@AuthenticationPrincipal UsuarioPrincipal ator, @PathVariable UUID receita, @RequestBody JsonNode dados) {
        var nota = dados.path("nota");
        if (!nota.isIntegralNumber() || !nota.canConvertToInt()) {
            throw new IllegalArgumentException("A nota deve ser um número inteiro entre 1 e 5.");
        }
        avaliacoes.avaliar(receita, ator.id(), nota.intValue());
    }

    @DeleteMapping("/receitas/{receita}/avaliacoes")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removerNota(@AuthenticationPrincipal UsuarioPrincipal ator, @PathVariable UUID receita) {
        avaliacoes.remover(receita, ator.id());
    }

    @GetMapping("/ranking")
    Avaliacoes.Ranking ranking(@RequestParam(defaultValue = "TODO") Avaliacoes.Periodo periodo,
            @RequestParam(defaultValue = "0") int pagina) {
        return avaliacoes.ranking(periodo, pagina);
    }

    @GetMapping("/minhas-avaliacoes")
    List<Avaliacoes.Avaliacao> minhas(@AuthenticationPrincipal UsuarioPrincipal ator) {
        return avaliacoes.minhas(ator.id());
    }

    private static UUID id(UsuarioPrincipal ator) {
        return ator == null ? null : ator.id();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail invalido(IllegalArgumentException erro) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, erro.getMessage());
    }

    @ExceptionHandler(OperacaoProibida.class)
    ProblemDetail proibido(OperacaoProibida erro) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, erro.getMessage());
    }

    @ExceptionHandler(ConflitoMensagem.class)
    ProblemDetail conflito(ConflitoMensagem erro) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, erro.getMessage());
    }

    @ExceptionHandler({ConversaIndisponivel.class, ReceitaNaoEncontrada.class})
    ProblemDetail indisponivel() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Recurso indisponível.");
    }
}
