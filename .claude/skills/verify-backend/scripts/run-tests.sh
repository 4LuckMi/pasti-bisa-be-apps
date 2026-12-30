#!/usr/bin/env bash
# Compile once, then run each test group in parallel against its own throwaway PostgreSQL.
# Usage: run-tests.sh "TestA,TestB" "TestC"     (one argument = one group = one database)
#        run-tests.sh --compile                 (compile only)
set -uo pipefail
export MSYS_NO_PATHCONV=1

max_parallel=${MAX_PARALLEL:-4}
image=pastisiap-learning-verify
prefix=pastisiap-local-test
run_id=$prefix-$$
target_volume=${prefix}_target

[[ $# -gt 0 ]] || { echo "Give at least one test group, or --compile" >&2; exit 2; }
cd "$(git rev-parse --show-toplevel)" || exit 2
repo=$(pwd -W 2>/dev/null || pwd)
# A linked worktree gets its own compiled classes, so two branches never mix.
[[ -f .git ]] && target_volume=${target_volume}_$(basename "$PWD")
logs=target/verify-logs
mkdir -p "$logs"

cleanup() {
    docker ps -aq --filter "label=$run_id" | xargs -r docker rm -f -v >/dev/null 2>&1
    docker network rm "$run_id" >/dev/null 2>&1
}
trap cleanup EXIT

docker image inspect "$image" >/dev/null 2>&1 || docker build -q -f Dockerfile.verify -t "$image" . || exit 1
docker network create "$run_id" >/dev/null || exit 1

sources=(-v "$repo/pom.xml:/workspace/pom.xml:ro" -v "$repo/src:/workspace/src:ro" -v "${prefix}_m2:/root/.m2" -w /workspace)

if ! docker run --rm --label "$run_id" "${sources[@]}" -v "$target_volume:/workspace/target" "$image" \
    mvn -B -ntp -Dtest=StudentDtoTests test >"$logs/compile.log" 2>&1; then
    grep -E 'ERROR|FAIL' "$logs/compile.log" | head -30
    exit 1
fi
echo "PASS compile"
[[ $1 == --compile ]] && exit 0

run_group() {
    local number=$1 tests=$2 database="$run_id-db-$1" log="$logs/group-$1.log" status=0
    docker run -d --label "$run_id" --name "$database" --network "$run_id" --tmpfs /var/lib/postgresql/data \
        -e POSTGRES_DB=learning_verify -e POSTGRES_USER=verify -e POSTGRES_PASSWORD=verify_local_only \
        postgres:17-alpine >/dev/null || return 1
    for _ in $(seq 60); do
        docker exec "$database" pg_isready -q -h 127.0.0.1 -U verify -d learning_verify && break
        sleep 1
    done
    # Maven runs offline here: the shared cache was filled by the compile step.
    docker run --rm --label "$run_id" --network "$run_id" --memory 2500m "${sources[@]}" \
        -v "$target_volume:/compiled:ro" \
        -e "DB_URL=jdbc:postgresql://$database:5432/learning_verify" -e DB_USERNAME=verify -e DB_PASSWORD=verify_local_only \
        -e DEPLOYMENT_ENV=test -e API_DOCS_ENABLED=false -e PUBLIC_RATE_LIMIT_ENABLED=false \
        -e STORAGE_ROOT=/tmp/pastisiap-verify-storage -e "TESTS=$tests" "$image" \
        sh -c 'mkdir -p target && cp -a /compiled/. target/ && mvn -o -B -ntp -Dtest="$TESTS" test' >"$log" 2>&1 || status=1
    docker rm -f -v "$database" >/dev/null 2>&1
    if [[ $status -eq 0 ]]; then
        echo "PASS [$tests] $(grep -E '^\[[A-Z]+\] Tests run:' "$log" | tail -1)"
    else
        echo "FAIL [$tests] see $log"
        grep -E '^\[ERROR\]' "$log" | head -20
    fi
    return "$status"
}

failed=0
number=0
for tests in "$@"; do
    while (( $(jobs -rp | wc -l) >= max_parallel )); do wait -n || failed=1; done
    number=$((number + 1))
    run_group "$number" "$tests" &
done
while (( $(jobs -p | wc -l) > 0 )); do wait -n || failed=1; done
exit "$failed"
