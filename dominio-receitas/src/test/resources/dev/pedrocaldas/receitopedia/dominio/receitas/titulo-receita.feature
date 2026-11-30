Feature: Título obrigatório da receita

  Scenario: Remover espaços das extremidades do título
    Given uma receita com título "  Café  "
    When validar os dados da receita
    Then a receita é aceita com o título "Café"

  Scenario: Aceitar título de 120 caracteres
    Given uma receita com título de 120 caracteres
    When validar os dados da receita
    Then a receita é aceita com um título de 120 caracteres

  Scenario: Rejeitar receita sem título
    Given uma receita sem título
    When validar os dados da receita
    Then a receita é rejeitada porque o título deve ter entre 1 e 120 caracteres

  Scenario: Rejeitar título com apenas espaços em branco
    Given uma receita com título formado apenas por espaços em branco
    When validar os dados da receita
    Then a receita é rejeitada porque o título deve ter entre 1 e 120 caracteres

  Scenario: Rejeitar título acima de 120 caracteres
    Given uma receita com título de 121 caracteres
    When validar os dados da receita
    Then a receita é rejeitada porque o título deve ter entre 1 e 120 caracteres
