# Creates the INTERNAL and the EXTERNAL configuration signing key on software token 0 of one Central Server node,
# through the admin API of that node, and activates each new key that is not active. Signing keys belong to one
# node of a Central Server cluster, and a node generates global configuration only when it has an active key of
# each source. The first key of a source that a node gets becomes the active key of that source, unless the
# source already has an active key.
#
# Variables:  cs_node_host (admin API host of the node), cs_admin_user,
#             skip_internal_key, skip_external_key (true or false: true leaves that source alone, because the node
#             already has a key for it; the caller reads the keys of the node and decides),
#             internal_key_id, internal_key_active, external_key_id, external_key_active (defaults for the
#             requests that a skipped key request skips: pass active true; a key request that runs replaces them
#             with the id and the active flag of the new key, and the activation request runs when the key is not
#             active)
# Secrets:    cs_admin_password
#
# This file is not part of the combined scenario that run-hurl.sh builds from the scenario directory.
# Run it on its own, once per node, with --insecure, --connect-timeout 15 and the variables above. The node must be
# initialized and its software token logged in; cs-node-init.hurl does both.

# Log in to the admin API
POST https://{{cs_node_host}}:4000/login
[Options]
retry: 10
retry-interval: 5s
[FormParams]
username: {{cs_admin_user}}
password: {{cs_admin_password}}

HTTP 200
[Captures]
cs_xsrf_token: cookie "XSRF-TOKEN"

# Add the internal signing key. The call is not retried: a retry after a lost answer would add a second key.
POST https://{{cs_node_host}}:4000/api/v1/configuration-sources/INTERNAL/signing-keys
X-XSRF-TOKEN: {{cs_xsrf_token}}
Content-Type: application/json
[Options]
skip: {{skip_internal_key}}
retry: 0
max-time: 120s
{
  "key_label": "Internal signing key",
  "token_id": 0
}

HTTP 200
[Captures]
internal_key_id: jsonpath "$.id"
internal_key_active: jsonpath "$.active"

# Activate the internal key when it is not active. A node that is rebuilt under the node name of an earlier node
# finds the source of that node with its active key, so the new key stays inactive, as the UI shows it.
PUT https://{{cs_node_host}}:4000/api/v1/signing-keys/{{internal_key_id}}/activate
X-XSRF-TOKEN: {{cs_xsrf_token}}
[Options]
skip: {{internal_key_active}}
retry: 0
max-time: 120s

HTTP 204

# Add the external signing key
POST https://{{cs_node_host}}:4000/api/v1/configuration-sources/EXTERNAL/signing-keys
X-XSRF-TOKEN: {{cs_xsrf_token}}
Content-Type: application/json
[Options]
skip: {{skip_external_key}}
retry: 0
max-time: 120s
{
  "key_label": "External signing key",
  "token_id": 0
}

HTTP 200
[Captures]
external_key_id: jsonpath "$.id"
external_key_active: jsonpath "$.active"

PUT https://{{cs_node_host}}:4000/api/v1/signing-keys/{{external_key_id}}/activate
X-XSRF-TOKEN: {{cs_xsrf_token}}
[Options]
skip: {{external_key_active}}
retry: 0
max-time: 120s

HTTP 204

# The node must have an active signing key of each source, the one the global configuration generator reads
GET https://{{cs_node_host}}:4000/api/v1/tokens
X-XSRF-TOKEN: {{cs_xsrf_token}}
[Options]
retry: 12
retry-interval: 5s

HTTP 200
[Asserts]
jsonpath "$[?(@.id == '0')].configuration_signing_keys[?(@.source_type == 'INTERNAL' && @.active == true)]" exists
jsonpath "$[?(@.id == '0')].configuration_signing_keys[?(@.source_type == 'EXTERNAL' && @.active == true)]" exists
