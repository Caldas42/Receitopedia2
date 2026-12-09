package dev.pedrocaldas.receitopedia.dominio.receitas;

import java.util.Optional;
import java.util.UUID;

public interface ReceitaRepositorio {
    Receita adicionar(Receita receita, AlteracaoFotos fotos, SelecaoCategorias categorias);

    Optional<Receita> encontrar(UUID id);

    Receita editar(UUID id, long versao, UUID usuarioId, DadosReceita dados, AlteracaoFotos fotos, SelecaoCategorias categorias);

    void remover(UUID id, long versao, UUID usuarioId);

    void removerPorModeracao(UUID id);
}
