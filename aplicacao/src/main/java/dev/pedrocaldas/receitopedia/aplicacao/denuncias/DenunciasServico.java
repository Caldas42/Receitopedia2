package dev.pedrocaldas.receitopedia.aplicacao.denuncias;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

import dev.pedrocaldas.receitopedia.dominio.denuncias.Denuncia;
import dev.pedrocaldas.receitopedia.dominio.denuncias.DenunciaRepositorio;
import dev.pedrocaldas.receitopedia.dominio.receitas.AcessoReceitas;
import dev.pedrocaldas.receitopedia.dominio.receitas.ReceitaServico;
import dev.pedrocaldas.receitopedia.aplicacao.pessoas.PessoasServicoAplicacao;
import dev.pedrocaldas.receitopedia.dominio.usuarios.Papel;

public class DenunciasServico {
    private final DenunciaRepositorio repositorio;
    private final AcessoReceitas acesso;
    private final ReceitaServico receitas;
    private final PessoasServicoAplicacao pessoas;

    public DenunciasServico(DenunciaRepositorio repositorio, AcessoReceitas acesso, ReceitaServico receitas, PessoasServicoAplicacao pessoas) {
        this.repositorio = repositorio;
        this.acesso = acesso;
        this.receitas = receitas;
        this.pessoas = pessoas;
    }

    public Denuncia registrar(UUID ator, Denuncia.Tipo tipo, UUID alvo, Denuncia.Motivo motivo, String descricao) {
        if (tipo == null || alvo == null) throw new IllegalArgumentException("Informe o alvo da denúncia.");
        String nome;
        if (tipo == Denuncia.Tipo.RECEITA) {
            var registro = acesso.exigir(alvo, ator, false);
            if (ator.equals(registro.dono())) throw new IllegalArgumentException("Não é possível denunciar sua própria receita.");
            nome = receitas.visualizar(alvo).dados().titulo();
        } else {
            if (ator.equals(alvo)) throw new IllegalArgumentException("Não é possível denunciar seu próprio perfil.");
            nome = pessoas.perfil(ator, alvo).nomeUsuario();
        }
        var denuncia = Denuncia.nova(ator, tipo, alvo, nome, motivo, descricao);
        if (!repositorio.registrar(denuncia)) throw new IllegalStateException("Você já denunciou este conteúdo.");
        return denuncia;
    }

    public List<Denuncia> listar(Papel papel, Denuncia.Estado estado, int pagina) {
        exigirAdmin(papel);
        if (estado == null || pagina < 0 || pagina > Integer.MAX_VALUE / 20) throw new IllegalArgumentException("Filtro ou página inválida.");
        return repositorio.listar(estado, pagina, 20);
    }

    public Denuncia analisar(UUID ator, Papel papel, UUID id, Denuncia.Estado estado) {
        exigirAdmin(papel);
        var denuncia = repositorio.buscarParaAnalise(id).orElseThrow(() -> new NoSuchElementException("Denúncia não encontrada."));
        var resultado = denuncia.analisar(ator, estado);
        if (resultado.exigeRemocaoReceita()) {
            receitas.removerPorModeracao(resultado.alvo());
        }
        repositorio.atualizar(resultado);
        return resultado;
    }

    private void exigirAdmin(Papel papel) {
        if (papel != Papel.ADMIN) throw new SecurityException("Apenas administradores podem moderar denúncias.");
    }
}
