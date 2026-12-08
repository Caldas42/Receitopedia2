Feature: Registro de receitas preparadas

  Background:
    Given duas contas e uma receita pública para registrar preparos

  Scenario: Marcar e desfazer o preparo sem duplicidades
    When a visitante marca a receita como preparada
    Then o preparo aparece uma única vez no histórico pessoal e pode ser desfeito

  Scenario: Proteger as operações de preparo
    Then o histórico e as marcações exigem autenticação

  Scenario: Respeitar a visibilidade da receita
    When a visitante marca a receita como preparada
    Then receitas inacessíveis deixam de aparecer no histórico até recuperarem a visibilidade

  Scenario: Respeitar a privacidade de quem preparou
    When a visitante marca a receita como preparada
    Then o contador respeita a privacidade de quem preparou a receita

  Scenario: Remover registros de uma receita excluída
    When a visitante marca a receita como preparada
    Then a remoção da receita exclui seus registros de preparo
