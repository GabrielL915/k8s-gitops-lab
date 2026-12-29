# Handoff: fase 4, métricas da API

Escrito em 29/12/2026 às 17:47. Tudo aqui era verdade nessa hora e pode ter mudado. Confira branches, PRs e CI antes de agir.

## Onde estamos

- #18 e #19 estão na `main`. O deploy automático para `staging` funcionou, e `prod` recebeu a primeira promoção.
- [#20](https://github.com/GabrielL915/k8s-gitops-lab/pull/20), aberto: a API expõe métricas em `/actuator/prometheus`. É o primeiro de três PRs da fase 4.

## O que falta na fase 4

1. Prometheus e Grafana em `k8s/platform`, com um dashboard de acessos, lentidão e erros. O #20 precisa entrar antes, para haver o que coletar.
2. Alertas no Discord. O dono cria o webhook, que entra como Sealed Secret por um script.

## O que falta na fase 3

- Exercício da falha provocada, com o `selfHeal` desligado antes. O dono deixou os exercícios para depois.
- Rascunho do post e a caixa da fase 3 no README.

## Cuidados

- Instale o Prometheus no cluster antes de a coleta entrar na `main`: sem os tipos dele (CRDs), a sincronização do Argo CD falha.
- O computador do dono tem pouca memória livre. O Prometheus precisa entrar enxuto.
- O Docker instalado via snap não abre contêiner com `no-new-privileges`, então `backend/image-test.sh` falha nele. No CI passa.
