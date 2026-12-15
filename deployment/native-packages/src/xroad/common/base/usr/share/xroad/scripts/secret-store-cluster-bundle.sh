#!/bin/bash
#
# Moves the files a new node needs to join the OpenBao cluster: the X-Road OpenBao environment file,
# the unseal keys file and the root token file. The archive also holds this script, so a node without the
# X-Road 8 packages can run it from the bundle. The archive holds secrets: keep it root-only and delete it
# after the import.
#
# Usage: secret-store-cluster-bundle.sh export <file>
#        secret-store-cluster-bundle.sh import <file>
#        secret-store-cluster-bundle.sh check
set -euo pipefail
umask 077

BUNDLE_DIR=/etc/openbao
BUNDLE_NAMES=(xroad-openbao.env unseal-keys root-token)
SCRIPT_NAME=secret-store-cluster-bundle.sh
ARCHIVE_NAMES=("${BUNDLE_NAMES[@]}" "$SCRIPT_NAME")
extract_dir=
partial_file=

cleanup() {
  [ -z "$extract_dir" ] || rm -rf "$extract_dir"
  [ -z "$partial_file" ] || rm -f "$partial_file"
}

die() {
  echo >&2 "$@"
  exit 1
}

usage() {
  die "Usage: $0 export <file> | import <file> | check"
}

# Prints each file that is missing or empty and fails when there is one.
check_files() {
  local name missing=0
  for name in "${BUNDLE_NAMES[@]}"; do
    if [ ! -s "${BUNDLE_DIR}/${name}" ]; then
      echo >&2 "The file ${BUNDLE_DIR}/${name} is missing or empty"
      missing=1
    fi
  done
  return "$missing"
}

export_bundle() {
  local target="$1" name script_dir
  script_dir=$(dirname -- "${BASH_SOURCE[0]:-}")
  [ -f "${script_dir}/${SCRIPT_NAME}" ] || die "Run the export from the installed ${SCRIPT_NAME}"
  check_files || die "Run the export on a node of the cluster"
  [ ! -e "$target" ] || die "Refusing to overwrite ${target}"
  trap cleanup EXIT
  partial_file=$(mktemp "${target}.XXXXXX")
  extract_dir=$(mktemp -d)
  for name in "${BUNDLE_NAMES[@]}"; do
    cp -- "${BUNDLE_DIR}/${name}" "${extract_dir}/${name}"
  done
  cp -- "${script_dir}/${SCRIPT_NAME}" "${extract_dir}/${SCRIPT_NAME}"
  tar -cf "$partial_file" -C "$extract_dir" "${ARCHIVE_NAMES[@]}" || die "Writing the cluster bundle failed"
  mv -f "$partial_file" "$target"
  echo "Wrote the cluster bundle ${target}; it holds secrets, delete it after the import"
}

import_bundle() {
  local source="$1" name existing=0 copy
  [ -f "$source" ] || die "The cluster bundle ${source} does not exist"
  extract_dir=$(mktemp -d)
  trap cleanup EXIT
  copy="${extract_dir}/bundle.tar"
  cp -- "$source" "$copy"
  [ "$(tar -tf "$copy" | sort)" = "$(printf '%s\n' "${ARCHIVE_NAMES[@]}" | sort)" ] ||
    die "The cluster bundle ${source} must hold exactly: ${ARCHIVE_NAMES[*]}"
  for name in "${BUNDLE_NAMES[@]}"; do
    if [ -e "${BUNDLE_DIR}/${name}" ] || [ -L "${BUNDLE_DIR}/${name}" ]; then
      echo >&2 "Refusing to overwrite ${BUNDLE_DIR}/${name}"
      existing=1
    fi
  done
  [ "$existing" -eq 0 ] || die "Nothing was imported"

  mkdir "${extract_dir}/files"
  tar -xf "$copy" -C "${extract_dir}/files" "${BUNDLE_NAMES[@]}"
  for name in "${BUNDLE_NAMES[@]}"; do
    if [ ! -f "${extract_dir}/files/${name}" ] || [ -L "${extract_dir}/files/${name}" ] || [ ! -s "${extract_dir}/files/${name}" ]; then
      die "The cluster bundle entry ${name} is not a regular, non-empty file; nothing was imported"
    fi
  done
  [ -d "$BUNDLE_DIR" ] || install -d -m 0755 -o root -g root "$BUNDLE_DIR"
  for name in "${BUNDLE_NAMES[@]}"; do
    if ! install -m 0600 -o root -g root "${extract_dir}/files/${name}" "${BUNDLE_DIR}/${name}"; then
      (cd "$BUNDLE_DIR" && rm -f -- "${BUNDLE_NAMES[@]}")
      die "Installing ${BUNDLE_DIR}/${name} failed; nothing was imported"
    fi
  done
  echo "Imported the cluster bundle into ${BUNDLE_DIR}"
}

case "${1:-}" in
  export)
    [ $# -eq 2 ] || usage
    export_bundle "$2"
    ;;
  import)
    [ $# -eq 2 ] || usage
    import_bundle "$2"
    ;;
  check)
    [ $# -eq 1 ] || usage
    check_files
    ;;
  *)
    usage
    ;;
esac
