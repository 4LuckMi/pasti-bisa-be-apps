#!/usr/bin/env bash
set -euo pipefail

target=$1
image=$2
health_url=$3
[[ $image =~ ^ghcr\.io/4luckmi/pasti-bisa-be-apps@sha256:[0-9a-f]{64}$ ]]
cd -- "$target"

exec 9>.deploy.lock
flock 9

previous=
if [[ -f .deployed-image ]]; then
    read -r previous < .deployed-image
    if [[ $previous == "$image" ]]; then exit 0; fi
fi

export APP_IMAGE="$image"
compose=(docker compose -f compose.deploy.yaml)
"${compose[@]}" pull

if "${compose[@]}" up -d --wait --wait-timeout 180 &&
   curl --fail --silent --show-error --retry 4 --retry-delay 2 --max-time 10 "$health_url"; then
    printf '%s\n' "$image" > .deployed-image.tmp
    mv -- .deployed-image.tmp .deployed-image
    exit 0
fi

if [[ -n $previous ]]; then
    export APP_IMAGE="$previous"
    "${compose[@]}" up -d --wait --wait-timeout 180
else
    "${compose[@]}" stop
fi
exit 1
