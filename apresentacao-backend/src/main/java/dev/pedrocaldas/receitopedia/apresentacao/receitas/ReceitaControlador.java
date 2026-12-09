package dev.pedrocaldas.receitopedia.apresentacao.receitas;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import dev.pedrocaldas.receitopedia.dominio.receitas.AcessoReceitas;
import dev.pedrocaldas.receitopedia.dominio.receitas.AlteracaoFotos;
import dev.pedrocaldas.receitopedia.aplicacao.receitas.BuscaReceitas;
import dev.pedrocaldas.receitopedia.aplicacao.receitas.FotoNaoEncontrada;
import dev.pedrocaldas.receitopedia.aplicacao.receitas.PaginaReceitas;
import dev.pedrocaldas.receitopedia.dominio.receitas.ReceitaDesatualizada;
import dev.pedrocaldas.receitopedia.dominio.receitas.ReceitaNaoEncontrada;
import dev.pedrocaldas.receitopedia.aplicacao.receitas.ReceitaResumo;
import dev.pedrocaldas.receitopedia.aplicacao.receitas.ReceitaServicoAplicacao;
import dev.pedrocaldas.receitopedia.apresentacao.usuarios.UsuarioPrincipal;
import dev.pedrocaldas.receitopedia.dominio.receitas.AutorReceita;
import dev.pedrocaldas.receitopedia.dominio.receitas.DadosReceita;
import dev.pedrocaldas.receitopedia.dominio.receitas.ReceitaAcessoNegado;
import dev.pedrocaldas.receitopedia.dominio.receitas.Receita;
import dev.pedrocaldas.receitopedia.dominio.receitas.ReceitaServico;
import dev.pedrocaldas.receitopedia.dominio.receitas.TempoPreparo;
import dev.pedrocaldas.receitopedia.dominio.receitas.SelecaoFotos;

@RestController
@RequestMapping("/backend/receitas")
public class ReceitaControlador {
    private static final String ACESSO_MODERACAO = "X-Acesso-Moderacao";
    private final ReceitaServico receitas;
    private final ReceitaServicoAplicacao servico;

    private final AcessoReceitas acesso;

    public ReceitaControlador(ReceitaServico receitas, ReceitaServicoAplicacao servico,
            AcessoReceitas acesso) {
        this.acesso = acesso;
        this.receitas = receitas;
        this.servico = servico;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Receita> adicionar(@RequestBody Formulario formulario, @AuthenticationPrincipal UsuarioPrincipal usuario) {
        return adicionar(formulario, usuario, null);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Receita> adicionarComFotos(@RequestPart("receita") Formulario formulario,
            @RequestPart(value = "fotos", required = false) List<MultipartFile> arquivos,
            @AuthenticationPrincipal UsuarioPrincipal usuario) {
        return adicionar(formulario, usuario, prepararFotos(formulario, arquivos));
    }

    private ResponseEntity<Receita> adicionar(Formulario formulario, UsuarioPrincipal usuario, AlteracaoFotos fotos) {
        var dono = new AutorReceita(usuario.id(), usuario.nomeUsuario());
        Receita receita = receitas.adicionar(formulario.dados(), dono, fotos, formulario.categorias());
        return ResponseEntity.created(URI.create("/backend/receitas/" + receita.id())).body(receita);
    }

    @GetMapping
    public ResponseEntity<List<ReceitaResumo>> listar(@AuthenticationPrincipal UsuarioPrincipal visitante,
            @RequestParam(defaultValue = "") String busca,
            @RequestParam(defaultValue = "0") int pagina) {
        return respostaPaginada(servico.listar(visitante == null ? null : visitante.id(),
                visitante != null && visitante.administrador(), new BuscaReceitas(busca, pagina)));
    }

    @GetMapping("/minhas")
    public ResponseEntity<List<ReceitaResumo>> minhas(@AuthenticationPrincipal UsuarioPrincipal usuario,
            @RequestParam(defaultValue = "") String busca, @RequestParam(defaultValue = "0") int pagina) {
        return respostaPaginada(servico.listarDoDono(usuario.id(), new BuscaReceitas(busca, pagina)));
    }

    @GetMapping("/perfil/{dono}")
    public ResponseEntity<List<ReceitaResumo>> listarPerfil(@PathVariable UUID dono,
            @AuthenticationPrincipal UsuarioPrincipal visitante, @RequestParam(defaultValue = "0") int pagina) {
        return respostaPaginada(servico.listarPerfil(dono, visitante == null ? null : visitante.id(),
                visitante != null && visitante.administrador(), new BuscaReceitas("", pagina)));
    }

    private ResponseEntity<List<ReceitaResumo>> respostaPaginada(PaginaReceitas pagina) {
        return ResponseEntity.ok().header("X-Tem-Proxima-Pagina", Boolean.toString(pagina.temProxima()))
                .body(pagina.receitas());
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ResponseEntity<Receita> visualizar(@PathVariable UUID id, @AuthenticationPrincipal UsuarioPrincipal usuario) {
        boolean somenteModeracao = verificarVisibilidade(id, usuario);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(ACESSO_MODERACAO, Boolean.toString(somenteModeracao)).body(receitas.visualizar(id));
    }

    @GetMapping("/{id}/fotos/{fotoId}")
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ResponseEntity<byte[]> visualizarFoto(@PathVariable UUID id, @PathVariable UUID fotoId,
            @AuthenticationPrincipal UsuarioPrincipal usuario) {
        verificarVisibilidade(id, usuario);
        var foto = servico.visualizarFoto(id, fotoId);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.parseMediaType(foto.tipo())).body(foto.bytes());
    }

    private boolean verificarVisibilidade(UUID id, UsuarioPrincipal usuario) {
        try {
            acesso.exigir(id, usuario == null ? null : usuario.id(), false);
            return false;
        } catch (ReceitaNaoEncontrada erro) {
            if (usuario != null && usuario.administrador()) {
                return true;
            }
            throw erro;
        }
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Receita editar(@PathVariable UUID id, @RequestBody Formulario formulario,
            @AuthenticationPrincipal UsuarioPrincipal usuario) {
        return receitas.editar(id, formulario.versao(), usuario.id(), formulario.dados(), null, formulario.categorias());
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Receita editarComFotos(@PathVariable UUID id, @RequestPart("receita") Formulario formulario,
            @RequestPart(value = "fotos", required = false) List<MultipartFile> arquivos,
            @AuthenticationPrincipal UsuarioPrincipal usuario) {
        return receitas.editar(id, formulario.versao(), usuario.id(), formulario.dados(),
                prepararFotos(formulario, arquivos), formulario.categorias());
    }

    @PutMapping("/{id}/privacidade")
    public Receita alterarPrivacidade(@PathVariable UUID id, @RequestBody Privacidade dados,
            @AuthenticationPrincipal UsuarioPrincipal usuario) {
        return receitas.alterarPrivacidade(id, dados.versao(), usuario.id(), dados.privada());
    }

    record Privacidade(Long versao, Boolean privada) {}

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remover(@PathVariable UUID id, @RequestParam Long versao,
            @AuthenticationPrincipal UsuarioPrincipal usuario) {
        receitas.remover(id, versao, usuario.id());
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ProblemDetail dadosInvalidos(IllegalArgumentException erro) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, erro.getMessage());
    }

    @ExceptionHandler({ReceitaNaoEncontrada.class, FotoNaoEncontrada.class})
    ProblemDetail recursoNaoEncontrado(RuntimeException erro) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, erro.getMessage());
    }

    @ExceptionHandler(ReceitaAcessoNegado.class)
    ProblemDetail acessoNegado(ReceitaAcessoNegado erro) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, erro.getMessage());
    }

    @ExceptionHandler(ReceitaDesatualizada.class)
    ProblemDetail receitaDesatualizada(ReceitaDesatualizada erro) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, erro.getMessage());
    }

    private AlteracaoFotos prepararFotos(Formulario formulario, List<MultipartFile> arquivos) {
        var mantidas = formulario.fotosMantidas() == null ? List.<UUID>of() : formulario.fotosMantidas();
        var uploads = arquivos == null ? List.<MultipartFile>of() : arquivos;
        SelecaoFotos.validarQuantidade(mantidas.size() + uploads.size());
        var bytes = new ArrayList<byte[]>();
        try {
            for (MultipartFile arquivo : uploads) {
                bytes.add(arquivo.getBytes());
            }
        } catch (IOException erro) {
            throw new UncheckedIOException("Não foi possível receber a foto.", erro);
        }
        return AlteracaoFotos.preparar(mantidas, bytes, formulario.fotoPrincipal());
    }

    record Formulario(String titulo, String descricao, List<String> ingredientes, List<String> etapas,
            Long versao, Integer horas, Integer minutos, List<UUID> fotosMantidas, Integer fotoPrincipal, List<UUID> categorias, Boolean privada) {
        DadosReceita dados() {
            return new DadosReceita(titulo, descricao, ingredientes, etapas, TempoPreparo.informado(horas, minutos), privada);
        }
    }
}
