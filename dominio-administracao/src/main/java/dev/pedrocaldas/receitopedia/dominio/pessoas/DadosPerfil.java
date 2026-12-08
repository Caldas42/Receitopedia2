package dev.pedrocaldas.receitopedia.dominio.pessoas;

import java.util.Base64;

public record DadosPerfil(String nomeExibicao, String biografia, String fotoPerfil) {
    public DadosPerfil {
        nomeExibicao = nomeExibicao == null ? "" : nomeExibicao.strip();
        biografia = biografia == null ? "" : biografia.strip();
        fotoPerfil = fotoPerfil == null ? "" : fotoPerfil;
        if (nomeExibicao.length() > 80 || biografia.length() > 500) {
            throw new IllegalArgumentException("Use até 80 caracteres no nome e 500 na biografia.");
        }
        if (!fotoPerfil.isEmpty()) {
            boolean png = fotoPerfil.startsWith("data:image/png;base64,");
            boolean jpeg = fotoPerfil.startsWith("data:image/jpeg;base64,");
            if ((!png && !jpeg) || fotoPerfil.length() > 700000) {
                throw new IllegalArgumentException("Use uma imagem PNG ou JPEG de até 512 KB.");
            }
            byte[] bytes = Base64.getDecoder().decode(fotoPerfil.substring(fotoPerfil.indexOf(',') + 1));
            boolean assinatura = png ? bytes.length >= 8 && bytes[0] == (byte) 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4e && bytes[3] == 0x47 && bytes[4] == 13 && bytes[5] == 10 && bytes[6] == 26 && bytes[7] == 10
                    : bytes.length >= 3 && bytes[0] == (byte) 0xff && bytes[1] == (byte) 0xd8 && bytes[2] == (byte) 0xff;
            if (!assinatura || bytes.length > 524288) {
                throw new IllegalArgumentException("Imagem inválida ou maior que 512 KB.");
            }
        }
    }
}
