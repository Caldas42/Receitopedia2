package dev.pedrocaldas.receitopedia.dominio.usuarios;

import java.util.Optional;

public interface UsuarioRepositorio {
    void adicionar(Usuario usuario);

    Optional<Usuario> encontrarPorEmail(String email);

    boolean promoverAdmin(String email);
}
