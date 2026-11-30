package dev.pedrocaldas.receitopedia.infraestrutura.persistencia.jpa;

import java.nio.ByteBuffer;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;

public final class ProjecoesSql {
    private ProjecoesSql() {
    }

    @SuppressWarnings("unchecked")
    public static List<Tuple> listar(EntityManager entidades, String sql, Map<String, ?> parametros) {
        var consulta = entidades.createNativeQuery(sql, Tuple.class);
        parametros.forEach(consulta::setParameter);
        return consulta.getResultList();
    }

    public static UUID uuid(Tuple linha, String coluna) {
        Object valor = linha.get(coluna);
        if (valor instanceof byte[] bytes) {
            var partes = ByteBuffer.wrap(bytes);
            return new UUID(partes.getLong(), partes.getLong());
        }
        return (UUID) valor;
    }

    public static OffsetDateTime dataHora(Tuple linha, String coluna) {
        Object valor = linha.get(coluna);
        if (valor instanceof Instant instante) {
            return instante.atOffset(ZoneOffset.UTC);
        }
        return (OffsetDateTime) valor;
    }
}
