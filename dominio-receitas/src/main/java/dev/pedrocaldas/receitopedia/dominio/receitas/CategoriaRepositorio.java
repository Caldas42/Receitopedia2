package dev.pedrocaldas.receitopedia.dominio.receitas;

import java.util.List;
import java.util.UUID;

public interface CategoriaRepositorio {
    Categoria adicionar(Categoria categoria);

    Categoria editar(Categoria categoria);

    void remover(UUID id);

    Catalogo reordenar(OrdemCategorias ordem, long versao);

    Catalogo listar();

    record Catalogo(List<Categoria> categorias, long versao) {}
}
