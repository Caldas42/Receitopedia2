Feature: Seguir perfis privados
  Scenario: Aprovar o seguimento libera as receitas e completa a amizade
    Given que uma pessoa tem perfil privado, uma receita pública e segue a visitante
    When a visitante pede para seguir duas vezes
    Then a visitante pode encontrar o nome mas continua sem acesso ao perfil, à receita e à DM
    When a dona aprova a solicitação
    Then a visitante vê o perfil e a receita e a DM fica disponível
    When a visitante deixa de seguir a dona
    Then a receita e a mesma DM ficam indisponíveis até nova aprovação
