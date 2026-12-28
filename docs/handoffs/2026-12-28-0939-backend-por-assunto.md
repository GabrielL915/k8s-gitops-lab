# Handoff: backend dividido por assunto

Escrito em 28/12/2026 às 09:39. Tudo aqui era verdade nessa hora e pode ter mudado. Confira branches, PRs e CI antes de agir.

## Onde estamos

Três PRs em pilha, cada um com base no anterior. O merge é do dono, de baixo para cima:

- [#8](https://github.com/GabrielL915/k8s-gitops-lab/pull/8): cada regra em um lugar só.
- [#9](https://github.com/GabrielL915/k8s-gitops-lab/pull/9): saem as classes de exemplo do ArchUnit.
- [#10](https://github.com/GabrielL915/k8s-gitops-lab/pull/10): pastas por assunto e por camada.

A divisão das pastas está em [`backend/AGENTS.md`](../../backend/AGENTS.md), e o caminho do código no [guia da API](../guias/api-spring-boot.md).

## O que foi verificado

- `./mvnw clean verify` passou em cada branch: 95, 87 e 88 testes.
- No #10, as 9 regras de arquitetura falharam quando foram quebradas de propósito.

## O que não foi verificado

- `backend/image-test.sh` não rodou na máquina local. O CI de cada PR roda.
- O custo da consulta a mais por clique, que entrou no #8, não foi medido.

## O que ficou de fora de propósito

- Interface para cada service, classe base genérica e pasta `utils`: hoje só existe um assunto, e nada disso teria um segundo uso.
- Regra que impede um assunto de usar outro. Decidir quando o segundo aparecer.
