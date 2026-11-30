# language: pt
Funcionalidade: Conteúdo das mensagens

  Cenário: Remover espaços das extremidades do texto
    Dado uma mensagem com o texto "  Olá  " e sem anexos
    Quando validar o conteúdo da mensagem
    Então o conteúdo é aceito com o texto "Olá"

  Cenário: Enviar apenas uma imagem
    Dado uma mensagem com o texto "  "
    E a mensagem tem 1 anexo
    Quando validar o conteúdo da mensagem
    Então o conteúdo é aceito com o texto ""

  Cenário: Enviar texto no limite permitido
    Dado uma mensagem com 2000 repetições do caractere "é" e sem anexos
    Quando validar o conteúdo da mensagem
    Então o conteúdo é aceito com 2000 caracteres de texto

  Cenário: Rejeitar texto em branco sem anexos
    Dado uma mensagem com o texto "  " e sem anexos
    Quando validar o conteúdo da mensagem
    Então o conteúdo é rejeitado com "Escreva uma mensagem ou anexe uma imagem."

  Cenário: Rejeitar texto acima do limite
    Dado uma mensagem com 2001 repetições do caractere "a" e sem anexos
    Quando validar o conteúdo da mensagem
    Então o conteúdo é rejeitado com "A mensagem deve ter até 2000 caracteres."

  Cenário: Rejeitar mais de quatro imagens
    Dado uma mensagem com o texto "texto"
    E a mensagem tem 5 anexos
    Quando validar o conteúdo da mensagem
    Então o conteúdo é rejeitado com "Envie até quatro imagens por mensagem."
