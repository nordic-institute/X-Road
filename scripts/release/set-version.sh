#!/usr/bin/env bash
# Sets the product version in every file that carries a copy of it, or checks that the copies agree.
#
# Usage: set-version.sh <x.y.z[-qualifier]> --build-type SNAPSHOT|RELEASE [--last-supported x.y.z]
#                       [--release-date] [--dry-run]
#        set-version.sh --check
#
# The Gradle properties xroadVersion and xroadBuildType are the source of truth. Each copy is one row of
# COPIES: the file relative to the core root and the kind of copy. The write mode sets every row to the
# form derived from the given version and build type, the check mode compares every row with the form
# derived from the two Gradle properties. A write run must name the build type, so that a re-run on a
# release branch cannot turn the build back into a SNAPSHOT build. After writing, the script runs the same
# comparison as --check and exits 2 when a copy still differs. Image tags carry -SNAPSHOT only for the
# SNAPSHOT build type. Both modes print one line per copy that differs. --check exits 1 when a copy differs.
#
# The CHANGELOG.md heading and the sidecar files carry only x.y.z, so a qualifier-only bump leaves them alone.
# The last supported version (Debian and RPM build scripts, country profiles) is written only with
# --last-supported. --release-date stamps today's date on the CHANGELOG.md heading and finalises the Debian
# stanza (revision -0 becomes -1); neither flag takes part in --check.

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
CORE_DIR="$(cd "${SCRIPT_DIR}/../.." && pwd)"
export XROAD_HOME="${CORE_DIR}"
source "${CORE_DIR}/scripts/lib/base-script.sh"
source "${CORE_DIR}/scripts/lib/version-format.sh"

COPIES=(
  "src/gradle.properties|gradle"
  "src/gradle.properties|build-type"
  "deployment/native-packages/src/xroad/ubuntu/generic/changelog|debian"
  "deployment/native-packages/src/xroad/ubuntu/generic/changelog|release-debian"
  "CHANGELOG.md|changelog-md"
  "CHANGELOG.md|release-heading"
  "sidecar/docker-build.sh|sidecar-build"
  "sidecar/kubernetes/security-server-sidecar.yaml|sidecar-k8s"
  "deployment/security-server/k8s/charts/security-server/values.yaml|helm-tag"
  "deployment/security-server/k8s/charts/security-server/values.yaml|helm-init-image"
  "deployment/k8s/charts/configuration-proxy/values.yaml|helm-tag"
  "development/docker/security-server/env.template|env-img"
  "development/docker/configuration-proxy/env.template|env-img"
  "scripts/packages/build-deb.sh|last-supported-script"
  "scripts/packages/build-rpm.sh|last-supported-script"
  "src/lib/properties-core/src/main/resources/xroad-config/country-profile/EE.yaml|min-supported"
  "src/lib/properties-core/src/main/resources/xroad-config/country-profile/EE-sidecar.yaml|min-supported"
  "src/lib/properties-core/src/main/resources/xroad-config/country-profile/FI.yaml|min-supported"
)
BUILD_TYPE=""
LAST_SUPPORTED=""
RELEASE_DATE=false
RELEASE_DATE_VALUE="$(date +%Y-%m-%d)"
# Set by apply_copies when a row adds a new top Debian stanza or CHANGELOG.md heading, so that the release
# rows see the state after the write also in a dry run.
PLANNED_DEBIAN_TOP=""
PLANNED_HEADING_SUFFIX=""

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
  echo "Usage: $0 <x.y.z[-qualifier]> --build-type SNAPSHOT|RELEASE [--last-supported x.y.z] [--release-date] [--dry-run]" >&2
  echo "       $0 --check" >&2
  exit 2
}

# Params: kind. Rows of the last-supported and release kinds take part only when their flag is given.
kind_active() {
  case "$1" in
    last-supported-script | min-supported) [[ -n "${LAST_SUPPORTED}" ]] ;;
    release-debian | release-heading) [[ "${RELEASE_DATE}" == "true" ]] ;;
    *) true ;;
  esac
}

# Params: kind, version, current. Uses BUILD_TYPE for the build type and the image tags.
copy_expected() {
  case "$1" in
    gradle) version_gradle "$2" ;;
    build-type) printf '%s\n' "${BUILD_TYPE}" ;;
    debian) version_debian "$2" ;;
    release-debian) printf '%s-1\n' "${3%-*}" ;;
    changelog-md | sidecar-build | sidecar-k8s) version_base "$2" ;;
    release-heading) printf '%s\n' "${RELEASE_DATE_VALUE}" ;;
    helm-tag | helm-init-image | env-img) version_image_tag "$2" "${BUILD_TYPE}" ;;
    last-supported-script | min-supported) printf '%s\n' "${LAST_SUPPORTED}" ;;
  esac
}

# Reads lines and prints the distinct ones as one comma-separated line.
distinct_values() {
  sort -u | paste -s -d, -
}

# Params: kind, file. Prints the copy's current value; a copy with several lines prints each distinct value.
copy_current() {
  case "$1" in
    gradle) read_gradle_property xroadVersion "$2" | sed -n 1p || true ;;
    build-type) read_gradle_property xroadBuildType "$2" | sed -n 1p || true ;;
    debian) head -n 1 "$2" | sed -n 's/^[^ ][^ ]* (\([^)][^)]*\)).*$/\1/p' ;;
    release-debian)
      if [[ -n "${PLANNED_DEBIAN_TOP}" ]]; then printf '%s\n' "${PLANNED_DEBIAN_TOP}"; else copy_current debian "$2"; fi
      ;;
    changelog-md) awk '/^## [0-9]/ { print $2; exit }' "$2" ;;
    release-heading)
      if [[ -n "${PLANNED_HEADING_SUFFIX}" ]]; then
        printf '%s\n' "${PLANNED_HEADING_SUFFIX}"
      else
        awk '/^## [0-9]/ { sub(/^## [^ ]* - /, ""); print; exit }' "$2"
      fi
      ;;
    sidecar-build) sed -n 's/^version="\${1:-\([^}]*\)}"$/\1/p' "$2" ;;
    sidecar-k8s) sed -n 's/^ *image: niis\/xroad8-security-server-sidecar:\(.*\)$/\1/p' "$2" ;;
    last-supported-script) sed -n 's/^LAST_SUPPORTED_VERSION=//p' "$2" | sed -n 1p ;;
    min-supported) sed -n 's/^ *min-supported-client-version: "\(.*\)"$/\1/p' "$2" | distinct_values ;;
    helm-tag) awk "${HELM_TAG_SCAN}"' in_tag { v = $0; sub(/^    tag: /, "", v); sub(/ .*$/, "", v); print v }' "$2" | distinct_values ;;
    helm-init-image) sed -n 's/^ *SERVERCONF_INIT_IMAGE: ".*:\([^:"]*\)"$/\1/p' "$2" | distinct_values ;;
    env-img) sed -n 's/^[A-Z0-9_]*_IMG=.*:\([^:/]*\)$/\1/p' "$2" | distinct_values ;;
  esac
}

# Params: kind, current, expected. The Debian revision is not part of the comparison.
copy_same() {
  case "$1" in
    debian) [[ "${2%-*}" == "${3%-*}" ]] ;;
    release-debian) [[ "${2##*-}" != "0" ]] ;;
    release-heading) [[ "$2" != "UNRELEASED" ]] ;;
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
    release-debian)
      awk -v stamp="$(LC_ALL=C date '+%a, %d %b %Y %H:%M:%S %z')" \
        'NR == 1 { sub(/-0\)/, "-1)") } !signed && /^ -- / { sub(/  .*$/, "  " stamp); signed = 1 } { print }' "$2" >"${TMP_FILE}" || die "Cannot prepare $2"
      ;;
    changelog-md)
      awk -v heading="## $3 - UNRELEASED" '!done && /^## / { print heading; print ""; done = 1 } { print }' "$2" >"${TMP_FILE}" || die "Cannot prepare $2"
      ;;
    release-heading)
      awk -v date="$3" '!done && /^## [0-9]/ { sub(/ - UNRELEASED$/, " - " date); done = 1 } { print }' "$2" >"${TMP_FILE}" || die "Cannot prepare $2"
      ;;
    sidecar-build)
      sed "s/^\(version=\"\${1:-\)[^}]*}\"\$/\1$3}\"/" "$2" >"${TMP_FILE}" || die "Cannot prepare $2"
      ;;
    sidecar-k8s)
      sed "s/^\( *image: niis\/xroad8-security-server-sidecar:\).*\$/\1$3/" "$2" >"${TMP_FILE}" || die "Cannot prepare $2"
      ;;
    last-supported-script)
      sed "s/^LAST_SUPPORTED_VERSION=.*\$/LAST_SUPPORTED_VERSION=$3/" "$2" >"${TMP_FILE}" || die "Cannot prepare $2"
      ;;
    min-supported)
      sed "s/^\( *min-supported-client-version: \)\".*\"\$/\1\"$3\"/" "$2" >"${TMP_FILE}" || die "Cannot prepare $2"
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
  esac
  cat "${TMP_FILE}" >"$2" || die "Cannot write $2"
}

# Params: kind (gradle or build-type). Prints the value of that Gradle property.
read_gradle_value() {
  local file="${CORE_DIR}/src/gradle.properties" kind="$1" current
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
  local target="$1" write="$2" differs=0 row rel kind file current expected label
  for row in "${COPIES[@]}"; do
    rel="${row%%|*}"
    kind="${row##*|}"
    kind_active "${kind}" || continue
    file="${CORE_DIR}/${rel}"
    [[ -f "${file}" ]] || die "File not found: ${file}"
    current="$(copy_current "${kind}" "${file}")"
    [[ -n "${current}" ]] || die "No version found in ${rel}"
    expected="$(copy_expected "${kind}" "${target}" "${current}")"
    if ! copy_same "${kind}" "${current}" "${expected}"; then
      differs=1
      label=""
      [[ "${kind}" == "build-type" ]] && label="xroadBuildType "
      echo "${rel}: ${label}${current} -> ${expected}"
      case "${kind}" in
        debian) PLANNED_DEBIAN_TOP="${expected}" ;;
        changelog-md) PLANNED_HEADING_SUFFIX="UNRELEASED" ;;
      esac
      if [[ "${write}" == "true" ]]; then
        copy_write "${kind}" "${file}" "${expected}"
      fi
    fi
  done
  return "${differs}"
}

# Params: target version. Runs the --check comparison on the written files and exits 2 when a copy differs.
verify_written() {
  local differing
  PLANNED_DEBIAN_TOP=""
  PLANNED_HEADING_SUFFIX=""
  differing="$(apply_copies "$1" false)" || die "A copy still differs after writing:"$'\n'"${differing}"
}

MODE="write"
DRY_RUN=false
VERSION=""
BUILD_TYPE_GIVEN=false
LAST_SUPPORTED_GIVEN=false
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
    --last-supported)
      [[ $# -ge 2 ]] || usage
      LAST_SUPPORTED="$2"
      LAST_SUPPORTED_GIVEN=true
      shift
      ;;
    --release-date) RELEASE_DATE=true ;;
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
  [[ "${LAST_SUPPORTED_GIVEN}" == "false" && "${RELEASE_DATE}" == "false" ]] || usage
  GRADLE_VERSION="$(read_gradle_value gradle)"
  BUILD_TYPE="$(read_gradle_value build-type)"
  if apply_copies "${GRADLE_VERSION}" false; then
    echo "All version copies match xroadVersion ${GRADLE_VERSION} and xroadBuildType ${BUILD_TYPE}"
  else
    exit 1
  fi
  exit 0
fi

[[ -n "${VERSION}" ]] || usage
[[ "${BUILD_TYPE_GIVEN}" == "true" ]] || die "--build-type SNAPSHOT|RELEASE is required for a write run"
build_type_is_valid "${BUILD_TYPE}" || die "Build type must be SNAPSHOT or RELEASE: '${BUILD_TYPE}'"
version_is_valid "${VERSION}" || die "Version must be x.y.z or x.y.z-qualifier with a lowercase qualifier such as rc1: '${VERSION}'"
if [[ "${LAST_SUPPORTED_GIVEN}" == "true" ]]; then
  version_is_plain "${LAST_SUPPORTED}" || die "The last supported version must be x.y.z: '${LAST_SUPPORTED}'"
fi

WRITE=true
[[ "${DRY_RUN}" == "true" ]] && WRITE=false
if apply_copies "${VERSION}" "${WRITE}"; then
  echo "No changes: all copies already match ${VERSION}"
elif [[ "${WRITE}" == "false" ]]; then
  echo "Dry run: nothing written"
else
  verify_written "${VERSION}"
fi
