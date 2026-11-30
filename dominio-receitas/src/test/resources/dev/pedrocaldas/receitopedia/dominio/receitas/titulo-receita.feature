# language: pt
Funcionalidade: Título obrigatório da receita

  Cenário: Remover espaços das extremidades do título
    Dado uma receita com título "  Café  "
    Quando validar os dados da receita
    Então a receita é aceita com o título "Café"

  Cenário: Aceitar título de 120 caracteres
    Dado uma receita com título de 120 caracteres
    Quando validar os dados da receita
    Então a receita é aceita com um título de 120 caracteres

  Cenário: Rejeitar receita sem título
    Dado uma receita sem título
    Quando validar os dados da receita
    Então a receita é rejeitada porque o título deve ter entre 1 e 120 caracteres

  Cenário: Rejeitar título com apenas espaços em branco
    Dado uma receita com título formado apenas por espaços em branco
    Quando validar os dados da receita
    Então a receita é rejeitada porque o título deve ter entre 1 e 120 caracteres

  Cenário: Rejeitar título acima de 120 caracteres
    Dado uma receita com título de 121 caracteres
    Quando validar os dados da receita
    Então a receita é rejeitada porque o título deve ter entre 1 e 120 caracteres
