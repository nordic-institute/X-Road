# Creates the configuration signing key of one source on software token 0 of one Central Server node, through the
# admin API of that node, and activates the new key when it is not active. Signing keys belong to one node of a
# Central Server cluster, and a node generates global configuration only when it has an active key of each source.
# The first key of a source that a node gets becomes the active key of that source, unless the source already has an
# active key. Run the scenario once for each source in which the node has no key.
#
# Variables:  cs_node_host (admin API host of the node), cs_admin_user,
#             source_type (INTERNAL or EXTERNAL),
#             key_name (the label of the new key, for example "Internal signing key")
# Secrets:    cs_admin_password
#
# This file is not part of the combined scenario that run-hurl.sh builds from the scenario directory.
# Run it on its own, with --insecure, --connect-timeout 15 and the variables above. The node must be initialized
# and its software token logged in; cs-node-init.hurl does both.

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

# Add the signing key. The call is not retried: a retry after a lost answer would add a second key.
POST https://{{cs_node_host}}:4000/api/v1/configuration-sources/{{source_type}}/signing-keys
X-XSRF-TOKEN: {{cs_xsrf_token}}
Content-Type: application/json
[Options]
retry: 0
max-time: 120s
{
  "key_label": "{{key_name}}",
  "token_id": 0
}

HTTP 200
[Captures]
key_id: jsonpath "$.id"
key_active: jsonpath "$.active"

# Activate the key when it is not active. A node that is rebuilt under the node name of an earlier node finds the
# source of that node with its active key, so the new key stays inactive, as the UI shows it.
PUT https://{{cs_node_host}}:4000/api/v1/signing-keys/{{key_id}}/activate
X-XSRF-TOKEN: {{cs_xsrf_token}}
[Options]
skip: {{key_active}}
retry: 0
max-time: 120s

HTTP 204

# The node must have an active signing key of the source, the one the global configuration generator reads
GET https://{{cs_node_host}}:4000/api/v1/tokens
X-XSRF-TOKEN: {{cs_xsrf_token}}
[Options]
retry: 12
retry-interval: 5s

HTTP 200
[Asserts]
jsonpath "$[?(@.id == '0')].configuration_signing_keys[?(@.source_type == '{{source_type}}' && @.active == true)]" exists
