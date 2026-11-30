# language: pt
Funcionalidade: Gestão de grupos de mensagens

  Cenário: Preencher a última vaga do grupo
    Dado um grupo com 255 participantes
    Quando tentar adicionar mais uma pessoa
    Então a entrada no grupo é permitida

  Cenário: Rejeitar uma entrada quando o grupo está cheio
    Dado um grupo com 256 participantes
    Quando tentar adicionar mais uma pessoa
    Então a entrada é recusada pelo limite de participantes

  Cenário: Impedir que um membro comum gerencie o grupo
    Dado que o solicitante é um membro comum do grupo
    Quando verificar a permissão para gerenciar o grupo
    Então a gestão é proibida por falta de permissão de administrador

  Cenário: Impedir a saída do último administrador
    Dado que o grupo tem 1 administrador
    Quando um administrador tentar sair do grupo
    Então a saída é recusada porque o grupo ficaria sem administrador

  Cenário: Permitir que um administrador saia quando outro permanece
    Dado que o grupo tem 2 administradores
    Quando um administrador tentar sair do grupo
    Então a saída do administrador é permitida
