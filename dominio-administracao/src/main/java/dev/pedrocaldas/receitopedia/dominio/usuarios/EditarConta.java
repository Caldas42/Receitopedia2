package dev.pedrocaldas.receitopedia.dominio.usuarios;

import java.util.Map;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.UnaryOperator;

public class EditarConta {
    private final UsuarioRepositorio repositorio;
    private final BiPredicate<String, String> conferirSenha;
    private final UnaryOperator<String> criptografarSenha;

    public EditarConta(UsuarioRepositorio repositorio, BiPredicate<String, String> conferirSenha,
            UnaryOperator<String> criptografarSenha) {
        this.repositorio = repositorio;
        this.conferirSenha = conferirSenha;
        this.criptografarSenha = criptografarSenha;
    }

    public Usuario consultar(UUID id) {
        return repositorio.encontrarPorId(id).orElseThrow(() -> new IllegalStateException("Conta indisponível."));
    }

    public Usuario executar(UUID id, String email, String nomeUsuario, String senhaAtual, String novaSenha) {
        var anterior = consultar(id);
        if (!conferirSenha.test(senhaAtual, anterior.senhaHash())) {
            throw new CadastroInvalido(Map.of("senhaAtual", "Senha atual incorreta."));
        }
        boolean alterarSenha = novaSenha != null && !novaSenha.isEmpty();
        var dados = new DadosCadastro(email, nomeUsuario, alterarSenha ? novaSenha : senhaAtual);
        String hash = alterarSenha ? criptografarSenha.apply(dados.senha()) : anterior.senhaHash();
        var atualizado = new Usuario(id, dados.email(), dados.nomeUsuario(), hash, anterior.papel());
        if (!repositorio.atualizarCredenciais(anterior, atualizado)) {
            throw new CadastroInvalido(Map.of("senhaAtual", "A conta foi alterada. Confira os dados e tente novamente."));
        }
        return anterior;
    }
}
