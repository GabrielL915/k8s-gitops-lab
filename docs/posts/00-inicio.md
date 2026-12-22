# Rascunho: início do projeto

Quando algo quebra em produção, até onde eu consigo ir antes de chamar o time de infra?

Quero chegar mais longe, então comecei um laboratório público de Kubernetes. A aplicação é um encurtador de links com React e Spring Boot. O foco está no que vem depois do código:

- como ela é publicada (Argo CD)
- como ela escala (Kubernetes)
- como eu descubro que algo deu errado (Prometheus e Grafana)

O código está sendo escrito com IA. A minha parte é revisar cada PR, quebrar o cluster de propósito e entender como consertar. É isso que vou contar aqui, uma fase por vez.

Hoje: cluster local de três nós no ar.

Repositório: https://github.com/GabrielL915/k8s-gitops-lab

[incluir print do `kubectl get nodes`]
