package dev.pedrocaldas.receitopedia.dominio.denuncias;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DenunciaRepositorio {
    boolean registrar(Denuncia denuncia);
    Optional<Denuncia> buscarParaAnalise(UUID id);
    void atualizar(Denuncia denuncia);
    List<Denuncia> listar(Denuncia.Estado estado, int pagina, int tamanho);
}
