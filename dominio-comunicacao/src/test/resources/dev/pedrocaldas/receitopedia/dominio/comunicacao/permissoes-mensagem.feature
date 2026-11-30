# language: pt
Funcionalidade: Permissões de envio e alteração de mensagens

  Cenário: Impedir envio de mensagem direta entre contas bloqueadas
    Dado uma conversa direta bloqueada
    Quando verificar a permissão de envio da mensagem direta
    Então a ação é proibida com "As mensagens diretas entre estas contas estão bloqueadas."

  Cenário: Permitir ao autor alterar uma mensagem no limite de 15 minutos
    Dado uma mensagem enviada
    Quando o autor tentar alterar a mensagem 900 segundos após o envio
    Então a alteração da mensagem é permitida

  Cenário: Impedir que o autor altere uma mensagem depois de 15 minutos
    Dado uma mensagem enviada
    Quando o autor tentar alterar a mensagem 901 segundos após o envio
    Então a ação é proibida com "A mensagem só pode ser alterada ou apagada em até 15 minutos."

  Cenário: Impedir que outro participante altere a mensagem
    Dado uma mensagem enviada
    Quando outro participante tentar alterar a mensagem logo após o envio
    Então a ação é proibida com "Somente o autor pode alterar a mensagem."

  Cenário: Impedir que o autor altere uma mensagem já apagada
    Dado uma mensagem já apagada
    Quando o autor tentar alterar a mensagem 0 segundos após o envio
    Então a ação é proibida com "A mensagem só pode ser alterada ou apagada em até 15 minutos."
