#!/usr/bin/env bash
# Container test for the X-Road 8 repository check of the upgrade wizard's preflight on RHEL.
#
# Sources the real preflight_checks.sh (mounted read-only from this checkout) in a Rocky Linux container and
# runs check_v8_repository_rhel with the real dnf and rpm against local file:// repositories that hold dummy
# noarch packages. Cases cover a repository that has every package the upgrade installs, one that lacks an
# installed package, and one that holds the X-Road 7 packages only. The country package is installed under its
# X-Road 7 name, and the check looks for its X-Road 8 name in the repository.
# Needs network access to install rpm-build and createrepo_c in the container.
#
# Usage: ./test-preflight-repository.sh [image]
#   image defaults to ${PREFLIGHT_TEST_IMAGE:-rockylinux:9}

set -uo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/../../" && pwd)"
source "${ROOT_DIR}/scripts/lib/base-script.sh"

IMAGE="${1:-${PREFLIGHT_TEST_IMAGE:-rockylinux:9}}"
INSTALLER_DIR="${ROOT_DIR}/deployment/security-server/xroad-installer"
CONTAINER="preflight-repository-test-$$"
WORK_DIR="$(mktemp -d)"
OUT_FILE="${WORK_DIR}/call.out"
ERR_FILE="${WORK_DIR}/call.err"

SS_PACKAGE="xroad-connector"
OPMONITOR_PACKAGE="xroad-opmonitor"
COUNTRY_PACKAGE="xroad-connector-ee"
LEGACY_COUNTRY_PACKAGE="xroad-securityserver-ee"
DONE_MARKER="check finished"

FAILURES=0

cleanup() {
  docker rm -f "${CONTAINER}" >/dev/null 2>&1
  rm -rf "${WORK_DIR}"
}
trap cleanup EXIT

pass() { log_success "  ok: $1"; }
fail() {
  log_error "  FAILED: $1"
  for file in "${OUT_FILE}" "${ERR_FILE}"; do
    if [[ -s "${file}" ]]; then
      echo "  ${file##*/} of the last call:" >&2
      sed 's/^/    | /' "${file}" >&2
    fi
  done
  FAILURES=$((FAILURES + 1))
}

# expect DESCRIPTION COMMAND...: passes when the command succeeds.
expect() {
  local description="$1"
  shift
  if "$@"; then pass "${description}"; else fail "${description}"; fi
}

in_container() { docker exec "${CONTAINER}" "$@"; }

start_container() {
  docker run -d --name "${CONTAINER}" \
    -v "${INSTALLER_DIR}/tasks:/opt/installer/tasks:ro" \
    -v "${INSTALLER_DIR}/lib:/opt/installer/lib:ro" \
    --entrypoint sleep "${IMAGE}" infinity >/dev/null || exit 1
  docker exec -i "${CONTAINER}" bash -s >/dev/null <<'EOF' || { log_error "Container set-up failed"; exit 1; }
set -euo pipefail
dnf install -y -q rpm-build createrepo_c
build_rpm() {
  cat > "/tmp/$1-$2.spec" <<SPEC
Name: $1
Version: $2
Release: 1
Summary: Dummy $1
License: Apache-2.0
BuildArch: noarch
%description
Dummy package for the preflight repository test.
%files
SPEC
  rpmbuild -bb --define '_topdir /build' "/tmp/$1-$2.spec" >/tmp/rpmbuild.log 2>&1 || { cat /tmp/rpmbuild.log >&2; exit 1; }
}
build_rpm xroad-connector 8.0.0
build_rpm xroad-opmonitor 8.0.0
build_rpm xroad-connector-ee 8.0.0
build_rpm xroad-securityserver 7.8.0
build_rpm xroad-opmonitor 7.8.0
build_rpm xroad-securityserver-ee 7.8.0
make_repo() {
  local name="$1"
  shift
  mkdir -p "/repos/${name}"
  cp "$@" "/repos/${name}/"
  createrepo_c -q "/repos/${name}"
}
rpms=/build/RPMS/noarch
make_repo complete "${rpms}"/xroad-connector-8.0.0-1.noarch.rpm "${rpms}"/xroad-opmonitor-8.0.0-1.noarch.rpm \
  "${rpms}"/xroad-connector-ee-8.0.0-1.noarch.rpm
make_repo no-opmonitor "${rpms}"/xroad-connector-8.0.0-1.noarch.rpm "${rpms}"/xroad-connector-ee-8.0.0-1.noarch.rpm
make_repo x-road-7-only "${rpms}"/xroad-securityserver-7.8.0-1.noarch.rpm "${rpms}"/xroad-opmonitor-7.8.0-1.noarch.rpm \
  "${rpms}"/xroad-securityserver-ee-7.8.0-1.noarch.rpm
EOF
}

# install_package NAME [VERSION]: installs the dummy package of that name and version (default 8.0.0) into the
# container's rpm database.
install_package() { in_container rpm -i "/build/RPMS/noarch/$1-${2:-8.0.0}-1.noarch.rpm"; }

# erase_package NAME: removes the package; the exit status is ignored when it is not installed.
erase_package() { in_container rpm -e "$1" >/dev/null 2>&1 || true; }

# run_check REPOSITORY: runs the RHEL repository check against /repos/REPOSITORY. The failures the check
# reported go to OUT_FILE, one "failure: ..." line each, followed by the done marker; dnf's own output and
# the shell's go to ERR_FILE.
run_check() {
  docker exec -e OS_FAMILY=rhel -e XROAD_INSTALLER_LOG_FILE=/tmp/installer.log \
    -e "XROAD_REPO_URL_OVERRIDE=file:///repos/$1" "${CONTAINER}" bash -c '
      source /opt/installer/tasks/migration/preflight_checks.sh
      set_v8_repo_defaults
      check_v8_repository_rhel
      for failure in "${PREFLIGHT_FAILURES[@]}"; do echo "failure: ${failure}"; done
      echo "'"${DONE_MARKER}"'"' >"${OUT_FILE}" 2>"${ERR_FILE}"
}

finished() { grep -qxF "${DONE_MARKER}" "${OUT_FILE}"; }
reported_nothing() { ! grep -q '^failure: ' "${OUT_FILE}"; }
reported_missing() { grep -qF "failure: The X-Road 8 repository has no $1 8.x package" "${OUT_FILE}"; }
reported_only_missing() { [[ "$(grep -c '^failure: ' "${OUT_FILE}")" -eq 1 ]] && reported_missing "$1"; }

if ! docker image inspect "${IMAGE}" >/dev/null 2>&1; then
  docker pull "${IMAGE}" >/dev/null || { log_error "Image ${IMAGE} not available"; exit 1; }
fi
log_info "Image: ${IMAGE}"
start_container

log_info "Neither the operational monitoring nor a country package is installed, the repository has an 8.x Security Server package"
run_check complete
expect "the check ran to the end" finished
expect "the preflight reports no failure" reported_nothing

log_info "The operational monitoring package and the X-Road 7 country package are installed, the repository has all of them"
install_package "${OPMONITOR_PACKAGE}" || fail "set-up: install ${OPMONITOR_PACKAGE}"
install_package "${LEGACY_COUNTRY_PACKAGE}" 7.8.0 || fail "set-up: install ${LEGACY_COUNTRY_PACKAGE}"
run_check complete
expect "the check ran to the end" finished
expect "the preflight reports no failure" reported_nothing

log_info "The repository lacks the installed operational monitoring package"
run_check no-opmonitor
expect "the check ran to the end" finished
expect "the preflight reports exactly one failure" reported_only_missing "${OPMONITOR_PACKAGE}"

log_info "The repository holds the X-Road 7 packages only"
run_check x-road-7-only
expect "the check ran to the end" finished
expect "the preflight reports the Security Server package as missing" reported_missing "${SS_PACKAGE}"
expect "the preflight reports the operational monitoring package as missing" reported_missing "${OPMONITOR_PACKAGE}"
expect "the preflight reports the country package as missing" reported_missing "${COUNTRY_PACKAGE}"

erase_package "${OPMONITOR_PACKAGE}"
erase_package "${LEGACY_COUNTRY_PACKAGE}"

if [[ "${FAILURES}" -ne 0 ]]; then
  log_error "${FAILURES} check(s) failed"
  exit 1
fi
log_success "All checks passed"
