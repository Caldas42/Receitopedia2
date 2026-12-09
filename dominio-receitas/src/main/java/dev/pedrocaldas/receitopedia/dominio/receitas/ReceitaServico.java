package dev.pedrocaldas.receitopedia.dominio.receitas;

import java.util.List;
import java.util.UUID;

public class ReceitaServico {
    private final ReceitaRepositorio repositorio;

    public ReceitaServico(ReceitaRepositorio repositorio) {
        this.repositorio = repositorio;
    }

    public Receita adicionar(DadosReceita dados, AutorReceita dono, AlteracaoFotos fotos, List<UUID> categorias) {
        return repositorio.adicionar(Receita.nova(dados, dono), fotos, selecionarCategorias(categorias));
    }

    public Receita visualizar(UUID id) {
        return repositorio.encontrar(id).orElseThrow(ReceitaNaoEncontrada::new);
    }

    public Receita editar(UUID id, Long versao, UUID usuarioId, DadosReceita dados, AlteracaoFotos fotos,
            List<UUID> categorias) {
        return repositorio.editar(id, validarVersao(versao), usuarioId, dados, fotos, selecionarCategorias(categorias));
    }

    public Receita alterarPrivacidade(UUID id, Long versao, UUID usuarioId, Boolean privada) {
        if (privada == null) {
            throw new IllegalArgumentException("Informe se a receita é privada.");
        }
        long versaoEsperada = validarVersao(versao);
        Receita atual = visualizar(id);
        AutorReceita.exigirAutoria(atual.dono(), usuarioId);
        if (atual.versao() != versaoEsperada) {
            throw new ReceitaDesatualizada();
        }
        DadosReceita dados = atual.dados();
        return repositorio.editar(id, versaoEsperada, usuarioId,
                new DadosReceita(dados.titulo(), dados.descricao(), dados.ingredientes(), dados.etapas(), dados.tempoPreparo(), privada),
                null, null);
    }

    public void removerPorModeracao(UUID id) {
        repositorio.removerPorModeracao(id);
    }

    public void remover(UUID id, Long versao, UUID usuarioId) {
        repositorio.remover(id, validarVersao(versao), usuarioId);
    }

    private static SelecaoCategorias selecionarCategorias(List<UUID> ids) {
        return ids == null ? null : new SelecaoCategorias(ids);
    }

    private static long validarVersao(Long versao) {
        if (versao == null || versao < 0) {
            throw new IllegalArgumentException("Informe uma versão válida da receita.");
        }
        return versao;
    }
}
