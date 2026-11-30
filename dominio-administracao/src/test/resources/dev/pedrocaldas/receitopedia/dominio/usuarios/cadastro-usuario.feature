Feature: Validação do cadastro de usuário

  Scenario: Normalizar e-mail e nome sem alterar a senha
    Given um cadastro com e-mail "  PESSOA@example.com  ", nome "  Minha.Conta-1_  " e senha " Abc123! "
    When validar os dados do cadastro
    Then o cadastro contém o e-mail "pessoa@example.com" e o nome "Minha.Conta-1_"
    And a chave do nome para comparação é "minha.conta-1_"
    And a senha permanece exatamente " Abc123! "

  Scenario: Informar todos os campos inválidos de uma vez
    Given um cadastro com e-mail "sem-arroba", nome "com espaço" e senha "curta"
    When validar os dados do cadastro
    Then o cadastro indica erros nos campos:
      | email       |
      | nomeUsuario |
      | senha       |

  Scenario Outline: Rejeitar senha sem <requisito>
    Given um cadastro com e-mail "a@example.com", nome "nome" e senha "<senha>"
    When validar os dados do cadastro
    Then a senha é rejeitada por faltar um tipo de caractere obrigatório

    Examples:
      | requisito          | senha    |
      | letra maiúscula    | abcde12! |
      | letra minúscula    | ABCD123! |
      | número             | ABCDabc! |
      | caractere especial | ABCD123a |

  Scenario: Aceitar senha no limite de 72 bytes em UTF-8
    Given um cadastro com uma senha válida de 72 bytes em UTF-8
    When validar os dados do cadastro
    Then os dados do cadastro são aceitos

  Scenario: Rejeitar senha que excede 72 bytes mesmo com menos de 72 caracteres
    Given um cadastro com uma senha de 74 bytes em UTF-8
    When validar os dados do cadastro
    Then a senha é rejeitada por exceder o limite em bytes
