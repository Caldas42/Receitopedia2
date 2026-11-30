package dev.pedrocaldas.receitopedia.dominio.comunicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

public class GestaoGrupoPassos {
    private int participantes;
    private int administradores;
    private boolean solicitanteAdmin;
    private RuntimeException erro;

    @Dado("um grupo com {int} participantes")
    public void informarParticipantes(int participantes) {
        this.participantes = participantes;
    }

    @Dado("que o grupo tem {int} administrador(es)")
    public void informarAdministradores(int administradores) {
        this.administradores = administradores;
    }

    @Dado("que o solicitante é um membro comum do grupo")
    public void prepararMembroComum() {
        solicitanteAdmin = false;
    }

    @Quando("tentar adicionar mais uma pessoa")
    public void verificarCapacidade() {
        verificarRegra(() -> RegrasConversa.conferirCapacidade(participantes + 1));
    }

    @Quando("verificar a permissão para gerenciar o grupo")
    public void verificarPermissaoDoGrupo() {
        verificarRegra(() -> RegrasConversa.exigirAdmin(solicitanteAdmin));
    }

    @Quando("um administrador tentar sair do grupo")
    public void verificarSaidaDoAdministrador() {
        verificarRegra(() -> RegrasConversa.manterAdmin(true, administradores));
    }

    @Então("a entrada no grupo é permitida")
    @Então("a saída do administrador é permitida")
    public void verificarOperacaoPermitida() {
        assertNull(erro);
    }

    @Então("a entrada é recusada pelo limite de participantes")
    public void verificarGrupoCheio() {
        var conflito = assertInstanceOf(ConflitoMensagem.class, erro);
        assertEquals("O grupo já atingiu o limite de 256 participantes.", conflito.getMessage());
    }

    @Então("a gestão é proibida por falta de permissão de administrador")
    public void verificarGestaoProibida() {
        var proibicao = assertInstanceOf(OperacaoProibida.class, erro);
        assertEquals("Somente administradores do grupo podem fazer esta alteração.", proibicao.getMessage());
    }

    @Então("a saída é recusada porque o grupo ficaria sem administrador")
    public void verificarUltimoAdministrador() {
        var conflito = assertInstanceOf(ConflitoMensagem.class, erro);
        assertEquals("Promova outro administrador antes de remover o último.", conflito.getMessage());
    }

    private void verificarRegra(Runnable regra) {
        try {
            regra.run();
        } catch (ConflitoMensagem | OperacaoProibida falha) {
            erro = falha;
        }
    }
}
