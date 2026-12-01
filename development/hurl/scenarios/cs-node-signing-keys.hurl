# Creates the INTERNAL and the EXTERNAL configuration signing key on software token 0 of one Central Server node,
# through the admin API of that node. Signing keys belong to one node of a Central Server cluster, and a node
# generates global configuration only when it has an active key of each source. The first key of a source that a
# node gets becomes the active key of that source.
#
# Variables:  cs_node_host (admin API host of the node), cs_admin_user,
#             skip_internal_key, skip_external_key (true or false: true leaves that source alone, because the node
#             already has a key for it; the caller reads the keys of the node and decides)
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
