#!/usr/bin/env bash
set -euo pipefail

image=${1:?uso: image-test.sh <imagem>}
id=shortlink-image-test-$$-$RANDOM
app=$id-app
postgres=$id-postgres

finish() {
  local status=$?
  if ((status != 0)); then
    docker logs "$postgres" 2>&1 | tail -n 20 || true
    docker logs "$app" 2>&1 || true
  fi
  docker rm --force --volumes "$app" "$postgres" >/dev/null 2>&1 || true
  docker network rm "$id" >/dev/null 2>&1 || true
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

wait_for() {
  local what=$1 deadline=$((SECONDS + 25))
  shift
  until "$@" >/dev/null 2>&1; do
    ((SECONDS < deadline)) || fail "$what não respondeu em 25 segundos"
    sleep 0.5
  done
  echo "ok: $what respondeu"
}

# O runAsNonRoot do Kubernetes só consegue conferir um UID numérico.
user=$(docker image inspect --format '{{.Config.User}}' "$image")
[[ $user =~ ^[1-9][0-9]*(:[0-9]+)?$ ]] || fail "USER deve ser um UID numérico diferente de 0, veio '$user'"
echo "ok: roda com o usuário $user"

docker network create "$id" >/dev/null
docker run --detach --name "$postgres" --network "$id" \
  --env POSTGRES_DB=shortlink \
  --env POSTGRES_USER=shortlink \
  --env POSTGRES_PASSWORD=shortlink \
  postgres:18-alpine@sha256:8b91ad9fee480dd9c050dd82285299bd6922db2a7cf19afb00fdb936ec561ce5 >/dev/null
# Por TCP: durante a inicialização o Postgres só atende pelo socket.
wait_for Postgres docker exec "$postgres" pg_isready --host 127.0.0.1 --username shortlink

docker run --detach --name "$app" --network "$id" \
  --memory 512m --memory-swap 512m \
  --read-only --tmpfs /tmp --cap-drop ALL --security-opt no-new-privileges \
  --publish 127.0.0.1::8080 \
  --env JAVA_TOOL_OPTIONS=-Xlog:gc+init \
  --env SPRING_DATASOURCE_URL="jdbc:postgresql://$postgres:5432/shortlink" \
  --env SPRING_DATASOURCE_USERNAME=shortlink \
  --env SPRING_DATASOURCE_PASSWORD=shortlink \
  "$image" >/dev/null
url=http://$(docker port "$app" 8080/tcp)
wait_for API curl --fail --silent "$url/actuator/health"

target=https://example.com/imagem
short_path=$(
  curl --fail --silent --show-error --output /dev/null --dump-header - \
    --json "{\"url\":\"$target\"}" "$url/api/links" |
    tr -d '\r' | sed -n 's/^location: //Ip'
)
[[ $short_path == /r/* ]] || fail "criar link devolveu Location '$short_path'"
echo "ok: criou o link $short_path"

expect "link curto redireciona" "302 $target" \
  "$(curl --silent --show-error --output /dev/null --write-out '%{http_code} %{redirect_url}' "$url$short_path")"

# Os testes do Spring ligam as métricas à parte; aqui elas vêm da configuração de verdade.
metrics=$(curl --fail --silent --show-error "$url/actuator/prometheus")
grep --quiet '^http_server_requests_seconds_bucket{.*uri="/r/{code}"' <<<"$metrics" ||
  fail "as métricas não contam o acesso ao link curto"
echo "ok: as métricas contam o acesso ao link curto"

# 75% de 512 MiB. Sem a opção no Dockerfile, o Java usaria 25%.
expect "heap acompanha o limite de memória" 384M \
  "$(docker logs "$app" 2>&1 | sed -n 's/.*Heap Max Capacity: //p')"

docker stop "$app" >/dev/null
# O Java sai com 143 (128 + SIGTERM) mesmo quando encerra direito.
expect "encerra com SIGTERM" 143 "$(docker inspect --format '{{.State.ExitCode}}' "$app")"
