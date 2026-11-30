package dev.pedrocaldas.receitopedia.dominio.comunicacao;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import dev.pedrocaldas.receitopedia.dominio.comunicacao.DadosChat.Mensagem;
import dev.pedrocaldas.receitopedia.dominio.receitas.AlteracaoFotos;

public class ChatServico {
    private static final int LIMITE_LEITURAS = 30;
    private final ConversasRepositorio repositorio;

    public ChatServico(ConversasRepositorio repositorio) {
        this.repositorio = repositorio;
    }

    public Mensagem enviar(UUID ator, UUID conversa, UUID id, String texto, List<byte[]> arquivos) {
        if (id == null) {
            throw new IllegalArgumentException("Informe o identificador UUID da mensagem.");
        }
        var conteudo = new ConteudoMensagem(texto, arquivos.size());
        var anexos = AlteracaoFotos.preparar(List.of(), arquivos, null).uploads();
        return repositorio.enviar(ator, conversa, id, conteudo, anexos);
    }

    public void enviarReceita(UUID ator, UUID conversa, UUID id, String texto) {
        repositorio.enviar(ator, conversa, id, new ConteudoMensagem(texto, 0, true), List.of());
    }

    public void ler(UUID ator, UUID conversa, List<UUID> ids) {
        if (ids == null || ids.size() > LIMITE_LEITURAS || ids.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Informe até 30 identificadores de mensagem.");
        }
        repositorio.ler(ator, conversa, ids.stream().distinct().toList());
    }

    public void bloquear(UUID ator, UUID alvo, boolean bloquear) {
        if (ator.equals(alvo)) {
            throw new IllegalArgumentException("Selecione outro usuário.");
        }
        repositorio.bloquear(ator, alvo, bloquear);
    }

    public UUID criarGrupo(UUID ator, String nome, List<String> membros) {
        var usuarios = nomesDoGrupo(membros);
        return repositorio.criarGrupo(ator, RegrasConversa.nomeGrupo(nome), usuarios);
    }

    public void renomearGrupo(UUID ator, UUID conversa, String nome) {
        repositorio.renomearGrupo(ator, conversa, RegrasConversa.nomeGrupo(nome));
    }

    public void adicionarMembros(UUID ator, UUID conversa, List<String> membros) {
        var usuarios = nomesDoGrupo(membros);
        if (usuarios.isEmpty()) {
            throw new IllegalArgumentException("Selecione ao menos um amigo.");
        }
        repositorio.adicionarMembros(ator, conversa, usuarios);
    }

    public void membro(UUID ator, UUID conversa, DadosChat.AcaoGrupo acao, UUID alvo) {
        repositorio.membro(ator, conversa, acao, alvo);
    }

    private List<String> nomesDoGrupo(List<String> membros) {
        var usuarios = membros == null ? List.<String>of() : membros.stream().map(ChatServico::nomeUsuario).distinct().toList();
        RegrasConversa.conferirCapacidade(usuarios.size());
        return usuarios;
    }

    public Mensagem alterar(UUID ator, UUID conversa, UUID mensagem, Long versao, String texto, boolean apagar) {
        if (versao == null || versao < 0) {
            throw new IllegalArgumentException("Informe a versão atual da mensagem.");
        }
        return repositorio.alterar(ator, conversa, mensagem, versao, texto, apagar);
    }

    public static String nomeUsuario(String nome) {
        String chave = nome == null ? "" : nome.strip().toLowerCase(Locale.ROOT);
        if (chave.isEmpty() || chave.length() > 20) {
            throw new IllegalArgumentException("Informe um nome de usuário válido.");
        }
        return chave;
    }
}
