# Rascunho: fase 2, a aplicação no Kubernetes

Todos os pods estavam `Running`, e mesmo assim a API respondia 503.

Foi o primeiro defeito que investiguei no meu laboratório de Kubernetes. Pedi para a IA quebrar algo de propósito no ambiente de teste, e fui atrás da causa com algumas dicas dela.

O que encontrei:

- o Service procurava pods com a etiqueta `api`
- a etiqueta do pod era `backend`
- sem nenhum pod com aquela etiqueta, os pedidos não tinham para onde ir

`Running` só diz que o pod está ligado. Não diz que os pedidos chegam nele.

O que ficou para mim: o que estava rodando era diferente do que estava configurado no Git, e nada me avisou.

O conserto foi aplicar de novo os arquivos do Git. Na próxima fase entra o Argo CD, que compara os dois o tempo todo.

Também nesta fase: um Postgres para cada ambiente e a API indo de 1 para 3 pods quando recebe muita carga.

Repositório: https://github.com/GabrielL915/k8s-gitops-lab

[incluir print do `kubectl describe service` com o `Endpoints` vazio]
