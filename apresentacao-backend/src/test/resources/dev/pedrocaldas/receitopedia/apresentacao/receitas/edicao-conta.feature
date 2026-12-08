Feature: Edição de credenciais da conta

  Scenario: Alterar e-mail nome de usuário e senha
    Given uma conta autenticada para edição de credenciais
    When o titular altera e-mail nome e senha da conta
    Then as sessões anteriores são encerradas e as novas credenciais funcionam

  Scenario: Recusar senha atual incorreta
    Given uma conta autenticada para edição de credenciais
    When o titular tenta alterar a conta com senha atual incorreta
    Then as credenciais originais permanecem inalteradas

  Scenario: Recusar identificadores duplicados
    Given uma conta autenticada para edição de credenciais
    When o titular tenta utilizar e-mail ou nome de outra conta
    Then as credenciais originais permanecem inalteradas

  Scenario: Manter senha atual
    Given uma conta autenticada para edição de credenciais
    When o titular altera apenas o nome de usuário
    Then a senha anterior continua funcionando

  Scenario: Proteger os dados da conta
    Given uma conta autenticada para edição de credenciais
    Then um visitante não autenticado não pode consultar nem editar a conta
