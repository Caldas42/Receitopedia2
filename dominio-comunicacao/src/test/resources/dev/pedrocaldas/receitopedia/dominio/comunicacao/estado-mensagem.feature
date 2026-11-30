# language: pt
Funcionalidade: Acompanhamento do estado de uma mensagem no grupo

  Cenário: Mostrar mensagem enviada enquanto aguarda processamento
    Dado uma mensagem que aguarda processamento
    E pelo menos um destinatário ativo ainda não leu a mensagem
    Quando consultar o estado da mensagem no grupo
    Então o estado da mensagem é ENVIADA

  Cenário: Mostrar mensagem entregue enquanto ainda há leitura pendente
    Dado uma mensagem já processada
    E pelo menos um destinatário ativo ainda não leu a mensagem
    Quando consultar o estado da mensagem no grupo
    Então o estado da mensagem é ENTREGUE

  Cenário: Mostrar mensagem lida quando todos leram
    Dado uma mensagem já processada
    E todos os destinatários ativos leram a mensagem
    Quando consultar o estado da mensagem no grupo
    Então o estado da mensagem é LIDA
