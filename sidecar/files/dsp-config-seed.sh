#!/bin/bash
#############################################################################
#
# X-Road Security Server sidecar DSP configuration seed.
#
# The admin-service's own data space participant-context provisioning worker
# (DataspaceParticipantProvisioningWorker) calls the identity-hub and
# ds-control-plane provisioning gRPC services to create/inspect participant
# contexts. Both processes are always co-located in the sidecar container, so
# this seeds both hosts to 127.0.0.1 (not operator-configurable: there is no
# sidecar shape where they would run anywhere else).
#
# Contract:
#   in  - /etc/xroad/db.properties (serverconf connection info, written by
#         xroad-proxy's setup_serverconf_db.sh before this script runs)
#   out - the two host rows in serverconf's DB configuration properties, each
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

seed_property_if_absent "xroad.common-rpc.channel.control-plane.host" "127.0.0.1"

seed_property_if_absent "xroad.dataspace.identity-hub-provisioning.rpc.host" "127.0.0.1"
