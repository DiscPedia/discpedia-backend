#!/bin/sh
set -eu

deploy_path=$1
staging=$2
cd -- "$deploy_path"

compose_dir=$staging
export DISCPEDIA_ENV_FILE="$staging/.env"
DISCPEDIA_IMAGE=$(cat "$staging/image")
export DISCPEDIA_IMAGE
printf '\nDISCPEDIA_IMAGE=%s\n' "$DISCPEDIA_IMAGE" >> "$DISCPEDIA_ENV_FILE"

fcm_enabled=false
if [ -f "$staging/fcm-credentials.json" ]; then
  fcm_enabled=true
  export FCM_CREDENTIALS_HOST_PATH="$staging/fcm-credentials.json"
  # The Docker daemon mounts this file for the non-root app user. Its parent is mode 0700.
  chmod 0444 "$FCM_CREDENTIALS_HOST_PATH"
  printf 'FCM_CREDENTIALS_HOST_PATH=./.fcm/fcm-credentials.json\n' >> "$DISCPEDIA_ENV_FILE"
fi
export FCM_ENABLED="$fcm_enabled"

compose() {
  if [ "$fcm_enabled" = true ]; then
    set -- -f "$compose_dir/docker-compose.fcm.yml" "$@"
  fi
  docker compose --project-directory "$deploy_path" --env-file "$compose_dir/.env" \
    -f "$compose_dir/docker-compose.yml" "$@"
}

if ! compose config --quiet 2>/dev/null; then
  echo 'The deployment server could not validate the Compose configuration from PROD_ENV_FILE.' >&2
  exit 1
fi
docker login ghcr.io -u "$(cat "$staging/ghcr-user")" --password-stdin < "$staging/ghcr-token"
rm -f -- "$staging/ghcr-token"
compose pull
if [ "$fcm_enabled" = true ]; then
  if ! compose run --rm --no-deps -T --entrypoint sh app -ec \
    'test -f "$GOOGLE_APPLICATION_CREDENTIALS" && test -r "$GOOGLE_APPLICATION_CREDENTIALS" && test -s "$GOOGLE_APPLICATION_CREDENTIALS"'; then
    echo 'The app container cannot read a nonempty FCM credential file.' >&2
    exit 1
  fi
  mkdir -p -- .fcm
  chmod 0700 .fcm
  mv -f -- "$FCM_CREDENTIALS_HOST_PATH" .fcm/fcm-credentials.json
fi

mv -f -- "$staging/docker-compose.yml" "$staging/docker-compose.fcm.yml" .
mv -f -- "$DISCPEDIA_ENV_FILE" .env
compose_dir=$deploy_path
unset DISCPEDIA_ENV_FILE FCM_CREDENTIALS_HOST_PATH

if [ "$fcm_enabled" = true ]; then
  # Recreate the app even when only the contents of the mounted key changed.
  compose up -d --force-recreate app
else
  compose up -d
  rm -f -- .fcm/fcm-credentials.json
fi
docker image prune -f
