#!/usr/bin/env bash
# Troca no overlay a tag da imagem de um componente. Só muda o arquivo.
set -euo pipefail

usage='uso: set-tag.sh <staging|prod> <backend|frontend> <tag>'
environment=${1:?$usage}
component=${2:?$usage}
tag=${3:?$usage}

file=$(dirname "$0")/overlays/$environment/kustomization.yaml
sed --in-place "\|/$component\$|{n;s|newTag: .*|newTag: $tag|}" "$file"

[[ $("$(dirname "$0")/get-tag.sh" "$environment" "$component") == "$tag" ]] || {
  echo "FALHOU: não achei a tag de $component em $file" >&2
  exit 1
}
