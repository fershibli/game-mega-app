# Shared helpers for the Google Play Developer API (edits), sourced by play-upload.sh and
# play-promote.sh. Only curl, openssl and jq: no third-party action or SDK.
#
# Needs PLAY_SERVICE_ACCOUNT_JSON (key of a Google Cloud service account invited in Play Console)
# and PACKAGE_NAME (e.g. io.github.fershibli.miligames).

: "${PLAY_SERVICE_ACCOUNT_JSON:?}" "${PACKAGE_NAME:?}"

# Overridable only so the scripts can be tested against a local fake server.
play_root=${PLAY_API_ROOT:-https://androidpublisher.googleapis.com}
play_token_url=${PLAY_TOKEN_URL:-https://oauth2.googleapis.com/token}
api="$play_root/androidpublisher/v3/applications/$PACKAGE_NAME"
upload="$play_root/upload/androidpublisher/v3/applications/$PACKAGE_NAME"

b64url() { openssl base64 -A | tr '+/' '-_' | tr -d '='; }

# Prints Google's error message (instead of a bare HTTP status) when a request fails.
request() {
  local out
  if ! out=$(curl -sS --fail-with-body "$@"); then
    echo "::error::Google Play API request failed: $out" >&2
    return 1
  fi
  printf '%s' "$out"
}

# Sets $token: an OAuth access token (valid for one hour) from a JWT signed with the service
# account key. Call it again before a new request when a script runs for longer than that.
play_login() {
  local key_file email now header claims signature
  key_file=$(mktemp)
  jq -r .private_key <<<"$PLAY_SERVICE_ACCOUNT_JSON" > "$key_file"
  email=$(jq -r .client_email <<<"$PLAY_SERVICE_ACCOUNT_JSON")
  now=$(date +%s)
  header=$(printf '{"alg":"RS256","typ":"JWT"}' | b64url)
  claims=$(jq -cn --arg iss "$email" --argjson iat "$now" \
    '{iss: $iss, scope: "https://www.googleapis.com/auth/androidpublisher",
      aud: "https://oauth2.googleapis.com/token", iat: $iat, exp: ($iat + 3600)}' | b64url)
  signature=$(printf '%s.%s' "$header" "$claims" | openssl dgst -sha256 -sign "$key_file" | b64url)
  rm -f "$key_file"
  token=$(request "$play_token_url" \
    --data-urlencode "grant_type=urn:ietf:params:oauth:grant-type:jwt-bearer" \
    --data-urlencode "assertion=$header.$claims.$signature" | jq -r .access_token)
  echo "::add-mask::$token"
}

call() { request -H "Authorization: Bearer $token" "$@"; }

# Puts the given version code alone on a track of an open edit, replacing what the track had
# (a release still in review included: Google then reviews the new one instead).
play_set_track() { # edit track name version_code status
  local release
  release=$(jq -cn --arg track "$2" --arg name "$3" --arg code "$4" --arg status "$5" \
    '{track: $track, releases: [{name: $name, versionCodes: [$code], status: $status}]}')
  call -X PUT -H "Content-Type: application/json" --data "$release" "$api/edits/$1/tracks/$2" > /dev/null
}
