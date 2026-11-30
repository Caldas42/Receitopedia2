Feature: Interagir com comentários de receitas
  Scenario: Editar e curtir o próprio comentário preserva a resposta
    Given que a autora publicou um comentário em sua receita
    When a leitora responde "Ficou ótimo com abobrinha." ao comentário
    And a autora edita o comentário para "Use legumes frescos." e o curte
    Then a receita mostra o comentário "Use legumes frescos." com uma curtida e a resposta "Ficou ótimo com abobrinha."
