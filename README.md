# k8s-gitops-lab

Laboratório para estudar Kubernetes em três pilares: **orquestração, GitOps e observabilidade**.

A aplicação é um encurtador de links com React, Spring Boot e Postgres. Ela é simples de propósito: o foco é como ela é publicada, escalada e monitorada.

> Projeto feito em público e com IA: o código é escrito com o Claude Code, e eu reviso cada PR, provoco falhas no cluster e registro o que aprendi.

## Status

- [x] **Fase 0:** ferramentas e cluster local
- [ ] **Fase 1:** API, front, imagens e testes no CI
- [ ] **Fase 2:** manifests, Postgres, ingress e autoscaling
- [ ] **Fase 3:** Argo CD, deploy automático em staging e promoção para prod
- [ ] **Fase 4:** métricas, dashboards e alertas
- [ ] **Fase 5:** runbook com seis falhas simuladas
- [ ] **Fase 6:** documentação final

## Arquitetura planejada

```mermaid
flowchart LR
  dev[Push na main] --> ci[GitHub Actions]
  ci -->|imagem| ghcr[GHCR]
  ci -->|tag nova| git[Manifests no Git]
  git -->|sincroniza| argo[Argo CD]
  subgraph k3d[Cluster k3d]
    argo --> staging
    argo --> prod
    prom[Prometheus] -->|coleta| staging
    prom -->|coleta| prod
    prom --> graf[Grafana]
    prom --> alert[Alertmanager]
  end
  ghcr -.->|pull| k3d
  alert --> discord[Discord]
```

O deploy em staging é automático. Para chegar em prod, é preciso fazer merge de um PR.

| Decisão | Escolha | Motivo |
|---|---|---|
| Cluster | k3d | Sem custo, recriável e já traz Traefik e metrics-server |
| Manifests próprios | Kustomize | YAML puro, com variações por ambiente |
| Ferramentas de terceiros | Helm | É como elas são distribuídas |
| Segredos | Sealed Secrets | Só o valor criptografado vai para o Git |

## Subir o cluster

Pré-requisitos: Linux ou WSL2 com Docker, [k3d](https://k3d.io) 5.9 e [kubectl](https://kubernetes.io/docs/tasks/tools/).

```bash
k3d cluster create --config cluster/k3d.yaml
kubectl get nodes
```

Devem aparecer três nós com status `Ready`. O ingress responde em http://localhost:8080 e devolve 404 enquanto não houver aplicação instalada.

> **No WSL2:** mantenha um terminal do Ubuntu aberto enquanto usa o cluster. Sem nenhum aberto, o Windows desliga o WSL em segundos e o cluster cai junto (`Unable to connect` no navegador). Ao reabrir, ele volta sozinho em um ou dois minutos.

Para apagar tudo:

```bash
k3d cluster delete lab
```

## Rodar o backend

Pré-requisito: Java 21. O Maven vem pelo wrapper.

```bash
cd backend
SERVER_PORT=8081 ./mvnw spring-boot:run
curl http://localhost:8081/actuator/health
```

A porta padrão é a 8080, a mesma do ingress do cluster. Por isso o exemplo usa a 8081.

Antes de abrir um PR, rode o mesmo comando do CI:

```bash
./mvnw verify
```
