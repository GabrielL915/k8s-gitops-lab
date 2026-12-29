# Handoff: fase 3, deploy automático

Escrito em 29/12/2026 às 17:17. Tudo aqui era verdade nessa hora e pode ter mudado. Confira branches, PRs e CI antes de agir.

## Onde estamos

- #15, #16 e #17 estão na `main`. O Argo CD cuida de `staging` e `prod`.
- [#18](https://github.com/GabrielL915/k8s-gitops-lab/pull/18), aberto: o CI grava a tag nova de `staging` na `main`, e `k8s/promote.sh` prepara o PR de `prod`. Como usar está no [README](../../README.md).

## O que foi verificado

- O Argo CD percebeu a `main` nova sozinho, cerca de 4 minutos e meio depois do merge. Esse merge não mudava o app.
- Os scripts de deploy, em uma cópia do repositório, inclusive com os dois componentes gravando ao mesmo tempo.

## O que não foi verificado

- O commit do CI na `main` do GitHub e a troca dos pods depois dele. O merge do #18 publica as duas imagens e serve de teste.

## O que falta na fase 3

- Fazer a primeira promoção para `prod`.
- Exercício da falha provocada, com o `selfHeal` desligado antes, e rascunho do post.
- O post da fase 2 entrou na `main` como rascunho: o dono ainda vai reescrever e incluir o print. O da fase 1 não existe.

## Cuidados

- O CI passa a criar commits na `main`: rode `git pull` antes de começar uma branch.
