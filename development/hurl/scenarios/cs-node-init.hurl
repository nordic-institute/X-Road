# Initializes one Central Server node through its admin API, logs its software token in and enables
# signer autologin. Every step tolerates a rerun on an initialized node.
#
# Variables:  cs_node_host (admin API host of the node, also stored as its Central Server address),
#             cs_admin_user, cs_instance_identifier,
#             skip_autologin (true or false: true skips the signer autologin property, which the X-Road 7
#             admin API does not have)
# Secrets:    cs_admin_password, cs_token_pin (the PIN must be safe inside a JSON string: no " or \)
#
# This file is not part of the combined scenario that run-hurl.sh builds from the scenario directory.
# Run it on its own, once per node, with --insecure, --connect-timeout 15 and the variables above.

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

# Wait until the node knows its initialization status
GET https://{{cs_node_host}}:4000/api/v1/initialization/status
X-XSRF-TOKEN: {{cs_xsrf_token}}
[Options]
retry: 24
retry-interval: 5s

HTTP 200
[Asserts]
jsonpath "$.software_token_init_status" != "UNKNOWN"

# Initialize the node. Key generation runs inside this call, so the call may take long, and it is not
# retried. An initialized node answers 409, and a 409 can also follow a failed token initialization,
# so the status read below decides whether the initialization went through.
POST https://{{cs_node_host}}:4000/api/v1/initialization
X-XSRF-TOKEN: {{cs_xsrf_token}}
Content-Type: application/json
[Options]
retry: 0
max-time: 600s
{
  "software_token_pin": "{{cs_token_pin}}",
  "instance_identifier": "{{cs_instance_identifier}}",
  "central_server_address": "{{cs_node_host}}"
}

HTTP *
[Asserts]
status toString matches "^(200|409)$"

# The node must be initialized with the expected identifier and an address
GET https://{{cs_node_host}}:4000/api/v1/initialization/status
X-XSRF-TOKEN: {{cs_xsrf_token}}
[Options]
retry: 36
retry-interval: 5s

HTTP 200
[Asserts]
jsonpath "$.software_token_init_status" == "INITIALIZED"
jsonpath "$.instance_identifier" == "{{cs_instance_identifier}}"
jsonpath "$.central_server_address" isString
jsonpath "$.central_server_address" != ""

# Log in the software token. A token that is already logged in refuses the login, so any answer is accepted
# and the token state is asserted below.
PUT https://{{cs_node_host}}:4000/api/v1/tokens/0/login
X-XSRF-TOKEN: {{cs_xsrf_token}}
Content-Type: application/json
{
  "password": "{{cs_token_pin}}"
}

HTTP *

# Log the software token in after every signer start; the row is shared by all nodes of a cluster
PATCH https://{{cs_node_host}}:4000/api/v1/system/property
X-XSRF-TOKEN: {{cs_xsrf_token}}
Content-Type: application/json
[Options]
skip: {{skip_autologin}}
{
  "property_name": "xroad.signer.autologin.enabled",
  "property_value": "true"
}

HTTP 204

# Wait until the software token is logged in
GET https://{{cs_node_host}}:4000/api/v1/tokens
X-XSRF-TOKEN: {{cs_xsrf_token}}
[Options]
retry: 36
retry-interval: 5s

HTTP 200
[Asserts]
jsonpath "$[?(@.id == '0' && @.logged_in == true)]" exists
