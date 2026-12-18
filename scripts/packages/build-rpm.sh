#!/bin/bash
set -e

LAST_SUPPORTED_VERSION=7.8.0

XROAD_HOME="$(cd "$(dirname "$0")/../.." && pwd)"
source "${XROAD_HOME}/scripts/lib/base-script.sh"
source "${XROAD_HOME}/scripts/lib/version-format.sh"

GRADLE_VERSION="$(read_gradle_property xroadVersion "${XROAD_HOME}/src/gradle.properties")"
version_is_valid "${GRADLE_VERSION}" || errorExit "xroadVersion in ${XROAD_HOME}/src/gradle.properties is missing or not a valid version: '${GRADLE_VERSION}'"
VERSION="$(version_rpm "${GRADLE_VERSION}")"

if [[ ${1:-} == "--print-version" ]]; then
  echo "$VERSION"
  exit 0
fi

# Global variable to determine if text coloring is enabled
isTextColoringEnabled=$(command -v tput >/dev/null && tput setaf 1 &>/dev/null && echo true || echo false)

warn() {
  if $isTextColoringEnabled; then
    echo "$(tput setaf 3)*** $*$(tput sgr0)"
  else
    echo "*** $*"
  fi
}

if [[ $1 == "-release" ]] ; then
  RELEASE=1
  FILES="xroad-*.spec"
  CMD="bb"
else
  RELEASE=0

  # version was not given, use empty
  if [ -z "$1" ]; then
    DATE="$(date --utc --date @"$(git show -s --format=%ct || date +%s)" +'%Y%m%d%H%M%S')"
    HASH="$(git show -s --format=git%h --abbrev=7 || echo 'local')"
    SNAPSHOT=.$DATE$HASH
    FILES=${1-'xroad-*.spec'}
  else
    SNAPSHOT=."$1"
    FILES='xroad-*.spec'
  fi

  CMD=${2-bb}
fi

warn "using packageVersion $SNAPSHOT"

DIR=$(cd "$(dirname "$0")/../../deployment/native-packages" && pwd)
cd "$DIR"

RHEL_VER="$(rpm -E %rhel 2>/dev/null)"
if ! [[ "$RHEL_VER" =~ ^[0-9]+$ ]]; then
  RHEL_VER="$(. /etc/os-release && echo "${VERSION_ID%%.*}")"
fi
REDHAT_BUILD="build/xroad/redhat-el${RHEL_VER}"
RPM_STAGE="${DIR}/build/xroad/rpm-el${RHEL_VER}"
RPM_OUT="${DIR}/build/rhel/${RHEL_VER}"

mkdir -p build/xroad
rm -rf "$REDHAT_BUILD" "$RPM_STAGE"
cp -a src/xroad/redhat "$REDHAT_BUILD"

if [[ -z "$SNAPSHOT" ]]; then
  macro_snapshot=()
  compress=w9.gzdio
else
  macro_snapshot=(--define "snapshot $SNAPSHOT")
  compress=w1.gzdio
fi

ROOT=${DIR}/${REDHAT_BUILD}

HOST_ARCH="$(uname -m)"
if [[ "$HOST_ARCH" == "x86_64" ]]; then
    CROSS_TARGET="aarch64"
else
    CROSS_TARGET="x86_64"
fi

# Pass 1: build all packages for host arch (noarch + signer for host arch)
warn "Pass 1: building all packages for $HOST_ARCH..."
rpmbuild \
    --define "last_supported_version $LAST_SUPPORTED_VERSION" \
    --define "xroad_version $VERSION" \
    --define "rel $RELEASE" \
    "${macro_snapshot[@]}" \
    --define "_topdir $ROOT" \
    --define "srcdir $DIR/src/xroad" \
    --define "_rpmdir ${RPM_STAGE}" \
    --define "_binary_payload $compress" \
    -"${CMD}" "${ROOT}/SPECS/"${FILES}
warn "Pass 1: $HOST_ARCH build finished."

# Pass 2: build xroad-signer for the other architecture
warn "Pass 2: cross-building xroad-signer for $CROSS_TARGET..."
rpmbuild \
    --define "last_supported_version $LAST_SUPPORTED_VERSION" \
    --define "xroad_version $VERSION" \
    --define "rel $RELEASE" \
    "${macro_snapshot[@]}" \
    --define "_topdir $ROOT" \
    --define "srcdir $DIR/src/xroad" \
    --define "_rpmdir ${RPM_STAGE}" \
    --define "_binary_payload $compress" \
    --define "__strip /bin/true" \
    --target "$CROSS_TARGET" \
    -bb "${ROOT}/SPECS/xroad-signer.spec"
warn "Pass 2: $CROSS_TARGET cross-build finished."

# Both passes succeeded: replace the served package set with the staged one.
mkdir -p "$(dirname "$RPM_OUT")"
rm -rf "$RPM_OUT"
mv "$RPM_STAGE" "$RPM_OUT"
