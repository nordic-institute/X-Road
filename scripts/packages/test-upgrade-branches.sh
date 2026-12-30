#!/usr/bin/env bash
# Container test for packages that replace an older package of another name.
#
# For each row in RENAMES it installs a stub of the old package at the last supported 7.x version, then upgrades
# through the built transitional package to the built new package, and checks the previous-version helper, the
# preinst of the new package and the conffile removal of the transitional package. The new package and the
# transitional package are the real debs; the old package, the dependencies of the new package and the postinst
# of the new package are stubs, so the run needs no network and no database. The stub postinst keeps only the
# dpkg-maintscript-helper calls of the real one. The debconf config script of the new package and its upgrade
# branches are not run.
#
# Cases per row:
#   - upgrade from each version in UPGRADE_SOURCES (the last supported version and a snapshot of the old package
#     from before the rename): the preinst records that version, the old name is gone or only the 8.x
#     transitional package, and the conffiles of the old package belong to the new package. The old package
#     stub owns every file of the new package, so the new package has to take over shared files. When the row
#     names a nginx restart, the preinst asks for `nginx try-restart` on an upgrade (an invoke-rc.d shim logs the
#     calls). When the row names old units, the preinst stops each of them (a deb-systemd-invoke shim logs the
#     calls), so no process started by the old package survives the upgrade.
#   - the same upgrade with a locally modified old conffile: a conffile that the transitional package removes
#     is kept as <file>.dpkg-bak, an unmodified one is deleted
#   - upgrade from a version below the last supported version: the upgrade aborts (rows with the previous-version
#     helper only)
#   - fresh install: no version is recorded, the install succeeds, nginx is not restarted and no unit is stopped
#
# Rows in SAME_NAME_UPGRADES cover an upgrade between versions of one package name, from a release candidate that
# shipped a conffile which the built package removes with dpkg-maintscript-helper rm_conffile. The old package is a
# stub that owns only that conffile. The run proves that an unmodified conffile is removed, that a locally modified
# one is kept as <file>.dpkg-bak and that the new logback conffiles of the package are installed.
#
# Usage: ./test-upgrade-branches.sh <deb-dir> [image]
#   deb-dir   directory with the built debs, for example deployment/native-packages/build/ubuntu24.04
#   image     defaults to ubuntu:24.04

set -uo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/../../" && pwd)"
source "${ROOT_DIR}/scripts/lib/base-script.sh"
source "${ROOT_DIR}/scripts/lib/test-helpers.sh"

# Each row is <old package>:<new package>:<old launcher>:<old conffiles>:<removed conffiles>:<nginx restart>:<old units>:<helper>:<logging config>
#   old launcher      file name under /usr/share/xroad/bin that only the old package ships
#   old conffiles      comma-separated conffiles that only the old package ships
#   removed conffiles  comma-separated subset of the old conffiles that the transitional package removes with
#                      dpkg-maintscript-helper rm_conffile; empty when it removes none
#   nginx restart      yes when the preinst of the new package restarts nginx on an upgrade, else no
#   old units          comma-separated units of the old package that the preinst of the new package stops on an
#                      upgrade; empty when the old package ran no unit
#   helper             yes when the new package records the previous version and refuses an upgrade from below the
#                      last supported version, else no
#   logging config     yes when the new package sets -Dlogging.config in a file under /etc/xroad/services, so the
#                      run has to find at least one such path, else no
# Add a row for every package that is renamed.
RENAMES=(
  "xroad-confproxy:xroad-registry-proxy:confproxy:/etc/cron.d/xroad-confproxy::no::yes:no"
  "xroad-center:xroad-registry-core:xroad-centralserver-admin-service:/etc/cron.d/xroad-center,/etc/logrotate.d/xroad-center,/etc/xroad/conf.d/centralserver-admin-service-logback.xml:/etc/cron.d/xroad-center,/etc/logrotate.d/xroad-center,/etc/xroad/conf.d/centralserver-admin-service-logback.xml:yes:xroad-center.service:yes:yes"
  "xroad-center-management-service:xroad-registry-management-service:xroad-center-management-service:/etc/xroad/conf.d/centralserver-management-service-logback.xml:/etc/xroad/conf.d/centralserver-management-service-logback.xml:no:xroad-center-management-service.service:no:yes"
  "xroad-center-registration-service:xroad-registry-registration-service:xroad-center-registration-service:/etc/xroad/conf.d/centralserver-registration-service-logback.xml:/etc/xroad/conf.d/centralserver-registration-service-logback.xml:no:xroad-center-registration-service.service:no:yes"
)

# Each row is <package>:<conffile>
#   package   a package whose name did not change, built with an rm_conffile line for the conffile
#   conffile  the conffile that an earlier release of the package owned and the built package removes
SAME_NAME_UPGRADES=(
  "xroad-registry-core:/etc/xroad/conf.d/centralserver-admin-service-logback.xml"
  "xroad-registry-management-service:/etc/xroad/conf.d/centralserver-management-service-logback.xml"
  "xroad-registry-registration-service:/etc/xroad/conf.d/centralserver-registration-service-logback.xml"
)

# Each entry is a published version of the packages in SAME_NAME_UPGRADES that owned the conffile. Its Version
# sorts below the 8.0.0 of the rm_conffile line and below the built package.
SAME_NAME_VERSIONS=("8.0.0~rc1-0.1")

# Each entry is the version of the old package to upgrade from, besides the last supported version. Use a version
# of the old name that was published before the rename, so its Version sorts below the built transitional package.
SNAPSHOT_VERSIONS=("8.0.0~beta1-0.1")

DEB_DIR="${1:-}"
IMAGE="${2:-ubuntu:24.04}"
BASE_SCRIPTS_DIR="${ROOT_DIR}/deployment/native-packages/src/xroad/common/base/usr/share/xroad/scripts"
LAST_SUPPORTED_VERSION="$(sed -n 's/^LAST_SUPPORTED_VERSION=//p' "${ROOT_DIR}/scripts/packages/build-deb.sh")"
UNSUPPORTED_VERSION="1.0.0"
STATE_FILE_DIR="/var/lib/xroad/previous-version"
WORK_DIR="$(mktemp -d)"
OUT_FILE="${WORK_DIR}/case.out"
ERR_FILE="${WORK_DIR}/case.err"
FAILURES=0

cleanup() { rm -rf "${WORK_DIR}"; }
trap cleanup EXIT

dump_last_run() {
  local file
  for file in "${OUT_FILE}" "${ERR_FILE}"; do
    if [[ -s "${file}" ]]; then
      log_error "Last case, ${file##*.}:"
      sed 's/^/    /' "${file}" >&2
    fi
  done
}
on_check_failure() { dump_last_run; }

check_eq() {
  local description="$1" expected="$2" actual="$3"
  if [[ "${expected}" == "${actual}" ]]; then pass "${description}"; else fail "${description} (expected '${expected}', got '${actual}')"; fi
}

check_one_of() {
  local description="$1" actual="$2"
  shift 2
  local expected
  for expected in "$@"; do
    if [[ "${actual}" == "${expected}" ]]; then pass "${description}"; return; fi
  done
  fail "${description} (got '${actual}')"
}

field() { sed -n "s/^$1=//p" "${OUT_FILE}"; }

find_deb() {
  local package="$1" matches
  matches=("${DEB_DIR}/${package}"_*_all.deb)
  if [[ ${#matches[@]} -ne 1 || ! -f "${matches[0]}" ]]; then
    log_error "Expected exactly one ${package}_*_all.deb in ${DEB_DIR}"
    exit 1
  fi
  basename "${matches[0]}"
}

write_driver() {
  cat >"${WORK_DIR}/driver.sh" <<'DRIVER'
#!/bin/bash
# Runs inside the container:
#   driver.sh <case> <old> <new> <old deb> <new deb> <old version> <old launcher> <old conffiles> <removed conffiles>
set -u
export DEBIAN_FRONTEND=noninteractive
CASE="$1" OLD="$2" NEW="$3" OLD_DEB="/debs/$4" NEW_DEB="/debs/$5" OLD_VERSION="$6"
OLD_LAUNCHER="$7" OLD_CONFFILES="${8//,/ }" REMOVED_CONFFILES="${9//,/ }"
W=/work
STATE_FILE="/var/lib/xroad/previous-version/${NEW}"
mkdir -p "${W}/r1" "${W}/r2" "${W}/new" /etc/xroad/ssl
touch /etc/xroad/ssl/global-conf.crt /etc/xroad/ssl/global-conf.key /etc/xroad/ssl/global-conf.p12
printf '#!/bin/sh\necho "$*" >>/var/log/invoke-rc.d.log\nexit 0\n' >/usr/sbin/invoke-rc.d
chmod 755 /usr/sbin/invoke-rc.d
printf '#!/bin/sh\necho "$*" >>/var/log/deb-systemd-invoke.log\nexit 0\n' >/usr/bin/deb-systemd-invoke
chmod 755 /usr/bin/deb-systemd-invoke

emit() { echo "$1=$2"; }

build_index() {
  local dir="$1" deb
  : >"${dir}/Packages"
  for deb in "${dir}"/*.deb; do
    {
      dpkg-deb -f "${deb}"
      echo "Filename: ./$(basename "${deb}")"
      echo "Size: $(stat -c %s "${deb}")"
      echo "SHA256: $(sha256sum "${deb}" | cut -d' ' -f1)"
      echo
    } >>"${dir}/Packages"
  done
}

use_repo() {
  rm -f /etc/apt/sources.list /etc/apt/sources.list.d/*
  echo "deb [trusted=yes] file:${W}/$1 ./" >/etc/apt/sources.list.d/test.list
  apt-get update -qq >>"${W}/apt.log" 2>&1
}

stub_package() {
  local name="$1" version="$2" dir="$3" root="${W}/stub-$1"
  rm -rf "${root}"
  mkdir -p "${root}/DEBIAN"
  printf 'Package: %s\nVersion: %s\nArchitecture: all\nMaintainer: test <test@example.org>\nDescription: stub\n' \
    "${name}" "${version}" >"${root}/DEBIAN/control"
  if [[ "${name}" == "xroad-base" ]]; then
    mkdir -p "${root}/usr/share/xroad/scripts"
    cp /scripts/_previous_version.sh "${root}/usr/share/xroad/scripts/"
  fi
  if [[ "${name}" == "${OLD}" ]]; then
    local path conffile
    if [[ "${OLD}" != "${NEW}" ]]; then
      while read -r path; do
        mkdir -p "${root}/$(dirname "${path}")"
        echo "old ${path}" >"${root}/${path}"
      done < <(cd "${W}/new" && find . -type f -not -path './DEBIAN/*' | sed 's|^\./||')
      while read -r conffile; do
        [[ -n "${conffile}" ]] || continue
        echo "${conffile}" >>"${root}/DEBIAN/conffiles"
      done <"${W}/new/DEBIAN/conffiles"
      mkdir -p "${root}/usr/share/xroad/bin"
      echo old >"${root}/usr/share/xroad/bin/${OLD_LAUNCHER}"
    fi
    for conffile in ${OLD_CONFFILES}; do
      mkdir -p "${root}/$(dirname "${conffile}")"
      echo "# old ${conffile}" >"${root}/${conffile}"
      echo "${conffile}" >>"${root}/DEBIAN/conffiles"
    done
  fi
  dpkg-deb -b -Zgzip "${root}" "${dir}/${name}.deb" >/dev/null
}

dpkg-deb -R "${NEW_DEB}" "${W}/new"
NEW_VERSION="$(dpkg-deb -f "${NEW_DEB}" Version)"
rm -rf "${W}/new/usr/share/xroad/jlib" "${W}/new/DEBIAN/md5sums" "${W}/new/DEBIAN/config"
MAINTSCRIPT_CALLS="$(grep '^dpkg-maintscript-helper ' "${W}/new/DEBIAN/postinst" 2>/dev/null)"
{
  printf '#!/bin/sh\necho "postinst $*" >>/var/log/stub-postinst.log\n'
  if [[ -n "${MAINTSCRIPT_CALLS}" ]]; then printf '%s\n' "${MAINTSCRIPT_CALLS}"; fi
  printf 'exit 0\n'
} >"${W}/new/DEBIAN/postinst.stub"
mv "${W}/new/DEBIAN/postinst.stub" "${W}/new/DEBIAN/postinst"
chmod 755 "${W}/new/DEBIAN/postinst"
dpkg-deb -b -Zgzip "${W}/new" "${W}/r2/${NEW}.deb" >/dev/null
if [[ "${OLD}" != "${NEW}" ]]; then cp "${OLD_DEB}" "${W}/r2/${OLD}.deb"; fi

DEPENDENCIES=()
for name in $(dpkg-deb -f "${NEW_DEB}" Depends Pre-Depends | tr ',|' '\n\n' | sed 's/([^)]*)//g; s/^[A-Za-z-]*: *//' | tr -d ' ' | sort -u); do
  case "${name}" in
    '' | debconf*) continue ;;
  esac
  stub_package "${name}" "${NEW_VERSION}" "${W}/r2"
  DEPENDENCIES+=("${name}")
done

package_status() {
  local status
  status="$(dpkg-query -W -f='${db:Status-Status}-${Version}' "$1" 2>/dev/null)"
  case "${status}" in
    '' | not-installed-*) echo absent ;;
    *) echo "${status}" ;;
  esac
}
old_status() { package_status "${OLD}"; }
new_status() { package_status "${NEW}"; }
recorded() { cat "${STATE_FILE}" 2>/dev/null; }
conffile_owners() {
  local conffile
  while read -r conffile; do
    [[ -n "${conffile}" ]] || continue
    dpkg -S "${conffile}" 2>/dev/null | sed 's/: .*//'
  done <"${W}/new/DEBIAN/conffiles" | tr ', ' '\n\n' | sed '/^$/d' | sort -u | tr '\n' '|'
}
postinst_calls() { sed 's/ *$//' "/var/log/stub-postinst.log" 2>/dev/null | tr '\n' ';'; }
nginx_restarts() {
  local count
  count="$(grep -c 'nginx try-restart' /var/log/invoke-rc.d.log 2>/dev/null)"
  echo "${count:-0}"
}
unit_stops() {
  sed -n 's/^stop //p' /var/log/deb-systemd-invoke.log 2>/dev/null | sed 's/ *$//' | sort | tr '\n' '|'
}
removed_still_present() {
  local conffile
  for conffile in ${REMOVED_CONFFILES}; do
    if [[ -e "${conffile}" ]]; then echo -n "${conffile}|"; fi
  done
}
removed_kept_as_backup() {
  local conffile
  for conffile in ${REMOVED_CONFFILES}; do
    if [[ -e "${conffile}.dpkg-bak" ]]; then echo -n "${conffile}.dpkg-bak|"; fi
  done
}
configured_logback_paths() {
  local conf
  for conf in "${W}"/new/etc/xroad/services/*.conf; do
    [[ -e "${conf}" ]] || continue
    sed -n 's/.*-Dlogging\.config=\([^ ]*\).*/\1/p' "${conf}"
  done
}
configured_logback_count() { configured_logback_paths | wc -l | tr -d ' '; }
configured_logback_missing() {
  local path
  while read -r path; do
    [[ -n "${path}" ]] || continue
    if [[ ! -f "${path}" ]]; then echo -n "${path}|"; fi
  done < <(configured_logback_paths)
}
new_logback_conffiles_missing() {
  local conffile
  while read -r conffile; do
    case "${conffile}" in
      *-logback.xml) if [[ ! -f "${conffile}" ]]; then echo -n "${conffile}|"; fi ;;
    esac
  done <"${W}/new/DEBIAN/conffiles"
}
new_logback_conffiles_count() { grep -c -e '-logback\.xml$' "${W}/new/DEBIAN/conffiles"; }
modify_removed_conffiles() {
  local conffile
  for conffile in ${REMOVED_CONFFILES}; do
    echo "# local edit" >>"${conffile}"
  done
}

install_old() {
  stub_package "${OLD}" "${OLD_VERSION}" "${W}/r1"
  build_index "${W}/r1"
  use_repo r1
  apt-get install -y -qq "${OLD}" >>"${W}/apt.log" 2>&1
  emit installed-old "$(old_status)"
  emit removed-before "$(removed_still_present)"
}

build_index "${W}/r2"

case "${CASE}" in
  upgrade | upgrade-modified | below-supported)
    install_old
    if [[ "${CASE}" == "upgrade-modified" ]]; then modify_removed_conffiles; fi
    use_repo r2
    apt-get -y --with-new-pkgs upgrade >"${W}/upgrade.log" 2>&1
    emit upgrade-rc "$?"
    emit upgrade-aborted "$(grep -c 'Upgrade supported from' "${W}/upgrade.log")"
    emit old-status "$(old_status)"
    emit new-status "$(new_status)"
    emit recorded "$(recorded)"
    emit postinst-calls "$(postinst_calls)"
    emit conffile-owners "$(conffile_owners)"
    emit nginx-restarts "$(nginx_restarts)"
    emit unit-stops "$(unit_stops)"
    emit removed-present "$(removed_still_present)"
    emit removed-backups "$(removed_kept_as_backup)"
    emit logback-count "$(configured_logback_count)"
    emit logback-missing "$(configured_logback_missing)"
    emit new-logback-count "$(new_logback_conffiles_count)"
    emit new-logback-missing "$(new_logback_conffiles_missing)"
    if [[ "${CASE}" == "below-supported" ]]; then
      apt-get install -y -qq "${DEPENDENCIES[@]}" >>"${W}/apt.log" 2>&1
      dpkg --force-breaks -i "${W}/r2/${NEW}.deb" >"${W}/direct.log" 2>&1
      emit direct-rc "$?"
      emit direct-aborted "$(grep -c 'Upgrade supported from' "${W}/direct.log")"
      emit direct-old-status "$(old_status)"
      emit direct-new-status "$(new_status)"
      emit direct-recorded "$(recorded)"
    fi
    ;;
  fresh)
    use_repo r2
    apt-get install -y -qq "${NEW}" >"${W}/install.log" 2>&1
    emit install-rc "$?"
    emit old-status "$(old_status)"
    emit new-status "$(new_status)"
    emit recorded "$(recorded)"
    emit postinst-calls "$(postinst_calls)"
    emit nginx-restarts "$(nginx_restarts)"
    emit unit-stops "$(unit_stops)"
    ;;
esac

for log in apt upgrade direct install; do
  if [[ -s "${W}/${log}.log" ]]; then
    echo "--- ${log}.log (tail)" >&2
    tail -n 15 "${W}/${log}.log" >&2
  fi
done
DRIVER
}

run_case() {
  local case_name="$1" old="$2" new="$3" old_version="$4"
  docker run --rm \
    -v "${DEB_DIR}:/debs:ro" \
    -v "${BASE_SCRIPTS_DIR}:/scripts:ro" \
    -v "${WORK_DIR}/driver.sh:/driver.sh:ro" \
    --entrypoint bash "${IMAGE}" /driver.sh "${case_name}" "${old}" "${new}" "${OLD_DEB}" "${NEW_DEB}" "${old_version}" \
    "${OLD_LAUNCHER}" "${OLD_CONFFILES}" "${REMOVED_CONFFILES}" \
    >"${OUT_FILE}" 2>"${ERR_FILE}"
}

is_transitional_or_absent() {
  local status="$1"
  [[ "${status}" == "absent" || "${status}" == installed-8.* || "${status}" == unpacked-8.* ]]
}

expected_unit_stops() {
  local unit
  for unit in ${OLD_UNITS//,/ }; do echo -n "${unit}|"; done
}

check_logging_config_paths() {
  if [[ "${LOGGING_CONFIG}" == yes ]]; then
    check "the new package sets -Dlogging.config in at least one service file" test "$(field logback-count)" -gt 0
  fi
  check_eq "every -Dlogging.config path of the new package is an installed file" "" "$(field logback-missing)"
}

scenario_upgrade() {
  local old="$1" new="$2" old_version="$3"
  log_info "Scenario: ${old} ${old_version} upgraded to ${new} through the transitional package"
  run_case upgrade "${old}" "${new}" "${old_version}"
  check "container run completed" test "$?" -eq 0
  check_eq "old package installed before the upgrade" "installed-${old_version}" "$(field installed-old)"
  check_eq "upgrade exit code" 0 "$(field upgrade-rc)"
  if [[ "${HELPER}" == yes ]]; then
    check_eq "preinst recorded the previous version" "${old_version}" "$(field recorded)"
  fi
  check_eq "upgrade was not refused by the version gate" 0 "$(field upgrade-aborted)"
  check "new package is installed" test "$(field new-status | cut -d- -f1)" = installed
  if is_transitional_or_absent "$(field old-status)"; then
    pass "old package is absent or only the 8.x transitional package ($(field old-status))"
  else
    fail "old package is absent or only the 8.x transitional package (got '$(field old-status)')"
  fi
  check_eq "conffiles of the old package belong to the new package" "${new}|" "$(field conffile-owners)"
  check_eq "postinst runs as a first configure, without a previous version argument" "postinst configure;" "$(field postinst-calls)"
  if [[ "${NGINX_RESTART}" == yes ]]; then
    check_eq "preinst restarts nginx once" 1 "$(field nginx-restarts)"
  else
    check_eq "preinst does not restart nginx" 0 "$(field nginx-restarts)"
  fi
  check_eq "preinst stops the units of the old package" "$(expected_unit_stops)" "$(field unit-stops)"
  check_logging_config_paths
  if [[ -n "${REMOVED_CONFFILES}" ]]; then
    check_eq "unmodified obsolete conffiles are removed" "" "$(field removed-present)"
    check_eq "no backup of unmodified obsolete conffiles" "" "$(field removed-backups)"
  fi
}

scenario_upgrade_same_name() {
  local package="$1" old_version="$2" expected_before="" conffile
  log_info "Scenario: ${package} ${old_version} upgraded to the built ${package}"
  run_case upgrade "${package}" "${package}" "${old_version}"
  check "container run completed" test "$?" -eq 0
  check_eq "old version installed before the upgrade" "installed-${old_version}" "$(field installed-old)"
  for conffile in ${REMOVED_CONFFILES//,/ }; do expected_before+="${conffile}|"; done
  check_eq "obsolete conffile is on disk before the upgrade" "${expected_before}" "$(field removed-before)"
  check_eq "upgrade exit code" 0 "$(field upgrade-rc)"
  check "new package is installed" test "$(field new-status | cut -d- -f1)" = installed
  check "installed version is not the old version" test "$(field new-status)" != "installed-${old_version}"
  check_eq "unmodified obsolete conffile is removed" "" "$(field removed-present)"
  check_eq "no backup of the unmodified obsolete conffile" "" "$(field removed-backups)"
  check "the new package has a logback conffile" test "$(field new-logback-count)" -gt 0
  check_eq "every logback conffile of the new package is installed" "" "$(field new-logback-missing)"
  check_logging_config_paths
}

scenario_upgrade_modified_conffiles() {
  local old="$1" new="$2" old_version="$3" expected_backups="" conffile
  log_info "Scenario: ${old} ${old_version} with locally modified conffiles upgraded to ${new}"
  run_case upgrade-modified "${old}" "${new}" "${old_version}"
  check "container run completed" test "$?" -eq 0
  check_eq "upgrade exit code" 0 "$(field upgrade-rc)"
  check "new package is installed" test "$(field new-status | cut -d- -f1)" = installed
  for conffile in ${REMOVED_CONFFILES//,/ }; do expected_backups+="${conffile}.dpkg-bak|"; done
  check_eq "obsolete conffiles are removed from their path" "" "$(field removed-present)"
  check_eq "modified obsolete conffiles are kept as .dpkg-bak" "${expected_backups}" "$(field removed-backups)"
  check_eq "every logback conffile of the new package is installed" "" "$(field new-logback-missing)"
}

scenario_below_supported() {
  local old="$1" new="$2"
  log_info "Scenario: ${old} ${UNSUPPORTED_VERSION} is below ${LAST_SUPPORTED_VERSION}"
  run_case below-supported "${old}" "${new}" "${UNSUPPORTED_VERSION}"
  check "container run completed" test "$?" -eq 0
  check_eq "old package installed before the upgrade" "installed-${UNSUPPORTED_VERSION}" "$(field installed-old)"
  check "upgrade through the transitional package fails" test "$(field upgrade-rc)" -ne 0
  check_eq "upgrade was refused by the version gate" 1 "$(field upgrade-aborted)"
  check_eq "old package stays at the old version after the failed upgrade" "installed-${UNSUPPORTED_VERSION}" "$(field old-status)"
  check_eq "new package is not installed after the failed upgrade" absent "$(field new-status)"
  check "direct install of the new package fails" test "$(field direct-rc)" -ne 0
  check_eq "preinst of the new package states the supported version" 1 "$(field direct-aborted)"
  check_eq "preinst recorded the version it refused" "${UNSUPPORTED_VERSION}" "$(field direct-recorded)"
  check_eq "new package is not installed after the refused install" absent "$(field direct-new-status)"
}

scenario_fresh_install() {
  local old="$1" new="$2"
  log_info "Scenario: fresh install of ${new}"
  run_case fresh "${old}" "${new}" "${LAST_SUPPORTED_VERSION}"
  check "container run completed" test "$?" -eq 0
  check_eq "install exit code" 0 "$(field install-rc)"
  check_eq "no previous version is recorded" "" "$(field recorded)"
  check "new package is installed" test "$(field new-status | cut -d- -f1)" = installed
  check_eq "old package is not installed" absent "$(field old-status)"
  check_eq "postinst runs as a first configure" "postinst configure;" "$(field postinst-calls)"
  check_eq "nginx is not restarted" 0 "$(field nginx-restarts)"
  check_eq "no unit is stopped" "" "$(field unit-stops)"
}

if [[ -z "${DEB_DIR}" || ! -d "${DEB_DIR}" ]]; then
  log_error "Usage: $0 <deb-dir> [image]"
  exit 2
fi
DEB_DIR="$(cd "${DEB_DIR}" && pwd)"
if [[ -z "${LAST_SUPPORTED_VERSION}" ]]; then
  log_error "LAST_SUPPORTED_VERSION not found in scripts/packages/build-deb.sh"
  exit 2
fi

write_driver
log_info "Image: ${IMAGE}, debs: ${DEB_DIR}, last supported version: ${LAST_SUPPORTED_VERSION}"

for row in "${RENAMES[@]}"; do
  IFS=: read -r OLD_PACKAGE NEW_PACKAGE OLD_LAUNCHER OLD_CONFFILES REMOVED_CONFFILES NGINX_RESTART OLD_UNITS HELPER LOGGING_CONFIG <<<"${row}"
  OLD_DEB="$(find_deb "${OLD_PACKAGE}")"
  NEW_DEB="$(find_deb "${NEW_PACKAGE}")"
  for old_version in "${LAST_SUPPORTED_VERSION}" "${SNAPSHOT_VERSIONS[@]}"; do
    scenario_upgrade "${OLD_PACKAGE}" "${NEW_PACKAGE}" "${old_version}"
    if [[ -n "${REMOVED_CONFFILES}" ]]; then
      scenario_upgrade_modified_conffiles "${OLD_PACKAGE}" "${NEW_PACKAGE}" "${old_version}"
    fi
  done
  if [[ "${HELPER}" == yes ]]; then
    scenario_below_supported "${OLD_PACKAGE}" "${NEW_PACKAGE}"
  fi
  scenario_fresh_install "${OLD_PACKAGE}" "${NEW_PACKAGE}"
done

for row in "${SAME_NAME_UPGRADES[@]}"; do
  IFS=: read -r NEW_PACKAGE REMOVED_CONFFILES <<<"${row}"
  OLD_PACKAGE="${NEW_PACKAGE}"
  OLD_CONFFILES="${REMOVED_CONFFILES}"
  OLD_LAUNCHER=""
  LOGGING_CONFIG=yes
  NEW_DEB="$(find_deb "${NEW_PACKAGE}")"
  OLD_DEB="${NEW_DEB}"
  for old_version in "${SAME_NAME_VERSIONS[@]}"; do
    scenario_upgrade_same_name "${NEW_PACKAGE}" "${old_version}"
    scenario_upgrade_modified_conffiles "${NEW_PACKAGE}" "${NEW_PACKAGE}" "${old_version}"
  done
done

if [[ "${FAILURES}" -ne 0 ]]; then
  log_error "${FAILURES} check(s) failed"
  exit 1
fi
log_success "All checks passed"
