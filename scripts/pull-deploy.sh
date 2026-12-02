#!/usr/bin/env bash
set -euo pipefail

target=$1
tag=$2
health_url=$3
registry=ghcr.io/4luckmi/pasti-bisa-be-apps
[[ $tag =~ ^(pipeline-dev|development|v[0-9][a-zA-Z0-9_.-]*)$ ]]
digest=$(docker buildx imagetools inspect --format '{{json .Manifest}}' "$registry:$tag" | jq -er '.digest')
[[ $digest =~ ^sha256:[0-9a-f]{64}$ ]]

script_dir=$(dirname -- "${BASH_SOURCE[0]}")
bash "$script_dir/deploy.sh" "$target" "$registry@$digest" "$health_url"
