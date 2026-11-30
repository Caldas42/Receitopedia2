package dev.pedrocaldas.receitopedia;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import dev.pedrocaldas.receitopedia.aplicacao.receitas.ArmazenamentoFotos;
import dev.pedrocaldas.receitopedia.aplicacao.receitas.ReceitaRepositorioAplicacao;
import dev.pedrocaldas.receitopedia.aplicacao.receitas.ReceitaServicoAplicacao;
import dev.pedrocaldas.receitopedia.dominio.receitas.ReceitaRepositorio;
import dev.pedrocaldas.receitopedia.dominio.receitas.ReceitaServico;

@SpringBootApplication
public class BackendAplicacao {
    @Bean
    ReceitaServico receitaServico(ReceitaRepositorio repositorio) {
        return new ReceitaServico(repositorio);
    }

    @Bean
    ReceitaServicoAplicacao receitaServicoAplicacao(ReceitaRepositorioAplicacao repositorio,
            ReceitaServico receitas, ArmazenamentoFotos armazenamento) {
        return new ReceitaServicoAplicacao(repositorio, receitas, armazenamento);
    }

    public static void main(String[] args) {
        SpringApplication.run(BackendAplicacao.class, args);
    }
}
