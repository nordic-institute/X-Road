#!/usr/bin/env bash
# Switches the runner's Docker daemon from the containerd image store to the classic image store.
#
# On the xrd-runner-8c runners (ubuntu-26.04, Docker 29, containerd image store), the archives that
# `docker save` wrote had no readable config or layer blobs, so the layer scan
# (scripts/images/test-mirror-layer-leak.sh) could not read them. The same scan passed on the classic
# image store. The runner-side trigger is not known.
# The switch writes {"features":{"containerd-snapshotter":false}} into /etc/docker/daemon.json, keeps
# the other settings of an existing file, and restarts the daemon. Images pulled or built before the
# switch are not visible afterwards, so run this before the first Docker use of the job.
# Does nothing when the daemon already uses the classic store. Fails when the daemon cannot be reached
# and when it still reports the containerd image store after the restart.

set -euo pipefail

DAEMON_JSON="/etc/docker/daemon.json"
CONTAINERD_DRIVER_MARKER="io.containerd.snapshotter.v1"

uses_containerd_store() {
  local info
  if ! info="$(docker info --format '{{ .DriverStatus }}' 2>&1)"; then
    echo "Cannot reach the Docker daemon: ${info}" >&2
    exit 1
  fi
  [[ "${info}" == *"${CONTAINERD_DRIVER_MARKER}"* ]]
}

wait_for_daemon() {
  local waited=0
  while ((waited < 60)); do
    if docker info >/dev/null 2>&1; then return 0; fi
    sleep 2
    waited=$((waited + 2))
  done
  echo "The Docker daemon did not come back after the restart" >&2
  return 1
}

if ! uses_containerd_store; then
  echo "The Docker daemon already uses the classic image store"
  exit 0
fi

echo "Switching the Docker daemon to the classic image store"
work_dir="$(mktemp -d)"
trap 'rm -rf "${work_dir}"' EXIT

if sudo test -s "${DAEMON_JSON}"; then
  sudo cat "${DAEMON_JSON}" | jq '.features["containerd-snapshotter"] = false' >"${work_dir}/daemon.json"
else
  echo '{"features":{"containerd-snapshotter":false}}' >"${work_dir}/daemon.json"
fi

sudo install -D -m 0644 -o root -g root "${work_dir}/daemon.json" "${DAEMON_JSON}"
sudo systemctl restart docker
wait_for_daemon

if uses_containerd_store; then
  echo "The Docker daemon still uses the containerd image store after the switch" >&2
  exit 1
fi
echo "The Docker daemon uses the classic image store"
