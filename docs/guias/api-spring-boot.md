# Guia de leitura: API em Spring Boot

A API cria um link curto e redireciona quem o abre. Os caminhos abaixo partem de `backend/src/main/java/io/github/gabriell915/shortlink/`.

## Por onde começar

1. `CreateLinkTest` e `RedirectTest`, em `backend/src/test`: mostram o que a API promete, por HTTP.
2. `api/LinkController`: as duas rotas.
3. `service/LinkService`: a regra de negócio.
4. `domain/Link` e `db/migration/V1__create_link.sql`: a tabela e a classe que a representa.
5. `CodeCollisionTest`: o que acontece quando dois links sorteiam o mesmo código.

## O caminho de um POST

`POST /api/links` com `{"url": "https://example.com"}`:

1. O Spring converte o JSON em `CreateLinkRequest`. JSON quebrado para aqui, com 400.
2. `@Valid` aciona `HttpUrlValidator`. URL inválida para aqui, e `ApiExceptionHandler` responde 400 com a lista `errors`.
3. `LinkController` entrega a URL a `LinkService`.
4. `LinkService` pede um código a `CodeGenerator`, a hora ao `Clock` e cria um `Link`, que recusa código ou URL em branco.
5. `LinkRepository.insertIfCodeIsFree` grava o link com `on conflict (code) do nothing`. Se o código já existe, o Postgres não grava nada nem gera erro, e o método devolve 0.
6. Quando recebe 0, o serviço sorteia outro código, até 5 tentativas. Se todas colidirem, `NoFreeCodeException` vira uma resposta 503.
7. O serviço converte a entidade em `LinkDto`. O controller responde 201 com `Location: /r/{code}`.

## O que cada anotação faz

| Anotação | Efeito aqui |
| --- | --- |
| `@SpringBootApplication` | Liga a configuração automática e procura componentes a partir deste pacote |
| `@Bean` | Registra o `Clock`, uma classe do Java que o Spring não encontraria sozinho |
| `@RestController` | Recebe HTTP e escreve o retorno dos métodos como JSON |
| `@PostMapping`, `@GetMapping` | Ligam método HTTP e caminho a um método Java |
| `@RequestBody`, `@PathVariable` | Trazem o corpo e o trecho `{code}` do caminho como parâmetros |
| `@Valid` | Manda validar o record. Sem ela, `@HttpUrl` não roda |
| `@Constraint` | Faz de `@HttpUrl` uma validação nossa e aponta quem a executa |
| `@NotNull`, `@Size` | Vêm dentro de `@HttpUrl`: URL obrigatória e com até 2048 caracteres |
| `@ReportAsSingleViolation` | Se mais de uma dessas falhar, a resposta traz só a mensagem de `@HttpUrl` |
| `@RestControllerAdvice`, `@ExceptionHandler` | Transformam exceções de qualquer controller em resposta HTTP |
| `@Service`, `@Component` | Registram a classe para o Spring criar e injetar. A diferença entre as duas é só de intenção |
| `@Entity`, `@Id`, `@GeneratedValue` | Ligam a classe à tabela e deixam o Postgres gerar o `id` |
| `@Column` | Repete na classe os limites da tabela: coluna obrigatória, tamanho máximo e valor que não muda depois de gravado |
| `@Query` | Define o `INSERT` de `insertIfCodeIsFree`, que o nome do método não conseguiria descrever. `nativeQuery` indica SQL do Postgres |
| `@Modifying` | Avisa que a consulta altera dados e faz o método devolver quantas linhas mudaram |
| `@Transactional` | Abre em `LinkService.create` a transação de que o `INSERT` precisa, ou entra na que já estiver aberta |

`LinkRepository` não precisa de anotação na interface: basta estender `JpaRepository`. O Spring Data cria a implementação e monta a consulta de `findByCode` pelo nome do método.

## O que mudou em relação ao Spring antigo

- **Injeção por construtor.** Com um só construtor, `@Autowired` é dispensável. Os campos ficam `final`.
- **Records.** Requisição e resposta são imutáveis e não precisam de getter, setter nem Lombok. A entidade continua classe, porque o Hibernate precisa de um construtor vazio.
- **`ProblemDetail`.** É o formato padrão de erro em HTTP (`application/problem+json`), no lugar de uma classe de erro própria.
- **`open-in-view: false`.** O padrão do Spring Boot mantém uma sessão do Hibernate aberta durante toda a requisição. Aqui a sessão termina junto com o caso de uso, e a conexão volta ao pool antes de o Spring escrever a resposta.
- **Flyway com `ddl-auto: validate`.** O SQL versionado cria a tabela. O Hibernate só confere se a classe combina com ela.
- **Testcontainers com `@ServiceConnection`.** O teste sobe um Postgres real e o Spring descobre o endereço, sem H2.

## Perguntas para responder lendo o código

1. No Postgres, um erro dentro de uma transação invalida os comandos seguintes. O que aconteceria com a segunda tentativa se o `INSERT` não tivesse `on conflict`? Qual teste avisaria?
2. Se o código passar de 16 caracteres, o que o Postgres faz? Por que a API responde 500 nesse caso, e não 503?
3. Se alguém tirar `@NotNull` de `@HttpUrl`, o que passa pela validação e o que no build impede isso?
4. Por que o redirecionamento usa 302 com `no-store`, e não 301?
5. Por que o `Clock` corta a hora em milissegundos? Compare a precisão do Java com a de `timestamptz`.
