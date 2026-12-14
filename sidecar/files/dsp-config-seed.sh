#!/bin/bash
#############################################################################
#
# X-Road Security Server sidecar DSP configuration seed.
#
# The admin-service's own data space participant-context provisioning worker
# (DataspaceParticipantProvisioningWorker) reads a set of
# xroad.proxy-ui-api.dataspace.* rows - identity-hub-url has no built-in
# default; its host, when set, is the identity hub host used in preference to
# the registered address, and the connector TLS certificate must name it too.
# This script seeds it only when the operator passes it; otherwise the
# registered address is used for everything.
#
# The same worker also calls the identity-hub and ds-control-plane
# provisioning gRPC services to create/inspect participant contexts. Both
# processes are always co-located in the sidecar container, so this seeds both
# hosts to 127.0.0.1 (not operator-configurable: there is no sidecar shape
# where they would run anywhere else).
#
# Contract:
#   in  - XROAD_DATASPACE_IDENTITY_HUB_URL (optional; when unset or empty,
#           identity-hub-url is not seeded and the registered address is used.
#           Set it only when peers reach this container's identity-hub at
#           another address, e.g. a shared network alias)
#         /etc/xroad/db.properties (serverconf connection info, written by
#         xroad-proxy's setup_serverconf_db.sh before this script runs)
#   out - the rows above in serverconf's DB configuration properties, each
#         inserted only if absent; an existing row (operator-set, or seeded
#         on an earlier boot) is left untouched. The row writes and the
#         serverconf connection details come from the packaged
#         /usr/share/xroad/scripts/db_property.sh, whose --if-absent mode
#         provides the never-overwrite semantics.
#
#############################################################################
set -euo pipefail

log() { echo "$(date --utc -Iseconds) INFO [dsp-config-seed] $*"; }

seed_property_if_absent() {
  local key="$1" value="$2"
  log "Seeding ${key} unless the row already exists"
  /usr/share/xroad/scripts/db_property.sh set --if-absent -- "$key" "$value"
}

if [[ -n "${XROAD_DATASPACE_IDENTITY_HUB_URL:-}" ]]; then
  seed_property_if_absent "xroad.proxy-ui-api.dataspace.identity-hub-url" "${XROAD_DATASPACE_IDENTITY_HUB_URL}"
else
  log "XROAD_DATASPACE_IDENTITY_HUB_URL is not set: leaving identity-hub-url unset, the registered address is used"
fi

seed_property_if_absent "xroad.common-rpc.channel.control-plane.host" "127.0.0.1"

seed_property_if_absent "xroad.dataspace.identity-hub-provisioning.rpc.host" "127.0.0.1"
