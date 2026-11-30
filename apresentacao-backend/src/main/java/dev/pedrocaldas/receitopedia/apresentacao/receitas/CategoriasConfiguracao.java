package dev.pedrocaldas.receitopedia.apresentacao.receitas;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import dev.pedrocaldas.receitopedia.dominio.receitas.CategoriaRepositorio;
import dev.pedrocaldas.receitopedia.dominio.receitas.CategoriaServico;

@Configuration
class CategoriasConfiguracao {
    @Bean
    CategoriaServico categorias(CategoriaRepositorio repositorio) {
        return new CategoriaServico(repositorio);
    }
}
