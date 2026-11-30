package dev.pedrocaldas.receitopedia.apresentacao.pessoas;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import dev.pedrocaldas.receitopedia.dominio.pessoas.PessoasRepositorio;
import dev.pedrocaldas.receitopedia.aplicacao.pessoas.PessoasRepositorioAplicacao;
import dev.pedrocaldas.receitopedia.aplicacao.pessoas.PessoasRepositorioAplicacao.Lista;
import dev.pedrocaldas.receitopedia.aplicacao.pessoas.PessoasServicoAplicacao;
import dev.pedrocaldas.receitopedia.dominio.pessoas.PessoasServico;

class PessoasServicoTest {
    private final UUID ator = UUID.randomUUID();
    private final PessoasRepositorio repositorio = mock(PessoasRepositorio.class);
    private final PessoasServico pessoas = new PessoasServico(repositorio);
    private final PessoasRepositorioAplicacao consultas = mock(PessoasRepositorioAplicacao.class);
    private final PessoasServicoAplicacao listagem = new PessoasServicoAplicacao(consultas);

    @Test
    void rejeitaAutoSeguimentoAntesDeAcessarOBanco() {
        assertThrows(IllegalArgumentException.class, () -> pessoas.alterarSeguimento(ator, ator, true));
        verifyNoInteractions(repositorio);
    }

    @Test
    void normalizaBuscaETrataMetacaracteresComoTexto() {
        listagem.buscar(ator, Lista.AMIGOS, "  PÃO_%!  ", "cursor");
        verify(consultas).buscar(ator, Lista.AMIGOS, "%pao!_!%!!%", "cursor", 26);
    }
}
