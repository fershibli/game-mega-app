#!/usr/bin/env bash
# Uploads an Android App Bundle to a Google Play track with the Play Developer API (edits), using only
# curl, openssl and jq (helpers in play-api.sh): no third-party action or SDK.
#
# Environment:
#   PLAY_SERVICE_ACCOUNT_JSON  key of a Google Cloud service account invited in Play Console
#   PACKAGE_NAME               e.g. io.github.fershibli.miligames
#   AAB                        path of the .aab to upload
#   TRACK                      internal | alpha | beta | production | <custom closed track>
#   STATUS                     draft | completed (Google only accepts draft before the first review)
#   VERSION                    shown as the release name, e.g. 1.2.0
#
# The very first bundle of a new app must be uploaded by hand in Play Console; this script handles
# every version after that.
set -euo pipefail

: "${PLAY_SERVICE_ACCOUNT_JSON:?}" "${PACKAGE_NAME:?}" "${AAB:?}" "${TRACK:?}" "${STATUS:?}" "${VERSION:?}"
[ -f "$AAB" ] || { echo "::error::$AAB not found"; exit 1; }

source "$(dirname "$0")/play-api.sh"
play_login

# Open an edit, upload the bundle, put it on the track and commit.
edit=$(call -X POST "$api/edits" | jq -r .id)
version_code=$(call -X POST -H "Content-Type: application/octet-stream" --data-binary "@$AAB" \
  "$upload/edits/$edit/bundles?uploadType=media" | jq -r .versionCode)
echo "Uploaded version code $version_code"
play_set_track "$edit" "$TRACK" "$VERSION" "$version_code" "$STATUS"
call -X POST "$api/edits/$edit:commit" > /dev/null
echo "Google Play: $PACKAGE_NAME $VERSION ($version_code) is on the '$TRACK' track as $STATUS."
