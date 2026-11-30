# language: pt
Funcionalidade: Tempo de preparo da receita

  Cenário: Deixar horas e minutos sem preencher
    Dado que informei horas como ausente e minutos como ausente
    Quando calcular o tempo de preparo
    Então a receita fica sem tempo de preparo informado

  Esquema do Cenário: Calcular o tempo de preparo com horas <horas> e minutos <minutos>
    Dado que informei horas como <horas> e minutos como <minutos>
    Quando calcular o tempo de preparo
    Então o tempo de preparo é de <total> minutos

    Exemplos:
      | horas   | minutos | total |
      | 0       | ausente | 0     |
      | 2       | ausente | 120   |
      | ausente | 45      | 45    |
      | 1       | 30      | 90    |

  Esquema do Cenário: Rejeitar tempo com horas <horas> e minutos <minutos>
    Dado que informei horas como <horas> e minutos como <minutos>
    Quando calcular o tempo de preparo
    Então o tempo de preparo é rejeitado com "<mensagem>"

    Exemplos:
      | horas   | minutos | mensagem                                   |
      | -1      | ausente | Informe horas inteiras entre 0 e 99.       |
      | 100     | 0       | Informe horas inteiras entre 0 e 99.       |
      | ausente | -1      | Informe minutos inteiros entre 0 e 59.     |
      | 1       | 60      | Informe minutos inteiros entre 0 e 59.     |
