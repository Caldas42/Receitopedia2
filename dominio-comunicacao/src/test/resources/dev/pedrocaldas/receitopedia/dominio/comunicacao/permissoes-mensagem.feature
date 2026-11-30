Feature: Permissões de envio e alteração de mensagens

  Scenario: Impedir envio de mensagem direta entre contas bloqueadas
    Given uma conversa direta bloqueada
    When verificar a permissão de envio da mensagem direta
    Then a ação é proibida com "As mensagens diretas entre estas contas estão bloqueadas."

  Scenario: Permitir ao autor alterar uma mensagem no limite de 15 minutos
    Given uma mensagem enviada
    When o autor tentar alterar a mensagem 900 segundos após o envio
    Then a alteração da mensagem é permitida

  Scenario: Impedir que o autor altere uma mensagem depois de 15 minutos
    Given uma mensagem enviada
    When o autor tentar alterar a mensagem 901 segundos após o envio
    Then a ação é proibida com "A mensagem só pode ser alterada ou apagada em até 15 minutos."

  Scenario: Impedir que outro participante altere a mensagem
    Given uma mensagem enviada
    When outro participante tentar alterar a mensagem logo após o envio
    Then a ação é proibida com "Somente o autor pode alterar a mensagem."

  Scenario: Impedir que o autor altere uma mensagem já apagada
    Given uma mensagem já apagada
    When o autor tentar alterar a mensagem 0 segundos após o envio
    Then a ação é proibida com "A mensagem só pode ser alterada ou apagada em até 15 minutos."
