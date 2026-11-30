package dev.pedrocaldas.receitopedia.dominio.receitas;

import java.util.UUID;

public record NovaFoto(FotoReceita foto, byte[] bytes) {
    static NovaFoto de(byte[] bytes) {
        return new NovaFoto(new FotoReceita(UUID.randomUUID(), TipoFoto.detectar(bytes)), bytes);
    }
}
