package dev.pedrocaldas.receitopedia.dominio.denuncias;

import java.time.Instant;
import java.util.UUID;

public record Denuncia(UUID id, UUID denunciante, Tipo tipo, UUID alvo, String nomeAlvo,
        Motivo motivo, String descricao, Estado estado, Instant criadaEm, UUID moderador, Instant analisadaEm) {
    public enum Tipo { RECEITA, PERFIL }
    public enum Motivo { CONTEUDO_OFENSIVO, SPAM, CONTEUDO_IMPROPRIO, PERFIL_FALSO, OUTROS }
    public enum Estado { PENDENTE, PROCEDENTE, IMPROCEDENTE }

    public static Denuncia nova(UUID denunciante, Tipo tipo, UUID alvo, String nomeAlvo, Motivo motivo, String descricao) {
        if (tipo == null || alvo == null || motivo == null || (tipo == Tipo.RECEITA && motivo == Motivo.PERFIL_FALSO)) {
            throw new IllegalArgumentException("Informe um alvo e um motivo válido.");
        }
        String texto = descricao == null ? "" : descricao.strip();
        if (texto.length() > 500 || (motivo == Motivo.OUTROS && texto.isBlank())) {
            throw new IllegalArgumentException("Informe uma descrição de até 500 caracteres; ela é obrigatória para outros motivos.");
        }
        return new Denuncia(UUID.randomUUID(), denunciante, tipo, alvo, nomeAlvo, motivo, texto,
                Estado.PENDENTE, Instant.now(), null, null);
    }

    public boolean exigeRemocaoReceita() {
        return tipo == Tipo.RECEITA && estado == Estado.PROCEDENTE;
    }

    public Denuncia analisar(UUID administrador, Estado decisao) {
        if (decisao == null || decisao == Estado.PENDENTE) {
            throw new IllegalArgumentException("Informe uma decisão válida.");
        }
        if (estado != Estado.PENDENTE) throw new IllegalStateException("Denúncia já analisada.");
        return new Denuncia(id, denunciante, tipo, alvo, nomeAlvo, motivo, descricao, decisao,
                criadaEm, administrador, Instant.now());
    }
}
