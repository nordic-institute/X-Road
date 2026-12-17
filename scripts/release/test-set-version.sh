#!/usr/bin/env bash
# Shell test for set-version.sh and the version format library.
#
# Runs the real script on temporary copies of the real guarded files, set to a baseline version
# by the script itself, and checks file contents, exit codes and printed findings. The result does not
# depend on the version the real tree holds. The working tree is never modified.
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
WORKFLOW="${ROOT_DIR}/.github/workflows/test-set-version.yaml"
STANZA_LINES=7
BASELINE_BASE="9.9.9"
BASELINE_VERSION="${BASELINE_BASE}-beta1"
QUALIFIER_VERSION="${BASELINE_BASE}-rc1"
NEXT_BASE="9.9.10"
TARGET="9.10.0-rc1"
TARGET_DEBIAN='9.10.0~rc1-0'
LAST_SUPPORTED_TEST="9.8.7"

FAILURES=0
RUN_OUTPUT=""
WORK_DIR="$(mktemp -d)"
trap 'rm -rf "${WORK_DIR}"' EXIT

# Params: tree, arguments. Runs from the tree root to show the script finds its files by its own location.
run_script() {
  local tree="$1"
  shift
  (cd "${tree}" && bash scripts/release/set-version.sh "$@")
}

# Params: tree, arguments. A run that must succeed: a non-zero exit fails the test. Output goes to RUN_OUTPUT.
run_ok() {
  RUN_OUTPUT="$(run_script "$@" 2>&1)" || fail "set-version.sh ${*:2} exited non-zero: ${RUN_OUTPUT}"
}

# Params: directory. Copies the script, the library and the real guarded files into a fresh tree.
copy_real_tree() {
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

BASELINE="${WORK_DIR}/baseline"
copy_real_tree "${BASELINE}"
run_ok "${BASELINE}" "${BASELINE_VERSION}" --build-type SNAPSHOT

# Params: directory. A copy of the baseline tree.
make_tree() { cp -R "${BASELINE}" "$1"; }

# Params: output. Keeps only the per-copy change lines.
change_lines() {
  local rel
  for rel in "${GUARDED_RELS[@]}"; do
    grep -F -e "${rel}:" <<<"$1" || true
  done
}

same_tree() { diff -r "$1" "$2" >/dev/null 2>&1; }

# Params: file, original file, number of lines that differ. Counts the lines of both sides.
changed_is() { [[ "$(diff "$1" "$2" | grep -c '^[<>]')" == "$(($3 * 2))" ]]; }

# Params: tree, baseline tree, version, build type. Every guarded copy has its own form and only those lines changed.
tree_has_version() {
  local tree="$1" orig="$2" version="$3" build_type="$4" tag="$3" rel images gradle_lines=1
  [[ "${build_type}" == "SNAPSHOT" ]] && tag="${3}-SNAPSHOT"
  [[ "${build_type}" == "RELEASE" ]] && gradle_lines=2
  grep -qx "xroadVersion=${version}" "${tree}/${GRADLE_REL}" || return 1
  grep -qx "xroadBuildType=${build_type}" "${tree}/${GRADLE_REL}" || return 1
  changed_is "${tree}/${GRADLE_REL}" "${orig}/${GRADLE_REL}" "${gradle_lines}" || return 1
  grep -qx "    tag: ${tag}" "${tree}/${SS_VALUES_REL}" || return 1
  grep -F "SERVERCONF_INIT_IMAGE" "${tree}/${SS_VALUES_REL}" | grep -qF ":${tag}\"" || return 1
  changed_is "${tree}/${SS_VALUES_REL}" "${orig}/${SS_VALUES_REL}" 2 || return 1
  grep -qx "    tag: ${tag}" "${tree}/${CP_VALUES_REL}" || return 1
  changed_is "${tree}/${CP_VALUES_REL}" "${orig}/${CP_VALUES_REL}" 1 || return 1
  for rel in "${ENV_REL}" "${CP_ENV_REL}"; do
    images="$(grep -c '^[A-Z0-9_]*_IMG=' "${tree}/${rel}")"
    [[ "${images}" -gt 0 && "$(grep -c "^[A-Z0-9_]*_IMG=.*:${tag}\$" "${tree}/${rel}")" == "${images}" ]] || return 1
    changed_is "${tree}/${rel}" "${orig}/${rel}" "${images}" || return 1
  done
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
check "the baseline tree passes --check" run_script "${TREE}" --check >/dev/null
run_ok "${TREE}" "${TARGET}" --build-type SNAPSHOT
check "SNAPSHOT bump writes every copy in its own form" tree_has_version "${TREE}" "${WORK_DIR}/writes-orig" "${TARGET}" SNAPSHOT
check "Debian top stanza is added" test "$(head -n 1 "${TREE}/${CHANGELOG_REL}")" = "xroad (${TARGET_DEBIAN}) stable; urgency=medium"
check "Debian stanza closes with a signature line" bash -c 'sed -n 6p "$1" | grep -q "^ -- NIIS <info@niis.org>  "' _ "${TREE}/${CHANGELOG_REL}"
check "older Debian stanzas are unchanged" bash -c 'diff <(tail -n +$(($1 + 1)) "$2") "$3" >/dev/null' _ "${STANZA_LINES}" "${TREE}/${CHANGELOG_REL}" "${WORK_DIR}/writes-orig/${CHANGELOG_REL}"

echo "RELEASE bump and cross-mode"
TREE="${WORK_DIR}/release"
make_tree "${TREE}"
run_ok "${TREE}" "${TARGET}" --build-type RELEASE
check "RELEASE bump writes bare tags and RELEASE build type" tree_has_version "${TREE}" "${WORK_DIR}/writes-orig" "${TARGET}" RELEASE
run_ok "${TREE}" "${TARGET}" --build-type SNAPSHOT
check "back to SNAPSHOT with the same version restores -SNAPSHOT tags" tree_has_version "${TREE}" "${WORK_DIR}/writes-orig" "${TARGET}" SNAPSHOT
run_ok "${TREE}" "${TARGET}" --build-type RELEASE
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
run_ok "${TREE}" "${TARGET}" --build-type SNAPSHOT
check "the bump changed the version" grep -qx "xroadVersion=${TARGET}" "${TREE}/${GRADLE_REL}"
check "the bump changed the anchored chart tags" bash -c 'grep -qx "    tag: $3-SNAPSHOT" "$1" && grep -qx "    tag: $3-SNAPSHOT" "$2"' _ "${TREE}/${SS_VALUES_REL}" "${TREE}/${CP_VALUES_REL}" "${TARGET}"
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

echo "Finalised Debian stanza"
TREE="${WORK_DIR}/finalised"
make_tree "${TREE}"
run_ok "${TREE}" "${BASELINE_VERSION}" --build-type SNAPSHOT --release-date
check "the release run finalises the top stanza" test "$(head -n 1 "${TREE}/${CHANGELOG_REL}")" = "xroad (${BASELINE_BASE}~beta1-1) stable; urgency=medium"
cp -R "${TREE}" "${WORK_DIR}/finalised-orig"
check "--check passes on a finalised top stanza" run_script "${TREE}" --check >/dev/null
run_ok "${TREE}" "${BASELINE_VERSION}" --build-type SNAPSHOT
check "no Debian stanza is added when a finalised top version equals the target" same_tree "${TREE}" "${WORK_DIR}/finalised-orig"

echo "Idempotent"
TREE="${WORK_DIR}/idem"
make_tree "${TREE}"
run_ok "${TREE}" "${TARGET}" --build-type SNAPSHOT
cp -R "${TREE}" "${WORK_DIR}/idem-after-first"
run_ok "${TREE}" "${TARGET}" --build-type SNAPSHOT
check "second identical run changes nothing" same_tree "${TREE}" "${WORK_DIR}/idem-after-first"
check "second identical run reports no changes" test -z "$(change_lines "${RUN_OUTPUT}")"

TREE="${WORK_DIR}/dry"
make_tree "${TREE}"
cp -R "${TREE}" "${WORK_DIR}/dry-orig"
run_ok "${TREE}" "${TARGET}" --build-type RELEASE --dry-run
DRY_OUTPUT="${RUN_OUTPUT}"
check "dry run writes nothing and leaves no backup files" same_tree "${TREE}" "${WORK_DIR}/dry-orig"
run_ok "${TREE}" "${TARGET}" --build-type RELEASE
REAL_OUTPUT="${RUN_OUTPUT}"
check "dry run lists exactly the changes the real run makes" test "$(change_lines "${DRY_OUTPUT}")" = "$(change_lines "${REAL_OUTPUT}")"
check "dry run lists every version-derived copy" test "$(change_lines "${DRY_OUTPUT}" | wc -l | tr -d ' ')" = "11"
check "the build type change line names xroadBuildType" grep -qF -e "${GRADLE_REL}: xroadBuildType " <<<"${DRY_OUTPUT}"
check "RELEASE run twice changes nothing" bash -c 'cp -R "$1" "$2" && (cd "$1" && bash scripts/release/set-version.sh "$3" --build-type RELEASE >/dev/null) && diff -r "$1" "$2" >/dev/null' _ "${TREE}" "${WORK_DIR}/dry-again" "${TARGET}"
check "real run leaves no backup files" test "$(cd "${TREE}" && find . -type f | sort)" = "$(cd "${WORK_DIR}/dry-orig" && find . -type f | sort)"

echo "Top stanza detection"
TREE="${WORK_DIR}/body"
make_tree "${TREE}"
awk -v line="xroad (${TARGET_DEBIAN}) stable; urgency=medium" \
  'BEGIN { done = 0 } { print } /^  \* Change history/ && NR > 7 && !done { print line; done = 1 }' \
  "${BASELINE}/${CHANGELOG_REL}" >"${TREE}/${CHANGELOG_REL}"
cp "${TREE}/${CHANGELOG_REL}" "${WORK_DIR}/body-orig"
run_ok "${TREE}" "${TARGET}" --build-type SNAPSHOT
check "a changelog-shaped line in an older stanza body is not the top stanza" test "$(head -n 1 "${TREE}/${CHANGELOG_REL}")" = "xroad (${TARGET_DEBIAN}) stable; urgency=medium"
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
run_ok "${TREE}" "${QUALIFIER_VERSION}" --build-type SNAPSHOT
check "a qualifier-only bump writes the Gradle version" grep -qx "xroadVersion=${QUALIFIER_VERSION}" "${TREE}/${GRADLE_REL}"
check "a qualifier-only bump leaves CHANGELOG.md and the sidecar files byte-identical" files_identical "${TREE}" "${WORK_DIR}/qualifier-orig" "${BASE_RELS[@]}"
run_ok "${TREE}" "${NEXT_BASE}" --build-type SNAPSHOT
check "a base version change adds the CHANGELOG.md heading on top" test "$(sed -n 3p "${TREE}/${CHANGELOG_MD_REL}")" = "## ${NEXT_BASE} - UNRELEASED"
check "the CHANGELOG.md heading is followed by a blank line and the heading the baseline wrote" test "$(sed -n '4p;5p' "${TREE}/${CHANGELOG_MD_REL}" | tr '\n' '|')" = "|## ${BASELINE_BASE} - UNRELEASED|"
check "the CHANGELOG.md body is unchanged" bash -c 'diff <(sed "3,4d" "$1") "$2" >/dev/null' _ "${TREE}/${CHANGELOG_MD_REL}" "${WORK_DIR}/qualifier-orig/${CHANGELOG_MD_REL}"
check "a base version change writes the sidecar build script default" grep -qxF "version=\"\${1:-${NEXT_BASE}}\"" "${TREE}/${SIDECAR_BUILD_REL}"
check "a base version change writes the sidecar manifest tag" grep -qxF "        image: niis/xroad8-security-server-sidecar:${NEXT_BASE}" "${TREE}/${SIDECAR_K8S_REL}"
check "the sidecar build script changes only its version line" only_lines_differ "${TREE}" "${WORK_DIR}/qualifier-orig" "${SIDECAR_BUILD_REL}" '^version='
check "the sidecar manifest changes only its image line" only_lines_differ "${TREE}" "${WORK_DIR}/qualifier-orig" "${SIDECAR_K8S_REL}" 'xroad8-security-server-sidecar:'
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
reject_case "an unknown build type" "${TARGET}" --build-type DEBUG
reject_case "last supported 9.8" "${TARGET}" --build-type SNAPSHOT --last-supported 9.8
reject_case "last supported with a qualifier" "${TARGET}" --build-type SNAPSHOT --last-supported "${LAST_SUPPORTED_TEST}-rc1"
reject_case "an empty last supported" "${TARGET}" --build-type SNAPSHOT --last-supported ""
reject_case "a missing last supported value" "${TARGET}" --build-type SNAPSHOT --last-supported
reject_case "--check with --last-supported" --check --last-supported "${LAST_SUPPORTED_TEST}"
reject_case "--check with --release-date" --check --release-date

echo "LastSupportedOnlyByFlag"
TREE="${WORK_DIR}/last"
make_tree "${TREE}"
cp -R "${TREE}" "${WORK_DIR}/last-orig"
run_ok "${TREE}" "${TARGET}" --build-type SNAPSHOT
check "without --last-supported the five last-supported files stay unchanged" files_identical "${TREE}" "${WORK_DIR}/last-orig" "${LAST_RELS[@]}"
cp -R "${TREE}" "${WORK_DIR}/last-before-dry"
run_ok "${TREE}" "${TARGET}" --build-type SNAPSHOT --last-supported "${LAST_SUPPORTED_TEST}" --dry-run
LAST_DRY_OUTPUT="${RUN_OUTPUT}"
check "dry run with --last-supported writes nothing" same_tree "${TREE}" "${WORK_DIR}/last-before-dry"
run_ok "${TREE}" "${TARGET}" --build-type SNAPSHOT --last-supported "${LAST_SUPPORTED_TEST}"
LAST_OUTPUT="${RUN_OUTPUT}"
check "dry run lists exactly the last-supported changes the real run makes" test "$(change_lines "${LAST_DRY_OUTPUT}")" = "$(change_lines "${LAST_OUTPUT}")"
check "--last-supported changes exactly the five targets" test "$(change_lines "${LAST_OUTPUT}" | wc -l | tr -d ' ')" = "5"
for rel in "${SCRIPT_LAST_RELS[@]}"; do
  check "${rel} holds the last supported version" grep -qx "LAST_SUPPORTED_VERSION=${LAST_SUPPORTED_TEST}" "${TREE}/${rel}"
  check "${rel} changes only its last supported line" only_lines_differ "${TREE}" "${WORK_DIR}/last-orig" "${rel}" '^LAST_SUPPORTED_VERSION='
done
for rel in "${PROFILE_RELS[@]}"; do
  check "${rel} holds the last supported version" grep -qx "      min-supported-client-version: \"${LAST_SUPPORTED_TEST}\"" "${TREE}/${rel}"
  check "${rel} changes only its minimum client version line" only_lines_differ "${TREE}" "${WORK_DIR}/last-orig" "${rel}" 'min-supported-client-version:'
done
cp -R "${TREE}" "${WORK_DIR}/last-after-first"
run_ok "${TREE}" "${TARGET}" --build-type SNAPSHOT --last-supported "${LAST_SUPPORTED_TEST}"
check "a second --last-supported run changes nothing" same_tree "${TREE}" "${WORK_DIR}/last-after-first"
run_ok "${TREE}" "${TARGET}" --build-type SNAPSHOT
check "a later run without the flag keeps the value set before" same_tree "${TREE}" "${WORK_DIR}/last-after-first"
check "the tree with a changed last supported version passes --check" run_script "${TREE}" --check >/dev/null

echo "CheckFailsOnDrift"
TREE="${WORK_DIR}/check"
make_tree "${TREE}"
run_ok "${TREE}" "${TARGET}" --build-type SNAPSHOT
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
drift_case "CHANGELOG.md heading" "${CHANGELOG_MD_REL}" 's/^## [0-9.]* - UNRELEASED$/## 0.0.1 - UNRELEASED/' "${CHANGELOG_MD_REL}"
drift_case "sidecar build script default" "${SIDECAR_BUILD_REL}" 's/^\(version="\${1:-\)[^}]*/\10.0.1/' "${SIDECAR_BUILD_REL}"
drift_case "sidecar manifest tag" "${SIDECAR_K8S_REL}" 's/\(xroad8-security-server-sidecar:\).*$/\10.0.1/' "${SIDECAR_K8S_REL}"
drift_case "Gradle version" "${GRADLE_REL}" "s/^xroadVersion=.*\$/xroadVersion=${TARGET%-*}-rc2/" "${CHANGELOG_REL}" "${SS_VALUES_REL}" "${CP_VALUES_REL}" "${ENV_REL}" "${CP_ENV_REL}"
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

# Params: event, file. True when the workflow event lists the file or the *.yaml glob of its directory.
workflow_lists() {
  sed -n "/^  $1:/,/^  [a-z_]*:\$/p" "${WORKFLOW}" | grep -xF -e "      - '$2'" -e "      - '${2%/*}/*.yaml'" >/dev/null
}
echo "WorkflowPaths"
while IFS= read -r rel; do
  for event in pull_request push; do
    check "${rel} is in the ${event} paths of the workflow" workflow_lists "${event}" "${rel}"
  done
done < <(sed -n 's/^  "\([^|]*\)|.*$/\1/p' "${SCRIPT_DIR}/set-version.sh" | sort -u)

if [[ "${FAILURES}" -ne 0 ]]; then
  echo "${FAILURES} check(s) failed" >&2
  exit 1
fi
echo "All checks passed"
