Feature: Conteúdo das mensagens

  Scenario: Remover espaços das extremidades do texto
    Given uma mensagem com o texto "  Olá  " e sem anexos
    When validar o conteúdo da mensagem
    Then o conteúdo é aceito com o texto "Olá"

  Scenario: Enviar apenas uma imagem
    Given uma mensagem com o texto "  "
    And a mensagem tem 1 anexo
    When validar o conteúdo da mensagem
    Then o conteúdo é aceito com o texto ""

  Scenario: Enviar texto no limite permitido
    Given uma mensagem com 2000 repetições do caractere "é" e sem anexos
    When validar o conteúdo da mensagem
    Then o conteúdo é aceito com 2000 caracteres de texto

  Scenario: Rejeitar texto em branco sem anexos
    Given uma mensagem com o texto "  " e sem anexos
    When validar o conteúdo da mensagem
    Then o conteúdo é rejeitado com "Escreva uma mensagem ou anexe uma imagem."

  Scenario: Rejeitar texto acima do limite
    Given uma mensagem com 2001 repetições do caractere "a" e sem anexos
    When validar o conteúdo da mensagem
    Then o conteúdo é rejeitado com "A mensagem deve ter até 2000 caracteres."

  Scenario: Rejeitar mais de quatro imagens
    Given uma mensagem com o texto "texto"
    And a mensagem tem 5 anexos
    When validar o conteúdo da mensagem
    Then o conteúdo é rejeitado com "Envie até quatro imagens por mensagem."
