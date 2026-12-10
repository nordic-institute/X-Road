#!/usr/bin/env bash
# Shell test for set-version.sh and the version format library.
#
# Runs the real script on a temporary copy of the real guarded files and checks file contents, exit codes
# and printed findings. The working tree is never modified.
#
# Usage: ./test-set-version.sh

set -uo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/../../" && pwd)"
source "${ROOT_DIR}/scripts/lib/test-helpers.sh"
source "${ROOT_DIR}/scripts/lib/version-format.sh"

GRADLE_REL="src/gradle.properties"
CHANGELOG_REL="deployment/native-packages/src/xroad/ubuntu/generic/changelog"
STANZA_LINES=7
TARGET="8.1.0-rc1"

FAILURES=0
WORK_DIR="$(mktemp -d)"
trap 'rm -rf "${WORK_DIR}"' EXIT

# Params: directory. Copies the script, the library and the real guarded files into a fresh tree.
make_tree() {
  local tree="$1"
  mkdir -p "${tree}/scripts/release" "${tree}/scripts/lib" "${tree}/src" "${tree}/$(dirname "${CHANGELOG_REL}")"
  cp "${SCRIPT_DIR}/set-version.sh" "${tree}/scripts/release/"
  cp "${ROOT_DIR}/scripts/lib/version-format.sh" "${tree}/scripts/lib/"
  cp "${ROOT_DIR}/${GRADLE_REL}" "${tree}/${GRADLE_REL}"
  cp "${ROOT_DIR}/${CHANGELOG_REL}" "${tree}/${CHANGELOG_REL}"
}

# Params: tree, arguments. Runs from the tree root to show the script finds its files by its own location.
run_script() {
  local tree="$1"
  shift
  (cd "${tree}" && bash scripts/release/set-version.sh "$@")
}

# Params: output. Keeps only the per-copy change lines.
change_lines() {
  grep -F -e "${GRADLE_REL}:" -e "${CHANGELOG_REL}:" <<<"$1" || true
}

same_tree() { diff -r "$1" "$2" >/dev/null 2>&1; }

gradle_without_version() { grep -v '^xroadVersion=' "$1/${GRADLE_REL}"; }

echo "Library forms"
check "8.0.0-rc1 is valid" version_is_valid 8.0.0-rc1
check "8.0.0 is valid" version_is_valid 8.0.0
check "8.0.0-RC1 is rejected" bash -c 'source "$1"; ! version_is_valid 8.0.0-RC1' _ "${ROOT_DIR}/scripts/lib/version-format.sh"
check "8.0.0-rc.1 is rejected" bash -c 'source "$1"; ! version_is_valid 8.0.0-rc.1' _ "${ROOT_DIR}/scripts/lib/version-format.sh"
check "Debian form of a qualifier" test "$(version_debian 8.0.0-rc1)" = "8.0.0~rc1-0"
check "Debian form of a plain version" test "$(version_debian 8.0.0)" = "8.0.0-0"
check "RPM form of a qualifier" test "$(version_rpm 8.0.0-rc1)" = "8.0.0~rc1"
check "RPM form of a plain version" test "$(version_rpm 8.0.0)" = "8.0.0"
check "tag form for SNAPSHOT" test "$(version_image_tag 8.0.0-rc1 SNAPSHOT)" = "8.0.0-rc1-SNAPSHOT"
check "tag form for RELEASE" test "$(version_image_tag 8.0.0-rc1 RELEASE)" = "8.0.0-rc1"

echo "WritesAllCopies"
TREE="${WORK_DIR}/writes"
make_tree "${TREE}"
cp -R "${TREE}" "${WORK_DIR}/writes-orig"
run_script "${TREE}" "${TARGET}" >/dev/null
check "Gradle xroadVersion is set once" test "$(grep -c '^xroadVersion=8.1.0-rc1$' "${TREE}/${GRADLE_REL}")" = "1"
check "other Gradle lines are unchanged" test "$(gradle_without_version "${TREE}")" = "$(gradle_without_version "${WORK_DIR}/writes-orig")"
check "Debian top stanza is added" test "$(head -n 1 "${TREE}/${CHANGELOG_REL}")" = "xroad (8.1.0~rc1-0) stable; urgency=medium"
check "Debian stanza closes with a signature line" bash -c 'sed -n 6p "$1" | grep -q "^ -- NIIS <info@niis.org>  "' _ "${TREE}/${CHANGELOG_REL}"
check "older Debian stanzas are unchanged" bash -c 'diff <(tail -n +$(($1 + 1)) "$2") "$3" >/dev/null' _ "${STANZA_LINES}" "${TREE}/${CHANGELOG_REL}" "${WORK_DIR}/writes-orig/${CHANGELOG_REL}"

echo "Top version already at target"
TREE="${WORK_DIR}/same-top"
make_tree "${TREE}"
TOP_VERSION="$(head -n 1 "${TREE}/${CHANGELOG_REL}" | sed 's/^xroad (\(.*\)-0).*$/\1/;s/~/-/')"
run_script "${TREE}" "${TOP_VERSION}" >/dev/null
check "no Debian stanza is added when the top version equals the target" same_tree "${TREE}/${CHANGELOG_REL}" "${ROOT_DIR}/${CHANGELOG_REL}"

echo "Idempotent"
TREE="${WORK_DIR}/idem"
make_tree "${TREE}"
run_script "${TREE}" "${TARGET}" >/dev/null
cp -R "${TREE}" "${WORK_DIR}/idem-after-first"
SECOND_OUTPUT="$(run_script "${TREE}" "${TARGET}")"
check "second identical run changes nothing" same_tree "${TREE}" "${WORK_DIR}/idem-after-first"
check "second identical run reports no changes" test -z "$(change_lines "${SECOND_OUTPUT}")"

TREE="${WORK_DIR}/dry"
make_tree "${TREE}"
cp -R "${TREE}" "${WORK_DIR}/dry-orig"
DRY_OUTPUT="$(run_script "${TREE}" "${TARGET}" --dry-run)"
check "dry run writes nothing and leaves no backup files" same_tree "${TREE}" "${WORK_DIR}/dry-orig"
REAL_OUTPUT="$(run_script "${TREE}" "${TARGET}")"
check "dry run lists exactly the changes the real run makes" test "$(change_lines "${DRY_OUTPUT}")" = "$(change_lines "${REAL_OUTPUT}")"
check "dry run lists both copies" test "$(change_lines "${DRY_OUTPUT}" | wc -l | tr -d ' ')" = "2"
check "real run leaves no backup files" test "$(cd "${TREE}" && find . -type f | sort)" = "$(cd "${WORK_DIR}/dry-orig" && find . -type f | sort)"

echo "Top stanza detection"
TREE="${WORK_DIR}/body"
make_tree "${TREE}"
awk 'BEGIN { done = 0 } { print } /^  \* Change history/ && NR > 7 && !done { print "xroad (9.9.9-0) stable; urgency=medium"; done = 1 }' \
  "${ROOT_DIR}/${CHANGELOG_REL}" >"${TREE}/${CHANGELOG_REL}"
cp "${TREE}/${CHANGELOG_REL}" "${WORK_DIR}/body-orig"
run_script "${TREE}" 9.9.9 >/dev/null
check "a changelog-shaped line in an older stanza body is not the top stanza" test "$(head -n 1 "${TREE}/${CHANGELOG_REL}")" = "xroad (9.9.9-0) stable; urgency=medium"
check "the stanza is added above the old top stanza" test "$(sed -n "$((STANZA_LINES + 1))p" "${TREE}/${CHANGELOG_REL}")" = "$(head -n 1 "${WORK_DIR}/body-orig")"

echo "CheckFailsOnDrift"
TREE="${WORK_DIR}/check"
make_tree "${TREE}"
run_script "${TREE}" "${TARGET}" >/dev/null
check "check exits 0 on a clean tree" run_script "${TREE}" --check >/dev/null
cp -R "${TREE}" "${WORK_DIR}/check-clean"
sed '1s/.*/xroad (8.0.0~beta1-0) stable; urgency=medium/' "${WORK_DIR}/check-clean/${CHANGELOG_REL}" >"${TREE}/${CHANGELOG_REL}"
CHECK_OUTPUT="$(run_script "${TREE}" --check)"
CHECK_STATUS=$?
check "check exits 1 when the changelog drifts" test "${CHECK_STATUS}" = "1"
check "check names the Debian changelog" grep -qF "${CHANGELOG_REL}:" <<<"${CHECK_OUTPUT}"
check "check does not name Gradle" bash -c '! grep -qF "$1" <<<"$2"' _ "${GRADLE_REL}:" "${CHECK_OUTPUT}"
cp -R "${WORK_DIR}/check-clean/." "${TREE}/"
sed 's/^xroadVersion=.*$/xroadVersion=8.1.0-rc2/' "${WORK_DIR}/check-clean/${GRADLE_REL}" >"${TREE}/${GRADLE_REL}"
CHECK_OUTPUT="$(run_script "${TREE}" --check)"
CHECK_STATUS=$?
check "check exits 1 when Gradle moves away from the changelog" test "${CHECK_STATUS}" = "1"
check "check names the changelog that no longer matches Gradle" grep -qF "${CHANGELOG_REL}:" <<<"${CHECK_OUTPUT}"

echo "WriteFailure"
if [[ "$(id -u)" -eq 0 ]]; then
  echo "  skipped: a read-only file does not stop root"
else
  TREE="${WORK_DIR}/write-failure"
  make_tree "${TREE}"
  chmod 444 "${TREE}/${CHANGELOG_REL}"
  WRITE_OUTPUT="$(run_script "${TREE}" "${TARGET}" 2>&1)"
  WRITE_STATUS=$?
  chmod 644 "${TREE}/${CHANGELOG_REL}"
  check "a failed write exits 2" test "${WRITE_STATUS}" = "2"
  check "a failed write names the file" grep -qF "Cannot write ${TREE}/${CHANGELOG_REL}" <<<"${WRITE_OUTPUT}"
fi

if [[ "${FAILURES}" -ne 0 ]]; then
  echo "${FAILURES} check(s) failed" >&2
  exit 1
fi
echo "All checks passed"
