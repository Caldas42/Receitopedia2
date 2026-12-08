package dev.pedrocaldas.receitopedia.infraestrutura.denuncias;

import java.time.Instant;
import java.util.UUID;
import dev.pedrocaldas.receitopedia.dominio.denuncias.Denuncia;
import jakarta.persistence.*;

@Entity
@Table(name = "denuncia")
class DenunciaJpa {
    @Id private UUID id;
    @Column(nullable = false) private UUID denunciante;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 10) private Denuncia.Tipo tipo;
    @Column(nullable = false) private UUID alvo;
    @Column(nullable = false, length = 120) private String nomeAlvo;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 25) private Denuncia.Motivo motivo;
    @Column(nullable = false, length = 500) private String descricao;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 15) private Denuncia.Estado estado;
    @Column(nullable = false) private Instant criadaEm;
    private UUID moderador;
    private Instant analisadaEm;

    protected DenunciaJpa() {}

    DenunciaJpa(Denuncia d) {
        id = d.id(); denunciante = d.denunciante(); tipo = d.tipo(); alvo = d.alvo(); nomeAlvo = d.nomeAlvo();
        motivo = d.motivo(); descricao = d.descricao(); criadaEm = d.criadaEm(); atualizar(d);
    }

    void atualizar(Denuncia d) {
        estado = d.estado(); moderador = d.moderador(); analisadaEm = d.analisadaEm();
    }

    Denuncia paraDominio() {
        return new Denuncia(id, denunciante, tipo, alvo, nomeAlvo, motivo, descricao, estado, criadaEm, moderador, analisadaEm);
    }
}
