#!/usr/bin/env bash
# Confere um ambiente instalado pelo mesmo caminho do usuário: o ingress.
set -euo pipefail

environment=${1:?uso: smoke-test.sh <staging|prod>}

fail() {
  echo "FALHOU: $1" >&2
  exit 1
}

expect() {
  local what=$1 wanted=$2 actual=$3
  [[ $actual == "$wanted" ]] || fail "$what: esperado '$wanted', veio '$actual'"
  echo "ok: $what"
}

for workload in statefulset/postgres deployment/backend deployment/frontend; do
  kubectl rollout status "$workload" --namespace "$environment" --timeout 240s
done

host=$(kubectl get ingress shortlink --namespace "$environment" --output jsonpath='{.spec.rules[0].host}')
url=http://$host:8080
request() {
  curl --silent --show-error --resolve "$host:8080:127.0.0.1" "$@"
}

# O ingress leva alguns segundos para achar pods novos, do front e da API.
deadline=$((SECONDS + 60))
until request --fail --fail-early --output /dev/null --output /dev/null "$url/" "$url/api/links" 2>/dev/null; do
  ((SECONDS < deadline)) || fail "$url não respondeu em 60 segundos"
  sleep 1
done
echo "ok: $url responde"

expect "a página vem do front" 200 "$(request --output /dev/null --write-out '%{http_code}' "$url/")"
expect "o Actuator não aparece fora do cluster" 404 \
  "$(request --output /dev/null --write-out '%{http_code}' "$url/actuator/health")"

target=https://example.com/smoke
short_path=$(
  request --fail --output /dev/null --dump-header - --json "{\"url\":\"$target\"}" "$url/api/links" |
    tr -d '\r' | sed -n 's/^location: //Ip'
)
[[ $short_path == /r/* ]] || fail "criar link devolveu Location '$short_path'"
expect "o link curto redireciona" "302 $target" \
  "$(request --output /dev/null --write-out '%{http_code} %{redirect_url}' "$url$short_path")"
