# Handoff: fase 1, API de criar link e redirecionar

Escrito em 22/12/2026 às 15:24. Tudo aqui era verdade nessa hora e pode ter mudado. Confira branches, PRs e CI antes de agir.

## Onde estamos

Os PRs estão empilhados em https://github.com/GabrielL915/k8s-gitops-lab/stack/3. O merge é do dono do repositório, de baixo para cima.

| Ordem | PR | Branch | Estado |
| --- | --- | --- | --- |
| 1 | #1 base Java | `java-base` | aberto, CI verde |
| 2 | #2 base React | `react-base` | aberto, CI verde |
| 3 | #4 criar link e redirecionar | `api-criar-link` | aberto, CI rodando nesta hora |
| 4 | expiração, cliques e lista | `api-expiracao-cliques` | começando |
| 5 | formulário e lista na tela | `front-links` | código pronto e local, sem teste contra a API real |

O número #3 é o da pilha, por isso o terceiro PR é o #4.

## O que o #4 entrega

O contrato, a tabela e as regras novas estão na descrição do PR. O caminho do código está em `docs/guias/api-spring-boot.md`.

Verificado antes do push: `./mvnw clean verify` em contêiner `eclipse-temurin:21-jdk` limpo, com 59 de 59 testes.

## O que falta na fase 1

1. PR 4: migração V2 com `expires_at` e `click_count`, `expiresAt` opcional no POST, 410 para link expirado, contagem por um único UPDATE e `GET /api/links?page=0` com `{items, hasNext}`.
2. PR 5: rebase de `front-links` sobre o PR 4 e teste no navegador contra a API real.
3. Dockerfiles e CI de imagem.

## Pontos em aberto

- URL com usuário e senha embutidos é aceita. Decidir antes de expor a API na internet.
- Erros gerados pelo próprio Spring, como JSON quebrado e 405, trazem `detail` em inglês.
- A nova tentativa de código depende de o Hibernate ler o nome da restrição na mensagem do Postgres. Um servidor com mensagens em outro idioma pode quebrar isso. Não foi testado.
- A prontidão do Actuator ainda não considera o banco. Isso fica para a fase 2.

## Skills sugeridas

- `visual-pr` para a descrição de cada PR.
- `mattpocock-skills:handoff` depois de cada push.
- pstack: ler `skills/poteto-mode/SKILL.md` e o playbook de feature antes de escrever código.
