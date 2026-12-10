#!/usr/bin/env bash
# Sets the product version in every file that carries a copy of it, or checks that the copies agree.
#
# Usage: set-version.sh <x.y.z[-qualifier]> [--dry-run]
#        set-version.sh --check
#
# The Gradle property xroadVersion is the source of truth. Each copy is one row of COPIES: the file
# relative to the core root and the kind of copy. The write mode sets every row to the form derived
# from the given version, the check mode compares every row with the form derived from xroadVersion.
# Both modes print one line per copy that differs. --check exits 1 when a copy differs.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
CORE_DIR="$(cd "${SCRIPT_DIR}/../.." && pwd)"
source "${CORE_DIR}/scripts/lib/version-format.sh"

COPIES=(
  "src/gradle.properties|gradle"
  "deployment/native-packages/src/xroad/ubuntu/generic/changelog|debian"
)

TMP_FILE="$(mktemp)"
trap 'rm -f "${TMP_FILE}"' EXIT

die() {
  echo "Error: $*" >&2
  exit 2
}

usage() {
  echo "Usage: $0 <x.y.z[-qualifier]> [--dry-run]" >&2
  echo "       $0 --check" >&2
  exit 2
}

# Params: kind, version
copy_expected() {
  case "$1" in
    gradle) version_gradle "$2" ;;
    debian) version_debian "$2" ;;
  esac
}

# Params: kind, file
copy_current() {
  case "$1" in
    gradle) sed -n 's/^xroadVersion=//p' "$2" | sed -n 1p ;;
    debian) head -n 1 "$2" | sed -n 's/^[^ ][^ ]* (\([^)][^)]*\)).*$/\1/p' ;;
  esac
}

# Params: kind, current, expected. The Debian revision is not part of the comparison.
copy_same() {
  case "$1" in
    gradle) [[ "$2" == "$3" ]] ;;
    debian) [[ "${2%-*}" == "${3%-*}" ]] ;;
  esac
}

# Params: kind, file, value
copy_write() {
  case "$1" in
    gradle)
      sed "s/^xroadVersion=.*\$/xroadVersion=$3/" "$2" >"${TMP_FILE}" || die "Cannot prepare $2"
      ;;
    debian)
      {
        printf 'xroad (%s) stable; urgency=medium\n\n' "$3"
        printf '  * Change history is found at /usr/share/doc/xroad-\n    common/CHANGELOG.md.gz\n\n'
        printf ' -- NIIS <info@niis.org>  %s\n\n' "$(LC_ALL=C date '+%a, %d %b %Y %H:%M:%S %z')"
        cat "$2"
      } >"${TMP_FILE}" || die "Cannot prepare $2"
      ;;
  esac
  cat "${TMP_FILE}" >"$2" || die "Cannot write $2"
}

# Params: row. Prints the row's file and kind as two lines.
split_row() {
  printf '%s\n%s\n' "${1%%|*}" "${1##*|}"
}

read_gradle_version() {
  local row="${COPIES[0]}" file kind current
  file="${CORE_DIR}/$(split_row "${row}" | sed -n 1p)"
  kind="$(split_row "${row}" | sed -n 2p)"
  [[ -f "${file}" ]] || die "File not found: ${file}"
  current="$(copy_current "${kind}" "${file}")"
  version_is_valid "${current}" || die "xroadVersion in ${file} is missing or not a valid version"
  printf '%s\n' "${current}"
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
for arg in "$@"; do
  case "${arg}" in
    --check) MODE="check" ;;
    --dry-run) DRY_RUN=true ;;
    -*) usage ;;
    *)
      [[ -z "${VERSION}" ]] || usage
      VERSION="${arg}"
      ;;
  esac
done

if [[ "${MODE}" == "check" ]]; then
  [[ -z "${VERSION}" && "${DRY_RUN}" == "false" ]] || usage
  GRADLE_VERSION="$(read_gradle_version)"
  if apply_copies "${GRADLE_VERSION}" false; then
    echo "All version copies match xroadVersion ${GRADLE_VERSION}"
  else
    exit 1
  fi
  exit 0
fi

[[ -n "${VERSION}" ]] || usage
version_is_valid "${VERSION}" || die "Version must be x.y.z or x.y.z-qualifier with a lowercase qualifier such as rc1: '${VERSION}'"

WRITE=true
[[ "${DRY_RUN}" == "true" ]] && WRITE=false
if apply_copies "${VERSION}" "${WRITE}"; then
  echo "No changes: all copies already match ${VERSION}"
elif [[ "${WRITE}" == "false" ]]; then
  echo "Dry run: nothing written"
fi
