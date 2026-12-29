#!/usr/bin/env bash
# Copia para prod as tags que estão em staging. Só muda o arquivo: quem leva para prod é o merge do PR.
set -euo pipefail

cd "$(dirname "$0")"
for component in backend frontend; do
  tag=$(./get-tag.sh staging "$component")
  ./set-tag.sh prod "$component" "$tag"
  echo "$component: $tag"
done
