#!/usr/bin/env bash
# Cria a senha do Postgres direto no cluster. Nada é gravado no disco nem no Git.
set -euo pipefail

environment=${1:?uso: create-secret.sh <staging|prod>}
namespace_file=$(dirname "$0")/overlays/$environment/namespace.yaml
[[ -f $namespace_file ]] || {
  echo "Ambiente '$environment' não existe em k8s/overlays" >&2
  exit 1
}

kubectl apply --filename "$namespace_file"

# Trocar o Secret não troca a senha que o Postgres já gravou no disco.
existing=$(kubectl get secret postgres --namespace "$environment" --ignore-not-found --output name)
if [[ -n $existing ]]; then
  echo "A senha de $environment já existe, nada mudou"
  exit 0
fi

password=$(openssl rand -hex 24)
# Pela entrada padrão, para a senha não aparecer na lista de processos.
kubectl create --namespace "$environment" --filename - <<YAML
apiVersion: v1
kind: Secret
metadata:
  name: postgres
type: Opaque
stringData:
  password: $password
YAML
