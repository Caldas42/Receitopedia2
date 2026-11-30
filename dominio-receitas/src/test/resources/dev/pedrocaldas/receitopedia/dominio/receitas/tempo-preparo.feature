Feature: Tempo de preparo da receita

  Scenario: Deixar horas e minutos sem preencher
    Given que informei horas como ausente e minutos como ausente
    When calcular o tempo de preparo
    Then a receita fica sem tempo de preparo informado

  Scenario Outline: Calcular o tempo de preparo com horas <horas> e minutos <minutos>
    Given que informei horas como <horas> e minutos como <minutos>
    When calcular o tempo de preparo
    Then o tempo de preparo é de <total> minutos

    Examples:
      | horas   | minutos | total |
      | 0       | ausente | 0     |
      | 2       | ausente | 120   |
      | ausente | 45      | 45    |
      | 1       | 30      | 90    |

  Scenario Outline: Rejeitar tempo com horas <horas> e minutos <minutos>
    Given que informei horas como <horas> e minutos como <minutos>
    When calcular o tempo de preparo
    Then o tempo de preparo é rejeitado com "<mensagem>"

    Examples:
      | horas   | minutos | mensagem                                   |
      | -1      | ausente | Informe horas inteiras entre 0 e 99.       |
      | 100     | 0       | Informe horas inteiras entre 0 e 99.       |
      | ausente | -1      | Informe minutos inteiros entre 0 e 59.     |
      | 1       | 60      | Informe minutos inteiros entre 0 e 59.     |
