Feature: Denúncias de receitas e perfis

  Background:
    Given uma receita pública e duas contas para testar denúncias

  Scenario: Registrar denúncias sem duplicidade
    When a visitante denuncia a receita e o perfil do autor
    Then as denúncias ficam pendentes e duplicidades são recusadas

  Scenario: Impedir denúncias inválidas
    Then denúncias do próprio conteúdo ou sem autenticação são recusadas

  Scenario: Respeitar a privacidade das receitas
    When o autor restringe a visibilidade de sua receita denunciável
    Then a visitante não pode denunciar a receita que não pode acessar

  Scenario: Moderar denúncias com autorização
    When a visitante denuncia a receita e o perfil do autor
    Then somente um administrador pode consultar e decidir as denúncias
