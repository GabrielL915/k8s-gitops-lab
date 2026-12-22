# Backend

A mudança está pronta quando este comando termina em `BUILD SUCCESS`. O CI roda o mesmo:

```bash
./mvnw verify
```

Se só o formato falhar, `./mvnw spotless:apply` corrige.

## Camadas

`api` -> `service` -> `domain`, dentro de `io.github.gabriell915.shortlink`. Crie o pacote junto com a primeira classe dele.

| Pacote | O que fica nele |
| --- | --- |
| `api` | Controllers e handlers de exceção |
| `service` | Casos de uso e mappers |
| `service.dto` | Records que entram e saem dos casos de uso |
| `service.exception` | Exceções dos casos de uso |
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

As de arquitetura ficam em `ArchitectureRules`. Regra nova entra com um exemplo em `architecture/valid` e outro em `architecture/invalid`.

## O que o build não vê

Confira no review:

- `ResponseEntity.ok(service.find(id))` passa mesmo quando `find` devolve uma entidade. Caso de uso devolve record de `service.dto`.
- `exception.toString()` também carrega o texto da exceção. O handler escreve o próprio texto.
- Injeção por setter passa. Use o construtor.

## Exceção a uma regra

Primeiro peça aprovação a uma pessoa. Depois suprima só na linha do problema, com o motivo e a data em que a exceção acaba:

```java
// Exceção até 2027-03-31, aprovada no PR #12: a biblioteca devolve List sem tipo.
@SuppressWarnings("unchecked")
List<String> tags = (List<String>) legacy.tags();
```

O build não cobra a data. Formato e arquitetura não têm supressão por linha: se a regra barrar código correto, mude a regra em um PR próprio.
