Feature: Configurações de privacidade
  Scenario: Alterar a privacidade individual de uma receita
    Given um autor com receita pública e uma visitante autenticada
    When o autor torna a receita privada pelo controle de privacidade
    Then a receita privada fica acessível apenas ao autor
    When o autor volta a tornar a receita pública pelo controle de privacidade
    Then a receita pública volta a ser visível sem perder seus dados

  Scenario: Impedir alterações por terceiros
    Given um autor com receita pública e uma visitante autenticada
    Then a alteração de privacidade por terceiros é recusada

  Scenario: Impedir alterações concorrentes com versão antiga
    Given um autor com receita pública e uma visitante autenticada
    When o autor torna a receita privada pelo controle de privacidade
    Then a alteração com versão antiga é recusada

  Scenario: Restaurar o acesso a um perfil público
    Given um autor com receita pública e uma visitante autenticada
    When o autor torna seu perfil privado e depois público novamente
    Then a receita pública volta a ser visível sem perder seus dados
