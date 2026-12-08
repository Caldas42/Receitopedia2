package dev.pedrocaldas.receitopedia.apresentacao.denuncias;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import dev.pedrocaldas.receitopedia.aplicacao.denuncias.DenunciasServico;
import dev.pedrocaldas.receitopedia.aplicacao.pessoas.PessoasServicoAplicacao;
import dev.pedrocaldas.receitopedia.apresentacao.usuarios.UsuarioPrincipal;
import dev.pedrocaldas.receitopedia.dominio.denuncias.Denuncia;
import dev.pedrocaldas.receitopedia.dominio.denuncias.DenunciaRepositorio;
import dev.pedrocaldas.receitopedia.dominio.receitas.AcessoReceitas;
import dev.pedrocaldas.receitopedia.dominio.receitas.ReceitaServico;
import dev.pedrocaldas.receitopedia.dominio.receitas.ReceitaNaoEncontrada;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.ConversaIndisponivel;

@RestController
@RequestMapping("/backend/denuncias")
class DenunciasControlador {
    private final DenunciasServico servico;

    DenunciasControlador(DenunciasServico servico) { this.servico = servico; }

    @Bean
    static DenunciasServico denunciasServico(DenunciaRepositorio repositorio, AcessoReceitas acesso,
            ReceitaServico receitas, PessoasServicoAplicacao pessoas) {
        return new DenunciasServico(repositorio, acesso, receitas, pessoas);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    void denunciar(@AuthenticationPrincipal UsuarioPrincipal ator, @RequestBody Formulario dados) {
        servico.registrar(ator.id(), dados.tipo(), dados.alvo(), dados.motivo(), dados.descricao());
    }

    @GetMapping
    List<Denuncia> listar(@AuthenticationPrincipal UsuarioPrincipal ator,
            @RequestParam(defaultValue = "PENDENTE") Denuncia.Estado estado, @RequestParam(defaultValue = "0") int pagina) {
        return servico.listar(ator.papel(), estado, pagina);
    }

    @PutMapping("/{id}")
    @Transactional
    Denuncia analisar(@AuthenticationPrincipal UsuarioPrincipal ator, @PathVariable UUID id, @RequestBody Decisao dados) {
        return servico.analisar(ator.id(), ator.papel(), id, dados.estado());
    }

    record Formulario(Denuncia.Tipo tipo, UUID alvo, Denuncia.Motivo motivo, String descricao) {}
    record Decisao(Denuncia.Estado estado) {}

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail invalida(IllegalArgumentException erro) { return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, erro.getMessage()); }

    @ExceptionHandler(IllegalStateException.class)
    ProblemDetail conflito(IllegalStateException erro) { return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, erro.getMessage()); }

    @ExceptionHandler({ReceitaNaoEncontrada.class, ConversaIndisponivel.class, NoSuchElementException.class})
    ProblemDetail indisponivel() { return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Conteúdo ou denúncia indisponível."); }

    @ExceptionHandler(SecurityException.class)
    ProblemDetail proibido() { return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "Acesso negado."); }
}
