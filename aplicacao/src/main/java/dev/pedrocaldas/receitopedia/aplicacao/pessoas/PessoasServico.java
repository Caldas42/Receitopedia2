package dev.pedrocaldas.receitopedia.aplicacao.pessoas;

import java.util.List;
import java.util.UUID;

import dev.pedrocaldas.receitopedia.dominio.receitas.TextosReceitas;

public class PessoasServico {
    public static final String SEGUIMENTO_ALTERADO = "seguimento.alterado";
    private static final int PAGINA = 25;
    private final PessoasRepositorio repositorio;

    public PessoasServico(PessoasRepositorio repositorio) {
        this.repositorio = repositorio;
    }

    public void alterarSeguimento(UUID ator, UUID alvo, boolean seguir) {
        if (ator.equals(alvo)) {
            throw new IllegalArgumentException("Você não pode seguir a si mesmo.");
        }
        repositorio.alterarSeguimento(ator, alvo, seguir);
    }

    public PessoasRepositorio.EstadoSeguimento estado(UUID ator, UUID alvo) {
        return repositorio.estado(ator, alvo);
    }

    public PessoasRepositorio.Perfil perfil(UUID visitante, UUID dono) {
        return repositorio.perfil(visitante, dono);
    }

    public List<PessoasRepositorio.IdentidadePerfil> buscarPerfis(String busca) {
        String termo = busca.strip();
        validarBusca(termo, "");
        return termo.isEmpty() ? List.of() : repositorio.buscarPerfis(TextosReceitas.normalizar(termo), trechoLiteral(termo), 8);
    }

    public void alterarPrivacidade(UUID dono, boolean privado) {
        repositorio.alterarPrivacidade(dono, privado);
    }

    public Pagina solicitacoes(UUID dono, String cursor) {
        validarBusca("", cursor);
        return paginar(repositorio.solicitacoes(dono, cursor, PAGINA + 1));
    }

    public void responderSolicitacao(UUID dono, UUID solicitante, boolean aceitar) {
        if (dono.equals(solicitante)) {
            throw new IllegalArgumentException("Você não pode seguir a si mesmo.");
        }
        repositorio.responderSolicitacao(dono, solicitante, aceitar);
    }

    public Pagina buscar(UUID ator, PessoasRepositorio.Lista lista, String busca, String cursor) {
        String termo = busca.strip();
        validarBusca(termo, cursor);
        return paginar(repositorio.buscar(ator, lista, trechoLiteral(termo), cursor, PAGINA + 1));
    }

    private static void validarBusca(String termo, String cursor) {
        if (termo.length() > 100 || cursor.length() > 20) {
            throw new IllegalArgumentException("Informe uma busca de até 100 caracteres e um cursor válido.");
        }
    }

    private static String trechoLiteral(String termo) {
        return "%" + TextosReceitas.normalizar(termo).replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }

    private static Pagina paginar(List<PessoasRepositorio.Pessoa> resultados) {
        var itens = resultados.size() > PAGINA ? resultados.subList(0, PAGINA) : resultados;
        var proximo = resultados.size() > PAGINA ? itens.get(PAGINA - 1).cursor() : null;
        return new Pagina(itens, proximo);
    }

    public record Pagina(List<PessoasRepositorio.Pessoa> pessoas, String proximo) {}
}
