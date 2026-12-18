# Logs the software token of one initialized Central Server node in through its admin API. The login stores the PIN
# for the signer; it does not enable signer autologin. A token that is already logged in is accepted.
#
# Variables:  cs_node_host (admin API host of the node), cs_admin_user
# Secrets:    cs_admin_password, cs_token_pin (the PIN must be safe inside a JSON string: no " or \)
#
# This file is not part of the combined scenario that run-hurl.sh builds from the scenario directory.
# Run it on its own, once per node, with --insecure, --connect-timeout 15 and the variables above, for example
# through CS_INIT_SCENARIO of scripts/env-lxd/cluster/init-nodes.sh.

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

# Log in the software token. A token that is already logged in refuses the login, so any answer is accepted
# and the token state is asserted below.
PUT https://{{cs_node_host}}:4000/api/v1/tokens/0/login
X-XSRF-TOKEN: {{cs_xsrf_token}}
Content-Type: application/json
{
  "password": "{{cs_token_pin}}"
}

HTTP *

# Wait until the software token is logged in
GET https://{{cs_node_host}}:4000/api/v1/tokens
X-XSRF-TOKEN: {{cs_xsrf_token}}
[Options]
retry: 36
retry-interval: 5s

HTTP 200
[Asserts]
jsonpath "$[?(@.id == '0' && @.logged_in == true)]" exists
