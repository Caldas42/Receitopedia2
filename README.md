# Receitopédia

A Receitopédia é uma rede social para publicar e descobrir receitas. As pessoas podem buscar receitas por título, categoria ou autor, comentar, avaliar e acompanhar o ranking. Também podem seguir perfis, conversar em mensagens diretas ou grupos e compartilhar receitas com amigos por mensagem.

Integrantes: Guilherme Burle Medeiros, João Danilo Correia Jota e Pedro da Costa Carvalho Caldas.

## Build

Para efetuar o build do projeto, execute o comando:

`mvn clean install`

A máquina onde o build será executado precisar conter:
- JDK 17 para compilar o código Java.
- Apache Maven para executar `mvn clean install`.
- Node.js e npm para instalar as dependências e compilar o front-end Angular.
- Docker instalado e em execução para gerar a imagem da aplicação.

## Execução

Após realizar o build, você pode executar o sistema com o comando:

`docker compose up`

Para acessar o sistema, visite o endereço http://localhost:8080

### Conta de administrador

1. Com o sistema em execução, acesse `http://localhost:8080` e cadastre a conta em **Criar conta**.
2. Na raiz do projeto, informe o e-mail cadastrado em `RECEITOPEDIA_ADMIN_EMAIL` e recrie o serviço `receitopedia`. A aplicação promove a conta para `ADMIN` ao iniciar.

   No PowerShell, execute o comando abaixo.

   ```powershell
   $env:RECEITOPEDIA_ADMIN_EMAIL = 'admin@exemplo.com'
   docker compose up -d --no-deps --force-recreate --wait receitopedia
   ```

   No Bash, use esta versão.

   ```bash
   RECEITOPEDIA_ADMIN_EMAIL='admin@exemplo.com' docker compose up -d --no-deps --force-recreate --wait receitopedia
   ```

3. Se já estiver conectado, saia da conta. Entre com o e-mail promovido e confira se a opção **Categorias** aparece no menu.

Administradores podem visualizar todos os perfis e receitas, públicos ou privados, inclusive as fotos das receitas privadas. Para testar as restrições de privacidade, use uma conta comum ou navegue como visitante. A edição de receitas e perfis continua reservada aos seus titulares. No painel **Denúncias**, uma decisão procedente sobre uma receita exclui a publicação da plataforma e mantém o registro da decisão.

## Requisitos e Validação de Software

A Receitopédia é um sistema web com backend em **Java 17** e **Spring Boot**, interface em **Angular** e banco de dados relacional **PostgreSQL**. A persistência usa **JPA** com Hibernate. O código, os testes e os artefatos de documentação estão no repositório público do projeto. [Repositório no GitHub](https://github.com/Caldas42/Receitopedia2)

### Domínio e histórias do usuário

Uma **receita** é uma publicação com autor, título, ingredientes e etapas de preparo. Pode ter fotos, tempo de preparo e categorias. O autor pode publicar, consultar, alterar, excluir e controlar a visibilidade das suas receitas. Administradores mantêm o catálogo de categorias, que são usadas para classificar e encontrar receitas. Pessoas com conta podem comentar, avaliar com estrelas e registrar o que já prepararam.

Um **seguimento** é direcional. Se o perfil for privado, a pessoa precisa aceitar a **solicitação de seguimento**. Duas pessoas são **amigas** quando se seguem mutuamente. A amizade abre uma **conversa direta**, que também permite o compartilhamento de receitas. Os **grupos** reúnem vários participantes e têm administradores próprios. Uma **denúncia** de receita ou perfil aguarda análise de um administrador da plataforma. Se a denúncia de uma receita for procedente, o sistema exclui a receita e mantém a decisão registrada.

O mapa organiza as jornadas e os passos da esquerda para a direita, com histórias em três recortes de entrega ordenados por prioridade. Os recortes representam resultados para quem usa a versão atual. [Mapa da história do usuário em tamanho integral](docs/mapa-historia-usuario.png) · [Guia de User Story Mapping da Avion](https://www.avion.io/what-is-user-story-mapping/)

### DDD e arquitetura limpa

| Nível de DDD | Onde aparece no projeto |
| --- | --- |
| Preliminar | A descrição acima usa a linguagem do domínio. O mapa parte dos objetivos de visitantes, pessoas com conta e administradores. |
| Estratégico | O mapa do Context Mapper descreve seis subdomínios, identifica o gerenciamento de receitas como domínio principal e organiza as relações entre os contextos Contas, Receitas, Pessoas, Comunicação e Moderação. |
| Tático | O CML e o código representam agregados, entidades e objetos de valor. Por exemplo, `Receita` concentra o estado da publicação e usa `DadosReceita` e `TempoPreparo` para representar seus dados. |
| Operacional | Serviços e contratos de repositório conectam as regras aos fluxos executáveis. `ReceitaServico` realiza operações sobre uma receita pelo contrato `ReceitaRepositorio`. Cenários Cucumber verificam as regras e a API. |

[Modelo dos subdomínios em Context Mapper](receitopedia.cml) · [Agregado Receita](dominio-receitas/src/main/java/dev/pedrocaldas/receitopedia/dominio/receitas/Receita.java) · [Serviço de receitas](dominio-receitas/src/main/java/dev/pedrocaldas/receitopedia/dominio/receitas/ReceitaServico.java) · [Contrato do domínio](dominio-receitas/src/main/java/dev/pedrocaldas/receitopedia/dominio/receitas/ReceitaRepositorio.java)

Os módulos `dominio-administracao`, `dominio-comunicacao` e `dominio-receitas` contêm modelos, regras, serviços de negócio e contratos escritos em Java. O módulo `aplicacao` orquestra casos de uso que cruzam contextos e prepara consultas para as telas. Por exemplo, `ReceitaRepositorioAplicacao` define o contrato de busca paginada da interface. A infraestrutura implementa os contratos. A apresentação traduz as entradas HTTP e configura os componentes. [Consulta da aplicação](aplicacao/src/main/java/dev/pedrocaldas/receitopedia/aplicacao/receitas/ReceitaRepositorioAplicacao.java) · [Implementação do repositório](infraestrutura/src/main/java/dev/pedrocaldas/receitopedia/infraestrutura/persistencia/jpa/receitas/ReceitaRepositorioJpa.java)

### Cenários BDD automatizados

Os cenários são escritos em arquivos `.feature` com palavras-chave em inglês (`Feature`, `Scenario`, `Given`, `When`, `Then` e `And`) e descrições em português. O Cucumber executa quatro suítes com o JUnit Platform. As três suítes de domínio exercitam regras sem subir o servidor. A suíte do backend exercita os fluxos pela API HTTP.

| Suíte | Exemplos de comportamento |
| --- | --- |
| [Domínio de administração](dominio-administracao/src/test/resources/dev/pedrocaldas/receitopedia/dominio) | Cadastro de conta, validação de foto de perfil e decisão de denúncias. |
| [Domínio de comunicação](dominio-comunicacao/src/test/resources/dev/pedrocaldas/receitopedia/dominio/comunicacao) | Conteúdo das mensagens, permissões, gestão de grupos e estado de leitura. |
| [Domínio de receitas](dominio-receitas/src/test/resources/dev/pedrocaldas/receitopedia/dominio/receitas) | Obrigatoriedade do título e validação do tempo de preparo. |
| [Apresentação backend](apresentacao-backend/src/test/resources/dev/pedrocaldas/receitopedia/apresentacao/receitas) | CRUD de receitas, perfis e contas, privacidade, comentários, receitas preparadas e denúncias. |

Na raiz, use `mvn -pl apresentacao-backend -am test` para executar as quatro suítes e os testes adicionais do backend. Categorias, busca, fotos, avaliações e fluxos HTTP do chat também têm cobertura em testes JUnit. [Testes HTTP do backend](apresentacao-backend/src/test/java/dev/pedrocaldas/receitopedia/apresentacao)

### Padrões de projeto

- **Iterator.** `ProcessadorImagens` usa o iterador retornado por `ImageIO.getImageReaders`. Ele consulta `hasNext()` e lê o primeiro decodificador compatível com `next()` para gerar a miniatura. [Processador de imagens](infraestrutura/src/main/java/dev/pedrocaldas/receitopedia/infraestrutura/comunicacao/ProcessadorImagens.java)
- **Decorator.** O interceptor `enviarCsrf` do Angular envolve o próximo manipulador HTTP. Para requisições de escrita ao backend, ele obtém o token CSRF, acrescenta o cabeçalho `X-CSRF-TOKEN` e delega o envio. Os clientes continuam usando a mesma interface do `HttpClient`. [Interceptor](apresentacao-frontend/src/main/angular/src/app/contas/csrf.ts) · [Registro do interceptor](apresentacao-frontend/src/main/angular/src/app/app.config.ts)
- **Observer.** `NotificacoesRabbit` recebe notificações do RabbitMQ e as repassa pela interface `ObservadorEvento`. A implementação `EventosSse` avisa os navegadores inscritos sobre novas mensagens e outras mudanças na conversa. [Recepção de eventos](infraestrutura/src/main/java/dev/pedrocaldas/receitopedia/infraestrutura/eventos/NotificacoesRabbit.java) · [Notificações SSE](apresentacao-backend/src/main/java/dev/pedrocaldas/receitopedia/apresentacao/comunicacao/EventosSse.java)
- **Proxy.** O Spring intercepta chamadas a métodos anotados com `@Transactional` por meio de um proxy. Em operações como `ReceitaRepositorioJpa.adicionar`, o proxy abre a transação, delega a gravação ao repositório e confirma ou reverte a operação. [Repositório JPA de receitas](infraestrutura/src/main/java/dev/pedrocaldas/receitopedia/infraestrutura/persistencia/jpa/receitas/ReceitaRepositorioJpa.java)
- **Strategy.** `CadastrarUsuario` recebe a função de gerar o hash da senha como estratégia. A configuração de segurança fornece BCrypt por meio de `encoder::encode`, e o caso de uso chama a função recebida ao criar a conta. [Caso de uso de cadastro](dominio-administracao/src/main/java/dev/pedrocaldas/receitopedia/dominio/usuarios/CadastrarUsuario.java) · [Configuração BCrypt](apresentacao-backend/src/main/java/dev/pedrocaldas/receitopedia/apresentacao/usuarios/Seguranca.java)

### Camada de persistência

O mapeamento objeto-relacional fica no módulo `infraestrutura`. A classe `ReceitaJpa` usa `@Entity` e `@Table` para representar a tabela `receita`, `@ManyToOne` para associar a receita ao seu autor e `@ManyToMany` para ligar receitas e categorias pela tabela `receita_categoria`. Ingredientes, etapas e metadados de fotos são mapeados como coleções em tabelas próprias. [Mapeamento de ReceitaJpa](infraestrutura/src/main/java/dev/pedrocaldas/receitopedia/infraestrutura/persistencia/jpa/receitas/ReceitaJpa.java)

O `ReceitaRepositorioJpa` usa o `EntityManager` para gravar e consultar dados e faz a conversão entre a entidade JPA e o objeto de domínio `Receita`. Comentários, avaliações, perfis, mensagens e o outbox também usam entidades mapeadas e o `EntityManager`. Operações específicas do banco, como reservar eventos com `FOR UPDATE SKIP LOCKED`, usam consultas SQL nativas executadas pelo JPA. O Spring Session JDBC compartilha as sessões entre réplicas. O Flyway versiona o esquema do PostgreSQL, com algumas migrações legadas que usam a conexão JDBC fornecida pela ferramenta. [Repositório](infraestrutura/src/main/java/dev/pedrocaldas/receitopedia/infraestrutura/persistencia/jpa/receitas/ReceitaRepositorioJpa.java) · [Consultas dos comentários](infraestrutura/src/main/java/dev/pedrocaldas/receitopedia/infraestrutura/receitas/ComentariosJpa.java) · [Migrações](infraestrutura/src/main/resources/db/migration)

### Camada de apresentação web

O módulo `apresentacao-frontend` reúne as páginas, os componentes e as rotas Angular. Ele renderiza as telas de receitas, pessoas, mensagens e ranking, e envia as ações do usuário à API com `HttpClient`. [Rotas do Angular](apresentacao-frontend/src/main/angular/src/app/app.routes.ts) · [Cliente da API de receitas](apresentacao-frontend/src/main/angular/src/app/receitas/receita-api.ts)

O módulo `apresentacao-backend` expõe a API HTTP com controladores Spring MVC. O `ReceitaControlador` recebe as requisições em `/backend/receitas`, chama os casos de uso e devolve os dados e o status HTTP para a interface. As atualizações do chat chegam ao navegador por Server-Sent Events (SSE). [Controlador de receitas](apresentacao-backend/src/main/java/dev/pedrocaldas/receitopedia/apresentacao/receitas/ReceitaControlador.java) · [Eventos do chat](apresentacao-backend/src/main/java/dev/pedrocaldas/receitopedia/apresentacao/comunicacao/EventosSse.java)

### Artefatos de entrega

O relatório de uso de IA reúne prompts representativos, sugestões aceitas e rejeitadas e a forma de verificar os resultados. [Relatório de uso de IA](docs/relatorio-de-uso-de-ia.pdf)

Os protótipos de alta fidelidade e o registro das funcionalidades e complexidades por integrante são artefatos pendentes de publicação no repositório.

## Fundamentos de Computação Concorrente, Paralela e Distribuída

### 1. Arquitetura distribuída

A Receitopédia roda de ponta a ponta em seis serviços do Docker Compose. O navegador carrega a interface Angular, usa a API HTTP e recebe atualizações do chat por Server-Sent Events (SSE). O Nginx distribui essas conexões entre duas réplicas do Spring Boot. As duas usam o mesmo PostgreSQL para dados e sessões, de modo que uma requisição autenticada pode ser atendida por qualquer réplica.

```mermaid
flowchart LR
    Browser["Navegador · Angular"]
    Nginx["proxy · Nginx"]
    subgraph Web["Aplicação web"]
        A["receitopedia · réplica A"]
        B["receitopedia-b · réplica B"]
    end
    Postgres[("postgres · dados, sessões e outbox")]
    Rabbit["rabbitmq · broker de eventos"]
    Worker["worker · processamento e entrega"]
    Fotos[("Volume compartilhado · fotos e anexos")]

    Browser <-->|HTTP e SSE| Nginx
    Nginx <--> A
    Nginx <--> B
    Web <-->|Dados e sessões| Postgres
    Web -->|Publicação do outbox| Rabbit
    Rabbit -->|Eventos da fila| Worker
    Worker -->|Ack e notificações| Rabbit
    Rabbit -.->|Notificações para as réplicas| Web
    Worker <-->|Recibos e estado das mensagens| Postgres
    Web <-->|Fotos e anexos| Fotos
    Worker <-->|Anexos e miniaturas| Fotos
```

| Serviço | Responsabilidade e motivo da separação |
| --- | --- |
| `proxy` (Nginx) | Centraliza a porta de entrada e o balanceamento. Pode continuar encaminhando as requisições quando uma réplica web cai. |
| `receitopedia` | Serve a interface Angular, a API Spring Boot e as conexões SSE. A réplica web pode atender requisições enquanto o worker processa eventos. |
| `receitopedia-b` | Executa a mesma aplicação para dividir as requisições e manter a API acessível quando a outra réplica está fora do ar. |
| `postgres` | É a fonte compartilhada de dados, sessões e eventos pendentes. As transações e restrições do banco mantêm as regras válidas entre réplicas. |
| `rabbitmq` | Mantém a fila de eventos e distribui notificações, permitindo que API e consumidor operem e reiniciem de forma independente. |
| `worker` | Consome a fila, gera miniaturas de anexos quando necessário e confirma o processamento. Pode ser reiniciado separadamente das réplicas web. |

Os dados do PostgreSQL e do RabbitMQ ficam em volumes persistentes. As réplicas web e o worker compartilham o volume de fotos e anexos. O cabeçalho de resposta `X-Receitopedia-No` permite identificar a réplica que atendeu a requisição. [Serviços do Compose](docker-compose-servicos.yml) · [PostgreSQL](docker-compose.yml) · [Configuração do Nginx](deploy/nginx-mensagens.conf)

### 2. Comunicação assíncrona e RabbitMQ

1. Ao enviar uma mensagem, a API grava a mensagem e o evento `mensagem.enviada` na mesma transação do PostgreSQL. O evento fica na **outbox transacional**. A API pode confirmar o recebimento ao remetente antes do processamento pelo worker.
2. O publicador lê a outbox e envia o evento persistente para a fila durável do **RabbitMQ**. Só registra a publicação após receber a confirmação do broker. Se a publicação falhar, o evento fica pendente e pode ser reenviado.
3. O worker processa a mensagem e persiste os recibos. Depois publica a notificação para as réplicas web e confirma o consumo com **ack manual**. Cada réplica avisa seus navegadores conectados por SSE, e o cliente consulta o estado atualizado.
4. Se o processamento falhar, as filas de retry aguardam **1 segundo** e **5 segundos**. Após três tentativas no total, o evento vai para a **DLQ**, uma fila de mensagens com falha que permite reprocessamento depois de corrigir a causa.
5. O envio e o consumo são **idempotentes**. O cliente reaproveita o UUID ao repetir o envio. O worker registra o ID do evento processado na mesma transação dos seus efeitos, e o banco garante um recibo por mensagem e destinatário. Assim uma reentrega pode repetir o evento sem criar outra mensagem ou recibo.

Essa combinação protege contra as interrupções de serviço demonstradas com os volumes preservados. Compartilhamentos de receita em conversas diretas usam a mesma outbox e o mesmo consumidor. [Envio no chat](infraestrutura/src/main/java/dev/pedrocaldas/receitopedia/infraestrutura/comunicacao/ChatJdbc.java) · [Publicador da outbox](infraestrutura/src/main/java/dev/pedrocaldas/receitopedia/infraestrutura/eventos/PublicadorOutbox.java) · [Consumidor e retries](infraestrutura/src/main/java/dev/pedrocaldas/receitopedia/infraestrutura/eventos/ConsumidorRabbit.java) · [Controle de eventos processados](infraestrutura/src/main/java/dev/pedrocaldas/receitopedia/infraestrutura/eventos/ProcessamentoEvento.java)

### 3. Paralelismo com ganho

O worker gera **miniaturas JPEG para anexos JPEG e PNG do chat**. A tarefa decodifica a imagem, redimensiona o maior lado para até 480 pixels e codifica a miniatura. Cada imagem pode ser processada de forma independente. `MiniaturasChat` lê os originais e chama `ProcessadorImagens.gerar`, que distribui os lotes com múltiplas imagens em um `ExecutorService` com número fixo de threads. Os resultados são reunidos na ordem dos anexos e gravados no volume compartilhado.

Com `RECEITOPEDIA_THREADS_IMAGENS=1`, o processamento é sequencial. O Compose usa duas threads por padrão. Na medição de quatro imagens, o tempo médio caiu de **118,100 ms com uma thread** para **78,383 ms com duas** (1,51×, redução de 33,6%) e **64,160 ms com quatro** (1,84×, redução de 45,7%). [Preparação das miniaturas](infraestrutura/src/main/java/dev/pedrocaldas/receitopedia/infraestrutura/comunicacao/MiniaturasChat.java) · [Processador de imagens](infraestrutura/src/main/java/dev/pedrocaldas/receitopedia/infraestrutura/comunicacao/ProcessadorImagens.java)

### 4. Avaliação de desempenho

O benchmark executa o mesmo processador de miniaturas usado pelo worker. Mede com `System.nanoTime()` o tempo de processamento de um lote de imagens já carregadas em memória, da decodificação à geração do JPEG. O corpus fixo contém quatro imagens de **1.400 × 1.000 pixels**, dois JPEGs e dois PNGs. Os lotes têm **1, 2 ou 4 imagens** e são testados com **1, 2 ou 4 threads**. Cada combinação tem **3 lotes de aquecimento e 10 repetições medidas**, com a ordem dos cenários embaralhada a cada rodada. [Código do benchmark](scripts/BenchmarkMiniaturas.java)

A execução registrada em **29/11/2026** usou Linux x86-64 com AMD EPYC 9V74 e Java 17.0.21.1. A JVM rodou fora dos contêineres da aplicação, com heap máximo de 512 MiB, cota equivalente a 2 CPUs e limite de memória de 8 GiB no ambiente. Os tempos são por lote, em milissegundos. A vazão é o número de imagens dividido pelo tempo médio do lote. O p95 usa o método do posto mais próximo. [Ambiente da medição](docs/fccpd/ambiente.txt) · [Amostras](docs/fccpd/amostras.csv) · [Resumo CSV](docs/fccpd/resumo.csv)

| Imagens | Threads | Média (ms) | Mediana (ms) | p95 (ms) | Desvio padrão (ms) | Imagens/s | Ganho sobre 1 thread |
| ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 1 | 1 | 40,278 | 35,755 | 62,619 | 10,468 | 24,827 | 1,00× |
| 1 | 2 | 35,973 | 35,363 | 39,162 | 1,966 | 27,799 | 1,12× |
| 1 | 4 | 36,726 | 36,714 | 39,960 | 1,777 | 27,229 | 1,10× |
| 2 | 1 | 57,044 | 54,275 | 73,518 | 6,574 | 35,061 | 1,00× |
| 2 | 2 | 44,969 | 42,848 | 61,899 | 8,971 | 44,475 | 1,27× |
| 2 | 4 | 44,704 | 45,714 | 54,877 | 7,421 | 44,739 | 1,28× |
| 4 | 1 | 118,100 | 112,809 | 158,675 | 16,923 | 33,870 | 1,00× |
| 4 | 2 | 78,383 | 79,066 | 91,812 | 8,320 | 51,032 | 1,51× |
| 4 | 4 | 64,160 | 57,616 | 106,038 | 20,586 | 62,344 | 1,84× |

![Tempo médio de geração de miniaturas para lotes de 1, 2 e 4 imagens, com barras de desvio padrão](docs/fccpd/miniaturas.png)

O maior ganho aparece com quatro imagens, quando há mais trabalho de decodificação, redimensionamento e codificação para dividir. Com duas imagens há apenas duas tarefas disponíveis. Com uma imagem, o código usa o caminho sequencial em todas as configurações, de modo que as diferenças dessa linha refletem variação das medições. A cota de CPU e o custo de escalonar e reunir as tarefas limitam a aceleração. No lote de quatro imagens, quatro threads deram a melhor média, e duas threads tiveram o menor p95 desta amostra. O benchmark isola o custo do processamento de imagens. A leitura e a gravação dos arquivos, o PostgreSQL e o RabbitMQ ficam fora do cronômetro, portanto a tabela não mede a latência de entrega de uma mensagem inteira.

Para reproduzir, use Bash com Java 17 e Python com Matplotlib disponíveis. Os arquivos são gerados em `target/fccpd`.

```bash
mvn -pl infraestrutura -am compile
bash scripts/benchmark.sh
```

### 5. Consistência

| Dado | Modelo e justificativa |
| --- | --- |
| Persistência e sequência das mensagens | **Forte no PostgreSQL.** A transação bloqueia a linha da conversa ao atribuir a próxima sequência, e o banco garante uma posição única por conversa. Isso preserva a ordem mesmo com envios simultâneos. |
| Membros do grupo, limite de 256 e permissões de administração | **Forte.** Uma transação valida as permissões e a capacidade ao alterar o grupo sob trava. A atualização precisa preservar pelo menos um administrador. |
| Seguimentos, criação de DMs e bloqueios | **Forte.** Os pares de usuários são protegidos por travas nas operações que mudam a amizade ou autorizam o envio. A DM e seus vínculos são criados na mesma transação que completa a reciprocidade, e a restrição de unicidade permite uma DM por par. |
| Entrega, leitura, contadores de não lidas e notificações | **Eventual nas interfaces.** O remetente pode ver o envio antes da entrega. O worker atualiza o estado e os recibos, e as réplicas consultam o PostgreSQL quando notificadas. A leitura de grupo só se completa quando todos os demais membros ativos registram leitura. |

O teste de capacidade começa com **255 integrantes**. Duas requisições tentam adicionar pessoas na mesma conversa em paralelo. A primeira que obtém a trava conclui com **HTTP 204**. A outra, ao reavaliar a capacidade, recebe **HTTP 409**. O grupo termina com **256 integrantes**. A mesma suíte verifica edição e exclusão concorrentes da mesma versão (*lock* otimista com `@Version`), leituras simultâneas sem duplicar recibos, ordem de envios concorrentes e a criação de uma única DM quando duas pessoas se seguem ao mesmo tempo. [Testes de concorrência](apresentacao-backend/src/test/java/dev/pedrocaldas/receitopedia/apresentacao/comunicacao/ChatHttpTest.java) · [Restrições de mensagens e recibos](infraestrutura/src/main/resources/db/migration/V11__conversas_e_eventos.sql) · [Restrições de seguimentos e DMs](infraestrutura/src/main/resources/db/migration/V12__seguimentos_e_dms_automaticas.sql)

Na execução de **29/11/2026**, os 13 testes da suíte selecionada passaram, incluindo os sete testes HTTP do chat com PostgreSQL 18.7. Para reproduzir com PostgreSQL, configure `CHAT_TEST_DB_URL`, `CHAT_TEST_DB_USER` e `CHAT_TEST_DB_PASSWORD` para um banco de testes. Sem essa configuração, os testes HTTP usam H2 em memória. [Resultado dos testes](docs/fccpd/demo-consistencia.txt)

```bash
bash scripts/demo-consistencia.sh
```

### 6. Tolerância a falhas

A demonstração envia mensagens continuamente para uma DM e interrompe, um de cada vez, o **worker**, uma **réplica web** e o **RabbitMQ**, usando `docker compose stop -t 0`. Depois de religar cada serviço, o script compara os UUIDs enviados com o histórico visível ao destinatário e confere a quantidade de registros no PostgreSQL. No ensaio de **26/11/2026**, os resultados foram os seguintes. [Log da execução](docs/fccpd/demo-falha.txt)

| Serviço interrompido | Recuperação observada | Enviadas | Persistidas | Entregues | Duplicadas |
| --- | --- | ---: | ---: | ---: | ---: |
| `worker` | A fila acumulou 11 eventos enquanto o consumidor estava parado. O worker processou as mensagens pendentes ao voltar. | 9 | 9 | 9 | 0 |
| `receitopedia` | O Nginx encaminhou o tráfego pela outra réplica, que usou os mesmos dados e sessões. | 9 | 9 | 9 | 0 |
| `rabbitmq` | Oito eventos ficaram pendentes na outbox e foram publicados após o broker voltar. | 9 | 9 | 9 | 0 |

O mesmo ensaio provocou três falhas consecutivas no processamento de um evento. Ele foi parar na DLQ, foi reenviado após remover a falha e entregou **uma mensagem**. A republicação de teste do mesmo evento manteve **uma mensagem e um recibo** no banco. O Compose define healthchecks e política de reinício, e o navegador reconecta ao SSE para reler o estado. [Roteiro do teste de falhas](scripts/demo_falha.py) · [Configuração dos serviços](docker-compose-servicos.yml)

Execute a demonstração em uma pilha de teste com a DLQ vazia. O script cria contas de teste, para os serviços durante o envio e grava `demo-falha.log` e `servicos-falha.log` em `target/fccpd`.

```bash
docker compose up -d --wait
bash scripts/demo-falha.sh
```
