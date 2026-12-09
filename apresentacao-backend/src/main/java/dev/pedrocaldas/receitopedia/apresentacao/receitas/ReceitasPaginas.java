package dev.pedrocaldas.receitopedia.apresentacao.receitas;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ReceitasPaginas {
    @GetMapping({"/entrar", "/cadastro", "/configuracoes-conta", "/configuracoes-privacidade", "/denuncias", "/categorias", "/mensagens", "/pessoas", "/perfis/{id}", "/ranking", "/minhas-receitas", "/receitas", "/receitas/{id}", "/receitas/{id}/editar"})
    public String carregarAngular() {
        return "forward:/index.html";
    }
}
