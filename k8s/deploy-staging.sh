#!/usr/bin/env bash
# Grava na main a tag nova de staging. Feito para o CI: descarta o que não estiver na main.
set -euo pipefail

usage='uso: deploy-staging.sh <backend|frontend> <commit>'
component=${1:?$usage}
commit=${2:?$usage}

[[ ${CI:-} == true ]] || {
  echo "FALHOU: só roda no CI, porque apaga mudanças que não estão na main" >&2
  exit 1
}

cd "$(git rev-parse --show-toplevel)"

# O outro componente pode gravar ao mesmo tempo. O push então é recusado, e tentamos de novo sobre a main nova.
for _ in {1..5}; do
  git fetch --quiet origin main
  git reset --quiet --hard origin/main

  current=$(k8s/get-tag.sh staging "$component")
  if [[ $current == "$commit" ]]; then
    echo "staging já usa $component $commit"
    exit 0
  fi
  # Um CI antigo que termina depois não pode trazer a versão velha de volta.
  if git merge-base --is-ancestor "$commit" "$current"; then
    echo "staging já usa uma versão mais nova de $component: $current"
    exit 0
  fi

  k8s/set-tag.sh staging "$component" "$commit"
  git commit --quiet --all --message "deploy(staging): $component ${commit:0:7}"
  if git push --quiet origin HEAD:main; then
    echo "staging agora usa $component $commit"
    exit 0
  fi
  sleep 2
done

echo "FALHOU: não consegui gravar na main" >&2
exit 1
