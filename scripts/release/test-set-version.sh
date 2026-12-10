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
SS_VALUES_REL="deployment/security-server/k8s/charts/security-server/values.yaml"
CP_VALUES_REL="deployment/k8s/charts/configuration-proxy/values.yaml"
ENV_REL="development/docker/security-server/env.template"
CP_ENV_REL="development/docker/configuration-proxy/env.template"
CHANGELOG_MD_REL="CHANGELOG.md"
SIDECAR_BUILD_REL="sidecar/docker-build.sh"
SIDECAR_K8S_REL="sidecar/kubernetes/security-server-sidecar.yaml"
BASE_RELS=("${CHANGELOG_MD_REL}" "${SIDECAR_BUILD_REL}" "${SIDECAR_K8S_REL}")
DEB_BUILD_REL="scripts/packages/build-deb.sh"
RPM_BUILD_REL="scripts/packages/build-rpm.sh"
PROFILE_DIR_REL="src/lib/properties-core/src/main/resources/xroad-config/country-profile"
SCRIPT_LAST_RELS=("${DEB_BUILD_REL}" "${RPM_BUILD_REL}")
PROFILE_RELS=("${PROFILE_DIR_REL}/EE.yaml" "${PROFILE_DIR_REL}/EE-sidecar.yaml" "${PROFILE_DIR_REL}/FI.yaml")
LAST_RELS=("${SCRIPT_LAST_RELS[@]}" "${PROFILE_RELS[@]}")
GUARDED_RELS=("${GRADLE_REL}" "${CHANGELOG_REL}" "${SS_VALUES_REL}" "${CP_VALUES_REL}" "${ENV_REL}" "${CP_ENV_REL}" "${BASE_RELS[@]}" "${LAST_RELS[@]}")
STANZA_LINES=7
TARGET="8.1.0-rc1"
INIT_IMAGE_PREFIX='      SERVERCONF_INIT_IMAGE: "artifactory.niis.org/xroad8-snapshot-image/ss-db-init:'

FAILURES=0
WORK_DIR="$(mktemp -d)"
trap 'rm -rf "${WORK_DIR}"' EXIT

# Params: directory. Copies the script, the library and the real guarded files into a fresh tree.
make_tree() {
  local tree="$1" rel
  mkdir -p "${tree}/scripts/release" "${tree}/scripts/lib"
  cp "${ROOT_DIR}/scripts/lib/base-script.sh" "${tree}/scripts/lib/"
  cp "${SCRIPT_DIR}/set-version.sh" "${tree}/scripts/release/"
  cp "${ROOT_DIR}/scripts/lib/version-format.sh" "${tree}/scripts/lib/"
  for rel in "${GUARDED_RELS[@]}"; do
    mkdir -p "${tree}/$(dirname "${rel}")"
    cp "${ROOT_DIR}/${rel}" "${tree}/${rel}"
  done
}

# Params: tree, arguments. Runs from the tree root to show the script finds its files by its own location.
run_script() {
  local tree="$1"
  shift
  (cd "${tree}" && bash scripts/release/set-version.sh "$@")
}

# Params: output. Keeps only the per-copy change lines.
change_lines() {
  local rel
  for rel in "${GUARDED_RELS[@]}"; do
    grep -F -e "${rel}:" <<<"$1" || true
  done
}

same_tree() { diff -r "$1" "$2" >/dev/null 2>&1; }

gradle_without_version() { grep -v -e '^xroadVersion=' -e '^xroadBuildType=' "$1/${GRADLE_REL}"; }

# Params: file. Masks the guarded values so two files compare equal when only those values differ.
masked() {
  sed -e '/^xroadVersion=/d' -e '/^xroadBuildType=/d' \
    -e 's/^\(    tag: \).*$/\1MASK/' \
    -e 's/^\( *SERVERCONF_INIT_IMAGE: ".*:\)[^:"]*"$/\1MASK"/' \
    -e 's/^\([A-Z0-9_]*_IMG=.*:\)[^:\/]*$/\1MASK/' "$1"
}

# Params: tree, original tree, version, build type. Every guarded copy has its own form and nothing else changed.
tree_has_version() {
  local tree="$1" orig="$2" version="$3" build_type="$4" tag="$3" rel images
  [[ "${build_type}" == "SNAPSHOT" ]] && tag="${3}-SNAPSHOT"
  grep -qx "xroadVersion=${version}" "${tree}/${GRADLE_REL}" || return 1
  grep -qx "xroadBuildType=${build_type}" "${tree}/${GRADLE_REL}" || return 1
  [[ "$(grep -c '^xroadVersion=' "${tree}/${GRADLE_REL}")" == "1" ]] || return 1
  [[ "$(grep -c '^xroadBuildType=' "${tree}/${GRADLE_REL}")" == "1" ]] || return 1
  [[ "$(grep -c '^    tag: ' "${tree}/${SS_VALUES_REL}")" == "1" ]] && grep -qx "    tag: ${tag}" "${tree}/${SS_VALUES_REL}" || return 1
  grep -qxF "${INIT_IMAGE_PREFIX}${tag}\"" "${tree}/${SS_VALUES_REL}" || return 1
  [[ "$(grep -c '^    tag: ' "${tree}/${CP_VALUES_REL}")" == "1" ]] && grep -qx "    tag: ${tag}" "${tree}/${CP_VALUES_REL}" || return 1
  for rel in "${ENV_REL}" "${CP_ENV_REL}"; do
    images="$(grep -c '^[A-Z0-9_]*_IMG=' "${tree}/${rel}")"
    [[ "${images}" -gt 0 && "$(grep -c "^[A-Z0-9_]*_IMG=.*:${tag}\$" "${tree}/${rel}")" == "${images}" ]] || return 1
  done
  for rel in "${SS_VALUES_REL}" "${CP_VALUES_REL}" "${ENV_REL}" "${CP_ENV_REL}" "${GRADLE_REL}"; do
    [[ "$(masked "${tree}/${rel}")" == "$(masked "${orig}/${rel}")" ]] || return 1
  done
  [[ "$(wc -l <"${tree}/${GRADLE_REL}")" == "$(wc -l <"${orig}/${GRADLE_REL}")" ]] || return 1
}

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
run_script "${TREE}" "${TARGET}" --build-type SNAPSHOT >/dev/null
check "SNAPSHOT bump writes every copy in its own form" tree_has_version "${TREE}" "${WORK_DIR}/writes-orig" "${TARGET}" SNAPSHOT
check "other Gradle lines are unchanged" test "$(gradle_without_version "${TREE}")" = "$(gradle_without_version "${WORK_DIR}/writes-orig")"
check "Debian top stanza is added" test "$(head -n 1 "${TREE}/${CHANGELOG_REL}")" = "xroad (8.1.0~rc1-0) stable; urgency=medium"
check "Debian stanza closes with a signature line" bash -c 'sed -n 6p "$1" | grep -q "^ -- NIIS <info@niis.org>  "' _ "${TREE}/${CHANGELOG_REL}"
check "older Debian stanzas are unchanged" bash -c 'diff <(tail -n +$(($1 + 1)) "$2") "$3" >/dev/null' _ "${STANZA_LINES}" "${TREE}/${CHANGELOG_REL}" "${WORK_DIR}/writes-orig/${CHANGELOG_REL}"

echo "RELEASE bump and cross-mode"
TREE="${WORK_DIR}/release"
make_tree "${TREE}"
run_script "${TREE}" "${TARGET}" --build-type RELEASE >/dev/null
check "RELEASE bump writes bare tags and RELEASE build type" tree_has_version "${TREE}" "${WORK_DIR}/writes-orig" "${TARGET}" RELEASE
run_script "${TREE}" "${TARGET}" --build-type SNAPSHOT >/dev/null
check "back to SNAPSHOT with the same version restores -SNAPSHOT tags" tree_has_version "${TREE}" "${WORK_DIR}/writes-orig" "${TARGET}" SNAPSHOT
run_script "${TREE}" "${TARGET}" --build-type RELEASE >/dev/null
check "RELEASE again ends with bare tags" tree_has_version "${TREE}" "${WORK_DIR}/writes-orig" "${TARGET}" RELEASE
cp -R "${TREE}" "${WORK_DIR}/no-build-type-orig"
NO_TYPE_OUTPUT="$(run_script "${TREE}" "${TARGET}" 2>&1)"
NO_TYPE_STATUS=$?
check "a write run without --build-type exits 2" test "${NO_TYPE_STATUS}" = "2"
check "a write run without --build-type names the flag" grep -qF -e "--build-type" <<<"${NO_TYPE_OUTPUT}"
check "a write run without --build-type changes nothing" same_tree "${TREE}" "${WORK_DIR}/no-build-type-orig"
NO_TYPE_DRY_OUTPUT="$(run_script "${TREE}" "${TARGET}" --dry-run 2>&1)"
NO_TYPE_DRY_STATUS=$?
check "a dry run of a write without --build-type exits 2" test "${NO_TYPE_DRY_STATUS}" = "2"
check "a dry run of a write without --build-type names the flag" grep -qF -e "--build-type" <<<"${NO_TYPE_DRY_OUTPUT}"
TREE="${WORK_DIR}/bad-build-type"
make_tree "${TREE}"
cp -R "${TREE}" "${WORK_DIR}/bad-build-type-orig"
run_script "${TREE}" "${TARGET}" --build-type DEBUG >/dev/null 2>&1
BAD_STATUS=$?
check "an unknown build type exits non-zero" test "${BAD_STATUS}" != "0"
check "an unknown build type changes nothing" same_tree "${TREE}" "${WORK_DIR}/bad-build-type-orig"

echo "Look-alike lines"
TREE="${WORK_DIR}/lookalike"
make_tree "${TREE}"
LOOKALIKES_YAML=('other:' '  tag: 8.0.0-beta2' '      tag: 8.0.0-beta2' '      OTHER_IMAGE: "artifactory.niis.org/xroad8-snapshot-image/ss-proxy:8.0.0-beta2"'
  'pgImage:' '  image:' '    tag: 18-alpine')
GLOBAL_LOOKALIKES_YAML=('  pgImage:' '    tag: 18-alpine')
LOOKALIKES_ENV=('NOT_AN_IMAGE=localhost:5555/other:8.0.0-beta2' '# OLD_IMG=localhost:5555/ss-proxy:8.0.0-beta2' 'SIDECAR_IMAGE=localhost:5555/sidecar:8.0.0')
for rel in "${SS_VALUES_REL}" "${CP_VALUES_REL}"; do
  printf '%s\n' "${LOOKALIKES_YAML[@]}" >>"${TREE}/${rel}"
  awk -v first="${GLOBAL_LOOKALIKES_YAML[0]}" -v second="${GLOBAL_LOOKALIKES_YAML[1]}" \
    '{ print } /^global:/ { print first; print second }' "${TREE}/${rel}" >"${WORK_DIR}/global-lookalike.yaml"
  cp "${WORK_DIR}/global-lookalike.yaml" "${TREE}/${rel}"
done
printf '%s\n' "${LOOKALIKES_ENV[@]}" >>"${TREE}/${ENV_REL}"
run_script "${TREE}" "${TARGET}" --build-type SNAPSHOT >/dev/null
lookalikes_unchanged() {
  local line
  for line in "${LOOKALIKES_YAML[@]}" "${GLOBAL_LOOKALIKES_YAML[@]}"; do
    grep -qxF -- "${line}" "${TREE}/${SS_VALUES_REL}" && grep -qxF -- "${line}" "${TREE}/${CP_VALUES_REL}" || return 1
  done
  for line in "${LOOKALIKES_ENV[@]}"; do
    grep -qxF -- "${line}" "${TREE}/${ENV_REL}" || return 1
  done
}
check "look-alike tag lines outside the anchored keys stay unchanged" lookalikes_unchanged
check "the tree with look-alike lines passes --check" run_script "${TREE}" --check >/dev/null

echo "Top version already at target"
TREE="${WORK_DIR}/same-top"
make_tree "${TREE}"
TOP_VERSION="$(head -n 1 "${TREE}/${CHANGELOG_REL}" | sed 's/^xroad (\(.*\)-0).*$/\1/;s/~/-/')"
run_script "${TREE}" "${TOP_VERSION}" --build-type SNAPSHOT >/dev/null
check "no Debian stanza is added when the top version equals the target" same_tree "${TREE}/${CHANGELOG_REL}" "${ROOT_DIR}/${CHANGELOG_REL}"

echo "Idempotent"
TREE="${WORK_DIR}/idem"
make_tree "${TREE}"
run_script "${TREE}" "${TARGET}" --build-type SNAPSHOT >/dev/null
cp -R "${TREE}" "${WORK_DIR}/idem-after-first"
SECOND_OUTPUT="$(run_script "${TREE}" "${TARGET}" --build-type SNAPSHOT)"
check "second identical run changes nothing" same_tree "${TREE}" "${WORK_DIR}/idem-after-first"
check "second identical run reports no changes" test -z "$(change_lines "${SECOND_OUTPUT}")"

TREE="${WORK_DIR}/dry"
make_tree "${TREE}"
cp -R "${TREE}" "${WORK_DIR}/dry-orig"
DRY_OUTPUT="$(run_script "${TREE}" "${TARGET}" --build-type RELEASE --dry-run)"
check "dry run writes nothing and leaves no backup files" same_tree "${TREE}" "${WORK_DIR}/dry-orig"
REAL_OUTPUT="$(run_script "${TREE}" "${TARGET}" --build-type RELEASE)"
check "dry run lists exactly the changes the real run makes" test "$(change_lines "${DRY_OUTPUT}")" = "$(change_lines "${REAL_OUTPUT}")"
check "dry run lists every version-derived copy" test "$(change_lines "${DRY_OUTPUT}" | wc -l | tr -d ' ')" = "11"
check "the build type change line names xroadBuildType" grep -qF -e "${GRADLE_REL}: xroadBuildType " <<<"${DRY_OUTPUT}"
check "RELEASE run twice changes nothing" bash -c 'cp -R "$1" "$2" && (cd "$1" && bash scripts/release/set-version.sh "$3" --build-type RELEASE >/dev/null) && diff -r "$1" "$2" >/dev/null' _ "${TREE}" "${WORK_DIR}/dry-again" "${TARGET}"
check "real run leaves no backup files" test "$(cd "${TREE}" && find . -type f | sort)" = "$(cd "${WORK_DIR}/dry-orig" && find . -type f | sort)"

echo "Top stanza detection"
TREE="${WORK_DIR}/body"
make_tree "${TREE}"
awk 'BEGIN { done = 0 } { print } /^  \* Change history/ && NR > 7 && !done { print "xroad (9.9.9-0) stable; urgency=medium"; done = 1 }' \
  "${ROOT_DIR}/${CHANGELOG_REL}" >"${TREE}/${CHANGELOG_REL}"
cp "${TREE}/${CHANGELOG_REL}" "${WORK_DIR}/body-orig"
run_script "${TREE}" 9.9.9 --build-type SNAPSHOT >/dev/null
check "a changelog-shaped line in an older stanza body is not the top stanza" test "$(head -n 1 "${TREE}/${CHANGELOG_REL}")" = "xroad (9.9.9-0) stable; urgency=medium"
check "the stanza is added above the old top stanza" test "$(sed -n "$((STANZA_LINES + 1))p" "${TREE}/${CHANGELOG_REL}")" = "$(head -n 1 "${WORK_DIR}/body-orig")"

# Params: tree, original tree, relative paths. True when every listed file is byte-identical.
files_identical() {
  local tree="$1" orig="$2" rel
  shift 2
  for rel in "$@"; do
    cmp -s "${tree}/${rel}" "${orig}/${rel}" || return 1
  done
}

# Params: tree, original tree, relative path. True when the files differ only in lines matching the pattern.
only_lines_differ() {
  diff <(grep -v -e "$4" "$1/$3") <(grep -v -e "$4" "$2/$3") >/dev/null
}

echo "QualifierOnlyBump"
TREE="${WORK_DIR}/qualifier"
make_tree "${TREE}"
cp -R "${TREE}" "${WORK_DIR}/qualifier-orig"
run_script "${TREE}" 8.0.0-rc1 --build-type SNAPSHOT >/dev/null
check "a qualifier-only bump leaves CHANGELOG.md and the sidecar files byte-identical" files_identical "${TREE}" "${WORK_DIR}/qualifier-orig" "${BASE_RELS[@]}"
check "a qualifier-only bump still writes the Gradle version" grep -qx "xroadVersion=8.0.0-rc1" "${TREE}/${GRADLE_REL}"
run_script "${TREE}" 8.0.1 --build-type SNAPSHOT >/dev/null
check "a base version change adds the CHANGELOG.md heading on top" test "$(sed -n 3p "${TREE}/${CHANGELOG_MD_REL}")" = "## 8.0.1 - UNRELEASED"
check "the CHANGELOG.md heading is followed by a blank line and the previous heading" test "$(sed -n '4p;5p' "${TREE}/${CHANGELOG_MD_REL}" | tr '\n' '|')" = "|## 8.0.0 - UNRELEASED|"
check "the CHANGELOG.md body is unchanged" test "$(sed '3,4d' "${TREE}/${CHANGELOG_MD_REL}")" = "$(cat "${WORK_DIR}/qualifier-orig/${CHANGELOG_MD_REL}")"
check "a base version change writes the sidecar build script default" grep -qxF 'version="${1:-8.0.1}"' "${TREE}/${SIDECAR_BUILD_REL}"
check "a base version change writes the sidecar manifest tag" grep -qxF "        image: niis/xroad-security-server-sidecar:8.0.1" "${TREE}/${SIDECAR_K8S_REL}"
check "the sidecar build script changes only its version line" only_lines_differ "${TREE}" "${WORK_DIR}/qualifier-orig" "${SIDECAR_BUILD_REL}" '^version='
check "the sidecar manifest changes only its image line" only_lines_differ "${TREE}" "${WORK_DIR}/qualifier-orig" "${SIDECAR_K8S_REL}" 'xroad-security-server-sidecar:'
check "after a base version change --check passes" run_script "${TREE}" --check >/dev/null

echo "RejectsBadInput"
make_tree "${WORK_DIR}/bad-orig"
reject_case() {
  local description="$1" status
  shift
  rm -rf "${WORK_DIR}/bad"
  cp -R "${WORK_DIR}/bad-orig" "${WORK_DIR}/bad"
  run_script "${WORK_DIR}/bad" "$@" >/dev/null 2>&1
  status=$?
  check "${description} exits non-zero" test "${status}" != "0"
  check "${description} changes nothing" same_tree "${WORK_DIR}/bad" "${WORK_DIR}/bad-orig"
}
reject_case "version 8.0" 8.0 --build-type SNAPSHOT
reject_case "version 8.0.0-RC1" 8.0.0-RC1 --build-type SNAPSHOT
reject_case "version 8.0.0-rc.1" 8.0.0-rc.1 --build-type SNAPSHOT
reject_case "an empty version" "" --build-type SNAPSHOT
reject_case "last supported 7.8" "${TARGET}" --build-type SNAPSHOT --last-supported 7.8
reject_case "last supported 7.8.3-rc1" "${TARGET}" --build-type SNAPSHOT --last-supported 7.8.3-rc1
reject_case "an empty last supported" "${TARGET}" --build-type SNAPSHOT --last-supported ""
reject_case "a missing last supported value" "${TARGET}" --build-type SNAPSHOT --last-supported
reject_case "--check with --last-supported" --check --last-supported 7.8.3
reject_case "--check with --release-date" --check --release-date

echo "LastSupportedOnlyByFlag"
TREE="${WORK_DIR}/last"
make_tree "${TREE}"
cp -R "${TREE}" "${WORK_DIR}/last-orig"
run_script "${TREE}" "${TARGET}" --build-type SNAPSHOT >/dev/null
check "without --last-supported the five last-supported files stay unchanged" files_identical "${TREE}" "${WORK_DIR}/last-orig" "${LAST_RELS[@]}"
cp -R "${TREE}" "${WORK_DIR}/last-before-dry"
LAST_DRY_OUTPUT="$(run_script "${TREE}" "${TARGET}" --build-type SNAPSHOT --last-supported 7.8.3 --dry-run)"
check "dry run with --last-supported writes nothing" same_tree "${TREE}" "${WORK_DIR}/last-before-dry"
LAST_OUTPUT="$(run_script "${TREE}" "${TARGET}" --build-type SNAPSHOT --last-supported 7.8.3)"
check "dry run lists exactly the last-supported changes the real run makes" test "$(change_lines "${LAST_DRY_OUTPUT}")" = "$(change_lines "${LAST_OUTPUT}")"
check "--last-supported changes exactly the five targets" test "$(change_lines "${LAST_OUTPUT}" | wc -l | tr -d ' ')" = "5"
for rel in "${SCRIPT_LAST_RELS[@]}"; do
  check "${rel} holds the last supported version" grep -qx "LAST_SUPPORTED_VERSION=7.8.3" "${TREE}/${rel}"
  check "${rel} changes only its last supported line" only_lines_differ "${TREE}" "${WORK_DIR}/last-orig" "${rel}" '^LAST_SUPPORTED_VERSION='
done
for rel in "${PROFILE_RELS[@]}"; do
  check "${rel} holds the last supported version" grep -qx '      min-supported-client-version: "7.8.3"' "${TREE}/${rel}"
  check "${rel} changes only its minimum client version line" only_lines_differ "${TREE}" "${WORK_DIR}/last-orig" "${rel}" 'min-supported-client-version:'
done
cp -R "${TREE}" "${WORK_DIR}/last-after-first"
run_script "${TREE}" "${TARGET}" --build-type SNAPSHOT --last-supported 7.8.3 >/dev/null
check "a second --last-supported run changes nothing" same_tree "${TREE}" "${WORK_DIR}/last-after-first"
run_script "${TREE}" "${TARGET}" --build-type SNAPSHOT >/dev/null
check "a later run without the flag keeps the value set before" same_tree "${TREE}" "${WORK_DIR}/last-after-first"
check "the tree with a changed last supported version passes --check" run_script "${TREE}" --check >/dev/null

echo "CheckFailsOnDrift"
TREE="${WORK_DIR}/check"
make_tree "${TREE}"
run_script "${TREE}" "${TARGET}" --build-type SNAPSHOT >/dev/null
check "check exits 0 on a clean tree" run_script "${TREE}" --check >/dev/null
cp -R "${TREE}" "${WORK_DIR}/check-clean"
check "check rejects a build type argument" bash -c '! (cd "$1" && bash scripts/release/set-version.sh --check --build-type RELEASE >/dev/null 2>&1)' _ "${TREE}"

# Params: description, file, sed expression, expected named files. Mutates one copy of a clean tree and
# expects --check to exit 1, name every expected file and name no other guarded file.
drift_case() {
  local description="$1" rel="$2" expression="$3" output status named other
  shift 3
  rm -rf "${TREE}"
  cp -R "${WORK_DIR}/check-clean" "${TREE}"
  sed "${expression}" "${WORK_DIR}/check-clean/${rel}" >"${TREE}/${rel}"
  if same_tree "${TREE}" "${WORK_DIR}/check-clean"; then
    fail "${description}: the mutation changed nothing"
    return
  fi
  output="$(run_script "${TREE}" --check)"
  status=$?
  check "${description}: check exits 1" test "${status}" = "1"
  for named in "$@"; do
    check "${description}: check names ${named}" grep -qF "${named}:" <<<"${output}"
  done
  for other in "${GUARDED_RELS[@]}"; do
    case " $* " in
      *" ${other} "*) ;;
      *) check "${description}: check does not name ${other}" bash -c '! grep -qF "$1" <<<"$2"' _ "${other}:" "${output}" ;;
    esac
  done
}

drift_case "Debian changelog" "${CHANGELOG_REL}" '1s/.*/xroad (8.0.0~beta1-0) stable; urgency=medium/' "${CHANGELOG_REL}"
drift_case "security-server chart tag" "${SS_VALUES_REL}" 's/^\(    tag: \).*$/\10.0.1/' "${SS_VALUES_REL}"
drift_case "security-server database-init image" "${SS_VALUES_REL}" '/SERVERCONF_INIT_IMAGE/s/:[^:"]*"$/:0.0.1"/' "${SS_VALUES_REL}"
drift_case "configuration-proxy chart tag" "${CP_VALUES_REL}" 's/^\(    tag: \).*$/\10.0.1/' "${CP_VALUES_REL}"
drift_case "env.template image tag" "${ENV_REL}" '/^PROXY_IMG=/s/:[^:\/]*$/:0.0.1/' "${ENV_REL}"
drift_case "configuration-proxy env.template image tag" "${CP_ENV_REL}" '/^NGINX_CP_IMG=/s/:[^:\/]*$/:0.0.1/' "${CP_ENV_REL}"
drift_case "CHANGELOG.md heading" "${CHANGELOG_MD_REL}" 's/^## 8\.1\.0 - UNRELEASED$/## 8.0.9 - UNRELEASED/' "${CHANGELOG_MD_REL}"
drift_case "sidecar build script default" "${SIDECAR_BUILD_REL}" 's/^\(version="\${1:-\)[^}]*/\10.0.1/' "${SIDECAR_BUILD_REL}"
drift_case "sidecar manifest tag" "${SIDECAR_K8S_REL}" 's/\(xroad-security-server-sidecar:\).*$/\10.0.1/' "${SIDECAR_K8S_REL}"
drift_case "Gradle version" "${GRADLE_REL}" 's/^xroadVersion=.*$/xroadVersion=8.1.0-rc2/' "${CHANGELOG_REL}" "${SS_VALUES_REL}" "${CP_VALUES_REL}" "${ENV_REL}" "${CP_ENV_REL}"
drift_case "Gradle build type" "${GRADLE_REL}" 's/^xroadBuildType=.*$/xroadBuildType=RELEASE/' "${SS_VALUES_REL}" "${CP_VALUES_REL}" "${ENV_REL}" "${CP_ENV_REL}"

echo "PostWriteCheck"
TREE="${WORK_DIR}/post-write"
make_tree "${TREE}"
sed 's|s/^xroadVersion=\.\*|s/^xroadVersionX=.*|' "${SCRIPT_DIR}/set-version.sh" >"${TREE}/scripts/release/set-version.sh"
if cmp -s "${SCRIPT_DIR}/set-version.sh" "${TREE}/scripts/release/set-version.sh"; then
  fail "the write pattern of the Gradle version was not changed"
else
  POST_WRITE_OUTPUT="$(run_script "${TREE}" "${TARGET}" --build-type SNAPSHOT 2>&1)"
  POST_WRITE_STATUS=$?
  check "a write that leaves a copy unchanged exits non-zero" test "${POST_WRITE_STATUS}" != "0"
  check "a write that leaves a copy unchanged names the file" bash -c 'sed -n "/still differs after writing/,\$p" <<<"$1" | grep -qF "$2: "' _ "${POST_WRITE_OUTPUT}" "${GRADLE_REL}"
fi

echo "WriteFailure"
if [[ "$(id -u)" -eq 0 ]]; then
  echo "  skipped: a read-only file does not stop root"
else
  TREE="${WORK_DIR}/write-failure"
  make_tree "${TREE}"
  chmod 444 "${TREE}/${CHANGELOG_REL}"
  WRITE_OUTPUT="$(run_script "${TREE}" "${TARGET}" --build-type SNAPSHOT 2>&1)"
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
