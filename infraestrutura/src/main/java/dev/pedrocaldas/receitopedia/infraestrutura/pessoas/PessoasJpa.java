package dev.pedrocaldas.receitopedia.infraestrutura.pessoas;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import dev.pedrocaldas.receitopedia.aplicacao.eventos.Evento;
import dev.pedrocaldas.receitopedia.aplicacao.eventos.RegistroEventos;
import dev.pedrocaldas.receitopedia.aplicacao.pessoas.PessoasRepositorioAplicacao;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.ConversaIndisponivel;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.DadosChat;
import dev.pedrocaldas.receitopedia.dominio.pessoas.PessoasRepositorio;
import dev.pedrocaldas.receitopedia.dominio.pessoas.DadosPerfil;
import dev.pedrocaldas.receitopedia.dominio.pessoas.PessoasServico;
import dev.pedrocaldas.receitopedia.infraestrutura.comunicacao.ConversaJpa;
import dev.pedrocaldas.receitopedia.infraestrutura.comunicacao.MembroJpa;
import dev.pedrocaldas.receitopedia.infraestrutura.persistencia.jpa.usuarios.SeguimentoJpa;
import dev.pedrocaldas.receitopedia.infraestrutura.persistencia.jpa.usuarios.UsuarioJpa;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Tuple;

@Repository
class PessoasJpa implements PessoasRepositorio, PessoasRepositorioAplicacao {
    @PersistenceContext
    private EntityManager entidades;
    private final SeguimentosJpa seguimentos;
    private final RegistroEventos eventos;

    PessoasJpa(SeguimentosJpa seguimentos, RegistroEventos eventos) {
        this.seguimentos = seguimentos;
        this.eventos = eventos;
    }

    @Override
    @Transactional(readOnly = true)
    public EstadoSeguimento estado(UUID seguidor, UUID seguido) {
        var linha = entidades.createQuery("""
                select exists (select 1 from SeguimentoJpa s where s.id.seguidorId = :seguidor and s.id.seguidoId = :seguido),
                    exists (select 1 from SolicitacaoSeguimentoJpa p where p.id.solicitanteId = :seguidor and p.id.destinoId = :seguido)
                """, Tuple.class).setParameter("seguidor", seguidor).setParameter("seguido", seguido).getSingleResult();
        return new EstadoSeguimento(linha.get(0, Boolean.class), linha.get(1, Boolean.class));
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Perfil perfil(UUID visitante, UUID dono, boolean administrador) {
        var perfil = entidades.find(UsuarioJpa.class, dono);
        if (perfil == null) {
            throw new ConversaIndisponivel();
        }
        var estado = visitante == null ? new EstadoSeguimento(false, false) : estado(visitante, dono);
        boolean visivel = administrador || !perfil.perfilPrivado() || Objects.equals(visitante, dono) || estado.seguindo();
        return new Perfil(dono, perfil.nomeUsuario(), perfil.perfilPrivado(), visivel, estado,
                visivel ? perfil.nomeExibicao() : "", visivel ? perfil.biografia() : "", visivel ? perfil.fotoPerfil() : "");
    }

    @Override
    public List<IdentidadePerfil> buscarPerfis(String nomeExato, String trecho, int limite) {
        return entidades.createQuery("""
                select u.id, u.nomeUsuario, u.perfilPrivado from UsuarioJpa u where u.nomeChave like :trecho escape '!'
                order by case when u.nomeChave = :nomeExato then 0 else 1 end, u.nomeChave
                """, Tuple.class).setParameter("trecho", trecho).setParameter("nomeExato", nomeExato).setMaxResults(limite)
                .getResultList().stream().map(u -> new IdentidadePerfil(u.get(0, UUID.class), u.get(1, String.class),
                        u.get(2, Boolean.class))).toList();
    }

    @Override
    @Transactional
    public void editarPerfil(UUID dono, DadosPerfil dados) {
        seguimentos.travarUsuarios(List.of(dono));
        entidades.find(UsuarioJpa.class, dono).editarPerfil(dados.nomeExibicao(), dados.biografia(), dados.fotoPerfil());
    }

    @Override
    @Transactional
    public void alterarPrivacidade(UUID dono, boolean privado) {
        seguimentos.travarUsuarios(List.of(dono));
        entidades.find(UsuarioJpa.class, dono).alterarPrivacidade(privado);
    }

    @Override
    public List<Pessoa> solicitacoes(UUID dono, String cursor, int limite) {
        return entidades.createQuery("""
                select u.id, u.nomeUsuario, u.nomeChave, u.perfilPrivado, false
                from SolicitacaoSeguimentoJpa p join UsuarioJpa u on u.id = p.id.solicitanteId
                where p.id.destinoId = :dono and u.nomeChave > :cursor order by u.nomeChave
                """, Tuple.class).setParameter("dono", dono).setParameter("cursor", cursor).setMaxResults(limite)
                .getResultList().stream().map(PessoasJpa::pessoa).toList();
    }

    @Override
    @Transactional
    public void responderSolicitacao(UUID dono, UUID solicitante, boolean aceitar) {
        seguimentos.travarUsuarios(List.of(dono, solicitante));
        if (cancelarSolicitacao(solicitante, dono) && aceitar) {
            aplicarSeguimento(solicitante, dono, true);
        }
    }

    @Override
    @Transactional
    public void alterarSeguimento(UUID seguidor, UUID seguido, boolean seguir) {
        seguimentos.travarUsuarios(List.of(seguidor, seguido));
        if (seguir && entidades.find(UsuarioJpa.class, seguido).perfilPrivado()) {
            if (!seguimentos.segue(seguidor, seguido)) {
                var chave = new SolicitacaoSeguimentoJpa.Chave(seguidor, seguido);
                if (entidades.find(SolicitacaoSeguimentoJpa.class, chave) == null) {
                    entidades.persist(new SolicitacaoSeguimentoJpa(chave));
                }
            }
            return;
        }
        cancelarSolicitacao(seguidor, seguido);
        aplicarSeguimento(seguidor, seguido, seguir);
    }

    private boolean cancelarSolicitacao(UUID solicitante, UUID destino) {
        var solicitacao = entidades.find(SolicitacaoSeguimentoJpa.class, new SolicitacaoSeguimentoJpa.Chave(solicitante, destino));
        if (solicitacao == null) {
            return false;
        }
        entidades.remove(solicitacao);
        return true;
    }

    private void aplicarSeguimento(UUID seguidor, UUID seguido, boolean seguir) {
        var chave = new SeguimentoJpa.Chave(seguidor, seguido);
        var existente = entidades.find(SeguimentoJpa.class, chave);
        if (seguir == (existente != null)) {
            return;
        }
        if (seguir) {
            entidades.persist(new SeguimentoJpa(chave));
        } else {
            entidades.remove(existente);
        }
        eventos.registrar(Evento.novo(PessoasServico.SEGUIMENTO_ALTERADO, seguidor, seguido));
        if (seguimentos.segue(seguido, seguidor)) {
            atualizarDm(SeguimentosJpa.Par.de(seguidor, seguido), seguir);
        }
    }

    private void atualizarDm(SeguimentosJpa.Par par, boolean ativa) {
        var anterior = entidades.createQuery("""
                from ConversaJpa c where c.dmPrimeiro = :primeiro and c.dmSegundo = :segundo
                """, ConversaJpa.class).setParameter("primeiro", par.primeiro()).setParameter("segundo", par.segundo())
                .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList().stream().findFirst();
        if (anterior.isPresent()) {
            var conversa = anterior.get();
            conversa.alterarAtividadeDm(ativa);
            eventos.registrar(Evento.novo(ativa ? DadosChat.DM_REATIVADA : DadosChat.DM_DESATIVADA, conversa.id(), null));
        } else if (ativa) {
            var conversa = ConversaJpa.dm(par.primeiro(), par.segundo());
            entidades.persist(conversa);
            entidades.persist(new MembroJpa(conversa.id(), par.primeiro(), false));
            entidades.persist(new MembroJpa(conversa.id(), par.segundo(), false));
            eventos.registrar(Evento.novo(DadosChat.DM_CRIADA, conversa.id(), null));
        }
    }

    @Override
    public List<Pessoa> buscar(UUID ator, Lista lista, String trecho, String cursor, int limite) {
        String seguida = """
                exists (select 1 from SeguimentoJpa s where s.id.seguidorId = :ator and s.id.seguidoId = u.id)
                """;
        String filtro = switch (lista) {
            case SEGUINDO -> seguida;
            case TODOS -> "not " + seguida;
            case AMIGOS -> seguida + """
                    and exists (select 1 from SeguimentoJpa s where s.id.seguidorId = u.id and s.id.seguidoId = :ator)
                    """;
        };
        return entidades.createQuery("""
                select u.id, u.nomeUsuario, u.nomeChave, u.perfilPrivado,
                    exists (select 1 from SolicitacaoSeguimentoJpa p where p.id.solicitanteId = :ator and p.id.destinoId = u.id)
                from UsuarioJpa u
                where u.id <> :ator and u.nomeChave > :cursor and u.nomeChave like :trecho escape '!'
                  and (%s)
                order by u.nomeChave
                """.formatted(filtro), Tuple.class)
                .setParameter("ator", ator).setParameter("cursor", cursor).setParameter("trecho", trecho).setMaxResults(limite)
                .getResultList().stream().map(PessoasJpa::pessoa).toList();
    }

    private static Pessoa pessoa(Tuple linha) {
        return new Pessoa(linha.get(0, UUID.class), linha.get(1, String.class), linha.get(2, String.class),
                linha.get(3, Boolean.class), linha.get(4, Boolean.class));
    }
}
