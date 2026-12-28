# Guia de leitura: API em Spring Boot

A API cria um link curto, que pode ter data de expiração, lista os links e redireciona quem abre um deles, contando o clique. Os caminhos abaixo partem de `backend/src/main/java/io/github/gabriell915/shortlink/`.

## Como as pastas se dividem

Tudo que é de link fica em `link/`, e o que serviria a qualquer assunto fica em `shared/`. Dentro de `link/`, cada camada tem um trabalho:

| Pasta | Trabalho |
| --- | --- |
| `http` | Recebe a requisição, valida o formato e monta a resposta |
| `service` | Executa cada caso de uso, como criar ou abrir um link |
| `domain` | Guarda o link e as regras dele, como saber se expirou |
| `repository` | Lê e grava no Postgres |

O `ArchitectureTest` quebra o build quando uma camada usa outra que não deveria. O [`AGENTS.md` do backend](../../backend/AGENTS.md) mostra quem pode usar quem.

## Por onde começar

1. `CreateLinkTest`, `RedirectTest`, `ExpirationTest` e `ListLinksTest`, na pasta `link` de `backend/src/test`: mostram o que a API promete, por HTTP.
2. `link/http/LinkController`: as rotas.
3. `link/service/LinkService`: a regra de negócio.
4. `link/domain/Link` e os arquivos de `db/migration`: a tabela e a classe que a representa. A V2 acrescenta colunas em vez de editar a V1, porque o Flyway recusa uma migração que mudou depois de aplicada.
5. `CodeCollisionTest`: o que acontece quando dois links sorteiam o mesmo código.

## O caminho de um POST

`POST /api/links` com `{"url": "https://example.com"}`:

1. O Spring converte o JSON em `CreateLinkRequest`, que corta `expiresAt` em microssegundos, a precisão do Postgres. Assim a validação confere o mesmo valor que será gravado. JSON quebrado ou data em outro formato para aqui, com 400 e sem a lista `errors`.
2. `@Valid` aciona `HttpUrlValidator` e confere se `expiresAt`, quando enviado, está no futuro e até o ano 9999. Valor inválido para aqui, e `ApiExceptionHandler` responde 400 com a lista `errors`.
3. `LinkController` entrega a URL e a expiração a `LinkService`.
4. `LinkService` pede um código a `CodeGenerator`, a hora ao `Clock` e cria um `Link`, que recusa código ou URL em branco.
5. `LinkRepository.insertIfCodeIsFree` grava o link com `on conflict (code) do nothing`. Se o código já existe, o Postgres não grava nada nem gera erro, e o método devolve 0.
6. Quando recebe 0, o serviço sorteia outro código, até 5 tentativas. Se todas colidirem, `NoFreeCodeException` vira uma resposta 503.
7. O serviço converte a entidade em `LinkDto`. O controller responde 201 com `Location: /r/{code}`.

## O caminho de um redirecionamento

`GET /r/{code}`:

1. `LinkService.open` busca o link em `findActive`. Se o código não existe, a resposta é 404. Se `Link.isExpiredAt` diz que ele expirou na hora do `Clock`, é 410.
2. `LinkRepository.countClick` soma o clique com um `UPDATE`, sem ler o valor antes. A soma acontece no Postgres, então dois acessos ao mesmo tempo contam dois cliques.
3. O controller responde 302 com a URL de destino em `Location`.

A regra de expiração fica só em `Link`. Conferir antes de somar é seguro porque `expiresAt` não muda depois que o link é criado.

`HEAD /r/{code}` dá as mesmas respostas por `LinkService.preview`, que usa o mesmo `findActive` e não conta o clique. Sem uma rota própria, o Spring atenderia `HEAD` com o método de `GET`, e a contagem subiria sem ninguém abrir o link.

## O caminho de um erro

Cada falha prevista é uma exceção que estende `ApplicationException`, com um motivo (`Reason`) e o texto que o cliente pode ler. `ApiExceptionHandler` transforma o motivo em status HTTP. Um erro novo com um motivo que já existe só precisa da classe da exceção. Com um motivo novo, o `switch` do handler não compila até alguém escolher o status.

Qualquer outra exceção vira 500 com um texto genérico, e o detalhe fica só no log.

## O caminho da lista

`GET /api/links` devolve até 20 links, do mais novo para o mais antigo, e um `nextCursor`. `GET /api/links?cursor={nextCursor}` devolve os 20 seguintes. Na última página, `nextCursor` é nulo.

O cursor é o `id` do último link da página, e a consulta seguinte pede só os links com `id` menor. Com páginas numeradas, um link criado entre duas leituras empurraria os outros, e a segunda página repetiria um item. O `id` serve de cursor porque cresce a cada link, não se repete e já tem índice.

O serviço busca 21 links e usa o último só para saber se existe outra página, sem contar a tabela inteira.

## O que cada anotação faz

| Anotação | Efeito aqui |
| --- | --- |
| `@SpringBootApplication` | Liga a configuração automática e procura componentes a partir deste pacote |
| `@Configuration` | Marca a classe que só existe para declarar `@Bean` |
| `@Bean` | Em `shared/time/ClockConfiguration`, registra o `Clock`, uma classe do Java que o Spring não encontraria sozinho, e faz a validação usar esse mesmo relógio |
| `@RestController` | Recebe HTTP e escreve o retorno dos métodos como JSON |
| `@PostMapping`, `@GetMapping` | Ligam método HTTP e caminho a um método Java |
| `@RequestMapping` | Faz o mesmo para `HEAD`, que não tem anotação própria |
| `@RequestBody`, `@PathVariable` | Trazem o corpo e o trecho `{code}` do caminho como parâmetros |
| `@RequestParam` | Traz `cursor` da URL. `required = false` deixa pedir a primeira página sem ele |
| `@Positive` | Recusa cursor zero ou negativo com 400 e a mesma lista `errors` do POST |
| `@Valid` | Manda validar o record. Sem ela, `@HttpUrl` não roda |
| `@Future` | Vem dentro de `@ExpirationDate`: exige data no futuro e aceita nulo, porque a expiração é opcional |
| `@Constraint` | Faz de `@HttpUrl` e `@ExpirationDate` validações nossas e aponta quem as executa |
| `@NotNull`, `@Size` | Vêm dentro de `@HttpUrl`: URL obrigatória e com até 2048 caracteres |
| `@ReportAsSingleViolation` | Se mais de uma dessas falhar, a resposta traz só a nossa mensagem |
| `@RestControllerAdvice`, `@ExceptionHandler` | Transformam exceções de qualquer controller em resposta HTTP |
| `@Service`, `@Component` | Registram a classe para o Spring criar e injetar. A diferença entre as duas é só de intenção |
| `@Entity`, `@Id`, `@GeneratedValue` | Ligam a classe à tabela e deixam o Postgres gerar o `id` |
| `@Column` | Repete na classe os limites da tabela: coluna obrigatória, tamanho máximo e valor que não muda depois de gravado |
| `@Query` | Define o `INSERT` de `insertIfCodeIsFree` e o `UPDATE` de `countClick`, que o nome do método não conseguiria descrever. `nativeQuery` indica SQL do Postgres, e `:#{#link.code}` lê um campo do `Link` recebido |
| `@Modifying` | Avisa que o comando altera dados. O método pode devolver quantas linhas mudaram, como em `insertIfCodeIsFree` |
| `@Transactional` | Faz de cada caso de uso do serviço uma transação. `readOnly = true` marca os que só leem |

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
6. O que se perderia se `open` lesse `clickCount`, somasse 1 e salvasse o link? Por que um `synchronized` não resolveria com duas réplicas?
7. Por que `CreateLinkRequest` corta `expiresAt` em microssegundos antes da validação? O que aconteceria com uma data 500 nanossegundos no futuro se o corte viesse depois?
