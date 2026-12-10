#!/usr/bin/env bash
# Sets the product version in every file that carries a copy of it, or checks that the copies agree.
#
# Usage: set-version.sh <x.y.z[-qualifier]> [--build-type SNAPSHOT|RELEASE] [--dry-run]
#        set-version.sh --check
#
# The Gradle properties xroadVersion and xroadBuildType are the source of truth. Each copy is one row of
# COPIES: the file relative to the core root and the kind of copy. The write mode sets every row to the
# form derived from the given version and build type (default SNAPSHOT), the check mode compares every
# row with the form derived from the two Gradle properties. Image tags carry -SNAPSHOT only for the
# SNAPSHOT build type. Both modes print one line per copy that differs. --check exits 1 when a copy differs.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
CORE_DIR="$(cd "${SCRIPT_DIR}/../.." && pwd)"
source "${CORE_DIR}/scripts/lib/version-format.sh"

COPIES=(
  "src/gradle.properties|gradle"
  "src/gradle.properties|build-type"
  "deployment/native-packages/src/xroad/ubuntu/generic/changelog|debian"
  "deployment/security-server/k8s/charts/security-server/values.yaml|helm-tag"
  "deployment/security-server/k8s/charts/security-server/values.yaml|helm-init-image"
  "deployment/k8s/charts/configuration-proxy/values.yaml|helm-tag"
  "development/docker/security-server/env.template|env-img"
  "development/docker/security-server/env.template|env-comment"
)
BUILD_TYPE="SNAPSHOT"

# Awk rules that set in_tag on the tag key of the image block directly under the top-level global key.
HELM_TAG_SCAN='
  /^[^ #]/ { in_global = ($0 ~ /^global:/); in_image = 0 }
  in_global && /^  [^ #]/ { in_image = ($0 ~ /^  image:/) }
  { in_tag = in_global && in_image && ($0 ~ /^    tag: /) }'

TMP_FILE="$(mktemp)"
trap 'rm -f "${TMP_FILE}"' EXIT

die() {
  echo "Error: $*" >&2
  exit 2
}

usage() {
  echo "Usage: $0 <x.y.z[-qualifier]> [--build-type SNAPSHOT|RELEASE] [--dry-run]" >&2
  echo "       $0 --check" >&2
  exit 2
}

# Params: kind, version. Uses BUILD_TYPE for the build type and the image tags.
copy_expected() {
  case "$1" in
    gradle) version_gradle "$2" ;;
    build-type) printf '%s\n' "${BUILD_TYPE}" ;;
    debian) version_debian "$2" ;;
    helm-tag | helm-init-image | env-img) version_image_tag "$2" "${BUILD_TYPE}" ;;
    env-comment) version_image_tag "$2" SNAPSHOT ;;
  esac
}

# Reads lines and prints the distinct ones as one comma-separated line.
distinct_values() {
  sort -u | paste -s -d, -
}

# Params: kind, file. Prints the copy's current value; a copy with several lines prints each distinct value.
copy_current() {
  case "$1" in
    gradle) sed -n 's/^xroadVersion=//p' "$2" | sed -n 1p ;;
    build-type) sed -n 's/^xroadBuildType=//p' "$2" | sed -n 1p ;;
    debian) head -n 1 "$2" | sed -n 's/^[^ ][^ ]* (\([^)][^)]*\)).*$/\1/p' ;;
    helm-tag) awk "${HELM_TAG_SCAN}"' in_tag { v = $0; sub(/^    tag: /, "", v); sub(/ .*$/, "", v); print v }' "$2" | distinct_values ;;
    helm-init-image) sed -n 's/^ *SERVERCONF_INIT_IMAGE: ".*:\([^:"]*\)"$/\1/p' "$2" | distinct_values ;;
    env-img) sed -n 's/^[A-Z0-9_]*_IMG=.*:\([^:/]*\)$/\1/p' "$2" | distinct_values ;;
    env-comment) sed -n 's/^#   xroadVersion + .*(e\.g\. \([^ ]*\) for a SNAPSHOT build)$/\1/p' "$2" | distinct_values ;;
  esac
}

# Params: kind, current, expected. The Debian revision is not part of the comparison.
copy_same() {
  case "$1" in
    debian) [[ "${2%-*}" == "${3%-*}" ]] ;;
    *) [[ "$2" == "$3" ]] ;;
  esac
}

# Params: kind, file, value
copy_write() {
  case "$1" in
    gradle)
      sed "s/^xroadVersion=.*\$/xroadVersion=$3/" "$2" >"${TMP_FILE}" || die "Cannot prepare $2"
      ;;
    build-type)
      sed "s/^xroadBuildType=.*\$/xroadBuildType=$3/" "$2" >"${TMP_FILE}" || die "Cannot prepare $2"
      ;;
    debian)
      {
        printf 'xroad (%s) stable; urgency=medium\n\n' "$3"
        printf '  * Change history is found at /usr/share/doc/xroad-\n    common/CHANGELOG.md.gz\n\n'
        printf ' -- NIIS <info@niis.org>  %s\n\n' "$(LC_ALL=C date '+%a, %d %b %Y %H:%M:%S %z')"
        cat "$2"
      } >"${TMP_FILE}" || die "Cannot prepare $2"
      ;;
    helm-tag)
      awk -v value="$3" "${HELM_TAG_SCAN}"' in_tag { sub(/^    tag: [^ ]*/, "    tag: " value) } { print }' "$2" >"${TMP_FILE}" || die "Cannot prepare $2"
      ;;
    helm-init-image)
      sed "s/^\( *SERVERCONF_INIT_IMAGE: \".*:\)[^:\"]*\"\$/\1$3\"/" "$2" >"${TMP_FILE}" || die "Cannot prepare $2"
      ;;
    env-img)
      sed "s/^\([A-Z0-9_]*_IMG=.*:\)[^:\/]*\$/\1$3/" "$2" >"${TMP_FILE}" || die "Cannot prepare $2"
      ;;
    env-comment)
      sed "s/^\(#   xroadVersion + .*(e\.g\. \)[^ ]*\( for a SNAPSHOT build)\)\$/\1$3\2/" "$2" >"${TMP_FILE}" || die "Cannot prepare $2"
      ;;
  esac
  cat "${TMP_FILE}" >"$2" || die "Cannot write $2"
}

# Params: row. Prints the row's file and kind as two lines.
split_row() {
  printf '%s\n%s\n' "${1%%|*}" "${1##*|}"
}

# Params: kind. Prints the Gradle value of a source-of-truth row (the first row of that kind).
read_gradle_value() {
  local row file kind current
  for row in "${COPIES[@]}"; do
    kind="$(split_row "${row}" | sed -n 2p)"
    [[ "${kind}" == "$1" ]] && break
  done
  file="${CORE_DIR}/$(split_row "${row}" | sed -n 1p)"
  [[ -f "${file}" ]] || die "File not found: ${file}"
  current="$(copy_current "${kind}" "${file}")"
  case "${kind}" in
    gradle) version_is_valid "${current}" || die "xroadVersion in ${file} is missing or not a valid version" ;;
    build-type) build_type_is_valid "${current}" || die "xroadBuildType in ${file} is missing or not SNAPSHOT or RELEASE" ;;
  esac
  printf '%s\n' "${current}"
}

build_type_is_valid() {
  [[ "${1:-}" == "SNAPSHOT" || "${1:-}" == "RELEASE" ]]
}

# Params: target version, write (true or false). Returns 1 when a copy differs from its expected form.
apply_copies() {
  local target="$1" write="$2" differs=0 row rel kind file current expected
  for row in "${COPIES[@]}"; do
    rel="$(split_row "${row}" | sed -n 1p)"
    kind="$(split_row "${row}" | sed -n 2p)"
    file="${CORE_DIR}/${rel}"
    [[ -f "${file}" ]] || die "File not found: ${file}"
    current="$(copy_current "${kind}" "${file}")"
    [[ -n "${current}" ]] || die "No version found in ${rel}"
    expected="$(copy_expected "${kind}" "${target}")"
    if ! copy_same "${kind}" "${current}" "${expected}"; then
      differs=1
      echo "${rel}: ${current} -> ${expected}"
      if [[ "${write}" == "true" ]]; then
        copy_write "${kind}" "${file}" "${expected}"
      fi
    fi
  done
  return "${differs}"
}

MODE="write"
DRY_RUN=false
VERSION=""
BUILD_TYPE_GIVEN=false
while [[ $# -gt 0 ]]; do
  case "$1" in
    --check) MODE="check" ;;
    --dry-run) DRY_RUN=true ;;
    --build-type)
      [[ $# -ge 2 ]] || usage
      BUILD_TYPE="$2"
      BUILD_TYPE_GIVEN=true
      shift
      ;;
    -*) usage ;;
    *)
      [[ -z "${VERSION}" ]] || usage
      VERSION="$1"
      ;;
  esac
  shift
done

if [[ "${MODE}" == "check" ]]; then
  [[ -z "${VERSION}" && "${DRY_RUN}" == "false" && "${BUILD_TYPE_GIVEN}" == "false" ]] || usage
  GRADLE_VERSION="$(read_gradle_value gradle)"
  BUILD_TYPE="$(read_gradle_value build-type)"
  if apply_copies "${GRADLE_VERSION}" false; then
    echo "All version copies match xroadVersion ${GRADLE_VERSION} and xroadBuildType ${BUILD_TYPE}"
  else
    exit 1
  fi
  exit 0
fi

build_type_is_valid "${BUILD_TYPE}" || die "Build type must be SNAPSHOT or RELEASE: '${BUILD_TYPE}'"
[[ -n "${VERSION}" ]] || usage
version_is_valid "${VERSION}" || die "Version must be x.y.z or x.y.z-qualifier with a lowercase qualifier such as rc1: '${VERSION}'"

WRITE=true
[[ "${DRY_RUN}" == "true" ]] && WRITE=false
if apply_copies "${VERSION}" "${WRITE}"; then
  echo "No changes: all copies already match ${VERSION}"
elif [[ "${WRITE}" == "false" ]]; then
  echo "Dry run: nothing written"
fi
