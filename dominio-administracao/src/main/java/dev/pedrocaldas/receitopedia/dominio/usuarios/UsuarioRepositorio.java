package dev.pedrocaldas.receitopedia.dominio.usuarios;

import java.util.Optional;
import java.util.UUID;

public interface UsuarioRepositorio {
    void adicionar(Usuario usuario);

    Optional<Usuario> encontrarPorEmail(String email);

    Optional<Usuario> encontrarPorId(UUID id);

    boolean atualizarCredenciais(Usuario anterior, Usuario atualizado);

    boolean promoverAdmin(String email);
}
