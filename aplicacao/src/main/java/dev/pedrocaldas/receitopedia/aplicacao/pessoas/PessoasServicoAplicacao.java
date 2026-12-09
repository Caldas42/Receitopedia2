package dev.pedrocaldas.receitopedia.aplicacao.pessoas;

import java.util.List;
import java.util.UUID;

import dev.pedrocaldas.receitopedia.dominio.receitas.TextosReceitas;

public class PessoasServicoAplicacao {
    private static final int PAGINA = 25;
    private final PessoasRepositorioAplicacao repositorio;

    public PessoasServicoAplicacao(PessoasRepositorioAplicacao repositorio) {
        this.repositorio = repositorio;
    }

    public PessoasRepositorioAplicacao.Perfil perfil(UUID visitante, UUID dono) {
        return perfil(visitante, dono, false);
    }

    public PessoasRepositorioAplicacao.Perfil perfil(UUID visitante, UUID dono, boolean administrador) {
        return repositorio.perfil(visitante, dono, administrador);
    }

    public List<PessoasRepositorioAplicacao.IdentidadePerfil> buscarPerfis(String busca) {
        String termo = busca.strip();
        validarBusca(termo, "");
        return termo.isEmpty() ? List.of() : repositorio.buscarPerfis(TextosReceitas.normalizar(termo), trechoLiteral(termo), 8);
    }

    public Pagina solicitacoes(UUID dono, String cursor) {
        validarBusca("", cursor);
        return paginar(repositorio.solicitacoes(dono, cursor, PAGINA + 1));
    }

    public Pagina buscar(UUID ator, PessoasRepositorioAplicacao.Lista lista, String busca, String cursor) {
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

    private static Pagina paginar(List<PessoasRepositorioAplicacao.Pessoa> resultados) {
        var itens = resultados.size() > PAGINA ? resultados.subList(0, PAGINA) : resultados;
        var proximo = resultados.size() > PAGINA ? itens.get(PAGINA - 1).cursor() : null;
        return new Pagina(itens, proximo);
    }

    public record Pagina(List<PessoasRepositorioAplicacao.Pessoa> pessoas, String proximo) {}
}
