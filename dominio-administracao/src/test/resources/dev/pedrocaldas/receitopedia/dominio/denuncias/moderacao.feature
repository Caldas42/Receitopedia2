Feature: Decisão de moderação sobre denúncias

  Scenario Outline: Uma decisão de moderar <tipo> como <estado>
    Given uma denúncia pendente do tipo "<tipo>"
    When o moderador decide "<estado>"
    Then a decisão "<resultado>" exige a exclusão da receita

    Examples:
      | tipo    | estado       | resultado |
      | RECEITA | PROCEDENTE   | sim       |
      | RECEITA | IMPROCEDENTE | não       |
      | PERFIL  | PROCEDENTE   | não       |

  Scenario: Recusar nova decisão após a denúncia ser analisada
    Given uma denúncia pendente do tipo "RECEITA"
    When o moderador decide "PROCEDENTE"
    Then uma nova decisão sobre a mesma denúncia é recusada
