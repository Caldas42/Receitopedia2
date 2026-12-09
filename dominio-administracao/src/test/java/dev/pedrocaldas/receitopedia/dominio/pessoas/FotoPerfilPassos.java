package dev.pedrocaldas.receitopedia.dominio.pessoas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;

import javax.imageio.ImageIO;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

public class FotoPerfilPassos {
    private String foto;
    private DadosPerfil perfil;
    private IllegalArgumentException falha;

    @Given("uma foto de perfil válida em {string}")
    public void gerarFoto(String formato) throws IOException {
        var bytes = new ByteArrayOutputStream();
        var imagem = new BufferedImage(2, 2, BufferedImage.TYPE_INT_RGB);
        ImageIO.write(imagem, formato, bytes);
        foto = "data:image/" + formato + ";base64," + Base64.getEncoder().encodeToString(bytes.toByteArray());
    }

    @Given("uma foto JPEG truncada")
    public void informarFotoTruncada() {
        foto = "data:image/jpeg;base64,/9j/";
    }

    @Given("a foto é declarada como JPEG")
    public void declararJpeg() {
        foto = foto.replace("data:image/png;", "data:image/jpeg;");
    }

    @When("salvar os dados do perfil")
    public void salvar() {
        try {
            perfil = new DadosPerfil("Pessoa", "", foto);
        } catch (IllegalArgumentException erro) {
            falha = erro;
        }
    }

    @Then("o perfil mantém a foto enviada")
    public void aceita() {
        assertNull(falha);
        assertNotNull(perfil);
        assertEquals(foto, perfil.fotoPerfil());
    }

    @Then("a foto é recusada")
    public void recusa() {
        assertNotNull(falha);
        assertNull(perfil);
    }
}
