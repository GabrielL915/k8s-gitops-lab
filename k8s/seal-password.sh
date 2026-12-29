#!/usr/bin/env bash
# Grava no repositório a senha do Postgres criptografada.
# Só o cluster atual consegue abrir: rode de novo depois de recriar o cluster.
set -euo pipefail

environment=${1:?uso: seal-password.sh <staging|prod>}
overlay=$(dirname "$0")/overlays/$environment
[[ -f $overlay/namespace.yaml ]] || {
  echo "Ambiente '$environment' não existe em k8s/overlays" >&2
  exit 1
}

# Se o banco já existe, a senha precisa ser a mesma que ele gravou no disco.
password=$(kubectl get secret postgres --namespace "$environment" --ignore-not-found \
  --output jsonpath='{.data.password}')
if [[ -z $password ]]; then
  # Sem quebra de linha no fim: o Postgres a ignoraria e a API não.
  password=$(openssl rand -hex 24 | tr -d '\n' | base64 --wrap 0)
fi

sealed=$overlay/postgres-password.yaml
new=$(mktemp)
trap 'rm -f "$new"' EXIT
# Pela entrada padrão, para a senha não aparecer na lista de processos nem no disco.
kubeseal --format yaml >"$new" <<YAML
apiVersion: v1
kind: Secret
metadata:
  name: postgres
  namespace: $environment
type: Opaque
data:
  password: $password
YAML
cat "$new" >"$sealed"
echo "Senha criptografada em $sealed"
