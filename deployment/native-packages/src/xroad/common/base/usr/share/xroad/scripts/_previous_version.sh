#!/bin/bash
# Previous-version helper for packages that replace a package of another name.
# Sourced by the preinst and postinst of the renamed package. Do not run it.
#
# When apt upgrades the old package to its transitional package, dpkg unpacks the transitional package first.
# At the preinst of the renamed package the Version of the old name is then the transitional version, and the
# version that was configured before the upgrade is only in Config-Version. A renamed package arrives as a
# first install, so $2 of its maintainer scripts is empty.
#
# Usage in the preinst:
#   record_previous_version <old-package> <new-package> "$1" "$2"
# Usage in the postinst:
#   previous=$(previous_version <new-package> "$2")
#   ... run the upgrade branches ...
#   forget_previous_version <new-package>

PREVIOUS_VERSION_DIR="${PREVIOUS_VERSION_DIR:-/var/lib/xroad/previous-version}"

# Prints the version of <old-package> that was installed before the current dpkg run, or nothing.
installed_version_of() {
  local old_package="$1" fields status config_version version
  fields=$(dpkg-query -W -f='${db:Status-Status}\t${Config-Version}\t${Version}' "$old_package" 2>/dev/null) || return 0
  IFS=$'\t' read -r status config_version version <<<"$fields"
  case "$status" in
    installed | unpacked | half-configured | half-installed | triggers-awaited | triggers-pending)
      echo "${config_version:-$version}"
      ;;
  esac
}

record_previous_version() {
  local old_package="$1" new_package="$2" action="$3" old_version_arg="${4:-}"
  local state_file="${PREVIOUS_VERSION_DIR}/${new_package}" version

  rm -f "$state_file"
  if [[ "$action" != "install" || -n "$old_version_arg" ]]; then
    return 0
  fi

  version=$(installed_version_of "$old_package")
  if [[ -n "$version" ]]; then
    mkdir -p "$PREVIOUS_VERSION_DIR"
    echo "$version" >"$state_file"
  fi
}

previous_version() {
  local new_package="$1" old_version_arg="${2:-}"
  local state_file="${PREVIOUS_VERSION_DIR}/${new_package}"

  if [[ -n "$old_version_arg" ]]; then
    echo "$old_version_arg"
  elif [[ -r "$state_file" ]]; then
    cat "$state_file"
  fi
}

forget_previous_version() {
  rm -f "${PREVIOUS_VERSION_DIR}/$1"
}
