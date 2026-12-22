#!/usr/bin/env bash
# Puts a version that is already in Google Play (normally the release candidate that deploy.yml sent
# to internal testing) on another track, without building or uploading it again: the closed test
# gets the very bundle the internal testers have been using. Called by closed-testing.yml.
#
# Environment:
#   PLAY_SERVICE_ACCOUNT_JSON  key of a Google Cloud service account invited in Play Console
#   PACKAGE_NAME               e.g. io.github.fershibli.miligames
#   VERSION                    e.g. 2.0.0-rc.110, shown as the release name
#   VERSION_CODE               the version code of that version (see app/build.gradle.kts)
#   TRACK                      alpha (the default closed test) or another closed track
#   STATUS                     completed (sent for review) or draft
#   AAB                        optional: the version's .aab, uploaded only if Google Play never got it
#   WAIT_MINUTES               how long to wait for deploy.yml to upload the bundle (default 25)
#
# Google Play keeps one release per track, so the new one replaces the release the track had, even
# one still in review: Google then reviews the new one instead, as when it is done by hand.
set -euo pipefail

: "${VERSION:?}" "${VERSION_CODE:?}" "${TRACK:?}" "${STATUS:?}"
source "$(dirname "$0")/play-api.sh"

wait_minutes=${WAIT_MINUTES:-25}
poll_seconds=${POLL_SECONDS:-60}
deadline=$(( $(date +%s) + wait_minutes * 60 ))

# 1. Wait until Google Play has the bundle. deploy.yml uploads it a few minutes after the version
# tag appears; uploading it here at the same time would make deploy.yml fail with "version code
# already used", so the AAB is only uploaded once the wait is over.
while true; do
  play_login
  edit=$(call -X POST "$api/edits" | jq -r .id)
  if call "$api/edits/$edit/bundles" | jq -e --arg code "$VERSION_CODE" \
      'any(.bundles[]?; (.versionCode | tostring) == $code)' > /dev/null; then
    echo "Google Play already has $VERSION ($VERSION_CODE): promoting it without uploading."
    found=true; break
  fi
  if [ "$(date +%s)" -ge "$deadline" ]; then found=false; break; fi
  echo "Google Play doesn't have $VERSION ($VERSION_CODE) yet; checking again in ${poll_seconds}s."
  call -X DELETE "$api/edits/$edit" > /dev/null || true
  sleep "$poll_seconds"
done

if [ "$found" != true ]; then
  if [ -z "${AAB:-}" ] || [ ! -f "$AAB" ]; then
    echo "::error::Google Play doesn't have $VERSION ($VERSION_CODE) after ${wait_minutes} minutes, and there is no AAB to upload. Check the Deploy run of v$VERSION."
    exit 1
  fi
  echo "::warning::Google Play didn't get $VERSION from deploy.yml (debug key, or its upload failed): uploading the AAB of the GitHub release."
  uploaded=$(call -X POST -H "Content-Type: application/octet-stream" --data-binary "@$AAB" \
    "$upload/edits/$edit/bundles?uploadType=media" | jq -r .versionCode)
  if [ "$uploaded" != "$VERSION_CODE" ]; then
    echo "::error::The AAB has version code $uploaded, expected $VERSION_CODE."
    exit 1
  fi
fi

# 2. Put it alone on the track and commit. When Play Console can't send the change for review by
# itself (for example after a rejection), Google asks for changesNotSentForReview: the change is
# then saved and waits for "Send for review" in Play Console.
play_set_track "$edit" "$TRACK" "$VERSION" "$VERSION_CODE" "$STATUS"
if ! out=$(curl -sS --fail-with-body -H "Authorization: Bearer $token" -X POST "$api/edits/$edit:commit"); then
  if grep -q changesNotSentForReview <<<"$out"; then
    call -X POST "$api/edits/$edit:commit?changesNotSentForReview=true" > /dev/null
    echo "::warning::Saved, but Google Play needs it sent for review by hand: Play Console → Publishing overview → Send for review."
    echo "review=manual" >> "${GITHUB_OUTPUT:-/dev/null}"
  else
    echo "::error::Google Play API request failed: $out"
    exit 1
  fi
fi
echo "Google Play: $PACKAGE_NAME $VERSION ($VERSION_CODE) is on the '$TRACK' track as $STATUS."
