# language: pt
Funcionalidade: Interagir com comentários de receitas
  Cenário: Editar e curtir o próprio comentário preserva a resposta
    Dado que a autora publicou um comentário em sua receita
    Quando a leitora responde "Ficou ótimo com abobrinha." ao comentário
    E a autora edita o comentário para "Use legumes frescos." e o curte
    Então a receita mostra o comentário "Use legumes frescos." com uma curtida e a resposta "Ficou ótimo com abobrinha."
