package dev.pedrocaldas.receitopedia.apresentacao.receitas;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import dev.pedrocaldas.receitopedia.apresentacao.usuarios.UsuarioPrincipal;
import dev.pedrocaldas.receitopedia.dominio.receitas.ReceitaNaoEncontrada;
import dev.pedrocaldas.receitopedia.dominio.receitas.ReceitasPreparadas;

@RestController
@RequestMapping("/backend/preparadas")
class ReceitasPreparadasControlador {
    private final ReceitasPreparadas preparadas;

    ReceitasPreparadasControlador(ReceitasPreparadas preparadas) { this.preparadas = preparadas; }

    @GetMapping("/{receita}")
    ReceitasPreparadas.Resumo resumo(@AuthenticationPrincipal UsuarioPrincipal ator, @PathVariable UUID receita) {
        return preparadas.resumo(receita, ator.id());
    }

    @PutMapping("/{receita}")
    ReceitasPreparadas.Resumo alterar(@AuthenticationPrincipal UsuarioPrincipal ator, @PathVariable UUID receita, @RequestBody Marcacao dados) {
        if (dados.preparada() == null) throw new IllegalArgumentException("Informe a marcação de preparo.");
        return preparadas.alterar(receita, ator.id(), dados.preparada());
    }

    @GetMapping
    ReceitasPreparadas.Historico minhas(@AuthenticationPrincipal UsuarioPrincipal ator, @RequestParam(defaultValue = "0") int pagina) {
        return preparadas.minhas(ator.id(), pagina);
    }

    record Marcacao(Boolean preparada) {}

    @ExceptionHandler(ReceitaNaoEncontrada.class)
    ProblemDetail indisponivel() { return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Receita indisponível."); }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail invalida(IllegalArgumentException erro) { return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, erro.getMessage()); }
}
