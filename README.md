# k8s-gitops-lab

Laboratório para estudar Kubernetes em três pilares: **orquestração, GitOps e observabilidade**.

A aplicação é um encurtador de links com React, Spring Boot e Postgres. Ela é simples de propósito: o foco é como ela é publicada, escalada e monitorada.

> Projeto feito em público e com IA: o código é escrito com o Claude Code, e eu reviso cada PR, provoco falhas no cluster e registro o que aprendi.

## Status

- [x] **Fase 0:** ferramentas e cluster local
- [x] **Fase 1:** API, front, imagens e testes no CI
- [x] **Fase 2:** manifests, Postgres, ingress e autoscaling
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

Pré-requisitos: Linux ou WSL2 com Docker, [k3d](https://k3d.io) 5.9, [kubectl](https://kubernetes.io/docs/tasks/tools/), [Helm](https://helm.sh/docs/intro/install/) e [kubeseal](https://github.com/bitnami-labs/sealed-secrets/releases) 0.41.

```bash
k3d cluster create --config cluster/k3d.yaml
kubectl get nodes
```

Devem aparecer três nós com status `Ready`. O ingress responde em http://localhost:8080. Devolver 404 nesse endereço é o esperado: cada ambiente tem o próprio.

> **No WSL2:** mantenha um terminal do Ubuntu aberto enquanto usa o cluster. Sem nenhum aberto, o Windows desliga o WSL em segundos e o cluster cai junto (`Unable to connect` no navegador). Ao reabrir, ele volta sozinho em um ou dois minutos.

Para apagar tudo:

```bash
k3d cluster delete lab
```

## Instalar um ambiente no cluster

`staging` e `prod` são namespaces do mesmo cluster, cada um com o próprio Postgres e a própria senha. O que é igual nos dois fica em `k8s/base`, e o que muda fica em `k8s/overlays`.

Com o cluster no ar, rode na raiz do repositório:

```bash
k8s/platform/install.sh
k8s/seal-password.sh staging
kubectl apply --kustomize k8s/overlays/staging
k8s/smoke-test.sh staging
```

O último comando espera tudo subir, cria um link e confere se ele redireciona. Depois disso, abra no navegador:

| Ambiente | Endereço |
|---|---|
| `staging` | http://staging.shortlink.localhost:8080 |
| `prod` | http://shortlink.localhost:8080 |

O ingress manda `/api` e `/r` para o backend e o resto para o front.

Para `prod`, troque o nome nos três últimos comandos. O primeiro instala o Sealed Secrets e o Argo CD, e só precisa rodar uma vez por cluster.

### A senha do banco

A senha fica no Git, mas criptografada, em `k8s/overlays/<ambiente>/postgres-password.yaml`. Só o Sealed Secrets, que roda no cluster, tem a chave para abrir. Ele abre o arquivo e cria o `Secret` que a API e o Postgres leem.

O `seal-password.sh` grava esse arquivo. Se o ambiente já tem senha, ele mantém a mesma. Se não tem, sorteia uma.

Cada cluster tem a própria chave. Se você recriar o cluster, ou clonar este repositório, a senha que está aqui não abre: rode o `seal-password.sh` de novo.

### Os dados

Apagar o pod do Postgres não apaga os dados, porque eles ficam em um volume. Apagar o namespace ou o cluster apaga tudo. O volume fica no disco de um nó do k3d: se esse nó cair, o Postgres espera ele voltar.

### Deixar o Argo CD cuidar

O Argo CD compara o cluster com a `main` deste repositório e deixa os dois iguais. Para ligar os dois ambientes:

```bash
kubectl apply --filename k8s/argocd
kubectl get applications --namespace argocd
```

A partir daí:

- **Mudou no Git:** o cluster muda em alguns minutos, sem `kubectl apply`.
- **Mudou direto no cluster:** o Argo CD desfaz.
- **Saiu do Git:** o Argo CD apaga do cluster.

Ele lê o GitHub, não a sua pasta. Se você clonou o repositório, faça um fork, troque o `repoURL` nos arquivos de `k8s/argocd` e envie a sua senha criptografada para a `main` antes de ligar.

A tela fica em http://argocd.localhost:8080, com o usuário `admin`. Para ver a senha:

```bash
kubectl get secret argocd-initial-admin-secret --namespace argocd \
  --output jsonpath='{.data.password}' | base64 --decode; echo
```

### Levar uma versão nova até prod

Depois do merge de uma mudança em `backend` ou `frontend`, não é preciso fazer nada para ela chegar em `staging`:

1. O CI testa e publica a imagem.
2. O CI grava a tag dela em `k8s/overlays/staging`, com um commit direto na `main`.
3. O Argo CD vê o commit e troca os pods.

Para `prod`, confira `staging` e abra um PR com as mesmas tags:

```bash
git switch main && git pull
git switch --create promove-prod
k8s/promote.sh
git commit --all --message "deploy(prod): promove o que está em staging"
git push --set-upstream origin promove-prod
gh pr create --fill
```

O merge desse PR é o que muda `prod`. Para voltar atrás, reverta o PR.

### Ver o autoscaling

A API ganha pods quando a média de CPU passa de 70% do que cada um pede, até o máximo de três. `staging` parte de um pod e `prod`, de dois.

Em um terminal, acompanhe:

```bash
kubectl get hpa,pods --namespace staging --watch
```

Em outro, gere carga por dois minutos:

```bash
timeout 120 bash -c 'yes http://staging.shortlink.localhost:8080/api/links |
  xargs -P 6 -n 40 curl --silent > /dev/null'
```

Os pods novos aparecem em cerca de um minuto. Depois que a carga acaba, o Kubernetes espera uns cinco minutos antes de reduzir, para não ficar subindo e descendo.

## Rodar o backend

Para entender o código, siga o [guia de leitura da API](docs/guias/api-spring-boot.md).

Pré-requisitos: Java 21 e Docker. O Maven vem pelo wrapper.

```bash
cd backend
docker compose up -d --wait
SERVER_PORT=8081 SPRING_PROFILES_ACTIVE=local ./mvnw spring-boot:run
curl http://localhost:8081/actuator/health
```

A porta padrão é a 8080, a mesma do ingress do cluster. Por isso o exemplo usa a 8081.

O perfil `local` traz a senha do Postgres do `compose.yaml`, que só aceita conexão da própria máquina. Fora dele não há credencial padrão: defina `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` e `SPRING_DATASOURCE_PASSWORD`.

Antes de abrir um PR, rode o mesmo comando do CI. Os testes sobem um Postgres próprio e o apagam no fim, sem usar o do `compose.yaml`:

```bash
./mvnw verify
```

### Só com Docker, sem Java

No Linux ou no WSL2, dentro de `backend`, abra um terminal com Java 21 em um contêiner. Os comandos `./mvnw` acima funcionam iguais lá dentro:

```bash
docker run --rm -it --network host \
  -v "$PWD":/app -w /app \
  -v shortlink-m2:/root/.m2 \
  -v /var/run/docker.sock:/var/run/docker.sock \
  eclipse-temurin:21-jdk bash
```

O volume `shortlink-m2` guarda o que o Maven baixou. O socket do Docker deixa os testes criarem o Postgres. A pasta `target/` fica com dono `root`; para apagá-la, rode `./mvnw clean` no mesmo contêiner.

Para apagar o Postgres local e os dados dele:

```bash
docker compose down --volumes
```

## Rodar o front

Pré-requisitos: Node 22 e pnpm, com o backend na porta 8081.

```bash
cd frontend
pnpm install
pnpm dev
```

Abra http://localhost:5173. O Vite repassa `/api` e `/r` para o backend, então tudo responde na mesma origem, como em produção.

Antes de abrir um PR, rode o mesmo comando do CI:

```bash
pnpm verify
```

## Construir e testar as imagens

Pré-requisitos: Linux ou WSL2 com Docker e `curl`. Rode na raiz do repositório:

```bash
docker build -t shortlink-backend backend
backend/image-test.sh shortlink-backend

docker build -t shortlink-frontend frontend
frontend/image-test.sh shortlink-frontend
```

O teste sobe a imagem com as restrições que ela terá no cluster: disco só de leitura, usuário comum e nenhuma permissão especial do Linux. O do backend cria um Postgres próprio. Os dois apagam tudo no fim e mostram os logs se algo falhar.

O CI faz o mesmo em cada PR. Depois do merge na `main`, ele publica a imagem testada em `ghcr.io/gabriell915/k8s-gitops-lab/backend` ou `ghcr.io/gabriell915/k8s-gitops-lab/frontend`. A tag é o SHA completo do commit. Não existe `latest`, então a tag sempre diz qual código está rodando.

A imagem do front só entrega arquivos. No cluster, quem encaminha `/api` e `/r` para o backend é o ingress.
