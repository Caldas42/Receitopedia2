package dev.pedrocaldas.receitopedia.apresentacao.pessoas;

import java.util.List;
import java.util.UUID;

import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import dev.pedrocaldas.receitopedia.aplicacao.pessoas.PessoasRepositorioAplicacao;
import dev.pedrocaldas.receitopedia.aplicacao.pessoas.PessoasServicoAplicacao;
import dev.pedrocaldas.receitopedia.dominio.pessoas.PessoasRepositorio;
import dev.pedrocaldas.receitopedia.dominio.pessoas.DadosPerfil;
import dev.pedrocaldas.receitopedia.dominio.pessoas.PessoasServico;
import dev.pedrocaldas.receitopedia.apresentacao.usuarios.UsuarioPrincipal;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.ConversaIndisponivel;

@RestController
@RequestMapping("/backend/pessoas")
class PessoasControlador {
    private final PessoasServico servico;
    private final PessoasServicoAplicacao consultas;

    PessoasControlador(PessoasServico servico, PessoasServicoAplicacao consultas) {
        this.servico = servico;
        this.consultas = consultas;
    }

    @Bean
    static PessoasServico pessoasServico(PessoasRepositorio repositorio) {
        return new PessoasServico(repositorio);
    }

    @Bean
    static PessoasServicoAplicacao pessoasServicoAplicacao(PessoasRepositorioAplicacao repositorio) {
        return new PessoasServicoAplicacao(repositorio);
    }

    @GetMapping
    PessoasServicoAplicacao.Pagina listar(@AuthenticationPrincipal UsuarioPrincipal ator, @RequestParam PessoasRepositorioAplicacao.Lista lista,
            @RequestParam(defaultValue = "") String busca, @RequestParam(defaultValue = "") String cursor) {
        return consultas.buscar(ator.id(), lista, busca, cursor);
    }

    @GetMapping("/{alvo}/seguimento")
    PessoasRepositorio.EstadoSeguimento segue(@AuthenticationPrincipal UsuarioPrincipal ator, @PathVariable UUID alvo) {
        return servico.estado(ator.id(), alvo);
    }

    @PutMapping("/{alvo}/seguimento")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void seguir(@AuthenticationPrincipal UsuarioPrincipal ator, @PathVariable UUID alvo) {
        servico.alterarSeguimento(ator.id(), alvo, true);
    }

    @DeleteMapping("/{alvo}/seguimento")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deixarDeSeguir(@AuthenticationPrincipal UsuarioPrincipal ator, @PathVariable UUID alvo) {
        servico.alterarSeguimento(ator.id(), alvo, false);
    }

    @GetMapping("/perfis")
    List<PessoasRepositorioAplicacao.IdentidadePerfil> buscarPerfis(@RequestParam(defaultValue = "") String busca) {
        return consultas.buscarPerfis(busca);
    }

    @GetMapping("/perfis/{dono}")
    PessoasRepositorioAplicacao.Perfil perfil(@AuthenticationPrincipal UsuarioPrincipal visitante, @PathVariable UUID dono) {
        return consultas.perfil(visitante == null ? null : visitante.id(), dono,
                visitante != null && visitante.administrador());
    }

    @PutMapping("/meu-perfil")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void editarPerfil(@AuthenticationPrincipal UsuarioPrincipal dono, @RequestBody DadosPerfil dados) {
        servico.editarPerfil(dono.id(), dados);
    }

    @PutMapping("/privacidade")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void privacidade(@AuthenticationPrincipal UsuarioPrincipal dono, @RequestBody Privacidade dados) {
        if (dados.privado() == null) {
            throw new IllegalArgumentException("Informe se o perfil é privado.");
        }
        servico.alterarPrivacidade(dono.id(), dados.privado());
    }

    @GetMapping("/solicitacoes")
    PessoasServicoAplicacao.Pagina solicitacoes(@AuthenticationPrincipal UsuarioPrincipal dono,
            @RequestParam(defaultValue = "") String cursor) {
        return consultas.solicitacoes(dono.id(), cursor);
    }

    @PutMapping("/solicitacoes/{solicitante}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void aceitar(@AuthenticationPrincipal UsuarioPrincipal dono, @PathVariable UUID solicitante) {
        servico.responderSolicitacao(dono.id(), solicitante, true);
    }

    @DeleteMapping("/solicitacoes/{solicitante}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void recusar(@AuthenticationPrincipal UsuarioPrincipal dono, @PathVariable UUID solicitante) {
        servico.responderSolicitacao(dono.id(), solicitante, false);
    }

    record Privacidade(Boolean privado) {}

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail invalido(IllegalArgumentException erro) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, erro.getMessage());
    }

    @ExceptionHandler(ConversaIndisponivel.class)
    ProblemDetail indisponivel() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Usuário indisponível.");
    }
}
