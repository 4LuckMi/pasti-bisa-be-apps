#!/usr/bin/env bash
set -euo pipefail

compose=(docker compose -f compose.verify.yaml)
trap '"${compose[@]}" down --volumes' EXIT

# Other suites create admin accounts. The last-admin checks need a fresh database.
"${compose[@]}" run --build --rm verify mvn -B -ntp -Dtest=AdministrationIntegrationTests test
"${compose[@]}" down --volumes
"${compose[@]}" run --build --rm verify mvn -B -ntp -Dtest=InternalAccessBootstrapIntegrationTests test
"${compose[@]}" down --volumes
"${compose[@]}" up --build --abort-on-container-exit --exit-code-from verify
