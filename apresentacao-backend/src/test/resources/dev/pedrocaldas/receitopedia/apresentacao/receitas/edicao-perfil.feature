Feature: Edição do perfil pessoal

  Scenario: Atualizar dados públicos e respeitar privacidade
    Given uma conta com perfil editável e uma visitante
    When o dono salva nome de exibição e biografia
    Then a visitante consulta os novos dados do perfil
    When o dono torna o perfil privado
    Then a visitante não recebe os dados complementares

  Scenario: Recusar biografia longa
    Given uma conta com perfil editável e uma visitante
    Then uma biografia com mais de 500 caracteres é recusada
