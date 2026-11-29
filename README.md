# Receitopédia

A Receitopédia é uma rede social para publicar e descobrir receitas. As pessoas podem buscar receitas por título, categoria ou autor, comentar, avaliar e acompanhar o ranking. Também podem seguir perfis, conversar em mensagens diretas ou grupos e compartilhar receitas com amigos por mensagem.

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

## Requisitos e Validação de Software

A Receitopédia é um sistema web com backend em **Java 17** e **Spring Boot**, interface em **Angular** e persistência no banco de dados relacional **PostgreSQL**. O backend usa **JPA**, com Hibernate, para mapear objetos Java para tabelas do banco.

### Modelo de domínio e arquitetura limpa

Os modelos dos subdomínios estão no arquivo `receitopedia.cml`, escrito em Context Mapper. Ele reúne o mapa de dependências entre Contas, Receitas, Pessoas e Comunicação, além dos agregados e dos eventos de domínio. [Modelo CML](receitopedia.cml)

O projeto segue os princípios de **arquitetura limpa**. Os módulos de domínio contêm entidades e regras de negócio. O módulo `aplicacao` coordena casos de uso e define contratos como `ReceitaRepositorio`. A apresentação recebe as requisições HTTP, e a infraestrutura implementa os contratos de persistência. Por exemplo, `ReceitaServicoAplicacao` cadastra uma receita por meio de `ReceitaRepositorio`, cuja implementação com JPA fica na infraestrutura. [Caso de uso](aplicacao/src/main/java/dev/pedrocaldas/receitopedia/aplicacao/receitas/ReceitaServicoAplicacao.java) · [Contrato do repositório](aplicacao/src/main/java/dev/pedrocaldas/receitopedia/aplicacao/receitas/ReceitaRepositorio.java)

### Cenários BDD automatizados

Os testes de comportamento são escritos em **Gherkin**, com passos como **Dado**, **Quando** e **Então**, e automatizados com **Cucumber**. Os cenários cobrem, por exemplo, criação e edição de receitas, a aprovação de seguimento em perfil privado e a edição de comentários com respostas. A suíte `RunCucumberTest` é executada pelo Maven em `mvn test`. [Cenários BDD](apresentacao-backend/src/test/resources/dev/pedrocaldas/receitopedia/apresentacao/receitas) · [Suíte Cucumber](apresentacao-backend/src/test/java/dev/pedrocaldas/receitopedia/apresentacao/receitas/RunCucumberTest.java)

### Padrões de projeto

- **Iterator.** `ProcessadorImagens` usa o iterador retornado por `ImageIO.getImageReaders`. Ele consulta `hasNext()` e lê o primeiro decodificador compatível com `next()` para gerar a miniatura. [Processador de imagens](infraestrutura/src/main/java/dev/pedrocaldas/receitopedia/infraestrutura/comunicacao/ProcessadorImagens.java)
- **Decorator.** O interceptor `enviarCsrf` do Angular envolve o próximo manipulador HTTP. Para requisições de escrita ao backend, ele obtém o token CSRF, acrescenta o cabeçalho `X-CSRF-TOKEN` e delega o envio. Os clientes continuam usando a mesma interface do `HttpClient`. [Interceptor](apresentacao-frontend/src/main/angular/src/app/contas/csrf.ts) · [Registro do interceptor](apresentacao-frontend/src/main/angular/src/app/app.config.ts)
- **Observer.** `NotificacoesRabbit` recebe notificações do RabbitMQ e as repassa pela interface `ObservadorEvento`. A implementação `EventosSse` avisa os navegadores inscritos sobre novas mensagens e outras mudanças na conversa. [Recepção de eventos](infraestrutura/src/main/java/dev/pedrocaldas/receitopedia/infraestrutura/eventos/NotificacoesRabbit.java) · [Notificações SSE](apresentacao-backend/src/main/java/dev/pedrocaldas/receitopedia/apresentacao/comunicacao/EventosSse.java)
- **Proxy.** O Spring intercepta chamadas a métodos anotados com `@Transactional` por meio de um proxy. Em operações como `ReceitaRepositorioJpa.adicionar`, o proxy abre a transação, delega a gravação ao repositório e confirma ou reverte a operação. [Repositório JPA de receitas](infraestrutura/src/main/java/dev/pedrocaldas/receitopedia/infraestrutura/persistencia/jpa/receitas/ReceitaRepositorioJpa.java)
- **Strategy.** `CadastrarUsuario` recebe a função de gerar o hash da senha como estratégia. A configuração de segurança fornece BCrypt por meio de `encoder::encode`, e o caso de uso chama a função recebida ao criar a conta. [Caso de uso de cadastro](aplicacao/src/main/java/dev/pedrocaldas/receitopedia/aplicacao/usuarios/CadastrarUsuario.java) · [Configuração BCrypt](apresentacao-backend/src/main/java/dev/pedrocaldas/receitopedia/apresentacao/usuarios/Seguranca.java)

### Camada de persistência

O mapeamento objeto-relacional fica no módulo `infraestrutura`. A classe `ReceitaJpa` usa `@Entity` e `@Table` para representar a tabela `receita`, `@ManyToOne` para associar a receita ao seu autor e `@ManyToMany` para ligar receitas e categorias pela tabela `receita_categoria`. Ingredientes, etapas e metadados de fotos são mapeados como coleções em tabelas próprias. [Mapeamento de ReceitaJpa](infraestrutura/src/main/java/dev/pedrocaldas/receitopedia/infraestrutura/persistencia/jpa/receitas/ReceitaJpa.java)

O `ReceitaRepositorioJpa` usa o `EntityManager` para gravar e consultar dados e faz a conversão entre a entidade JPA e o objeto de domínio `Receita`. A infraestrutura também usa JDBC em recursos como comentários e avaliações. O Flyway aplica as migrações que versionam o esquema do PostgreSQL. [Repositório](infraestrutura/src/main/java/dev/pedrocaldas/receitopedia/infraestrutura/persistencia/jpa/receitas/ReceitaRepositorioJpa.java) · [Consultas dos comentários](infraestrutura/src/main/java/dev/pedrocaldas/receitopedia/infraestrutura/receitas/ComentariosJdbc.java) · [Migrações](infraestrutura/src/main/resources/db/migration)

### Camada de apresentação web

O módulo `apresentacao-frontend` reúne as páginas, os componentes e as rotas Angular. Ele renderiza as telas de receitas, pessoas, mensagens e ranking, e envia as ações do usuário à API com `HttpClient`. [Rotas do Angular](apresentacao-frontend/src/main/angular/src/app/app.routes.ts) · [Cliente da API de receitas](apresentacao-frontend/src/main/angular/src/app/receitas/receita-api.ts)

O módulo `apresentacao-backend` expõe a API HTTP com controladores Spring MVC. O `ReceitaControlador` recebe as requisições em `/backend/receitas`, chama os casos de uso e devolve os dados e o status HTTP para a interface. As atualizações do chat chegam ao navegador por Server-Sent Events (SSE). [Controlador de receitas](apresentacao-backend/src/main/java/dev/pedrocaldas/receitopedia/apresentacao/receitas/ReceitaControlador.java) · [Eventos do chat](apresentacao-backend/src/main/java/dev/pedrocaldas/receitopedia/apresentacao/comunicacao/EventosSse.java)

## FCCPD

