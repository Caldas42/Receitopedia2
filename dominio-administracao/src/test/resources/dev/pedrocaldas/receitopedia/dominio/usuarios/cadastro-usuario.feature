# language: pt
Funcionalidade: Validação do cadastro de usuário

  Cenário: Normalizar e-mail e nome sem alterar a senha
    Dado um cadastro com e-mail "  PESSOA@example.com  ", nome "  Minha.Conta-1_  " e senha " Abc123! "
    Quando validar os dados do cadastro
    Então o cadastro contém o e-mail "pessoa@example.com" e o nome "Minha.Conta-1_"
    E a chave do nome para comparação é "minha.conta-1_"
    E a senha permanece exatamente " Abc123! "

  Cenário: Informar todos os campos inválidos de uma vez
    Dado um cadastro com e-mail "sem-arroba", nome "com espaço" e senha "curta"
    Quando validar os dados do cadastro
    Então o cadastro indica erros nos campos:
      | email       |
      | nomeUsuario |
      | senha       |

  Esquema do Cenário: Rejeitar senha sem <requisito>
    Dado um cadastro com e-mail "a@example.com", nome "nome" e senha "<senha>"
    Quando validar os dados do cadastro
    Então a senha é rejeitada por faltar um tipo de caractere obrigatório

    Exemplos:
      | requisito          | senha    |
      | letra maiúscula    | abcde12! |
      | letra minúscula    | ABCD123! |
      | número             | ABCDabc! |
      | caractere especial | ABCD123a |

  Cenário: Aceitar senha no limite de 72 bytes em UTF-8
    Dado um cadastro com uma senha válida de 72 bytes em UTF-8
    Quando validar os dados do cadastro
    Então os dados do cadastro são aceitos

  Cenário: Rejeitar senha que excede 72 bytes mesmo com menos de 72 caracteres
    Dado um cadastro com uma senha de 74 bytes em UTF-8
    Quando validar os dados do cadastro
    Então a senha é rejeitada por exceder o limite em bytes
