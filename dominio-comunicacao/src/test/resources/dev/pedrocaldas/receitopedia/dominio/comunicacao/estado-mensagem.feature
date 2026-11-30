Feature: Acompanhamento do estado de uma mensagem no grupo

  Scenario: Mostrar mensagem enviada enquanto aguarda processamento
    Given uma mensagem que aguarda processamento
    And pelo menos um destinatário ativo ainda não leu a mensagem
    When consultar o estado da mensagem no grupo
    Then o estado da mensagem é ENVIADA

  Scenario: Mostrar mensagem entregue enquanto ainda há leitura pendente
    Given uma mensagem já processada
    And pelo menos um destinatário ativo ainda não leu a mensagem
    When consultar o estado da mensagem no grupo
    Then o estado da mensagem é ENTREGUE

  Scenario: Mostrar mensagem lida quando todos leram
    Given uma mensagem já processada
    And todos os destinatários ativos leram a mensagem
    When consultar o estado da mensagem no grupo
    Then o estado da mensagem é LIDA
