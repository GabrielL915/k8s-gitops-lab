# Frontend

React, TypeScript e Vite. Rode os comandos dentro de `frontend/`.

- `pnpm install` instala as dependências.
- `pnpm dev` abre a aplicação local. `/api` e `/r` vão para `http://localhost:8081`.
- `pnpm verify` confere formato, lint, tipos, testes e build. É o mesmo comando do CI. Rode antes de cada commit.
- `pnpm format` corrige o formato.
- Arquivo novo na raiz de `frontend/` usado pelo build entra também no `.dockerignore`, que lista só o que vai para a imagem.

## Camadas

Cada módulo é uma pasta com `index.ts` ou `index.tsx`. O teste fica ao lado, em `index.test.ts` ou `index.test.tsx`.

| Camada                  | O que guarda                               | Pode importar                                         |
| ----------------------- | ------------------------------------------ | ----------------------------------------------------- |
| `src/config`            | leitura e validação do ambiente            | `config`                                              |
| `src/api/<recurso>`     | chamadas de rede                           | `api`, `config`                                       |
| `src/shared/<nome>`     | funções puras sem domínio                  | `shared`                                              |
| `src/components/<nome>` | componentes visuais sem domínio            | `components`, `shared`                                |
| `src/features/<nome>`   | um caso de uso com estado, tela e chamadas | `features`, `components`, `shared`, `api`, `config`   |
| `src/routes/<nome>`     | uma página que junta features              | `routes`, `features`                                  |
| `src/main.tsx`          | entrada da aplicação                       | `routes` e os arquivos soltos `global.css` e `*.d.ts` |

Crie a pasta da camada quando existir o primeiro módulo real dela.

## Regras

| Regra                                                 | Quem garante                                           | O que fazer                                           |
| ----------------------------------------------------- | ------------------------------------------------------ | ----------------------------------------------------- |
| Import só entre camadas permitidas                    | lint `boundaries/dependencies`                         | mova o código ou receba o valor por parâmetro ou prop |
| Arquivo só dentro de uma camada                       | lint `boundaries/no-unknown-files`                     | mova para uma camada do mapa                          |
| Módulo é pasta com `index`                            | lint `local/module-file`                               | crie `<camada>/<nome>/index.ts`                       |
| Sem barrel                                            | lint `local/no-barrel`                                 | importe o módulo direto de onde ele é definido        |
| Sem comentário                                        | lint `local/no-comments`                               | extraia um nome claro numa função pequena             |
| Rede só em `src/api`                                  | lint `no-restricted-globals` e `no-restricted-imports` | crie ou use uma função em `src/api/<recurso>`         |
| `import.meta.env` só em `src/config`                  | lint `no-restricted-properties`                        | exporte o valor validado de `src/config/<nome>`       |
| Variável de ambiente declarada                        | tipo `ImportMetaEnv` em `src/vite-env.d.ts`            | declare a variável antes de usar                      |
| Sem `any` e sem `!`                                   | lint `no-explicit-any` e `no-non-null-assertion`       | use o tipo real, ou `unknown` e confira antes de usar |
| Hooks sempre na mesma ordem e com dependências certas | lint `react-hooks`                                     | tire o hook da condição e liste as dependências       |
| `if` sempre com chaves                                | lint `curly`                                           | adicione as chaves                                    |
| Índice, opcional e nulo tratados                      | `tsconfig.base.json` estrito                           | trate o caso `undefined`                              |
| Regras ativas de verdade                              | teste `scripts/lint/config.test.ts`                    | mudou regra ou camada, mude o caso no teste           |
| Versões exatas                                        | `pnpm-workspace.yaml` e lockfile congelado no CI       | instale com `pnpm add` e versione o lockfile          |

## Exceções

A única forma aceita desliga uma regra na próxima linha e diz o motivo.

```ts
// oxlint-disable-next-line typescript/no-explicit-any -- a biblioteca x não exporta o tipo
```

Outras formas não valem. `eslint-disable` é ignorado, e o teste `scripts/lint/directives.test.ts` recusa `oxlint-disable` no arquivo inteiro.

## Convenções sem verificação automática

- Estado de tela é uma união discriminada, por exemplo `{ status: 'loading' } | { status: 'ready', link: Link }`. A transição é uma função pura que recebe o estado e o evento e devolve o próximo estado.
- Erro tem `_tag`, por exemplo `{ _tag: 'LinkNotFound' }`. Só `src/api` converte falha de rede ou de HTTP para esse formato. As outras camadas tratam cada `_tag`.

Quando uma dessas convenções falhar duas vezes, transforme em tipo ou lint e mova para a tabela.
