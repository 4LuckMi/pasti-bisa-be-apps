#!/usr/bin/env bash
# Read-only hygiene scan. Prints key names and locations, never secret values.
set -uo pipefail
cd "$(git rev-parse --show-toplevel)" || exit 2
leaks=0

echo "== Token patterns in tracked and new files"
patterns='(SB-)?Mid-(server|client)-[A-Za-z0-9_-]{8,}|AKIA[0-9A-Z]{16}|AIza[0-9A-Za-z_-]{30,}|GOCSPX-[A-Za-z0-9_-]{10,}|gh[pousr]_[A-Za-z0-9]{30,}|-----BEGIN [A-Z ]*PRIVATE KEY'
hits=$(git grep --untracked -nIE -e "$patterns" -- . | cut -d: -f1,2)
if [[ -n $hits ]]; then
    printf '%s\n' "$hits"
    leaks=1
fi

echo "== Local .env secrets found in files or git history"
if [[ -f .env ]]; then
    while IFS='=' read -r key value; do
        value=${value%$'\r'}
        value=${value#[\"\']}
        value=${value%[\"\']}
        [[ $key =~ (KEY|SECRET|PASSWORD|SALT|TOKEN|EMAIL) && ${#value} -ge 10 ]] || continue
        # Published local defaults are not secrets.
        grep -qF -e "$value" .env.example && continue
        files=$(git grep --untracked -lF -e "$value" -- . | tr '\n' ' ')
        commits=$(git log --all --format=%h -S"$value" | wc -l)
        if [[ -n $files || $commits -gt 0 ]]; then
            echo "$key: files=[$files] commits=$commits"
            leaks=1
        fi
    done < .env
fi

echo "== Sensitive or generated file types that are tracked"
tracked=$(git ls-files |
    grep -E '(^|/)\.env($|\.)|\.(log|dump|pem|key|p12|jks|hprof)$|credentials\.json$|postman_environment\.json$' |
    grep -vF '.env.example' |
    while IFS= read -r file; do if [[ -e $file ]]; then echo "$file"; fi; done)
if [[ -n $tracked ]]; then
    printf '%s\n' "$tracked"
    leaks=1
fi

echo "== Docs and scripts nobody references (candidates only)"
git ls-files --cached --others --exclude-standard -- docs postman scripts |
    grep -vE '/(README\.md|index\.html)$|^docs/(work-log|backend/diagrams)/|^postman/.*\.mjs$|snapshot-schema\.sql$' |
    while IFS= read -r file; do
        [[ -e $file ]] || continue
        git grep --untracked -qF -e "$(basename "$file")" -- . ":!$file" || echo "$file"
    done

echo "== Ignored local data (ask before deleting)"
for path in tmp outputs storage; do
    if [[ -d $path ]]; then du -sh "$path"; fi
done

exit "$leaks"
