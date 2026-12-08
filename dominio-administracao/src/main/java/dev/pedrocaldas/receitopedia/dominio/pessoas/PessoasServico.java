package dev.pedrocaldas.receitopedia.dominio.pessoas;

import java.util.UUID;

public class PessoasServico {
    public static final String SEGUIMENTO_ALTERADO = "seguimento.alterado";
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

    public void editarPerfil(UUID dono, DadosPerfil dados) {
        repositorio.editarPerfil(dono, dados);
    }

    public void alterarPrivacidade(UUID dono, boolean privado) {
        repositorio.alterarPrivacidade(dono, privado);
    }

    public void responderSolicitacao(UUID dono, UUID solicitante, boolean aceitar) {
        if (dono.equals(solicitante)) {
            throw new IllegalArgumentException("Você não pode seguir a si mesmo.");
        }
        repositorio.responderSolicitacao(dono, solicitante, aceitar);
    }
}
