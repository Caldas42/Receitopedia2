package dev.pedrocaldas.receitopedia.infraestrutura.comunicacao;

import static dev.pedrocaldas.receitopedia.dominio.comunicacao.DadosChat.ALTERADA;
import static dev.pedrocaldas.receitopedia.dominio.comunicacao.DadosChat.ENVIADA;
import static dev.pedrocaldas.receitopedia.infraestrutura.persistencia.jpa.ProjecoesSql.uuid;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.UUID;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import dev.pedrocaldas.receitopedia.aplicacao.comunicacao.ChatServicoAplicacao;
import dev.pedrocaldas.receitopedia.aplicacao.comunicacao.ConversasRepositorioAplicacao;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.DadosChat;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.ConversasRepositorio;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.DadosChat.Anexo;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.DadosChat.Conversa;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.DadosChat.Mensagem;
import dev.pedrocaldas.receitopedia.aplicacao.eventos.Evento;
import dev.pedrocaldas.receitopedia.aplicacao.eventos.RegistroEventos;
import dev.pedrocaldas.receitopedia.dominio.receitas.NovaFoto;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.ConflitoMensagem;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.ConteudoMensagem;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.ConversaIndisponivel;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.EstadoMensagem;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.OperacaoProibida;
import dev.pedrocaldas.receitopedia.dominio.comunicacao.RegrasConversa;
import dev.pedrocaldas.receitopedia.dominio.receitas.TextosReceitas;
import dev.pedrocaldas.receitopedia.dominio.receitas.TipoFoto;
import dev.pedrocaldas.receitopedia.infraestrutura.fotos.FotosEmDisco;
import dev.pedrocaldas.receitopedia.infraestrutura.pessoas.SeguimentosJpa;
import dev.pedrocaldas.receitopedia.infraestrutura.receitas.AcessoReceita;
import dev.pedrocaldas.receitopedia.infraestrutura.persistencia.jpa.ProjecoesSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.PersistenceException;
import jakarta.persistence.Tuple;

@Repository
class ChatJpa implements ConversasRepositorio, ConversasRepositorioAplicacao {
    private static final String MENSAGENS = """
            select m.*, u.nome_usuario, s.mensagem_id as compartilhamento, r.id as receita_id,
                s.visto, r.titulo as receita_titulo, foto.foto_id as receita_foto,
                exists (select 1 from chat_membro p
                    where p.conversa_id = m.conversa_id and p.ativo and p.usuario_id <> m.autor_id
                      and not exists (select 1 from chat_recibo r
                        where r.mensagem_id = m.id and r.usuario_id = p.usuario_id and r.lida_em is not null)) as leitura_pendente
            from chat_mensagem m join usuario u on u.id = m.autor_id
            left join receita_compartilhada s on s.mensagem_id = m.id
            left join receita r on r.id = s.receita_id and not r.privada and (%s)
            left join receita_foto foto on foto.receita_id = r.id and foto.posicao = 0
            """.formatted(AcessoReceita.autorVisivelSql("r.dono_id", ":ator"));

    private final RegistroEventos eventos;
    private final FotosEmDisco arquivos;
    private final MiniaturasChat miniaturas;
    private final SeguimentosJpa seguimentos;

    @PersistenceContext
    private EntityManager entidades;

    ChatJpa(RegistroEventos eventos, FotosEmDisco arquivos,
            MiniaturasChat miniaturas, SeguimentosJpa seguimentos) {
        this.eventos = eventos;
        this.arquivos = arquivos;
        this.miniaturas = miniaturas;
        this.seguimentos = seguimentos;
    }

    @Override
    public List<Conversa> listar(UUID ator) {
        return ProjecoesSql.listar(entidades, """
                select c.id, c.tipo, coalesce(c.nome, u.nome_usuario) as nome, u.id as outro,
                    exists (select 1 from chat_bloqueio b where
                        (b.autor_id = :ator and b.alvo_id = u.id) or
                        (b.autor_id = u.id and b.alvo_id = :ator)) as bloqueada,
                    exists (select 1 from chat_bloqueio b where b.autor_id = :ator and b.alvo_id = u.id) as bloqueio_meu,
                    (select case when m.apagada then 'Mensagem apagada'
                        when s.mensagem_id is not null then 'Receita compartilhada'
                        when m.texto = '' then 'Imagem' else m.texto end
                     from chat_mensagem m left join receita_compartilhada s on s.mensagem_id = m.id
                     where m.conversa_id = c.id and (m.processada or m.autor_id = :ator)
                        and (s.mensagem_id is null or s.remetente = :ator or not s.removido)
                     order by m.sequencia desc limit 1) as ultima,
                    (select count(*) from chat_mensagem m where m.conversa_id = c.id and m.processada
                        and not m.apagada and m.autor_id <> :ator
                        and not exists (select 1 from receita_compartilhada s where s.mensagem_id = m.id
                            and s.removido)
                        and not exists (select 1 from chat_recibo r where r.mensagem_id = m.id
                             and r.usuario_id = :ator and r.lida_em is not null)) as nao_lidas
                from chat_membro p join chat_conversa c on c.id = p.conversa_id
                left join usuario u on u.id = case when c.dm_primeiro = :ator then c.dm_segundo else c.dm_primeiro end
                where p.usuario_id = :ator and p.ativo and (c.tipo = 'GRUPO' or c.dm_ativa)
                order by (select max(m.enviada_em) from chat_mensagem m where m.conversa_id = c.id
                    and (m.processada or m.autor_id = :ator)) desc nulls last, c.id
                """, Map.of("ator", ator)).stream().map(linha -> new Conversa(
                uuid(linha, "id"), linha.get("tipo", String.class), linha.get("nome", String.class), uuid(linha, "outro"),
                linha.get("bloqueada", Boolean.class), linha.get("bloqueio_meu", Boolean.class),
                linha.get("ultima", String.class), linha.get("nao_lidas", Number.class).longValue())).toList();
    }

    @Override
    @Transactional
    public Mensagem enviar(UUID ator, UUID conversa, UUID id, ConteudoMensagem conteudo, List<NovaFoto> anexos) {
        var inicial = acessar(ator, conversa, false);
        if (inicial.par() != null) {
            travarUsuarios(inicial.par());
            RegrasConversa.conferirBloqueio(bloqueado(inicial.par()));
        }
        var atual = acessar(ator, conversa, true);
        var existente = mensagemPorId(ator, id);
        if (!existente.isEmpty()) {
            var linha = existente.get(0);
            var conversaExistente = entidades.createQuery("select m.conversaId from MensagemJpa m where m.id = :id", UUID.class)
                    .setParameter("id", id).getSingleResult();
            if (conversa.equals(conversaExistente) && linha.autorId().equals(ator)) {
                return anexar(existente).get(0);
            }
            throw new ConflitoMensagem("Identificador de mensagem indisponível.");
        }
        long sequencia = atual.sequencia() + 1;
        entidades.find(ConversaJpa.class, conversa).atribuirSequencia(sequencia);
        try {
            entidades.persist(new MensagemJpa(id, conversa, ator, sequencia, conteudo.texto(),
                    TextosReceitas.normalizar(conteudo.texto())));
            entidades.flush();
        } catch (PersistenceException erro) {
            if (erro instanceof ConstraintViolationException violacao && "23505".equals(violacao.getSQLState())) {
                throw new ConflitoMensagem("Identificador de mensagem indisponível.");
            }
            throw erro;
        }
        for (var anexo : anexos) {
            entidades.persist(new AnexoJpa(id, anexo.foto()));
        }
        entidades.flush();
        arquivos.gravar(anexos);
        eventos.registrar(Evento.novo(ENVIADA, conversa, id));
        return anexar(mensagemPorId(ator, id)).get(0);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Mensagem> historico(UUID ator, UUID conversa, String trecho, long antes) {
        acessar(ator, conversa, false);
        String filtro = trecho.equals("%%") ? "" : " and not m.apagada and m.texto_chave like :trecho escape '!'";
        var parametros = new HashMap<String, Object>(Map.of("ator", ator, "conversa", conversa, "antes", antes));
        if (!filtro.isEmpty()) {
            parametros.put("trecho", trecho);
        }
        return anexar(ProjecoesSql.listar(entidades, MENSAGENS + """
                where m.conversa_id = :conversa and (m.processada or m.autor_id = :ator)
                and (s.mensagem_id is null or s.remetente = :ator or not s.removido)
                and m.sequencia < :antes
                """ + filtro + " order by m.sequencia desc limit " + ChatServicoAplicacao.PAGINA,
                parametros).stream().map(ChatJpa::mensagem).toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Mensagem> receitasRecebidas(UUID ator, UUID conversa, long antes) {
        if (!"DM".equals(acessar(ator, conversa, false).tipo())) {
            throw new ConversaIndisponivel();
        }
        return ProjecoesSql.listar(entidades, MENSAGENS + """
                where m.conversa_id = :conversa and m.processada and not m.apagada
                    and s.destinatario = :ator and not s.removido
                    and m.sequencia < :antes
                order by m.sequencia desc limit
                """ + ChatServicoAplicacao.PAGINA, Map.of("ator", ator, "conversa", conversa, "antes", antes)).stream().map(ChatJpa::mensagem).toList();
    }

    @Override
    @Transactional
    public void ler(UUID ator, UUID conversa, List<UUID> ids) {
        acessar(ator, conversa, true);
        if (ids.isEmpty()) {
            return;
        }
        entidades.createNativeQuery("""
                insert into chat_recibo (mensagem_id, usuario_id, entregue_em)
                select m.id, :ator, current_timestamp from chat_mensagem m
                where m.conversa_id = :conversa and m.processada and not m.apagada
                    and m.autor_id <> :ator and m.id in (:ids)
                on conflict do nothing
                """).setParameter("ator", ator).setParameter("conversa", conversa).setParameter("ids", ids).executeUpdate();
        int alteradas = entidades.createQuery("""
                update ReciboJpa r set r.lidaEm = :agora
                where r.id.usuarioId = :ator and r.lidaEm is null and r.id.mensagemId in (
                    select m.id from MensagemJpa m where m.conversaId = :conversa and m.processada and not m.apagada
                    and m.autorId <> :ator and m.id in (:ids))
                """).setParameter("agora", OffsetDateTime.now(ZoneOffset.UTC)).setParameter("ator", ator)
                .setParameter("conversa", conversa).setParameter("ids", ids).executeUpdate();
        if (alteradas != 0) {
            avisar(conversa, null);
        }
    }

    @Override
    @Transactional
    public void bloquear(UUID ator, UUID alvo, boolean bloquear) {
        var par = SeguimentosJpa.Par.de(ator, alvo);
        travarUsuarios(par);
        var chave = new BloqueioJpa.Chave(ator, alvo);
        var existente = entidades.find(BloqueioJpa.class, chave);
        if (bloquear && existente == null) {
            entidades.persist(new BloqueioJpa(chave));
        } else if (!bloquear && existente != null) {
            entidades.remove(existente);
        }
        entidades.createQuery("select c.id from ConversaJpa c where c.dmPrimeiro = :primeiro and c.dmSegundo = :segundo", UUID.class)
                .setParameter("primeiro", par.primeiro()).setParameter("segundo", par.segundo()).getResultList()
                .forEach(id -> avisar(id, null));
    }

    @Override
    @Transactional
    public UUID criarGrupo(UUID ator, String nome, List<String> usuarios) {
        var convidados = idsDeUsuarios(usuarios);
        var membros = juntoCom(ator, convidados);
        RegrasConversa.conferirCapacidade(membros.size());
        seguimentos.travarUsuarios(membros);
        seguimentos.exigirAmigos(ator, convidados);
        var conversa = ConversaJpa.grupo(nome);
        entidades.persist(conversa);
        for (UUID membro : membros) {
            entidades.persist(new MembroJpa(conversa.id(), membro, membro.equals(ator)));
        }
        avisar(conversa.id(), null);
        return conversa.id();
    }

    @Override
    @Transactional(readOnly = true)
    public DadosChat.Grupo grupo(UUID ator, UUID conversa) {
        acessarGrupo(ator, conversa, false);
        var nome = entidades.createQuery("select c.nome from ConversaJpa c where c.id = :id", String.class)
                .setParameter("id", conversa).getSingleResult();
        var membros = entidades.createQuery("""
                select u.id, u.nomeUsuario, p.admin from MembroJpa p join UsuarioJpa u on u.id = p.id.usuarioId
                where p.id.conversaId = :conversa and p.ativo order by u.nomeChave
                """, Tuple.class).setParameter("conversa", conversa).getResultList().stream()
                .map(linha -> new DadosChat.Membro(linha.get(0, UUID.class), linha.get(1, String.class),
                        linha.get(2, Boolean.class))).toList();
        return new DadosChat.Grupo(conversa, nome, membros);
    }

    @Override
    @Transactional
    public void renomearGrupo(UUID ator, UUID conversa, String nome) {
        acessarGrupo(ator, conversa, true);
        RegrasConversa.exigirAdmin(admin(ator, conversa));
        entidades.find(ConversaJpa.class, conversa).renomear(nome);
        avisar(conversa, null);
    }

    @Override
    @Transactional
    public void membro(UUID ator, UUID conversa, DadosChat.AcaoGrupo acao, UUID alvo) {
        acessarGrupo(ator, conversa, true);
        if (acao != DadosChat.AcaoGrupo.SAIR) {
            RegrasConversa.exigirAdmin(admin(ator, conversa));
        }
        UUID membro = acao == DadosChat.AcaoGrupo.SAIR ? ator : alvo;
        boolean adminDoAlvo = admin(membro, conversa);
        var registro = entidades.find(MembroJpa.class, new MembroJpa.Chave(conversa, membro));
        if (acao == DadosChat.AcaoGrupo.PROMOVER) {
            registro.promover();
        } else {
            long administradores = entidades.createQuery(
                    "select count(p) from MembroJpa p where p.id.conversaId = :id and p.ativo and p.admin", Long.class)
                    .setParameter("id", conversa).getSingleResult();
            RegrasConversa.manterAdmin(adminDoAlvo, administradores);
            registro.desativar();
        }
        avisar(conversa, membro);
    }

    @Override
    @Transactional
    public void adicionarMembros(UUID ator, UUID conversa, List<String> usuarios) {
        acessarGrupo(ator, conversa, false);
        RegrasConversa.exigirAdmin(admin(ator, conversa));
        var candidatos = idsDeUsuarios(usuarios);
        seguimentos.travarUsuarios(juntoCom(ator, candidatos));
        acessarGrupo(ator, conversa, true);
        RegrasConversa.exigirAdmin(admin(ator, conversa));
        var ativos = participantes(conversa);
        var convidados = candidatos.stream().filter(id -> !ativos.contains(id)).toList();
        RegrasConversa.conferirCapacidade(ativos.size() + convidados.size());
        seguimentos.exigirAmigos(ator, convidados);
        if (!convidados.isEmpty()) {
            for (UUID convidado : convidados) {
                var membro = entidades.find(MembroJpa.class, new MembroJpa.Chave(conversa, convidado));
                if (membro == null) {
                    entidades.persist(new MembroJpa(conversa, convidado, false));
                } else {
                    membro.reativar();
                }
            }
            avisar(conversa, null);
        }
    }

    private List<UUID> idsDeUsuarios(List<String> nomes) {
        if (nomes.isEmpty()) {
            return List.of();
        }
        var ids = entidades.createQuery("select u.id from UsuarioJpa u where u.nomeChave in (:nomes)", UUID.class)
                .setParameter("nomes", nomes).getResultList();
        if (ids.size() != nomes.size()) {
            throw new ConversaIndisponivel();
        }
        return ids;
    }

    private LinkedHashSet<UUID> juntoCom(UUID ator, List<UUID> convidados) {
        var usuarios = new LinkedHashSet<>(convidados);
        usuarios.add(ator);
        return usuarios;
    }

    private boolean admin(UUID usuario, UUID conversa) {
        var papeis = entidades.createQuery("""
                select p.admin from MembroJpa p where p.id.conversaId = :conversa and p.id.usuarioId = :usuario and p.ativo
                """, Boolean.class).setParameter("conversa", conversa).setParameter("usuario", usuario).getResultList();
        if (papeis.isEmpty()) {
            throw new ConversaIndisponivel();
        }
        return papeis.get(0);
    }

    private void acessarGrupo(UUID ator, UUID conversa, boolean travar) {
        if (!"GRUPO".equals(acessar(ator, conversa, travar).tipo())) {
            throw new ConversaIndisponivel();
        }
    }

    @Override
    @Transactional
    public Mensagem alterar(UUID ator, UUID conversa, UUID id, long versao, String texto, boolean apagar) {
        acessar(ator, conversa, false);
        var mensagem = entidades.find(MensagemJpa.class, id);
        if (mensagem == null || !mensagem.conversaId().equals(conversa)) {
            throw new ConversaIndisponivel();
        }
        if (mensagem.autorId().equals(ator) && mensagem.versao() != versao) {
            throw new ConflitoMensagem("A mensagem já foi alterada. Atualize a conversa.");
        }
        RegrasConversa.conferirAlteracao(ator, mensagem.autorId(), mensagem.enviadaEm().toInstant(),
                java.time.Instant.now(), mensagem.apagada());
        if (apagar) {
            mensagem.apagar();
        } else {
            int anexos = entidades.createQuery("select count(a) from AnexoJpa a where a.mensagemId = :id", Long.class)
                    .setParameter("id", id).getSingleResult().intValue();
            boolean compartilhamento = entidades.createQuery("select count(s) from ReceitaCompartilhadaJpa s where s.id = :id", Long.class)
                    .setParameter("id", id).getSingleResult() > 0;
            if (compartilhamento && !mensagem.temTexto()) {
                throw new OperacaoProibida("A mensagem enviada com a receita não tem texto para editar.");
            }
            var dados = new ConteudoMensagem(texto, anexos, compartilhamento);
            mensagem.editar(dados.texto(), TextosReceitas.normalizar(dados.texto()));
        }
        try {
            entidades.flush();
        } catch (OptimisticLockException erro) {
            throw new ConflitoMensagem("A mensagem já foi alterada. Atualize a conversa.");
        }
        avisar(conversa, null);
        return anexar(mensagemPorId(ator, id)).get(0);
    }

    @Override
    @Transactional(readOnly = true)
    public DadosChat.Arquivo anexo(UUID ator, UUID conversa, UUID id, boolean miniatura) {
        acessar(ator, conversa, false);
        var tipos = entidades.createQuery("""
                select a.tipo from AnexoJpa a join MensagemJpa m on m.id = a.mensagemId
                where a.id = :id and m.conversaId = :conversa and not m.apagada and (m.processada or m.autorId = :ator)
                """, TipoFoto.class).setParameter("id", id).setParameter("conversa", conversa)
                .setParameter("ator", ator).getResultList();
        if (tipos.isEmpty()) {
            throw new ConversaIndisponivel();
        }
        if (miniatura) {
            var imagem = miniaturas.ler(id);
            if (imagem.isPresent()) {
                return new DadosChat.Arquivo(TipoFoto.JPEG.mime(), imagem.get());
            }
        }
        byte[] bytes = arquivos.ler(id).orElseThrow(ConversaIndisponivel::new);
        return new DadosChat.Arquivo(tipos.get(0).mime(), bytes);
    }

    @Override
    public List<UUID> participantes(UUID conversa) {
        return entidades.createQuery("select p.id.usuarioId from MembroJpa p where p.id.conversaId = :id and p.ativo", UUID.class)
                .setParameter("id", conversa).getResultList();
    }

    Acesso acessar(UUID ator, UUID conversa, boolean travar) {
        // Bloqueie primeiro a conversa e confira o vínculo novamente após obter o lock.
        var resultados = ProjecoesSql.listar(entidades, """
                select c.tipo, c.dm_primeiro, c.dm_segundo, c.ultima_seq
                from chat_conversa c where c.id = :conversa and (c.tipo = 'GRUPO' or c.dm_ativa)
                  and exists (select 1 from chat_membro p where p.conversa_id = c.id and p.usuario_id = :ator and p.ativo)
                """ + (travar ? " for update" : ""), Map.of("conversa", conversa, "ator", ator));
        if (resultados.isEmpty() || (travar && entidades.createQuery("""
                select count(p) from MembroJpa p where p.id.conversaId = :conversa and p.id.usuarioId = :ator and p.ativo
                """, Long.class).setParameter("conversa", conversa).setParameter("ator", ator).getSingleResult() == 0)) {
            throw new ConversaIndisponivel();
        }
        var linha = resultados.get(0);
        var primeiro = uuid(linha, "dm_primeiro");
        var par = primeiro == null ? null : new SeguimentosJpa.Par(primeiro, uuid(linha, "dm_segundo"));
        return new Acesso(linha.get("tipo", String.class), par, linha.get("ultima_seq", Number.class).longValue());
    }

    void avisar(UUID conversa, UUID afetado) {
        eventos.registrar(Evento.novo(ALTERADA, conversa, afetado));
    }

    private List<Mensagem> mensagemPorId(UUID ator, UUID id) {
        return ProjecoesSql.listar(entidades, MENSAGENS + " where m.id = :id",
                Map.of("ator", ator, "id", id)).stream().map(ChatJpa::mensagem).toList();
    }

    List<Mensagem> anexar(List<Mensagem> mensagens) {
        if (mensagens.isEmpty()) {
            return mensagens;
        }
        var anexos = new HashMap<UUID, List<Anexo>>();
        var registros = entidades.createQuery("""
                select a from AnexoJpa a join MensagemJpa m on m.id = a.mensagemId
                where a.mensagemId in (:ids) and not m.apagada order by a.id
                """, AnexoJpa.class).setParameter("ids", mensagens.stream().map(Mensagem::id).toList()).getResultList();
        for (var registro : registros) {
            anexos.computeIfAbsent(registro.mensagemId(), id -> new ArrayList<>())
                    .add(new Anexo(registro.id(), registro.tipo().name(), registro.miniatura()));
        }
        return mensagens.stream().map(m -> new Mensagem(m.id(), m.sequencia(), m.autorId(), m.autor(), m.texto(),
                m.versao(), m.enviadaEm(), m.editada(), m.apagada(), m.status(),
                anexos.getOrDefault(m.id(), List.of()), m.compartilhamento())).toList();
    }

    private void travarUsuarios(SeguimentosJpa.Par par) {
        seguimentos.travarUsuarios(List.of(par.primeiro(), par.segundo()));
    }

    private boolean bloqueado(SeguimentosJpa.Par par) {
        return entidades.find(BloqueioJpa.class, new BloqueioJpa.Chave(par.primeiro(), par.segundo())) != null
                || entidades.find(BloqueioJpa.class, new BloqueioJpa.Chave(par.segundo(), par.primeiro())) != null;
    }

    private static Mensagem mensagem(Tuple linha) {
        boolean apagada = linha.get("apagada", Boolean.class);
        var compartilhamento = apagada || uuid(linha, "compartilhamento") == null ? null :
                new DadosChat.ReceitaCompartilhada(uuid(linha, "receita_id"), linha.get("receita_titulo", String.class),
                        uuid(linha, "receita_foto"), linha.get("visto", Boolean.class));
        return new Mensagem(uuid(linha, "id"), linha.get("sequencia", Number.class).longValue(), uuid(linha, "autor_id"),
                linha.get("nome_usuario", String.class), apagada ? "" : linha.get("texto", String.class),
                linha.get("versao", Number.class).longValue(), ProjecoesSql.dataHora(linha, "enviada_em").toInstant(),
                linha.get("editada", Boolean.class), apagada,
                EstadoMensagem.calcular(linha.get("processada", Boolean.class), linha.get("leitura_pendente", Boolean.class)).name(),
                List.of(), compartilhamento);
    }

    record Acesso(String tipo, SeguimentosJpa.Par par, long sequencia) {}
}
