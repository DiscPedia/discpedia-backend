#!/usr/bin/env bash
set -euo pipefail

: "${SERVER_HOST:?Set SERVER_HOST}" "${SERVER_PORT:?Set SERVER_PORT}" "${SERVER_USER:?Set SERVER_USER}"
: "${SERVER_SSH_KEY:?Set SERVER_SSH_KEY}" "${SERVER_KNOWN_HOSTS:?Set SERVER_KNOWN_HOSTS}"
: "${DEPLOY_PATH:?Set DEPLOY_PATH}" "${PROD_ENV_FILE:?Set PROD_ENV_FILE}"
: "${DISCPEDIA_IMAGE:?Missing deployment image}" "${GITHUB_ACTOR:?Missing GHCR user}" "${GHCR_TOKEN:?Missing GHCR token}"

umask 077
work=$(mktemp -d "$RUNNER_TEMP/discpedia.XXXXXXXXXX")
trap 'rm -rf -- "$work"' EXIT
bundle="$work/bundle"
mkdir "$bundle"
cp deploy/docker-compose.prod.yml "$bundle/docker-compose.yml"
cp deploy/docker-compose.fcm.yml deploy/apply.sh "$bundle/"
printf '%s\n' "$PROD_ENV_FILE" > "$bundle/.env"
printf '%s\n' "$DISCPEDIA_IMAGE" > "$bundle/image"

if ! env -i PATH="$PATH" HOME="$HOME" DISCPEDIA_IMAGE="$DISCPEDIA_IMAGE" \
    DISCPEDIA_ENV_FILE="$bundle/.env" docker compose \
    --project-directory "$bundle" --env-file "$bundle/.env" -f "$bundle/docker-compose.yml" \
    config --format json > "$work/compose.json" 2>/dev/null; then
  echo 'Cannot read PROD_ENV_FILE as Docker Compose environment configuration.' >&2
  exit 1
fi

python3 - "$work/compose.json" "$bundle" <<'PY'
import json
import os
import sys
from pathlib import Path

config = json.loads(Path(sys.argv[1]).read_text())
env = config["services"]["app"]["environment"]
required = [
    "MYSQL_ROOT_PASSWORD", "DB_USERNAME", "DB_PASSWORD", "JWT_SECRET",
    "GOOGLE_CLIENT_ID", "GOOGLE_CLIENT_SECRET", "KAKAO_CLIENT_ID", "KAKAO_CLIENT_SECRET",
]
if (env.get("CATALOG_PROVIDER") or "yes24").lower() == "yes24":
    required.append("YES24_API_KEY")

enabled = env["FCM_ENABLED"].lower()
if enabled not in ("true", "false"):
    sys.exit("FCM_ENABLED must be true or false.")
if enabled == "true":
    required.append("FIREBASE_PROJECT_ID")

missing = [name for name in required if not (env.get(name) or "").strip()]
if missing:
    sys.exit("Set the following keys in PROD_ENV_FILE: " + ", ".join(missing))

if enabled == "true":
    raw_credentials = os.environ.get("FCM_CREDENTIALS_JSON", "")
    try:
        credentials = json.loads(raw_credentials)
    except ValueError:
        sys.exit("FCM_CREDENTIALS_JSON must contain the Firebase service account JSON file.")
    fields = ("project_id", "client_email", "private_key", "token_uri")
    if (not isinstance(credentials, dict) or credentials.get("type") != "service_account"
            or any(not isinstance(credentials.get(key), str) or not credentials[key].strip() for key in fields)):
        sys.exit("FCM_CREDENTIALS_JSON must contain the Firebase service account JSON file.")
    (Path(sys.argv[2]) / "fcm-credentials.json").write_text(raw_credentials)
PY

printf '%s\n' "$GITHUB_ACTOR" > "$bundle/ghcr-user"
printf '%s\n' "$GHCR_TOKEN" > "$bundle/ghcr-token"
printf '%s\n' "$SERVER_SSH_KEY" > "$work/ssh-key"
printf '%s\n' "$SERVER_KNOWN_HOSTS" > "$work/known_hosts"

remote_script=$(cat <<'SH'
set -eu
umask 077
mkdir -p -- "$1"
deploy_path=$(cd -- "$1" && pwd -P)
staging=$(mktemp -d "$deploy_path/.deploy.XXXXXXXXXX")
trap 'rm -rf -- "$staging"' EXIT
tar -xf - -C "$staging"
sh "$staging/apply.sh" "$deploy_path" "$staging"
SH
)
remote_command=$(python3 -c 'import os, shlex, sys; print(shlex.join(["sh", "-c", sys.argv[1], "sh", os.environ["DEPLOY_PATH"]]))' "$remote_script")
tar -cf - -C "$bundle" . | ssh -T -F /dev/null -i "$work/ssh-key" -p "$SERVER_PORT" \
  -o BatchMode=yes -o IdentitiesOnly=yes -o StrictHostKeyChecking=yes \
  -o GlobalKnownHostsFile=/dev/null -o "UserKnownHostsFile=$work/known_hosts" \
  -l "$SERVER_USER" -- "$SERVER_HOST" "$remote_command"
