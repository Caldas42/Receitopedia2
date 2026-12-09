package dev.pedrocaldas.receitopedia.dominio.pessoas;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Base64;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;

public record DadosPerfil(String nomeExibicao, String biografia, String fotoPerfil) {
    private static final String PNG = "data:image/png;base64,";
    private static final String JPEG = "data:image/jpeg;base64,";
    private static final int LIMITE_BYTES = 512 * 1024;
    private static final int LIMITE_BASE64 = ((LIMITE_BYTES + 2) / 3) * 4;
    private static final long LIMITE_PIXELS = 16_000_000;
    private static final String FOTO_INVALIDA = "Use uma imagem PNG ou JPEG válida de até 512 KB.";

    public DadosPerfil {
        nomeExibicao = nomeExibicao == null ? "" : nomeExibicao.strip();
        biografia = biografia == null ? "" : biografia.strip();
        fotoPerfil = fotoPerfil == null ? "" : fotoPerfil;
        if (nomeExibicao.length() > 80 || biografia.length() > 500) {
            throw new IllegalArgumentException("Use até 80 caracteres no nome e 500 na biografia.");
        }
        if (!fotoPerfil.isEmpty()) {
            validarFoto(fotoPerfil);
        }
    }

    private static void validarFoto(String foto) {
        String formato;
        int inicio;
        if (foto.startsWith(PNG)) {
            formato = "PNG";
            inicio = PNG.length();
        } else if (foto.startsWith(JPEG)) {
            formato = "JPEG";
            inicio = JPEG.length();
        } else {
            throw new IllegalArgumentException(FOTO_INVALIDA);
        }
        if (foto.length() - inicio > LIMITE_BASE64) {
            throw new IllegalArgumentException(FOTO_INVALIDA);
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(foto.substring(inicio));
        } catch (IllegalArgumentException erro) {
            throw new IllegalArgumentException(FOTO_INVALIDA, erro);
        }
        if (bytes.length > LIMITE_BYTES) {
            throw new IllegalArgumentException(FOTO_INVALIDA);
        }

        try (var imagem = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
            var leitores = ImageIO.getImageReaders(imagem);
            if (!leitores.hasNext()) {
                throw new IllegalArgumentException(FOTO_INVALIDA);
            }
            var leitor = leitores.next();
            try {
                leitor.setInput(imagem, true, true);
                if (!formato.equalsIgnoreCase(leitor.getFormatName())) {
                    throw new IllegalArgumentException(FOTO_INVALIDA);
                }
                if ((long) leitor.getWidth(0) * leitor.getHeight(0) > LIMITE_PIXELS) {
                    throw new IllegalArgumentException("A foto de perfil deve ter até 16 megapixels.");
                }
                leitor.read(0);
            } finally {
                leitor.dispose();
            }
        } catch (IOException erro) {
            throw new IllegalArgumentException(FOTO_INVALIDA, erro);
        }
    }
}
