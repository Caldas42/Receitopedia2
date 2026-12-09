package dev.pedrocaldas.receitopedia.aplicacao.receitas;

import java.util.Objects;
import java.util.UUID;

import dev.pedrocaldas.receitopedia.dominio.receitas.ReceitaServico;

public class ReceitaServicoAplicacao {
    private final ReceitaRepositorioAplicacao repositorio;
    private final ReceitaServico receitas;
    private final ArmazenamentoFotos armazenamento;

    public ReceitaServicoAplicacao(ReceitaRepositorioAplicacao repositorio, ReceitaServico receitas,
            ArmazenamentoFotos armazenamento) {
        this.repositorio = repositorio;
        this.receitas = receitas;
        this.armazenamento = armazenamento;
    }

    public PaginaReceitas listar(UUID visitante, boolean administrador, BuscaReceitas busca) {
        return repositorio.buscar(null, visitante, administrador, busca);
    }

    public PaginaReceitas listarDoDono(UUID donoId, BuscaReceitas busca) {
        return repositorio.buscar(Objects.requireNonNull(donoId), donoId, true, busca);
    }

    public PaginaReceitas listarPerfil(UUID donoId, UUID visitante, boolean administrador, BuscaReceitas busca) {
        return repositorio.buscar(Objects.requireNonNull(donoId), visitante, administrador, busca);
    }

    public FotoDisponivel visualizarFoto(UUID receitaId, UUID fotoId) {
        var foto = receitas.visualizar(receitaId).fotos().stream()
                .filter(candidata -> candidata.id().equals(fotoId))
                .findFirst()
                .orElseThrow(FotoNaoEncontrada::new);
        byte[] bytes = armazenamento.ler(fotoId).orElseThrow(FotoNaoEncontrada::new);
        return new FotoDisponivel(foto.tipo().mime(), bytes);
    }

    public record FotoDisponivel(String tipo, byte[] bytes) {
    }
}
