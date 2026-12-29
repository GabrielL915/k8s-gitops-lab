#!/usr/bin/env bash
# Instala o que os ambientes precisam encontrar pronto no cluster.
set -euo pipefail

helm upgrade --install sealed-secrets sealed-secrets \
  --repo https://bitnami.github.io/sealed-secrets \
  --version 2.22.0 \
  --namespace kube-system \
  --values "$(dirname "$0")/sealed-secrets-values.yaml" \
  --wait --timeout 3m
