package dev.pedrocaldas.receitopedia.aplicacao.receitas;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public interface Comentarios {
    record Comentario(UUID id, UUID pai, UUID autorId, String autor, String texto, OffsetDateTime criadoEm,
            OffsetDateTime editadoEm, long curtidas, boolean curtido) {}
    record Topico(Comentario comentario, List<Comentario> respostas) {}
    record Pagina(List<Topico> topicos, boolean temProxima) {}
    enum Ordem { RECENTES, CURTIDOS }

    Pagina listar(UUID receita, UUID ator, int pagina, Ordem ordem);
    UUID criar(UUID receita, UUID ator, UUID pai, String texto);
    void editar(UUID receita, UUID ator, UUID id, String texto);
    void excluir(UUID receita, UUID ator, UUID id);
    void curtir(UUID receita, UUID ator, UUID id);
}
