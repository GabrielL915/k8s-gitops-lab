#!/usr/bin/env bash
set -euo pipefail

image=${1:?uso: image-test.sh <imagem>}
web=frontend-image-test-$$-$RANDOM

finish() {
  local status=$?
  if ((status != 0)); then
    docker logs "$web" 2>&1 || true
  fi
  docker rm --force --volumes "$web" >/dev/null 2>&1 || true
  exit "$status"
}
trap finish EXIT
trap 'exit 130' INT TERM

fail() {
  echo "FALHOU: $1" >&2
  exit 1
}

expect() {
  local what=$1 wanted=$2 actual=$3
  [[ $actual == "$wanted" ]] || fail "$what: esperado '$wanted', veio '$actual'"
  echo "ok: $what"
}

status_and_cache() {
  curl --silent --show-error --output /dev/null --dump-header - "$url$1" |
    tr -d '\r' | sed -n 's/^HTTP[^ ]* \([0-9]*\).*/\1/p; s/^cache-control: //Ip' | paste -sd ' '
}

# O runAsNonRoot do Kubernetes só consegue conferir um UID numérico.
user=$(docker image inspect --format '{{.Config.User}}' "$image")
[[ $user =~ ^[1-9][0-9]*(:[0-9]+)?$ ]] || fail "USER deve ser um UID numérico diferente de 0, veio '$user'"
echo "ok: roda com o usuário $user"

docker run --detach --name "$web" \
  --read-only --tmpfs /tmp --cap-drop ALL --security-opt no-new-privileges \
  --publish 127.0.0.1::8080 \
  "$image" >/dev/null
url=http://$(docker port "$web" 8080/tcp)

deadline=$((SECONDS + 15))
until page=$(curl --fail --silent "$url/"); do
  ((SECONDS < deadline)) || fail "a página não respondeu em 15 segundos"
  sleep 0.5
done

asset=$(grep --only-matching --max-count 1 '/assets/[^"]*\.js' <<<"$page") || fail "a página não aponta para um arquivo em /assets/"

expect "página é conferida a cada visita" "200 no-cache" "$(status_and_cache /)"
expect "$asset fica um ano em cache" "200 public, max-age=31536000, immutable" "$(status_and_cache "$asset")"
expect "caminho desconhecido não existe" "404" "$(status_and_cache /nao-existe)"
expect "arquivo antigo não existe nem fica em cache" "404" "$(status_and_cache /assets/antigo.js)"

expect "/healthz responde para as probes" "200 no-cache" "$(status_and_cache /healthz)"
logs=$(docker logs "$web" 2>&1)
grep --quiet 'GET /nao-existe ' <<<"$logs" || fail "o log de acesso não registrou /nao-existe"
if grep --quiet healthz <<<"$logs"; then fail "/healthz apareceu no log de acesso"; fi
echo "ok: /healthz fica fora do log de acesso"
