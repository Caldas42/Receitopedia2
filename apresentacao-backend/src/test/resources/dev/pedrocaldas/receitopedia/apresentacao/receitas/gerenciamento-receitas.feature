Feature: Gerenciamento de receitas

  Scenario: Adicionar, visualizar, editar e remover uma receita
    When cadastro uma receita com o título "Bolo de cenoura"
    Then a receita aparece na lista
    And o detalhe mostra os ingredientes e as etapas na ordem cadastrada
    When edito o título para "Bolo de cenoura com cobertura"
    Then consulto a receita com o título "Bolo de cenoura com cobertura"
    When removo a receita na versão atual
    Then a receita deixa de aparecer na lista e o detalhe retorna 404

  Scenario: Rejeitar o cadastro sem ingredientes
    When tento cadastrar "Sopa" sem ingredientes
    Then o cadastro é recusado com a mensagem "Informe entre 1 e 50 ingredientes."

  Scenario: Resolver duas edições simultâneas da mesma versão
    Given que cadastrei uma receita com o título "Pão de queijo"
    When dois clientes alteram somente os ingredientes usando a mesma versão
    Then apenas uma edição é aceita e a outra retorna conflito
    And os ingredientes da edição aceita ficam salvos
    And uma exclusão baseada na versão antiga é recusada

  Scenario: Somente o dono pode modificar uma receita
    Given que cadastrei uma receita com o título "Bolo de milho"
    Then a receita é pública e identifica seu dono
    And um visitante precisa entrar para criar receitas
    And outro usuário e um administrador recebem 403 ao editar ou remover a receita

  Scenario: Ver as próprias receitas em uma aba separada
    Given que cadastrei uma receita com o título "Receita pessoal"
    Then Minhas Receitas lista somente as receitas do usuário logado

  Scenario: Recusar receita sem título
    When cadastro ingredientes e modo de preparo sem título

  Scenario: Usar somente minutos no tempo de preparo
    When cadastro uma receita com 45 minutos e sem horas
    Then o tempo consta como 45 minutos no detalhe e na lista
    And horas fracionárias são rejeitadas
