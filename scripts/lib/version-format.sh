#!/usr/bin/env bash
# Version rules shared by the release scripts. Source this file; do not run it.
#
# A version is x.y.z or x.y.z-qualifier, where the qualifier is lowercase letters followed by digits
# (rc1, beta2). Each function below prints one consumer form of a valid version.

# bash 5.x tilde-expands a quoted ~ in the replacement of ${var/pattern/replacement}.
TILDE='~'
VERSION_PATTERN='^[0-9]+\.[0-9]+\.[0-9]+(-[a-z]+[0-9]+)?$'

version_is_valid() {
  [[ "${1:-}" =~ ${VERSION_PATTERN} ]]
}

version_is_plain() {
  [[ "${1:-}" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]
}

# Prints the x.y.z part of a valid version.
version_base() {
  printf '%s\n' "${1%%-*}"
}

version_gradle() {
  printf '%s\n' "$1"
}

version_debian() {
  printf '%s-0\n' "${1/-/${TILDE}}"
}

version_rpm() {
  printf '%s\n' "${1/-/${TILDE}}"
}

# Params: version, build type (SNAPSHOT or RELEASE)
version_image_tag() {
  if [[ "$2" == "SNAPSHOT" ]]; then
    printf '%s-SNAPSHOT\n' "$1"
  else
    printf '%s\n' "$1"
  fi
}
