Feature: Validação da foto de perfil

  Scenario Outline: Aceitar uma foto válida no formato <formato>
    Given uma foto de perfil válida em "<formato>"
    When salvar os dados do perfil
    Then o perfil mantém a foto enviada

    Examples:
      | formato |
      | png     |
      | jpeg    |

  Scenario: Recusar uma imagem com apenas o cabeçalho
    Given uma foto JPEG truncada
    When salvar os dados do perfil
    Then a foto é recusada

  Scenario: Recusar uma foto com formato declarado diferente do conteúdo
    Given uma foto de perfil válida em "png"
    And a foto é declarada como JPEG
    When salvar os dados do perfil
    Then a foto é recusada
