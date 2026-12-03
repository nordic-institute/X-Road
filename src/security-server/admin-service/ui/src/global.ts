/*
 * The MIT License
 *
 * Copyright (c) 2019- Nordic Institute for Interoperability Solutions (NIIS)
 * Copyright (c) 2018 Estonian Information System Authority (RIA),
 * Nordic Institute for Interoperability Solutions (NIIS), Population Register Centre (VRK)
 * Copyright (c) 2015-2017 Estonian Information System Authority (RIA), Population Register Centre (VRK)
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
import { Tab } from '@niis/shared-ui';

// A "single source of truth" for route names
export enum RouteName {
  BaseRoute = 'base',
  Keys = 'keys',
  Diagnostics = 'diagnostics',
  DiagnosticsOverview = 'diagnostics-overview',
  DiagnosticsTraffic = 'diagnostics-traffic',
  DiagnosticsConnection = 'diagnostics-connection',
  AddSubsystem = 'add-subsystem',
  AddClient = 'add-client',
  Clients = 'clients',
  Subsystem = 'subsystem',
  Client = 'client',
  Login = 'login',
  Certificate = 'certificate',
  ClientTlsCertificate = 'client-tls-certificate',
  MemberDetails = 'member-details',
  MemberServers = 'member-servers',
  Forbidden = 'forbidden',
  SubsystemDetails = 'subs-details',
  SubsystemServers = 'subs-servers',
  SubsystemLocalGroups = 'subs-local-groups',
  LocalGroup = 'local-group',
  SubsystemServiceClients = 'subs-clients',
  SubsystemServices = 'subs-services',
  ServiceDescriptionDetails = 'service-description-details',
  Service = 'service',
  ServiceParameters = 'service-parameters',
  Endpoints = 'service-endpoints',
  SignAndAuthKeys = 'sign-and-auth-keys',
  ApiKey = 'api-key',
  CreateApiKey = 'create-api-key',
  SSTlsCertificate = 'ss-tls-certificate',
  DsTlsCertificate = 'ds-tls-certificate',
  DsTlsCertificateDetails = 'ds-tls-certificate-details',
  AgreementTokenKey = 'agreement-token-key',
  OpMonitorTrust = 'op-monitor-trust',
  ExternalRpcCaDetails = 'external-rpc-ca-details',
  OpMonitorCaDetails = 'op-monitor-ca-details',
  Token = 'token',
  Key = 'key',
  Settings = 'settings',
  SystemParameters = 'system-parameters',
  BackupAndRestore = 'backup-and-restore',
  AdminUsers = 'admin-users',
  AddAdminUser = 'add-admin-user',
  AddKey = 'add-key',
  GenerateCertificateSignRequest = 'generate-csr',
  InternalTlsCertificate = 'internal-tls-certificate',
  GenerateInternalCSR = 'generate-internal-csr',
  EndpointDetails = 'endpoint-details',
  AddMember = 'add-member',
  EndpointAccessRights = 'endpoint-access-rights',
  ServiceClientAccessRights = 'service-client-access-rights',
  InitialConfiguration = 'initial-configuration',
  InitialAdminUser = 'initial-admin-user',
  AddServiceClientAccessRight = 'add-service-client-access-right',
  NotFound = 'not-found',
}

// A "single source of truth" for permission strings
export enum Permissions {
  ACTIVATE_DISABLE_AUTH_CERT = 'ACTIVATE_DISABLE_AUTH_CERT', // certificate details
  ACTIVATE_DISABLE_SIGN_CERT = 'ACTIVATE_DISABLE_SIGN_CERT', // certificate details
  ACTIVATE_DEACTIVATE_TOKEN = 'ACTIVATE_DEACTIVATE_TOKEN',
  ADD_CLIENT = 'ADD_CLIENT', // clients > add client
  ADD_CLIENT_INTERNAL_CERT = 'ADD_CLIENT_INTERNAL_CERT', // add TLS certificate in client "internal servers"
  ADD_LOCAL_GROUP = 'ADD_LOCAL_GROUP', // client > local groups
  ADD_TSP = 'ADD_TSP', // settings > system parameters
  ADD_WSDL = 'ADD_WSDL', // client > services > add WSDL
  ADD_OPENAPI3 = 'ADD_OPENAPI3', // client > services > add REST
  ADD_OPENAPI3_ENDPOINT = 'ADD_OPENAPI3_ENDPOINT', // client > services > service > endpoints > edit endpoint
  BACKUP_CONFIGURATION = 'BACKUP_CONFIGURATION', // settings > backup and restore
  CREATE_API_KEY = 'CREATE_API_KEY', // api key
  ADD_ADMIN_USER = 'ADD_ADMIN_USER',
  DELETE_AUTH_CERT = 'DELETE_AUTH_CERT', // certificate details
  DELETE_AUTH_KEY = 'DELETE_AUTH_KEY', // key details
  DELETE_CLIENT = 'DELETE_CLIENT', // client
  DELETE_CLIENT_INTERNAL_CERT = 'DELETE_CLIENT_INTERNAL_CERT', // detete certificate in client - cetificate view
  DELETE_KEY = 'DELETE_KEY', // key details
  DELETE_LOCAL_GROUP = 'DELETE_LOCAL_GROUP', // client > local groups
  DELETE_SIGN_CERT = 'DELETE_SIGN_CERT', // sign cert details
  DELETE_SIGN_KEY = 'DELETE_SIGN_KEY', // key details
  DELETE_UNKNOWN_CERT = 'DELETE_UNKNOWN_CERT',
  DELETE_TSP = 'DELETE_TSP', // settings > system parameters
  DELETE_WSDL = 'DELETE_WSDL', // can delete WSDL or REST
  DELETE_ENDPOINT = 'DELETE_ENDPOINT', // can delete endpoint
  DELETE_ADMIN_USER = 'DELETE_ADMIN_USER',
  DISABLE_CLIENT = 'DISABLE_CLIENT',
  RENAME_SUBSYSTEM = 'RENAME_SUBSYSTEM',
  DIAGNOSTICS = 'DIAGNOSTICS', // diagnostics tab
  DOWNLOAD_ANCHOR = 'DOWNLOAD_ANCHOR', // settings > system parameters
  EDIT_ACL_SUBJECT_OPEN_SERVICES = 'EDIT_ACL_SUBJECT_OPEN_SERVICES', // client > service clients
  EDIT_CLIENT_INTERNAL_CONNECTION_TYPE = 'EDIT_CLIENT_INTERNAL_CONNECTION_TYPE', // internal servers > connection type
  EDIT_ENDPOINT_ACL = 'EDIT_ENDPOINT_ACL', // edit endpoint acess rights
  EDIT_KEY_FRIENDLY_NAME = 'EDIT_KEY_FRIENDLY_NAME', // keys and certificates > sign and auth keys > key
  EDIT_LOCAL_GROUP_DESC = 'EDIT_LOCAL_GROUP_DESC', // client > local groups
  EDIT_LOCAL_GROUP_MEMBERS = 'EDIT_LOCAL_GROUP_MEMBERS', // client > local groups
  EDIT_SERVICE_ACL = 'EDIT_SERVICE_ACL', // client > service clients > access rights
  EDIT_SERVICE_PARAMS = 'EDIT_SERVICE_PARAMS', // client > services > rest/wsdl > service params
  EDIT_TOKEN_FRIENDLY_NAME = 'EDIT_TOKEN_FRIENDLY_NAME', // token details
  DELETE_TOKEN = 'DELETE_TOKEN', // delete inactive token
  EDIT_WSDL = 'EDIT_WSDL', // client > services > edit service description of type WSDL
  EDIT_REST = 'EDIT_REST', // client > services > edit service description of type rest
  EDIT_OPENAPI3 = 'EDIT_OPENAPI3', // client > services > edit service description of type openapi3
  EDIT_OPENAPI3_ENDPOINT = 'EDIT_OPENAPI3_ENDPOINT', // client > services > service > endpoints > edit endpoint
  ENABLE_CLIENT = 'ENABLE_CLIENT',
  ENABLE_DISABLE_WSDL = 'ENABLE_DISABLE_WSDL', // client > services > enable / disable WSDL switch
  EXPORT_INTERNAL_TLS_CERT = 'EXPORT_INTERNAL_TLS_CERT', // export SS TLS certificate in "internal servers" view & system parameters
  GENERATE_AUTH_CERT_REQ = 'GENERATE_AUTH_CERT_REQ',
  GENERATE_DS_TLS_KEY = 'GENERATE_DS_TLS_KEY', // Generate the DataSpace TLS key
  GENERATE_DS_TLS_CSR = 'GENERATE_DS_TLS_CSR', // Generate a certificate signing request for the DataSpace TLS key
  GENERATE_INTERNAL_TLS_KEY_CERT = 'GENERATE_INTERNAL_TLS_KEY_CERT', // Generate Security server TLS key and certificate
  GENERATE_INTERNAL_TLS_CSR = 'GENERATE_INTERNAL_TLS_CSR', // Security server TLS certificate
  GENERATE_KEY = 'GENERATE_KEY',
  GENERATE_SIGN_CERT_REQ = 'GENERATE_SIGN_CERT_REQ',
  IMPORT_AUTH_CERT = 'IMPORT_AUTH_CERT',
  IMPORT_INTERNAL_TLS_CERT = 'IMPORT_INTERNAL_TLS_CERT', // Import security server TLS certificate
  UPLOAD_DS_TLS_CERT = 'UPLOAD_DS_TLS_CERT', // Upload the DataSpace TLS certificate
  ORDER_DS_TLS_CERT = 'ORDER_DS_TLS_CERT', // Order the DataSpace TLS certificate via ACME
  IMPORT_SIGN_CERT = 'IMPORT_SIGN_CERT',
  IMPORT_UNKNOWN_CERT = 'IMPORT_UNKNOWN_CERT', // Import hardware token certificate from token
  INIT_CONFIG = 'INIT_CONFIG', // can initialise security server
  VIEW_API_KEYS = 'VIEW_API_KEYS', // api key
  VIEW_ADMIN_USERS = 'VIEW_ADMIN_USERS',
  REFRESH_WSDL = 'REFRESH_WSDL', // client > services > refresh wsdl
  REFRESH_REST = 'REFRESH_REST', // not used?
  REFRESH_OPENAPI3 = 'REFRESH_OPENAPI3', // client > services > refresh openapi3
  RESTORE_CONFIGURATION = 'RESTORE_CONFIGURATION',
  REVOKE_API_KEY = 'REVOKE_API_KEY', // api key
  SEND_AUTH_CERT_DEL_REQ = 'SEND_AUTH_CERT_DEL_REQ', // auth cert details > unregister
  SEND_AUTH_CERT_REG_REQ = 'SEND_AUTH_CERT_REG_REQ', // sign and keys > register
  SEND_CLIENT_DEL_REQ = 'SEND_CLIENT_DEL_REQ', // client / subsystem > delete
  SEND_CLIENT_REG_REQ = 'SEND_CLIENT_REG_REQ', // clients > register
  SEND_OWNER_CHANGE_REQ = 'SEND_OWNER_CHANGE_REQ', // client > make owner
  UPDATE_API_KEY = 'UPDATE_API_KEY', // api key
  UPDATE_ADMIN_USER = 'UPDATE_ADMIN_USER',
  UPDATE_TOKEN_PIN = 'UPDATE_TOKEN_PIN', // token details
  UPLOAD_ANCHOR = 'UPLOAD_ANCHOR', // settings / initialisation > upload anchor
  VIEW_ACL_SUBJECT_OPEN_SERVICES = 'VIEW_ACL_SUBJECT_OPEN_SERVICES', // not needed because roles can't access the view
  VIEW_ANCHOR = 'VIEW_ANCHOR', // settings > system paramters > configuration anchor
  VIEW_APPROVED_CERTIFICATE_AUTHORITIES = 'VIEW_APPROVED_CERTIFICATE_AUTHORITIES', // Settings / certificate authorities
  VIEW_CLIENTS = 'VIEW_CLIENTS', // clients tab (clients table)
  VIEW_CLIENT_ACL_SUBJECTS = 'VIEW_CLIENT_ACL_SUBJECTS', // subsystem "service clients" tab
  VIEW_CLIENT_DETAILS = 'VIEW_CLIENT_DETAILS', // * member / subsystem view
  VIEW_CLIENT_INTERNAL_CERTS = 'VIEW_CLIENT_INTERNAL_CERTS', // * member / subsystem  "internal servers" tab
  VIEW_CLIENT_INTERNAL_CERT_DETAILS = 'VIEW_CLIENT_INTERNAL_CERT_DETAILS', // member / subsystem - System TLS certificate details view
  VIEW_CLIENT_INTERNAL_CONNECTION_TYPE = 'VIEW_CLIENT_INTERNAL_CONNECTION_TYPE', // internal servers > connection type
  VIEW_CLIENT_LOCAL_GROUPS = 'VIEW_CLIENT_LOCAL_GROUPS', // subsystem "local groups" tab
  VIEW_CLIENT_SERVICES = 'VIEW_CLIENT_SERVICES', // subsystem "services" tab
  VIEW_ENDPOINT_ACL = 'VIEW_ENDPOINT_ACL', // client > services > rest > endpoint > acces rights
  VIEW_INTERNAL_TLS_CERT = 'VIEW_INTERNAL_TLS_CERT', // view server TLS certificate in client "internal servers" or in system parameters
  VIEW_DS_TLS_CERT = 'VIEW_DS_TLS_CERT', // view the DataSpace TLS certificate details and status
  DOWNLOAD_DS_TLS_CERT = 'DOWNLOAD_DS_TLS_CERT', // download the DataSpace TLS certificate
  VIEW_AGREEMENT_TOKEN_KEY = 'VIEW_AGREEMENT_TOKEN_KEY', // keys and certificates > agreement token key tab
  ROTATE_AGREEMENT_TOKEN_KEY = 'ROTATE_AGREEMENT_TOKEN_KEY', // keys and certificates > agreement token key > rotate key
  VIEW_EXTERNAL_RPC_CA = 'VIEW_EXTERNAL_RPC_CA', // view the external RPC CA details
  DOWNLOAD_EXTERNAL_RPC_CA = 'DOWNLOAD_EXTERNAL_RPC_CA', // download the external RPC CA
  VIEW_OP_MONITOR_CA = 'VIEW_OP_MONITOR_CA', // view the op-monitor CA details
  UPLOAD_OP_MONITOR_CA = 'UPLOAD_OP_MONITOR_CA', // upload or replace the op-monitor CA
  DELETE_OP_MONITOR_CA = 'DELETE_OP_MONITOR_CA', // delete the op-monitor CA
  VIEW_KEYS = 'VIEW_KEYS', // keys and certificates tab
  VIEW_SERVICE_ACL = 'VIEW_SERVICE_ACL', // not needed because roles can't access the view
  VIEW_SYS_PARAMS = 'VIEW_SYS_PARAMS', // settings > system paramters tab
  VIEW_TSPS = 'VIEW_TSPS', // settings > system parameters > timestamping services
  CHANGE_SS_ADDRESS = 'CHANGE_SS_ADDRESS', // settings > system parameters > server address
  CHANGE_CONFIGURATION_PROPERTY = 'CHANGE_CONFIGURATION_PROPERTY', // settings > system parameters > configurable properties
  DOWNLOAD_DIAGNOSTICS_REPORT = 'DOWNLOAD_DIAGNOSTICS_REPORT', // diagnostics > download diagnostics report
  TOGGLE_MAINTENANCE_MODE = 'TOGGLE_MAINTENANCE_MODE', // diagnostics > enable / disable maintenance mode button
  SEND_TEST_MAIL = 'SEND_TEST_MAIL', // diagnostics > send test mail button
  DIAGNOSTICS_CONNECTION_TEST = 'DIAGNOSTICS_CONNECTION_TEST', // diagnostics > connection > Security Server and management service test buttons
}

export enum UsageTypes {
  SIGNING = 'SIGNING',
  AUTHENTICATION = 'AUTHENTICATION',
}

// A single source of truth for roles
export const Roles = [
  'XROAD_SECURITY_OFFICER',
  'XROAD_REGISTRATION_OFFICER',
  'XROAD_SERVICE_ADMINISTRATOR',
  'XROAD_SYSTEM_ADMINISTRATOR',
  'XROAD_SECURITYSERVER_OBSERVER',
];

// Client types used in client list
export enum ClientTypes {
  OWNER_MEMBER = 'OWNER_MEMBER',
  MEMBER = 'MEMBER',
  VIRTUAL_MEMBER = 'VIRTUAL_MEMBER',
  SUBSYSTEM = 'SUBSYSTEM',
}

// Different modes for the add member wizard
// AddMemberWizardModes.CERTIFICATE_EXISTS = a valid sign cert exists for this member on this SS
// (skip key and CSR creation)
// AddMemberWizardModes.CSR_EXISTS = a sign CSR exists for this member on this SS
// (skip key creation)
export enum AddMemberWizardModes {
  CSR_EXISTS = 'CSR_EXISTS',
  CERTIFICATE_EXISTS = 'CERTIFICATE_EXISTS',
  FULL = 'FULL',
}
