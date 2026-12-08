package dev.pedrocaldas.receitopedia.apresentacao.usuarios;

import java.util.Map;
import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.web.bind.annotation.PutMapping;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import dev.pedrocaldas.receitopedia.aplicacao.pessoas.PessoasServicoAplicacao;
import dev.pedrocaldas.receitopedia.dominio.usuarios.CadastrarUsuario;
import dev.pedrocaldas.receitopedia.dominio.usuarios.EditarConta;
import dev.pedrocaldas.receitopedia.dominio.usuarios.CadastroDuplicado;
import dev.pedrocaldas.receitopedia.dominio.usuarios.CadastroInvalido;
import dev.pedrocaldas.receitopedia.dominio.usuarios.Papel;

@RestController
@ConditionalOnWebApplication
@RequestMapping("/backend")
class ContaControlador {
    private final CadastrarUsuario cadastro;
    private final PessoasServicoAplicacao pessoas;

    private final EditarConta editarConta;
    private final FindByIndexNameSessionRepository<? extends Session> sessoes;

    ContaControlador(CadastrarUsuario cadastro, PessoasServicoAplicacao pessoas, EditarConta editarConta,
            FindByIndexNameSessionRepository<? extends Session> sessoes) {
        this.cadastro = cadastro;
        this.pessoas = pessoas;
        this.editarConta = editarConta;
        this.sessoes = sessoes;
    }

    @GetMapping("/conta")
    DadosConta conta(@AuthenticationPrincipal UsuarioPrincipal pessoa) {
        var usuario = editarConta.consultar(pessoa.id());
        return new DadosConta(usuario.email(), usuario.nomeUsuario());
    }

    @PutMapping("/conta")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void editar(@AuthenticationPrincipal UsuarioPrincipal pessoa, @RequestBody Edicao formulario,
            HttpServletRequest requisicao, HttpServletResponse resposta) {
        var anterior = editarConta.executar(pessoa.id(), formulario.email(), formulario.nomeUsuario(),
                formulario.senhaAtual(), formulario.novaSenha());
        new SecurityContextLogoutHandler().logout(requisicao, resposta, null);
        sessoes.findByPrincipalName(anterior.email()).keySet().forEach(sessoes::deleteById);
    }

    record DadosConta(String email, String nomeUsuario) {}

    record Edicao(String email, String nomeUsuario, String senhaAtual, String novaSenha) {
        @Override
        public String toString() { return "Edicao"; }
    }

    @PostMapping("/usuarios")
    @ResponseStatus(HttpStatus.CREATED)
    void cadastrar(@RequestBody Formulario formulario) {
        cadastro.cadastrar(formulario.email(), formulario.nomeUsuario(), formulario.senha());
    }

    @GetMapping("/sessao")
    Sessao sessao(@AuthenticationPrincipal UsuarioPrincipal pessoa) {
        boolean privado = pessoas.perfil(pessoa.id(), pessoa.id()).perfilPrivado();
        return new Sessao(pessoa.id(), pessoa.nomeUsuario(), pessoa.papel(), privado);
    }

    @GetMapping("/csrf")
    Map<String, String> csrf(CsrfToken token) {
        return Map.of("token", token.getToken());
    }

    @ExceptionHandler(CadastroInvalido.class)
    ProblemDetail cadastroInvalido(CadastroInvalido erro) {
        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, erro.getMessage());
        problema.setProperty("campos", erro.erros());
        return problema;
    }

    @ExceptionHandler(CadastroDuplicado.class)
    ProblemDetail cadastroDuplicado(CadastroDuplicado erro) {
        var problema = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Confira os campos do cadastro.");
        problema.setProperty("campos", Map.of(erro.campo(), erro.getMessage()));
        return problema;
    }

    record Formulario(String email, String nomeUsuario, String senha) {
        @Override
        public String toString() {
            return "Formulario";
        }
    }

    record Sessao(UUID id, String nomeUsuario, Papel papel, boolean perfilPrivado) {
    }
}
