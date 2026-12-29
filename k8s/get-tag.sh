#!/usr/bin/env bash
# Mostra a tag da imagem de um componente que está no overlay.
set -euo pipefail

usage='uso: get-tag.sh <staging|prod> <backend|frontend>'
environment=${1:?$usage}
component=${2:?$usage}

sed --quiet "\|/$component\$|{n;s|.*newTag: ||p}" \
  "$(dirname "$0")/overlays/$environment/kustomization.yaml"
