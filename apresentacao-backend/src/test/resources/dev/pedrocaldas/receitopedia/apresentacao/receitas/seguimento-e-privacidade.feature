# language: pt
Funcionalidade: Seguir perfis privados
  Cenário: Aprovar o seguimento libera as receitas e completa a amizade
    Dado que uma pessoa tem perfil privado, uma receita pública e segue a visitante
    Quando a visitante pede para seguir duas vezes
    Então a visitante pode encontrar o nome mas continua sem acesso ao perfil, à receita e à DM
    Quando a dona aprova a solicitação
    Então a visitante vê o perfil e a receita e a DM fica disponível
    Quando a visitante deixa de seguir a dona
    Então a receita e a mesma DM ficam indisponíveis até nova aprovação
