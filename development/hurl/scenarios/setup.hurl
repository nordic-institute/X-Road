# Check that the Central Server UI is up and running
GET https://{{cs_host}}:4000

HTTP 200

# Log in to the Central Server
POST https://{{cs_host}}:4000/login
[FormParams]
username: {{ui_username}}
password: {{ui_password}}

HTTP 200
[Captures]
cs_xsrf_token: cookie "XSRF-TOKEN"

# Initialize Central Server
POST https://{{cs_host}}:4000/api/v1/initialization
X-XSRF-TOKEN: {{cs_xsrf_token}}
Content-Type: application/json
{
  "software_token_pin": "{{token_pin}}",
  "instance_identifier": "{{xroad_instance}}",
  "central_server_address": "{{cs_host}}"
}

# TODO: The Central Server currently returns the incorrect HTTP code, the documentation notes that it should be "201":
# https://github.com/nordic-institute/X-Road/blob/6ef2d9e83287ccb281b0cc27ba663a5ae8c4aa16/src/central-server/openapi-model/src/main/resources/openapi-definition.yaml#L1344
HTTP 200

# Set the Issuer Service host; the initialize call below refuses until it is set.
PUT https://{{cs_host}}:4000/api/v1/issuer-service/host
X-XSRF-TOKEN: {{cs_xsrf_token}}
Content-Type: application/json
[Options]
skip: {{skip_issuer_service}}
{
  "host": "{{is_host}}"
}

HTTP 200

# Add member classes to Central Server
POST https://{{cs_host}}:4000/api/v1/member-classes
X-XSRF-TOKEN: {{cs_xsrf_token}}
Content-Type: application/json
{
  "code": "{{member_class}}",
  "description": "Commercial"
}

POST https://{{cs_host}}:4000/api/v1/member-classes
X-XSRF-TOKEN: {{cs_xsrf_token}}
Content-Type: application/json
{
  "code": "GOV",
  "description": "Governmental organisations"
}

POST https://{{cs_host}}:4000/api/v1/member-classes
X-XSRF-TOKEN: {{cs_xsrf_token}}
Content-Type: application/json
{
  "code": "ORG",
  "description": "Non-profit organisations"
}

HTTP 201

# Log in Central Server token
PUT https://{{cs_host}}:4000/api/v1/tokens/0/login
X-XSRF-TOKEN: {{cs_xsrf_token}}
Content-Type: application/json
{
  "password": "{{token_pin}}"
}

HTTP *

# Add internal signing key to Central Server
POST https://{{cs_host}}:4000/api/v1/configuration-sources/INTERNAL/signing-keys
X-XSRF-TOKEN: {{cs_xsrf_token}}
Content-Type: application/json
{
  "key_label": "Internal signing key",
  "token_id": 0
}

# TODO: The Central Server currently returns the incorrect HTTP code, the documentation notes that it should be "201":
# https://github.com/nordic-institute/X-Road/blob/6ef2d9e83287ccb281b0cc27ba663a5ae8c4aa16/src/central-server/openapi-model/src/main/resources/openapi-definition.yaml#L1051
HTTP 200

# Add external signing key to Central Server
POST https://{{cs_host}}:4000/api/v1/configuration-sources/EXTERNAL/signing-keys
X-XSRF-TOKEN: {{cs_xsrf_token}}
Content-Type: application/json
{
  "key_label": "External signing key",
  "token_id": 0
}

# TODO: The Central Server currently returns the incorrect HTTP code, the documentation notes that it should be "201":
# https://github.com/nordic-institute/X-Road/blob/6ef2d9e83287ccb281b0cc27ba663a5ae8c4aa16/src/central-server/openapi-model/src/main/resources/openapi-definition.yaml#L1051
HTTP 200

# Add member to Central Server
POST https://{{cs_host}}:4000/api/v1/members
X-XSRF-TOKEN: {{cs_xsrf_token}}
Content-Type: application/json
#[Cookies]
#JSESSIONID: {{cssessid}}
#XSRF-TOKEN: {{cs_xsrf_token}}
{
  "member_id": {
    "member_class": "{{member_class}}",
    "member_code": "{{ss0_member_code}}"
  },
  "member_name": "Test member"
}

HTTP 201

# Add SS1 member to Central Server
POST https://{{cs_host}}:4000/api/v1/members
X-XSRF-TOKEN: {{cs_xsrf_token}}
Content-Type: application/json
{
  "member_id": {
    "member_class": "{{member_class}}",
    "member_code": "{{ss1_member_code}}"
  },
  "member_name": "Test client"
}

HTTP 201

# Add management subsystem for the SS0 member to Central Server
POST https://{{cs_host}}:4000/api/v1/subsystems
X-XSRF-TOKEN: {{cs_xsrf_token}}
Content-Type: application/json
#[Cookies]
#JSESSIONID: {{cssessid}}
#XSRF-TOKEN: {{cs_xsrf_token}}
{
  "subsystem_id": {
    "member_class": "{{member_class}}",
    "member_code": "{{ss0_member_code}}",
    "subsystem_code": "MANAGEMENT"
  }
}

HTTP 201


# Set management subsystem for the SS0 member as the management service for the Central Server
PATCH https://{{cs_host}}:4000/api/v1/management-services-configuration
X-XSRF-TOKEN: {{cs_xsrf_token}}
Content-Type: application/json
#[Cookies]
#JSESSIONID: {{cssessid}}
#XSRF-TOKEN: {{cs_xsrf_token}}
{
  "service_provider_id": "{{xroad_instance}}:{{member_class}}:{{ss0_member_code}}:MANAGEMENT"
}

HTTP 200

# Add test CA to Central Server configuration
POST https://{{cs_host}}:4000/api/v1/certification-services
X-XSRF-TOKEN: {{cs_xsrf_token}}
[MultipartFormData]
certificate_profile_info: ee.ria.xroad.common.certificateprofile.impl.FiVRKCertificateProfileInfoProvider
tls_auth: false
default_csr_format: DER
acme_server_directory_url: http://{{ca_host}}:8887
certificate: file,ca/ca.pem;

HTTP 201

[Captures]
ca_id: jsonpath "$.id"

# Add OCSP to test CA in the Central Server configuration
POST https://{{cs_host}}:4000/api/v1/certification-services/{{ca_id}}/ocsp-responders
X-XSRF-TOKEN: {{cs_xsrf_token}}
[MultipartFormData]
url: http://{{ca_host}}:8888
cost_type: FREE
certificate: file,ca/ocsp.pem;

HTTP 201

# Add TSA to the Central Server
POST https://{{cs_host}}:4000/api/v1/timestamping-services
X-XSRF-TOKEN: {{cs_xsrf_token}}
[MultipartFormData]
url: http://{{ca_host}}:8899
cost_type: FREE
certificate: file,ca/tsa.pem;


# Register the DataSpace TLS CA in globalconf's approvedConnectorTlsCA — a list separate from the
# certification-services (member approvedCA) registration above; ds-* outbound HTTPS trust is never
# derived from the member CA list. `ds_tls_ca_file` is environment-supplied (compose/ansible variable)
# since the right trust anchor differs per environment: a self-signed leaf in Docker e2e, the shared
# test CA in LXD. Must precede any ds-* traffic (the did.json polling below) — the fail-closed trust
# reloader only picks the registration up on a later reload cycle.
POST https://{{cs_host}}:4000/api/v1/ds-tls-certification-authorities
X-XSRF-TOKEN: {{cs_xsrf_token}}
[MultipartFormData]
name: Test DS TLS CA
certificate: file,{{ds_tls_ca_file}};

HTTP 201

# Provision the Central Server's DS TLS certificate through the admin API (the slice the
# co-located Issuer Service serves from OpenBao): generate the server-side key, fetch a
# DN-only CSR, sign it at the test CA for the host names the server reports as required (the CA
# attaches SANs from order metadata — the CSR carries none by design), upload the certificate and
# check that it covers every required name. Without the Issuer Service the server reports no
# names, so every step of the block is skipped.
# The ds-* processes boot without HTTPS while the vault slot is empty and open their
# HTTPS endpoints once this lands; every ds-* convergence gate below runs after it.
POST https://{{cs_host}}:4000/api/v1/ds-tls-certificate/key
X-XSRF-TOKEN: {{cs_xsrf_token}}
[Options]
skip: {{skip_issuer_service}}

HTTP 201

# Read the host names the certificate must cover; the capture turns ["a","b"] into a,DNS:b.
GET https://{{cs_host}}:4000/api/v1/ds-tls-certificate/enrollment-status
X-XSRF-TOKEN: {{cs_xsrf_token}}
[Options]
skip: {{skip_issuer_service}}
retry: 60
retry-interval: 5000

HTTP 200
[Captures]
cs_ds_tls_required: body regex /"required_hostnames":\[([^\]]*)\]/ replace "\"" "" replace "," ",DNS:"
[Asserts]
jsonpath "$.required_hostnames" count > 0

POST https://{{cs_host}}:4000/api/v1/ds-tls-certificate/csr
X-XSRF-TOKEN: {{cs_xsrf_token}}
Content-Type: application/json
[Options]
skip: {{skip_issuer_service}}
{
  "name": "{{cs_ds_tls_dn}}"
}

HTTP 200

[Captures]
cs_ds_tls_csr: body

# Sign the DS TLS CSR (note that the test CA needs filename so we can't just send it under
# [FormMultiPart] as we do with the other requests)
POST http://{{ca_host}}:8888/testca/sign
Content-Type: multipart/form-data; boundary=certboundary
[Options]
skip: {{skip_issuer_service}}
output: cs_ds_tls_cert.pem
```
--certboundary
Content-Disposition: form-data; name="type"

auth
--certboundary
Content-Disposition: form-data; name="san"

DNS:{{cs_ds_tls_required}}{{ds_tls_extra_names}}
--certboundary
Content-Disposition: form-data; name="certreq"; filename="ds-tls.csr.pem"

{{cs_ds_tls_csr}}
--certboundary--
```

HTTP 200

POST https://{{cs_host}}:4000/api/v1/ds-tls-certificate/certificate
X-XSRF-TOKEN: {{cs_xsrf_token}}
[Options]
skip: {{skip_issuer_service}}
[MultipartFormData]
certificate: file,cs_ds_tls_cert.pem;

HTTP 200

GET https://{{cs_host}}:4000/api/v1/ds-tls-certificate/enrollment-status
X-XSRF-TOKEN: {{cs_xsrf_token}}
[Options]
skip: {{skip_issuer_service}}

HTTP 200
[Asserts]
jsonpath "$.required_hostnames" count > 0
jsonpath "$.uncovered_hostnames" count == 0

# Initialize the Issuer Service now that the connector TLS certificate is in place, then wait
# until the issuer identity is bound. Bounded by retries so a broken Issuer Service fails this
# script instead of hanging it. 409 ("already bound" or "already running") is accepted too, so a
# re-run against an already-bound issuer stays idempotent.
POST https://{{cs_host}}:4000/api/v1/issuer-service/initialize
X-XSRF-TOKEN: {{cs_xsrf_token}}
[Options]
skip: {{skip_issuer_service}}

HTTP *
[Asserts]
status toString matches "^(202|409)$"

# A host-not-set or certificate-not-ready environment is refused by the call above too (still
# matched by the broad 409 check), so check the real prerequisites here and fail within one
# request instead of waiting out the bound-wait retries below.
GET https://{{cs_host}}:4000/api/v1/issuer-service
X-XSRF-TOKEN: {{cs_xsrf_token}}
[Options]
skip: {{skip_issuer_service}}

HTTP 200
[Asserts]
jsonpath "$.host_set" == true
jsonpath "$.certificate_ready" == true

GET https://{{cs_host}}:4000/api/v1/issuer-service
X-XSRF-TOKEN: {{cs_xsrf_token}}
[Options]
skip: {{skip_issuer_service}}
retry: 30
retry-interval: 5000

HTTP 200
[Asserts]
jsonpath "$.bound" == true

# Download global configuration anchor from Central Server
GET https://{{cs_host}}:4000/api/v1/configuration-sources/INTERNAL/anchor/download
X-XSRF-TOKEN: {{cs_xsrf_token}}
[Options]
output: gconf_anchor.xml

HTTP 200

# Initialize management Security Server

# Check that the Security Server UI is up and running. The ss0 stack is
# created by the test harness after this script is already running, so retry
# through the window where the host does not yet resolve.
GET https://{{ss0_host}}:4000
[Options]
retry: 90
retry-interval: 10000
HTTP 200

# Bootstrap the initial admin user (no-op once one exists)
POST https://{{ss0_host}}:4000/api/v1/initialization/admin-user
Content-Type: application/json
{
  "username": "{{ui_username}}",
  "password": "{{ui_password}}"
}
HTTP *
[Asserts]
status toString matches "^(201|409)$"

# Log in to the Security Server
POST https://{{ss0_host}}:4000/login
[FormParams]
username: {{ui_username}}
password: {{ui_password}}

HTTP 200
[Captures]
ss0_xsrf_token: cookie "XSRF-TOKEN"

# Add configuration anchor
POST https://{{ss0_host}}:4000/api/v1/system/anchor
X-XSRF-TOKEN: {{ss0_xsrf_token}}
[MultipartFormData]
anchor: file,gconf_anchor.xml;

HTTP 201

# Initialize management Security Server
POST https://{{ss0_host}}:4000/api/v1/initialization
X-XSRF-TOKEN: {{ss0_xsrf_token}}
Content-Type: application/json
{
  "owner_member_class": "{{member_class}}",
  "owner_member_code": "{{ss0_member_code}}",
  "security_server_code": "SS0",
  "software_token_pin": "{{token_pin}}",
  "ignore_warnings": true
}

HTTP 201

# Log in to the Security Servers token
PUT https://{{ss0_host}}:4000/api/v1/tokens/0/login
X-XSRF-TOKEN: {{ss0_xsrf_token}}
Content-Type: application/json
{
  "password": "{{token_pin}}"
}

HTTP *

# Get the CA name
GET https://{{ss0_host}}:4000/api/v1/certificate-authorities
X-XSRF-TOKEN: {{ss0_xsrf_token}}

HTTP 200

[Captures]
ca_name: jsonpath "$[0].name"

# Add auth key to the Security Server token
POST https://{{ss0_host}}:4000/api/v1/tokens/0/keys-with-csrs
X-XSRF-TOKEN: {{ss0_xsrf_token}}
Content-Type: application/json
{
  "key_label": "Auth key",
  "csr_generate_request": {
    "key_usage_type": "AUTHENTICATION",
    "ca_name": "{{ca_name}}",
    "csr_format": "DER",
    "subject_field_values": {
      "CN": "{{ss0_proxy}}",
      "C": "FI",
      "O": "Test member",
      "subjectAltName": "{{ss0_proxy}}",
      "serialNumber": "{{xroad_instance}}/SS0/{{member_class}}"
    }
  }
}
# TODO: This should return 201 according to the definition:
# https://github.com/nordic-institute/X-Road/blob/e14d198f704b34b4d1789c2972e816152b6a35f8/src/security-server/openapi-model/src/main/resources/META-INF/openapi-definition.yaml#L4846
HTTP 200

[Captures]
ss0_auth_key_id: jsonpath "$.key.id"
ss0_auth_key_csr_id: jsonpath "$.csr_id"

# Get the auth key CSR
GET https://{{ss0_host}}:4000/api/v1/keys/{{ss0_auth_key_id}}/csrs/{{ss0_auth_key_csr_id}}?csr_format=PEM
X-XSRF-TOKEN: {{ss0_xsrf_token}}

HTTP 200

[Captures]
ss0_auth_key_csr: body

# Sign the auth key CSR (note that the test CA needs filename so we can't just send it under
# [FormMultiPart] as we do with the other requests)
POST http://{{ca_host}}:8888/testca/sign
Content-Type: multipart/form-data; boundary=certboundary
[Options]
output: ss0_auth_key_cert.pem
```
--certboundary
Content-Disposition: form-data; name="type"

auth
--certboundary
Content-Disposition: form-data; name="certreq"; filename="auth.csr.pem"

{{ss0_auth_key_csr}}
--certboundary--
```

HTTP 200

# Import auth certificate
POST https://{{ss0_host}}:4000/api/v1/token-certificates
X-XSRF-TOKEN: {{ss0_xsrf_token}}
[MultipartFormData]
certificate: file,ss0_auth_key_cert.pem;

HTTP 201

[Captures]
ss0_auth_key_cert_hash: jsonpath "$.certificate_details.hash"

# Add sign key to the Security Server token
POST https://{{ss0_host}}:4000/api/v1/tokens/0/keys-with-csrs
X-XSRF-TOKEN: {{ss0_xsrf_token}}
Content-Type: application/json
{
  "key_label": "Sign key",
  "csr_generate_request": {
    "key_usage_type": "SIGNING",
    "ca_name": "{{ca_name}}",
    "csr_format": "DER",
    "member_id": "{{xroad_instance}}:{{member_class}}:{{ss0_member_code}}",
    "subject_field_values": {
      "CN": "{{ss0_member_code}}",
      "C": "FI",
      "O": "Test member",
      "subjectAltName": "{{ss0_proxy}}",
      "serialNumber": "{{xroad_instance}}/SS0/{{member_class}}"
    }
  }
}

# TODO: This should return 201 according to the definition (same as for auth key above)
HTTP 200

[Captures]
ss0_sign_key_id: jsonpath "$.key.id"
ss0_sign_key_csr_id: jsonpath "$.csr_id"

# Get the sign key CSR
GET https://{{ss0_host}}:4000/api/v1/keys/{{ss0_sign_key_id}}/csrs/{{ss0_sign_key_csr_id}}?csr_format=PEM
X-XSRF-TOKEN: {{ss0_xsrf_token}}

HTTP 200

[Captures]
ss0_sign_key_csr: body

# Sign the sign key CSR (note that the test CA needs filename so we can't just send it under
# [FormMultiPart] as we do with the other requests)
POST http://{{ca_host}}:8888/testca/sign
Content-Type: multipart/form-data; boundary=certboundary
[Options]
output: ss0_sign_key_cert.pem
```
--certboundary
Content-Disposition: form-data; name="type"

sign
--certboundary
Content-Disposition: form-data; name="certreq"; filename="sign.csr.pem"

{{ss0_sign_key_csr}}
--certboundary--
```

HTTP 200

# Import sign certificate
POST https://{{ss0_host}}:4000/api/v1/token-certificates
X-XSRF-TOKEN: {{ss0_xsrf_token}}
[MultipartFormData]
certificate: file,ss0_sign_key_cert.pem;

HTTP 201

[Captures]
ss0_sign_key_cert_hash: jsonpath "$.certificate_details.hash"


# Wait for the Central Server to publish a non-empty global configuration
GET http://{{cs_host}}/internalconf
[Options]
retry: 60
retry-interval: 5000

HTTP 200
[Asserts]
body contains "Content-identifier: SHARED-PARAMETERS"

# Register auth certificate
PUT https://{{ss0_host}}:4000/api/v1/token-certificates/{{ss0_auth_key_cert_hash}}/register
X-XSRF-TOKEN: {{ss0_xsrf_token}}
{
  "address": "{{ss0_proxy}}"
}

# TODO: This should be 200 according to the OpenAPI description but is 204:
# https://github.com/nordic-institute/X-Road/blob/e14d198f704b34b4d1789c2972e816152b6a35f8/src/security-server/openapi-model/src/main/resources/META-INF/openapi-definition.yaml#L640
HTTP 204

# Accept Security Server auth certificate registration
GET https://{{cs_host}}:4000/api/v1/management-requests?sort=id&desc=true&status=WAITING
X-XSRF-TOKEN: {{cs_xsrf_token}}

HTTP 200

[Captures]
ss0_auth_cert_reg_req_id: jsonpath "$.items[0].id"

POST https://{{cs_host}}:4000/api/v1/management-requests/{{ss0_auth_cert_reg_req_id}}/approval
X-XSRF-TOKEN: {{cs_xsrf_token}}

HTTP 200

# Provision SS0's DS TLS certificate through the admin API — same flow as the Central Server
# block above. The server reports its required host names once its registered address is in the
# global configuration, so this runs right after the registration is approved, well before the
# DSP readiness gates at the end.
POST https://{{ss0_host}}:4000/api/v1/ds-tls-certificate/key
X-XSRF-TOKEN: {{ss0_xsrf_token}}

HTTP 201

GET https://{{ss0_host}}:4000/api/v1/ds-tls-certificate/enrollment-status
X-XSRF-TOKEN: {{ss0_xsrf_token}}
[Options]
retry: 60
retry-interval: 5000

HTTP 200
[Captures]
ss0_ds_tls_required: body regex /"required_hostnames":\[([^\]]*)\]/ replace "\"" "" replace "," ",DNS:"
[Asserts]
jsonpath "$.required_hostnames" count > 0

POST https://{{ss0_host}}:4000/api/v1/ds-tls-certificate/csr
X-XSRF-TOKEN: {{ss0_xsrf_token}}
Content-Type: application/json
{
  "name": "{{ss0_ds_tls_dn}}"
}

HTTP 200

[Captures]
ss0_ds_tls_csr: body

POST http://{{ca_host}}:8888/testca/sign
Content-Type: multipart/form-data; boundary=certboundary
[Options]
output: ss0_ds_tls_cert.pem
```
--certboundary
Content-Disposition: form-data; name="type"

auth
--certboundary
Content-Disposition: form-data; name="san"

DNS:{{ss0_ds_tls_required}}{{ds_tls_extra_names}}
--certboundary
Content-Disposition: form-data; name="certreq"; filename="ds-tls.csr.pem"

{{ss0_ds_tls_csr}}
--certboundary--
```

HTTP 200

POST https://{{ss0_host}}:4000/api/v1/ds-tls-certificate/certificate
X-XSRF-TOKEN: {{ss0_xsrf_token}}
[MultipartFormData]
certificate: file,ss0_ds_tls_cert.pem;

HTTP 200

GET https://{{ss0_host}}:4000/api/v1/ds-tls-certificate/enrollment-status
X-XSRF-TOKEN: {{ss0_xsrf_token}}

HTTP 200
[Asserts]
jsonpath "$.required_hostnames" count > 0
jsonpath "$.uncovered_hostnames" count == 0

# Register management subsystem to SS0 Security Server
POST https://{{cs_host}}:4000/api/v1/management-services-configuration/register-provider
X-XSRF-TOKEN: {{cs_xsrf_token}}
{
  "security_server_id": "{{xroad_instance}}:{{member_class}}:{{ss0_member_code}}:SS0"
}

HTTP 200

# Add MANAGEMENT to management Security Server
POST https://{{ss0_host}}:4000/api/v1/clients
X-XSRF-TOKEN: {{ss0_xsrf_token}}
{
  "ignore_warnings": true,
  "client": {
    "member_class": "{{member_class}}",
    "member_code": "{{ss0_member_code}}",
    "subsystem_code": "MANAGEMENT",
    "connection_type": "HTTP"
  }
}

HTTP 201

[Captures]
ss0_management_client_id: jsonpath "$.id"

# Get Central Server management services settings
GET https://{{cs_host}}:4000/api/v1/management-services-configuration
X-XSRF-TOKEN: {{cs_xsrf_token}}

HTTP 200

[Captures]
cs_management_service_address: jsonpath "$.services_address"
cs_management_service_wsdl: jsonpath "$.wsdl_address"

# Add Central Server management service to SS0 Security Server
POST https://{{ss0_host}}:4000/api/v1/clients/{{ss0_management_client_id}}/service-descriptions
X-XSRF-TOKEN: {{ss0_xsrf_token}}
{
  "url": "{{cs_management_service_wsdl}}",
  "type": "WSDL",
  "ignore_warnings": true
}

HTTP 201

[Captures]
ss0_management_service_id: jsonpath "$.id"
ss0_auth_cert_deletion_service_id: jsonpath "$.services[0].id"

# Add security server owners group access to management services
PATCH https://{{ss0_host}}:4000/api/v1/services/{{ss0_auth_cert_deletion_service_id}}
X-XSRF-TOKEN: {{ss0_xsrf_token}}
{
  "ignore_warnings": true,
  "ssl_auth": false,
  "ssl_auth_all": true,
  "timeout": 60,
  "timeout_all": true,
  "url": "{{cs_management_service_address}}",
  "url_all": true
}

# Add security server owners group access to management services
POST https://{{ss0_host}}:4000/api/v1/clients/{{ss0_management_client_id}}/service-clients/{{xroad_instance}}:security-server-owners/access-rights
X-XSRF-TOKEN: {{ss0_xsrf_token}}
{
  "items": [
    {
      "service_code": "authCertDeletion"
    },
    {
      "service_code": "clientDeletion"
    },
    {
      "service_code": "clientReg"
    },
    {
      "service_code": "ownerChange"
    },
    {
      "service_code": "clientEnable"
    },
    {
      "service_code": "clientDisable"
    },
    {
      "service_code": "addressChange"
    },
    {
      "service_code": "clientRename"
    },
    {
      "service_code": "maintenanceModeEnable"
    },
    {
       "service_code": "maintenanceModeDisable"
    },
    {
      "service_code": "memberDidReg"
    }
  ]
}

# Enable management subsystem on management Security Server
PUT https://{{ss0_host}}:4000/api/v1/service-descriptions/{{ss0_management_service_id}}/enable
X-XSRF-TOKEN: {{ss0_xsrf_token}}

# TODO: This should be 204 according to the OpenAPI description but is 200:
# https://github.com/nordic-institute/X-Road/blob/e14d198f704b34b4d1789c2972e816152b6a35f8/src/security-server/openapi-model/src/main/resources/META-INF/openapi-definition.yaml#L3908
HTTP 200

# Activate auth certificate on SS0 Security Server
PUT https://{{ss0_host}}:4000/api/v1/token-certificates/{{ss0_auth_key_cert_hash}}/activate
X-XSRF-TOKEN: {{ss0_xsrf_token}}

HTTP 204

# Set timestamping service on SS0 Security Server
GET https://{{ss0_host}}:4000/api/v1/timestamping-services
X-XSRF-TOKEN: {{ss0_xsrf_token}}

HTTP 200

[Captures]
tsa_name: jsonpath "$[0].name"
tsa_url: jsonpath "$[0].url"
cost_type: jsonpath "$[0].cost_type"

POST https://{{ss0_host}}:4000/api/v1/system/timestamping-services
X-XSRF-TOKEN: {{ss0_xsrf_token}}
{
  "name": "{{tsa_name}}",
  "url": "{{tsa_url}}",
  "cost_type": "{{cost_type}}"
}

HTTP 201

# Initialize Security Server 1 (SS1)

# Check that the Security Server UI is up and running. The ss1 stack is
# created by the test harness only after ss0 is fully up, so retry through
# the window where the host does not yet resolve.
GET https://{{ss1_host}}:4000
[Options]
retry: 90
retry-interval: 10000
HTTP 200

# Bootstrap the initial admin user (no-op once one exists)
POST https://{{ss1_host}}:4000/api/v1/initialization/admin-user
Content-Type: application/json
{
  "username": "{{ui_username}}",
  "password": "{{ui_password}}"
}
HTTP *
[Asserts]
status toString matches "^(201|409)$"

# Log in to the Security Server
POST https://{{ss1_host}}:4000/login
[FormParams]
username: {{ui_username}}
password: {{ui_password}}

HTTP 200
[Captures]
ss1_xsrf_token: cookie "XSRF-TOKEN"

# Add configuration anchor
POST https://{{ss1_host}}:4000/api/v1/system/anchor
X-XSRF-TOKEN: {{ss1_xsrf_token}}
[MultipartFormData]
anchor: file,gconf_anchor.xml;

HTTP 201

# Initialize SS1 Security Server
POST https://{{ss1_host}}:4000/api/v1/initialization
X-XSRF-TOKEN: {{ss1_xsrf_token}}
Content-Type: application/json
{
  "owner_member_class": "{{member_class}}",
  "owner_member_code": "{{ss1_member_code}}",
  "security_server_code": "SS1",
  "software_token_pin": "{{token_pin}}",
  "ignore_warnings": true
}

HTTP 201

# Log in to the Security Servers token
PUT https://{{ss1_host}}:4000/api/v1/tokens/0/login
X-XSRF-TOKEN: {{ss1_xsrf_token}}
Content-Type: application/json
{
  "password": "{{token_pin}}"
}

HTTP *

# Add auth key to the Security Server token
POST https://{{ss1_host}}:4000/api/v1/tokens/0/keys-with-csrs
X-XSRF-TOKEN: {{ss1_xsrf_token}}
Content-Type: application/json
{
  "key_label": "Auth key",
  "csr_generate_request": {
    "key_usage_type": "AUTHENTICATION",
    "ca_name": "{{ca_name}}",
    "csr_format": "DER",
    "subject_field_values": {
      "CN": "{{ss1_proxy}}",
      "C": "FI",
      "O": "Test client",
      "subjectAltName": "{{ss1_proxy}}",
      "serialNumber": "{{xroad_instance}}/SS1/{{member_class}}"
    }
  }
}
# TODO: This should return 201 according to the definition:
# https://github.com/nordic-institute/X-Road/blob/e14d198f704b34b4d1789c2972e816152b6a35f8/src/security-server/openapi-model/src/main/resources/META-INF/openapi-definition.yaml#L4846
HTTP 200

[Captures]
ss1_auth_key_id: jsonpath "$.key.id"
ss1_auth_key_csr_id: jsonpath "$.csr_id"

# Get the auth key CSR
GET https://{{ss1_host}}:4000/api/v1/keys/{{ss1_auth_key_id}}/csrs/{{ss1_auth_key_csr_id}}?csr_format=PEM
X-XSRF-TOKEN: {{ss1_xsrf_token}}

HTTP 200

[Captures]
ss1_auth_key_csr: body

# Sign the auth key CSR (note that the test CA needs filename so we can't just send it under
# [FormMultiPart] as we do with the other requests)
POST http://{{ca_host}}:8888/testca/sign
Content-Type: multipart/form-data; boundary=certboundary
[Options]
output: ss1_auth_key_cert.pem
```
--certboundary
Content-Disposition: form-data; name="type"

auth
--certboundary
Content-Disposition: form-data; name="certreq"; filename="auth.csr.pem"

{{ss1_auth_key_csr}}
--certboundary--
```

HTTP 200

# Import auth certificate
POST https://{{ss1_host}}:4000/api/v1/token-certificates
X-XSRF-TOKEN: {{ss1_xsrf_token}}
[MultipartFormData]
certificate: file,ss1_auth_key_cert.pem;

HTTP 201

[Captures]
ss1_auth_key_cert_hash: jsonpath "$.certificate_details.hash"

# ss1's sign key is deliberately provisioned on the token of type ss1_sign_token_type (HARDWARE by default,
# SoftHSM-backed), selected explicitly by type so list order never matters and a missing token of that type
# fails this capture loudly instead of silently landing the key on the wrong token.
GET https://{{ss1_host}}:4000/api/v1/tokens
X-XSRF-TOKEN: {{ss1_xsrf_token}}

HTTP 200

[Captures]
ss1_token_id: jsonpath "$[?(@.type == '{{ss1_sign_token_type}}')].id"

# Log in to the Security Servers token
PUT https://{{ss1_host}}:4000/api/v1/tokens/{{ss1_token_id}}/login
X-XSRF-TOKEN: {{ss1_xsrf_token}}
Content-Type: application/json
{
  "password": "{{ss1_sign_token_pin}}"
}

HTTP *

# Add sign key to the Security Server token
POST https://{{ss1_host}}:4000/api/v1/tokens/{{ss1_token_id}}/keys-with-csrs
X-XSRF-TOKEN: {{ss1_xsrf_token}}
Content-Type: application/json
{
  "key_label": "Sign key",
  "csr_generate_request": {
    "key_usage_type": "SIGNING",
    "ca_name": "{{ca_name}}",
    "csr_format": "DER",
    "member_id": "{{xroad_instance}}:{{member_class}}:{{ss1_member_code}}",
    "subject_field_values": {
      "CN": "{{ss1_member_code}}",
      "C": "FI",
      "O": "Test client",
      "subjectAltName": "{{ss1_proxy}}",
      "serialNumber": "{{xroad_instance}}/SS1/{{member_class}}"
    }
  }
}

# TODO: This should return 201 according to the definition (same as for auth key above)
HTTP 200

[Captures]
ss1_sign_key_id: jsonpath "$.key.id"
ss1_sign_key_csr_id: jsonpath "$.csr_id"

# Get the sign key CSR
GET https://{{ss1_host}}:4000/api/v1/keys/{{ss1_sign_key_id}}/csrs/{{ss1_sign_key_csr_id}}?csr_format=PEM
X-XSRF-TOKEN: {{ss1_xsrf_token}}

HTTP 200

[Captures]
ss1_sign_key_csr: body

# Sign the sign key CSR (note that the test CA needs filename so we can't just send it under
# [FormMultiPart] as we do with the other requests)
POST http://{{ca_host}}:8888/testca/sign
Content-Type: multipart/form-data; boundary=certboundary
[Options]
output: ss1_sign_key_cert.pem
```
--certboundary
Content-Disposition: form-data; name="type"

sign
--certboundary
Content-Disposition: form-data; name="certreq"; filename="sign.csr.pem"

{{ss1_sign_key_csr}}
--certboundary--
```

HTTP 200

# Import sign certificate
POST https://{{ss1_host}}:4000/api/v1/token-certificates
X-XSRF-TOKEN: {{ss1_xsrf_token}}
[MultipartFormData]
certificate: file,ss1_sign_key_cert.pem;

HTTP 201

[Captures]
ss1_sign_key_cert_hash: jsonpath "$.certificate_details.hash"


# Register auth certificate
PUT https://{{ss1_host}}:4000/api/v1/token-certificates/{{ss1_auth_key_cert_hash}}/register
X-XSRF-TOKEN: {{ss1_xsrf_token}}
{
  "address": "{{ss1_proxy}}"
}

# TODO: This should be 200 according to the OpenAPI description but is 204:
# https://github.com/nordic-institute/X-Road/blob/e14d198f704b34b4d1789c2972e816152b6a35f8/src/security-server/openapi-model/src/main/resources/META-INF/openapi-definition.yaml#L640
HTTP 204

# Accept Security Server auth certificate registration
GET https://{{cs_host}}:4000/api/v1/management-requests?sort=id&desc=true&status=WAITING
X-XSRF-TOKEN: {{cs_xsrf_token}}

HTTP 200

[Captures]
ss1_auth_cert_reg_req_id: jsonpath "$.items[0].id"

POST https://{{cs_host}}:4000/api/v1/management-requests/{{ss1_auth_cert_reg_req_id}}/approval
X-XSRF-TOKEN: {{cs_xsrf_token}}

HTTP 200

# Provision SS1's DS TLS certificate through the admin API — same flow as SS0 above.
POST https://{{ss1_host}}:4000/api/v1/ds-tls-certificate/key
X-XSRF-TOKEN: {{ss1_xsrf_token}}

HTTP 201

GET https://{{ss1_host}}:4000/api/v1/ds-tls-certificate/enrollment-status
X-XSRF-TOKEN: {{ss1_xsrf_token}}
[Options]
retry: 60
retry-interval: 5000

HTTP 200
[Captures]
ss1_ds_tls_required: body regex /"required_hostnames":\[([^\]]*)\]/ replace "\"" "" replace "," ",DNS:"
[Asserts]
jsonpath "$.required_hostnames" count > 0

POST https://{{ss1_host}}:4000/api/v1/ds-tls-certificate/csr
X-XSRF-TOKEN: {{ss1_xsrf_token}}
Content-Type: application/json
{
  "name": "{{ss1_ds_tls_dn}}"
}

HTTP 200

[Captures]
ss1_ds_tls_csr: body

POST http://{{ca_host}}:8888/testca/sign
Content-Type: multipart/form-data; boundary=certboundary
[Options]
output: ss1_ds_tls_cert.pem
```
--certboundary
Content-Disposition: form-data; name="type"

auth
--certboundary
Content-Disposition: form-data; name="san"

DNS:{{ss1_ds_tls_required}}{{ds_tls_extra_names}}
--certboundary
Content-Disposition: form-data; name="certreq"; filename="ds-tls.csr.pem"

{{ss1_ds_tls_csr}}
--certboundary--
```

HTTP 200

POST https://{{ss1_host}}:4000/api/v1/ds-tls-certificate/certificate
X-XSRF-TOKEN: {{ss1_xsrf_token}}
[MultipartFormData]
certificate: file,ss1_ds_tls_cert.pem;

HTTP 200

GET https://{{ss1_host}}:4000/api/v1/ds-tls-certificate/enrollment-status
X-XSRF-TOKEN: {{ss1_xsrf_token}}

HTTP 200
[Asserts]
jsonpath "$.required_hostnames" count > 0
jsonpath "$.uncovered_hostnames" count == 0

# Activate auth certificate on SS1 Security Server
PUT https://{{ss1_host}}:4000/api/v1/token-certificates/{{ss1_auth_key_cert_hash}}/activate
X-XSRF-TOKEN: {{ss1_xsrf_token}}

HTTP 204

# Set timestamping service on SS1 Security Server
POST https://{{ss1_host}}:4000/api/v1/system/timestamping-services
X-XSRF-TOKEN: {{ss1_xsrf_token}}
{
  "name": "{{tsa_name}}",
  "url": "{{tsa_url}}",
  "cost_type": "{{cost_type}}"
}

HTTP 201

# Gate: issuer DID document is published (200 with full JSON, not 204).
GET https://{{is_host}}:{{is_did_port}}/issuer/did.json
[Options]
skip: {{skip_issuer_service}}

HTTP 200
[Asserts]
jsonpath "$.id" == "did:web:{{is_host}}%3A{{is_did_port}}:issuer"

# Gate: waits until each Security Server's own copy of the global configuration carries its SYSTEM DID
# and DSP base URL (publication_state PUBLISHED). It runs before the first DSP-routed request, the
# TestClient registration.
GET https://{{ss0_host}}:4000/api/v1/dataspace/provisioning-status
X-XSRF-TOKEN: {{ss0_xsrf_token}}
[Options]
skip: {{skip_issuer_service}}
retry: 60
retry-interval: 5000

HTTP 200
[Asserts]
jsonpath "$.server.publication_state" == "PUBLISHED"

GET https://{{ss1_host}}:4000/api/v1/dataspace/provisioning-status
X-XSRF-TOKEN: {{ss1_xsrf_token}}
[Options]
skip: {{skip_issuer_service}}
retry: 60
retry-interval: 5000

HTTP 200
[Asserts]
jsonpath "$.server.publication_state" == "PUBLISHED"

# Gate: waits until the member DIDs of the providers that the DSP scenarios call are PUBLISHED in the
# host server's copy of the global configuration. The providers are the member of SS0 (TestService,
# including its REST services) and the member of SS1 (TestClient in its reverse-direction provider role). A member
# DID is published separately from the server's SYSTEM values: a consumer calls a member without a
# published DID over the unnegotiated call, and a scenario then passes without using DSP. The timeout
# covers two global configuration refreshes, one for the Central Server to list the DID and one for the
# server to read it.
GET https://{{ss0_host}}:4000/api/v1/dataspace/provisioning-status
X-XSRF-TOKEN: {{ss0_xsrf_token}}
[Options]
skip: {{skip_issuer_service}}
retry: 96
retry-interval: 5000

HTTP 200
[Asserts]
jsonpath "$.participant_contexts[?(@.participant_id == '{{xroad_instance}}:{{member_class}}:{{ss0_member_code}}')].publication_state" == "PUBLISHED"

GET https://{{ss1_host}}:4000/api/v1/dataspace/provisioning-status
X-XSRF-TOKEN: {{ss1_xsrf_token}}
[Options]
skip: {{skip_issuer_service}}
retry: 96
retry-interval: 5000

HTTP 200
[Asserts]
jsonpath "$.participant_contexts[?(@.participant_id == '{{xroad_instance}}:{{member_class}}:{{ss1_member_code}}')].publication_state" == "PUBLISHED"

# Add TestClient to SS1 Security Server
POST https://{{ss1_host}}:4000/api/v1/clients
X-XSRF-TOKEN: {{ss1_xsrf_token}}
{
  "ignore_warnings": true,
  "client": {
    "member_class": "{{member_class}}",
    "member_code": "{{ss1_member_code}}",
    "subsystem_code": "TestClient",
    "connection_type": "HTTP"
  }
}

HTTP 201

[Captures]
ss1_test_client_id: jsonpath "$.id"

# Register TestClient to SS1 Security Server
PUT https://{{ss1_host}}:4000/api/v1/clients/{{ss1_test_client_id}}/register
X-XSRF-TOKEN: {{ss1_xsrf_token}}

HTTP 204

# Accept Security Server TestClient registration
GET https://{{cs_host}}:4000/api/v1/management-requests?sort=id&desc=true&status=WAITING
X-XSRF-TOKEN: {{cs_xsrf_token}}

HTTP 200

[Captures]
ss1_test_client_req_id: jsonpath "$.items[0].id"

POST https://{{cs_host}}:4000/api/v1/management-requests/{{ss1_test_client_req_id}}/approval
X-XSRF-TOKEN: {{cs_xsrf_token}}

HTTP 200

# Add TestService to Management Security Server
POST https://{{ss0_host}}:4000/api/v1/clients
X-XSRF-TOKEN: {{ss0_xsrf_token}}
{
  "ignore_warnings": true,
  "client": {
    "member_class": "{{member_class}}",
    "member_code": "{{ss0_member_code}}",
    "subsystem_code": "TestService",
    "connection_type": "HTTP"
  }
}

HTTP 201

[Captures]
ss0_test_service_id: jsonpath "$.id"

# Register TestService to management Security Server
PUT https://{{ss0_host}}:4000/api/v1/clients/{{ss0_test_service_id}}/register
X-XSRF-TOKEN: {{ss0_xsrf_token}}

HTTP 204

# Accept Security Server TestService registration
GET https://{{cs_host}}:4000/api/v1/management-requests?sort=id&desc=true&status=WAITING
X-XSRF-TOKEN: {{cs_xsrf_token}}

HTTP 200

[Captures]
ss0_test_service_req_id: jsonpath "$.items[0].id"

POST https://{{cs_host}}:4000/api/v1/management-requests/{{ss0_test_service_req_id}}/approval
X-XSRF-TOKEN: {{cs_xsrf_token}}

HTTP 200

# Add TestSaved to SS0
POST https://{{ss0_host}}:4000/api/v1/clients
X-XSRF-TOKEN: {{ss0_xsrf_token}}
{
  "ignore_warnings": true,
  "client": {
    "member_class": "{{member_class}}",
    "member_code": "{{ss0_member_code}}",
    "subsystem_code": "TestSaved",
    "connection_type": "HTTP"
  }
}

HTTP 201

[Captures]
ss0_test_saved_id: jsonpath "$.id"

# Register TestSaved to SS0
PUT https://{{ss0_host}}:4000/api/v1/clients/{{ss0_test_saved_id}}/register
X-XSRF-TOKEN: {{ss0_xsrf_token}}

HTTP 204

# Accept SS0 TestSaved registration
GET https://{{cs_host}}:4000/api/v1/management-requests?sort=id&desc=true&status=WAITING
X-XSRF-TOKEN: {{cs_xsrf_token}}

HTTP 200

[Captures]
ss0_test_saved_req_id: jsonpath "$.items[0].id"

POST https://{{cs_host}}:4000/api/v1/management-requests/{{ss0_test_saved_req_id}}/approval
X-XSRF-TOKEN: {{cs_xsrf_token}}

HTTP 200

# Add test-consumer to SS1 Security Server
POST https://{{ss1_host}}:4000/api/v1/clients
X-XSRF-TOKEN: {{ss1_xsrf_token}}
{
  "ignore_warnings": true,
  "client": {
    "member_class": "{{member_class}}",
    "member_code": "{{ss0_member_code}}",
    "subsystem_code": "test-consumer",
    "connection_type": "HTTP"
  }
}

HTTP 201

[Captures]
ss1_test-consumer_id: jsonpath "$.id"

# Add test-consumer sign key to the SS1 Security Server token
POST https://{{ss1_host}}:4000/api/v1/tokens/{{ss1_token_id}}/keys-with-csrs
X-XSRF-TOKEN: {{ss1_xsrf_token}}
Content-Type: application/json
{
  "key_label": "token-consumer sign key",
  "csr_generate_request": {
    "key_usage_type": "SIGNING",
    "ca_name": "{{ca_name}}",
    "csr_format": "DER",
    "member_id": "{{xroad_instance}}:{{member_class}}:{{ss0_member_code}}",
    "subject_field_values": {
      "CN": "{{ss0_member_code}}",
      "C": "FI",
      "O": "Test Consumer",
      "subjectAltName": "{{ss1_proxy}}",
      "serialNumber": "{{xroad_instance}}/SS1/{{member_class}}"
    }
  }
}

HTTP 200

[Captures]
test-consumer_sign_key_id: jsonpath "$.key.id"
test-consumer_sign_key_csr_id: jsonpath "$.csr_id"

# Get the sign key CSR
GET https://{{ss1_host}}:4000/api/v1/keys/{{test-consumer_sign_key_id}}/csrs/{{test-consumer_sign_key_csr_id}}?csr_format=PEM
X-XSRF-TOKEN: {{ss1_xsrf_token}}

HTTP 200

[Captures]
test-consumer_sign_key_csr: body

# Sign the sign key CSR (note that the test CA needs filename so we can't just send it under
# [FormMultiPart] as we do with the other requests)
POST http://{{ca_host}}:8888/testca/sign
Content-Type: multipart/form-data; boundary=certboundary
[Options]
output: test-consumer_sign_key_cert.pem
```
--certboundary
Content-Disposition: form-data; name="type"

sign
--certboundary
Content-Disposition: form-data; name="certreq"; filename="sign.csr.pem"

{{test-consumer_sign_key_csr}}
--certboundary--
```

HTTP 200

# Import sign certificate
POST https://{{ss1_host}}:4000/api/v1/token-certificates
X-XSRF-TOKEN: {{ss1_xsrf_token}}
[MultipartFormData]
certificate: file,test-consumer_sign_key_cert.pem;


# Register test-consumer to SS1 Security Server
PUT https://{{ss1_host}}:4000/api/v1/clients/{{ss1_test-consumer_id}}/register
X-XSRF-TOKEN: {{ss1_xsrf_token}}

HTTP 204

# Accept SS1 test-consumer registration
GET https://{{cs_host}}:4000/api/v1/management-requests?sort=id&desc=true&status=WAITING
X-XSRF-TOKEN: {{cs_xsrf_token}}

HTTP 200

[Captures]
ss1_test-consumer_req_id: jsonpath "$.items[0].id"

POST https://{{cs_host}}:4000/api/v1/management-requests/{{ss1_test-consumer_req_id}}/approval
X-XSRF-TOKEN: {{cs_xsrf_token}}

HTTP 200



# Add Central Server management service to SS0 Security Server
POST https://{{ss0_host}}:4000/api/v1/clients/{{ss0_test_service_id}}/service-descriptions
X-XSRF-TOKEN: {{ss0_xsrf_token}}
{
  "url": "{{example_service_wsdl}}",
  "type": "WSDL",
  "ignore_warnings": true
}

HTTP 201

[Captures]
ss0_test_service_service_id: jsonpath "$.id"
# TODO: Needs better naming
ss0_test_service_service_service_id: jsonpath "$.services[0].id"

# Add test service URL
PATCH https://{{ss0_host}}:4000/api/v1/services/{{ss0_test_service_service_service_id}}
X-XSRF-TOKEN: {{ss0_xsrf_token}}
{
  "ignore_warnings": true,
  "ssl_auth": false,
  "ssl_auth_all": true,
  "timeout": 60,
  "timeout_all": true,
  "url": "{{example_service_address}}",
  "url_all": true
}

HTTP 200

# Add TestClient access to TestService
POST https://{{ss0_host}}:4000/api/v1/clients/{{ss0_test_service_id}}/service-clients/{{ss1_test_client_id}}/access-rights
X-XSRF-TOKEN: {{ss0_xsrf_token}}
{
  "items": [
    {
      "service_code": "getRandom"
    },
    {
      "service_code": "helloService"
    },
    {
      "service_code": "listPeople"
    },
    {
      "service_code": "personDetails"
    }
  ]
}

HTTP 201

# Add test-consumer access to TestService
POST https://{{ss0_host}}:4000/api/v1/clients/{{ss0_test_service_id}}/service-clients/{{ss1_test-consumer_id}}/access-rights
X-XSRF-TOKEN: {{ss0_xsrf_token}}
{
  "items": [
    {
      "service_code": "getRandom"
    },
    {
      "service_code": "helloService"
    },
    {
      "service_code": "listPeople"
    },
    {
      "service_code": "personDetails"
    }
  ]
}

HTTP 201

# Enable soap service on ss0
PUT https://{{ss0_host}}:4000/api/v1/service-descriptions/{{ss0_test_service_service_id}}/enable
X-XSRF-TOKEN: {{ss0_xsrf_token}}

# TODO: This should be 204 according to the OpenAPI description but is 200:
# https://github.com/nordic-institute/X-Road/blob/e14d198f704b34b4d1789c2972e816152b6a35f8/src/security-server/openapi-model/src/main/resources/META-INF/openapi-definition.yaml#L3908
HTTP 200



# Register REST service
POST https://{{ss0_host}}:4000/api/v1/clients/{{ss0_test_service_id}}/service-descriptions
X-XSRF-TOKEN: {{ss0_xsrf_token}}
{
  "url": "{{is_rest_url}}",
  "type": "REST",
  "rest_service_code": "{{is_rest_service_code}}"
}

HTTP 201

[Captures]
ss0_test_rest_service_service_id: jsonpath "$.id"

# Enable REST service
PUT https://{{ss0_host}}:4000/api/v1/service-descriptions/{{ss0_test_rest_service_service_id}}/enable
X-XSRF-TOKEN: {{ss0_xsrf_token}}

# Grant access to rest service
POST https://{{ss0_host}}:4000/api/v1/clients/{{ss0_test_service_id}}/service-clients/{{ss1_test_client_id}}/access-rights
X-XSRF-TOKEN: {{ss0_xsrf_token}}
{
  "items": [
    {
      "service_code": "{{is_rest_service_code}}"
    }
  ]
}

# Grant TestService access to itself, for the same-SS self-call scenario: SS0 acts as both
# consumer and provider of its own service. Tolerates 409 so this stays safe to run against
# a substrate where the grant already exists.
POST https://{{ss0_host}}:4000/api/v1/clients/{{ss0_test_service_id}}/service-clients/{{xroad_instance}}:{{member_class}}:{{ss0_member_code}}:TestService/access-rights
X-XSRF-TOKEN: {{ss0_xsrf_token}}
{
  "items": [
    {
      "service_code": "{{is_rest_service_code}}"
    },
    {
      "service_code": "getRandom"
    }
  ]
}

HTTP *
[Asserts]
status toString matches "^(201|409)$"

# Register OpenAPI REST service
POST https://{{ss0_host}}:4000/api/v1/clients/{{ss0_test_service_id}}/service-descriptions
X-XSRF-TOKEN: {{ss0_xsrf_token}}
{
  "url": "{{is_openapi_url}}",
  "type": "OPENAPI3",
  "rest_service_code": "{{is_openapi_service_code}}"
}

HTTP 201

[Captures]
ss0_test_rest_openapi_service_service_id: jsonpath "$.id"

# Add TestClient access to OpenAPI REST service's "GET members" endpoint
GET https://{{ss0_host}}:4000/api/v1/services/{{ss0_test_service_id}}%3A{{is_openapi_service_code}}
X-XSRF-TOKEN: {{ss0_xsrf_token}}

HTTP 200

[Captures]
ss0_test_rest_openapi_service_get_members_endpoint_id: jsonpath "$.endpoints[?(@.path == '/api/members' && @.method == 'GET')].id"

POST https://{{ss0_host}}:4000/api/v1/endpoints/{{ss0_test_rest_openapi_service_get_members_endpoint_id}}/service-clients
X-XSRF-TOKEN: {{ss0_xsrf_token}}
{
  "items": [
    {
      "id": "{{xroad_instance}}:{{member_class}}:{{ss1_member_code}}:TestClient",
      "name": "Test client",
      "service_client_type": "SUBSYSTEM"
    }
  ]
}

HTTP 201

# Enable OpenAPI REST service
PUT https://{{ss0_host}}:4000/api/v1/service-descriptions/{{ss0_test_rest_openapi_service_service_id}}/enable
X-XSRF-TOKEN: {{ss0_xsrf_token}}

# =============================================================================
# Reverse-direction fixture: gives ss1-hosted TestClient a provider role (on top of its existing
# consumer role in the forward-direction scenarios above) and grants ss0-hosted TestSaved access to
# it, so the suite can also assert an ss0-initiated cross-server exchange (every scenario above
# only ever initiates at ss1 against an ss0-hosted service). Both subsystems are already registered
# members of the SS that hosts them, so this only adds service-descriptions and access grants —
# no new client registration, CS approval, or CSR/signing-key ceremony, and no new management-
# request traffic that would shift the messagelog counts asserted later in the suite.
# =============================================================================

# Register SOAP service description for TestClient's new provider role
POST https://{{ss1_host}}:4000/api/v1/clients/{{ss1_test_client_id}}/service-descriptions
X-XSRF-TOKEN: {{ss1_xsrf_token}}
{
  "url": "{{example_service_wsdl}}",
  "type": "WSDL",
  "ignore_warnings": true
}

HTTP 201

[Captures]
ss1_test_client_wsdl_service_id: jsonpath "$.id"
ss1_test_client_get_random_id: jsonpath "$.services[0].id"

# Set TestClient's SOAP backend URL
PATCH https://{{ss1_host}}:4000/api/v1/services/{{ss1_test_client_get_random_id}}
X-XSRF-TOKEN: {{ss1_xsrf_token}}
{
  "ignore_warnings": true,
  "ssl_auth": false,
  "ssl_auth_all": true,
  "timeout": 60,
  "timeout_all": true,
  "url": "{{example_service_address}}",
  "url_all": true
}

HTTP 200

# Add TestSaved access to TestClient's getRandom
POST https://{{ss1_host}}:4000/api/v1/clients/{{ss1_test_client_id}}/service-clients/{{ss0_test_saved_id}}/access-rights
X-XSRF-TOKEN: {{ss1_xsrf_token}}
{
  "items": [
    {
      "service_code": "getRandom"
    }
  ]
}

HTTP 201

# Enable SOAP service on TestClient
PUT https://{{ss1_host}}:4000/api/v1/service-descriptions/{{ss1_test_client_wsdl_service_id}}/enable
X-XSRF-TOKEN: {{ss1_xsrf_token}}

HTTP 200

# Register REST service description for TestClient's new provider role
POST https://{{ss1_host}}:4000/api/v1/clients/{{ss1_test_client_id}}/service-descriptions
X-XSRF-TOKEN: {{ss1_xsrf_token}}
{
  "url": "{{is_rest_url}}",
  "type": "REST",
  "rest_service_code": "{{is_rest_service_code}}"
}

HTTP 201

[Captures]
ss1_test_client_rest_service_id: jsonpath "$.id"

# Enable REST service on TestClient
PUT https://{{ss1_host}}:4000/api/v1/service-descriptions/{{ss1_test_client_rest_service_id}}/enable
X-XSRF-TOKEN: {{ss1_xsrf_token}}

HTTP 200

# Grant TestSaved access to TestClient's REST service
POST https://{{ss1_host}}:4000/api/v1/clients/{{ss1_test_client_id}}/service-clients/{{ss0_test_saved_id}}/access-rights
X-XSRF-TOKEN: {{ss1_xsrf_token}}
{
  "items": [
    {
      "service_code": "{{is_rest_service_code}}"
    }
  ]
}

HTTP 201

# =============================================================================
# Central monitoring client: names DEV:COM:1234:TestService in the MONITORING
# configuration part. TestService is hosted on SS0 and is neither SS0's owner
# (member 1234) nor the regular client (1234:TestSaved) the monitoring e2e
# scenarios use. Uploading replaces the part, so a re-run leaves exactly one.
# The multipart body is one line with explicit CRLF: the Central Server's multipart
# parser rejects the bare LF a multi-line hurl body would send.
# =============================================================================
POST https://{{cs_host}}:4000/api/v1/configuration-sources/INTERNAL/configuration-parts
X-XSRF-TOKEN: {{cs_xsrf_token}}
Content-Type: multipart/form-data; boundary=monitoringboundary
`--monitoringboundary\r\nContent-Disposition: form-data; name="content_identifier"\r\n\r\nMONITORING\r\n--monitoringboundary\r\nContent-Disposition: form-data; name="file"; filename="monitoring-params.xml"\r\nContent-Type: text/xml\r\n\r\n<tns:conf xmlns:id="http://x-road.eu/xsd/identifiers" xmlns:tns="http://x-road.eu/xsd/xroad.xsd"><monitoringClient><monitoringClientId id:objectType="SUBSYSTEM"><id:xRoadInstance>DEV</id:xRoadInstance><id:memberClass>COM</id:memberClass><id:memberCode>1234</id:memberCode><id:subsystemCode>TestService</id:subsystemCode></monitoringClientId></monitoringClient></tns:conf>\r\n--monitoringboundary--\r\n`

HTTP 204

# Wait for the Central Server to publish the MONITORING part, then for each
# Security Server to complete a global configuration update after that moment.
GET http://{{cs_host}}/internalconf
[Options]
retry: 60
retry-interval: 5000

HTTP 200
[Captures]
monitoring_published_at: header "Date" toDate "%a, %d %b %Y %H:%M:%S GMT"
[Asserts]
body contains "Content-identifier: MONITORING"

GET https://{{ss0_host}}:4000/api/v1/diagnostics/globalconf
X-XSRF-TOKEN: {{ss0_xsrf_token}}
[Options]
retry: 60
retry-interval: 5000

HTTP 200
[Asserts]
jsonpath "$.status_class" == "OK"
jsonpath "$.prev_update_at" toDate "%Y-%m-%dT%H:%M:%S%.fZ" > {{monitoring_published_at}}

GET https://{{ss1_host}}:4000/api/v1/diagnostics/globalconf
X-XSRF-TOKEN: {{ss1_xsrf_token}}
[Options]
retry: 60
retry-interval: 5000

HTTP 200
[Asserts]
jsonpath "$.status_class" == "OK"
jsonpath "$.prev_update_at" toDate "%Y-%m-%dT%H:%M:%S%.fZ" > {{monitoring_published_at}}

# =============================================================================
# DSP readiness gates (LAST): block until each SS's MEMBER participant
# context membership credentials reach ISSUED. Placed at the end so all core
# X-Road setup (both SSes, certs, clients, services) completes first — proxy
# readiness does not depend on DSP convergence. The credentials converge
# asynchronously (auth cert REGISTERED via GlobalConfChecker -> reconciler
# submits -> issuer issues); both SSes' auth certs are already registered by
# now, so they converge in parallel across these two polls. Member contexts are
# gated because outgoing DSP requests negotiate as the sender member's derived
# context (ctx-id "instance:class:code"): SS0 hosts clients of the SS0 member only;
# SS1 hosts clients of the SS1 member (owner, TestClient) and the SS0 member (test-consumer).
# The provisioning worker batches all pending contexts per tick, so each SS's
# asserts converge together; retry is a cap, not a wait.
# =============================================================================
GET https://{{ss0_host}}:4000/api/v1/dataspace/provisioning-status
X-XSRF-TOKEN: {{ss0_xsrf_token}}
[Options]
skip: {{skip_issuer_service}}
retry: 60
retry-interval: 5000

HTTP 200
[Asserts]
jsonpath "$.participant_contexts[?(@.participant_id == '{{xroad_instance}}:{{member_class}}:{{ss0_member_code}}')].credential_status" == "ISSUED"
jsonpath "$.participant_contexts[?(@.kind == 'SYSTEM')].credential_status" == "ISSUED"

GET https://{{ss1_host}}:4000/api/v1/dataspace/provisioning-status
X-XSRF-TOKEN: {{ss1_xsrf_token}}
[Options]
skip: {{skip_issuer_service}}
retry: 60
retry-interval: 5000

HTTP 200
[Asserts]
jsonpath "$.participant_contexts[?(@.participant_id == '{{xroad_instance}}:{{member_class}}:{{ss1_member_code}}')].credential_status" == "ISSUED"
jsonpath "$.participant_contexts[?(@.participant_id == '{{xroad_instance}}:{{member_class}}:{{ss0_member_code}}')].credential_status" == "ISSUED"
jsonpath "$.participant_contexts[?(@.kind == 'SYSTEM')].credential_status" == "ISSUED"
