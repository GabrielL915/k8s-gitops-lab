# Backend

A mudança está pronta quando este comando termina em `BUILD SUCCESS`. O CI roda o mesmo:

```bash
./mvnw verify
```

Os testes sobem um Postgres em contêiner, então o Docker precisa estar rodando. Sem Java na máquina, use o contêiner descrito no `README.md` da raiz.

Se só o formato falhar, `./mvnw spotless:apply` corrige.

## Pastas

Dentro de `io.github.gabriell915.shortlink`, a primeira divisão é por assunto, e cada assunto tem as próprias camadas. Um assunto novo ganha uma pasta ao lado de `link`. Crie cada pacote junto com a primeira classe dele.

```text
link/
  http/         controllers, records de requisição e restrições de validação
  service/      casos de uso e mappers
    dto/        records que entram e saem dos casos de uso
    exception/  exceções dos casos de uso, que estendem ApplicationException
  domain/       entidades e as regras delas
  repository/   acesso ao banco
shared/
  error/        ApplicationException e os motivos de falha (Reason)
  http/         handler que transforma exceção em resposta HTTP
  time/         relógio da aplicação
```

| Camada | Pode usar |
| --- | --- |
| `http` | `service` |
| `service` | `domain` e `repository` |
| `repository` | `domain` |
| `domain` | nenhuma das outras |

Todas podem usar `shared.error` e `shared.time`. `shared` não usa nenhum assunto. Código só vai para `shared` quando não fala de um assunto específico.

## Regras

Todas quebram o build, em código de produção e de teste. As de arquitetura valem só para produção.

| Regra | O que garante |
| --- | --- |
| Formato do palantir-java-format | O diff mostra só o que mudou de verdade |
| `-Xlint:all` com `-Werror` | Nenhum aviso do compilador fica para depois. Exceção nova precisa de `serialVersionUID` |
| Error Prone | Bug conhecido, como exceção criada e não lançada, não compila |
| NullAway | Todo tipo é não nulo. O que pode ser nulo leva `@Nullable` do JSpecify, e quem usa precisa tratar |
| `layersPointInward` | A camada só usa as da tabela acima: trocar o banco não mexe no controller |
| `sharedKnowsNoFeature` | `shared` serve a qualquer assunto, porque não depende de nenhum |
| `classesLiveInALayer` | Toda classe está em uma camada ou em `shared`, então nenhuma escapa das outras regras |
| `dependenciesArriveByConstructor` | A classe mostra do que precisa e o teste a cria com `new` |
| `dtosAreRecords` | DTO não muda depois de criado |
| `exceptionTextStaysInside` | A resposta HTTP não expõe SQL nem nomes internos |
| `entitiesHaveNoSetters` | A entidade muda por métodos com nome, que alteram junto o que precisa mudar junto |
| `requestsDeclareWhatIsRequired` | Cada campo recebido em `@RequestBody` diz se é obrigatório: `@NotNull`, `@NotBlank`, `@NotEmpty`, restrição nossa que inclua uma delas, tipo primitivo ou `@Nullable` |
| `servicesReturnNoEntities` | Caso de uso devolve record de `service.dto`, e a entidade não chega ao controller |

As de arquitetura ficam em `ArchitectureTest`. Nenhum teste confere as próprias regras. Ao criar ou mudar uma, quebre-a de propósito no código, veja o build falhar e desfaça.

## O que o build não vê

Confira no review:

- Caso de uso que declara `Object` ou um tipo genérico `T` como retorno ainda pode devolver uma entidade. Declare o record.
- `@RequestBody` sem `@Valid` compila, e as restrições do record não rodam.
- `"" + exception` e `String.valueOf(exception)` passam e também carregam o texto da exceção. O handler escreve o próprio texto ou usa `publicMessage()`, que não pode levar detalhe interno.

## Exceção a uma regra

Primeiro peça aprovação a uma pessoa. Depois suprima só na linha do problema, com o motivo e a data em que a exceção acaba:

```java
// Exceção até 2027-03-31, aprovada no PR #12: a biblioteca devolve List sem tipo.
@SuppressWarnings("unchecked")
List<String> tags = (List<String>) legacy.tags();
```

O build não cobra a data. Formato e arquitetura não têm supressão por linha: se a regra barrar código correto, mude a regra em um PR próprio.
