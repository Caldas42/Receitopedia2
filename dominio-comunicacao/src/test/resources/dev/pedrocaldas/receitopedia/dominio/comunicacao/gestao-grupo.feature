Feature: Gestão de grupos de mensagens

  Scenario: Preencher a última vaga do grupo
    Given um grupo com 255 participantes
    When tentar adicionar mais uma pessoa
    Then a entrada no grupo é permitida

  Scenario: Rejeitar uma entrada quando o grupo está cheio
    Given um grupo com 256 participantes
    When tentar adicionar mais uma pessoa
    Then a entrada é recusada pelo limite de participantes

  Scenario: Impedir que um membro comum gerencie o grupo
    Given que o solicitante é um membro comum do grupo
    When verificar a permissão para gerenciar o grupo
    Then a gestão é proibida por falta de permissão de administrador

  Scenario: Impedir a saída do último administrador
    Given que o grupo tem 1 administrador
    When um administrador tentar sair do grupo
    Then a saída é recusada porque o grupo ficaria sem administrador

  Scenario: Permitir que um administrador saia quando outro permanece
    Given que o grupo tem 2 administradores
    When um administrador tentar sair do grupo
    Then a saída do administrador é permitida
