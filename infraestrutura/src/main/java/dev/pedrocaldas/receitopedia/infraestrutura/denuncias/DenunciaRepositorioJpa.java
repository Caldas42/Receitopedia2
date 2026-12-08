package dev.pedrocaldas.receitopedia.infraestrutura.denuncias;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import dev.pedrocaldas.receitopedia.dominio.denuncias.Denuncia;
import dev.pedrocaldas.receitopedia.dominio.denuncias.DenunciaRepositorio;
import dev.pedrocaldas.receitopedia.infraestrutura.persistencia.jpa.usuarios.UsuarioJpa;
import jakarta.persistence.*;

@Repository
class DenunciaRepositorioJpa implements DenunciaRepositorio {
    @PersistenceContext private EntityManager entidades;

    @Override
    @Transactional
    public boolean registrar(Denuncia d) {
        if (entidades.find(UsuarioJpa.class, d.denunciante(), LockModeType.PESSIMISTIC_WRITE) == null) {
            throw new SecurityException("Conta indisponível.");
        }
        var existentes = entidades.createQuery("select count(d) from DenunciaJpa d where d.denunciante = :ator and d.tipo = :tipo and d.alvo = :alvo", Long.class)
                .setParameter("ator", d.denunciante()).setParameter("tipo", d.tipo()).setParameter("alvo", d.alvo()).getSingleResult();
        if (existentes > 0) return false;
        entidades.persist(new DenunciaJpa(d));
        return true;
    }

    @Override
    public Optional<Denuncia> buscarParaAnalise(UUID id) {
        return Optional.ofNullable(entidades.find(DenunciaJpa.class, id, LockModeType.PESSIMISTIC_WRITE)).map(DenunciaJpa::paraDominio);
    }

    @Override
    public void atualizar(Denuncia d) {
        entidades.find(DenunciaJpa.class, d.id()).atualizar(d);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Denuncia> listar(Denuncia.Estado estado, int pagina, int tamanho) {
        return entidades.createQuery("select d from DenunciaJpa d where d.estado = :estado order by d.criadaEm desc, d.id", DenunciaJpa.class)
                .setParameter("estado", estado).setFirstResult(pagina * tamanho).setMaxResults(tamanho)
                .getResultList().stream().map(DenunciaJpa::paraDominio).toList();
    }
}
