# Backend

A mudança está pronta quando este comando termina em `BUILD SUCCESS`. O CI roda o mesmo:

```bash
./mvnw verify
```

Os testes sobem um Postgres em contêiner, então o Docker precisa estar rodando. Sem Java na máquina, use o contêiner descrito no `README.md` da raiz.

Se só o formato falhar, `./mvnw spotless:apply` corrige.

## Camadas

`api` -> `service` -> `domain`, dentro de `io.github.gabriell915.shortlink`. Crie o pacote junto com a primeira classe dele.

| Pacote | O que fica nele |
| --- | --- |
| `api` | Controllers, records de requisição, restrições de validação e handlers de exceção |
| `service` | Casos de uso e mappers |
| `service.dto` | Records que entram e saem dos casos de uso |
| `service.exception` | Exceções dos casos de uso. Estendem `ApplicationException`, e o handler de `api` escolhe o status HTTP pelo `Reason` |
| `domain` | Entidades e repositórios |

## Regras

Todas quebram o build, em código de produção e de teste. As de arquitetura valem só para produção.

| Regra | O que garante |
| --- | --- |
| Formato do palantir-java-format | O diff mostra só o que mudou de verdade |
| `-Xlint:all` com `-Werror` | Nenhum aviso do compilador fica para depois. Exceção nova precisa de `serialVersionUID` |
| Error Prone | Bug conhecido, como exceção criada e não lançada, não compila |
| NullAway | Todo tipo é não nulo. O que pode ser nulo leva `@Nullable` do JSpecify, e quem usa precisa tratar |
| `layersPointInward` | A camada só usa a seguinte: trocar o banco não mexe no controller |
| `classesLiveInALayer` | Toda classe está em uma camada, então nenhuma escapa das outras regras |
| `dependenciesArriveByConstructor` | A classe mostra do que precisa e o teste a cria com `new` |
| `dtosAreRecords` | DTO não muda depois de criado |
| `exceptionTextStaysInside` | A resposta HTTP não expõe SQL nem nomes internos |
| `entitiesHaveNoSetters` | A entidade muda por métodos com nome, que alteram junto o que precisa mudar junto |
| `requestsDeclareWhatIsRequired` | Cada campo recebido em `@RequestBody` diz se é obrigatório: `@NotNull`, `@NotBlank`, `@NotEmpty`, restrição nossa que inclua uma delas, tipo primitivo ou `@Nullable` |
| `servicesReturnNoEntities` | Caso de uso devolve record de `service.dto`, e a entidade não chega ao controller |

As de arquitetura ficam em `ArchitectureRules`. Regra nova entra com um exemplo em `architecture/valid` e outro em `architecture/invalid`. O `PostgresConfiguration` dos testes esconde essas entidades de exemplo do Hibernate.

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
