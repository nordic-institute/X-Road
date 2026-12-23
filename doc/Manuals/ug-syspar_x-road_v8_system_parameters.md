# X-Road 8: System Parameters User Guide

**X-ROAD 8**

Version: 1.0  
Doc. ID: UG-SYSPAR-8

## Version history

| Date       | Version | Description     | Author        |
|------------|---------|-----------------|---------------|
| 22.12.2026 | 1.0     | Initial version | Eneli Reimets |

## Table of Contents

<!-- toc -->
* [License](#license)
- [X-Road 8: System Parameters User Guide](#x-road-8-system-parameters-user-guide)
    - [Version history](#version-history)
    - [Table of Contents](#table-of-contents)
    - [License](#license)
    - [1 Introduction](#1-introduction)
        - [1.1 Terms and abbreviations](#11-terms-and-abbreviations)
        - [1.2 References](#12-references)
    - [2 Changing the System Parameter Values](#2-changing-the-system-parameter-values)
        - [2.1 Where a value comes from](#21-where-a-value-comes-from)
        - [2.2 Shared rows and node rows](#22-shared-rows-and-node-rows)
        - [2.3 Changing a value](#23-changing-a-value)
        - [2.4 Settings of X-Road 7](#24-settings-of-x-road-7)
    - [3 Connector System Parameters](#3-connector-system-parameters)
        - [3.1 Common parameters](#31-common-parameters)
        - [3.2 Proxy parameters: `xroad.proxy`](#32-proxy-parameters-xroadproxy)
            - [3.2.1 General proxy parameters: `xroad.proxy`](#321-general-proxy-parameters-xroadproxy)
            - [3.2.2 Client proxy parameters: `xroad.proxy.client-proxy`](#322-client-proxy-parameters-xroadproxyclient-proxy)
            - [3.2.3 Server proxy parameters: `xroad.proxy.server`](#323-server-proxy-parameters-xroadproxyserver)
            - [3.2.4 OCSP responder parameters: `xroad.proxy.ocsp-responder`](#324-ocsp-responder-parameters-xroadproxyocsp-responder)
            - [3.2.5 Add-on parameters: `xroad.proxy.addon`](#325-add-on-parameters-xroadproxyaddon)
            - [3.2.6 TLS certificate provisioning parameters: `xroad.proxy.tls.certificate-provisioning`](#326-tls-certificate-provisioning-parameters-xroadproxytlscertificate-provisioning)
            - [3.2.7 Health check parameters: `xroad.proxy.health-check`](#327-health-check-parameters-xroadproxyhealth-check)
            - [3.2.8 gRPC server parameters: `xroad.proxy.rpc`](#328-grpc-server-parameters-xroadproxyrpc)
            - [3.2.9 Dataspace data plane parameters: `xroad.proxy.dsp`](#329-dataspace-data-plane-parameters-xroadproxydsp)
            - [3.2.10 Agreement token parameters: `xroad.proxy.agreement-token`](#3210-agreement-token-parameters-xroadproxyagreement-token)
        - [3.3 Admin service parameters: `xroad.proxy-ui-api`](#33-admin-service-parameters-xroadproxy-ui-api)
            - [3.3.1 General parameters: `xroad.proxy-ui-api`](#331-general-parameters-xroadproxy-ui-api)
            - [3.3.2 TLS certificate provisioning parameters: `xroad.proxy-ui-api.tls.certificate-provisioning`](#332-tls-certificate-provisioning-parameters-xroadproxy-ui-apitlscertificate-provisioning)
            - [3.3.3 Complementary user role mappings: `xroad.proxy-ui-api.complementary-user-role-mappings`](#333-complementary-user-role-mappings-xroadproxy-ui-apicomplementary-user-role-mappings)
            - [3.3.4 Dataspace provisioning parameters: `xroad.proxy-ui-api.dataspace`](#334-dataspace-provisioning-parameters-xroadproxy-ui-apidataspace)
            - [3.3.5 Management request parameters: `xroad.proxy-ui-api.management-requests`](#335-management-request-parameters-xroadproxy-ui-apimanagement-requests)
            - [3.3.6 ACME and e-mail notification parameters: `xroad.acme`, `xroad.mail-notification`](#336-acme-and-e-mail-notification-parameters-xroadacme-xroadmail-notification)
        - [3.4 Signer parameters](#34-signer-parameters)
            - [3.4.1 Signer parameters: `xroad.signer`](#341-signer-parameters-xroadsigner)
            - [3.4.2 Soft token signer parameters: `xroad.softtoken-signer`](#342-soft-token-signer-parameters-xroadsofttoken-signer)
        - [3.5 Anti-DoS parameters: `xroad.anti-dos`](#35-anti-dos-parameters-xroadanti-dos)
        - [3.6 Configuration Client parameters: `xroad.configuration-client`](#36-configuration-client-parameters-xroadconfiguration-client)
        - [3.7 Message log parameters: `xroad.proxy.message-log`](#37-message-log-parameters-xroadproxymessage-log)
            - [3.7.1 Message logging parameters: `xroad.proxy.message-log`](#371-message-logging-parameters-xroadproxymessage-log)
            - [3.7.2 Time-stamping parameters: `xroad.proxy.message-log.timestamper`](#372-time-stamping-parameters-xroadproxymessage-logtimestamper)
            - [3.7.3 Archiver parameters: `xroad.message-log-archiver`](#373-archiver-parameters-xroadmessage-log-archiver)
            - [3.7.4 Encryption parameters: `xroad.message-log-encryption`](#374-encryption-parameters-xroadmessage-log-encryption)
            - [3.7.5 Note on logged X-Road message headers](#375-note-on-logged-x-road-message-headers)
        - [3.8 Server configuration cache parameters: `xroad.common-server-conf`](#38-server-configuration-cache-parameters-xroadcommon-server-conf)
        - [3.9 Auxiliary service parameters: `xroad.auxiliary-service`](#39-auxiliary-service-parameters-xroadauxiliary-service)
        - [3.10 Dataspace parameters](#310-dataspace-parameters)
            - [3.10.1 General parameters: `xroad.dsp`](#3101-general-parameters-xroaddsp)
            - [3.10.2 Catalog cache parameters: `xroad.dsp.catalog.cache`](#3102-catalog-cache-parameters-xroaddspcatalogcache)
            - [3.10.3 Built-in service parameters: `xroad.dsp.builtin-services`](#3103-built-in-service-parameters-xroaddspbuiltin-services)
            - [3.10.4 Issuer trust parameters: `xroad.dsp.issuer-trust`](#3104-issuer-trust-parameters-xroaddspissuer-trust)
            - [3.10.5 Task polling parameters: `xroad.dsp.task-poll`](#3105-task-polling-parameters-xroaddsptask-poll)
            - [3.10.6 Outbound HTTP client parameters: `xroad.dsp.outbound-http`](#3106-outbound-http-client-parameters-xroaddspoutbound-http)
            - [3.10.7 Control plane database pool parameters: `xroad.dsp.control-plane.pool`](#3107-control-plane-database-pool-parameters-xroaddspcontrol-planepool)
            - [3.10.8 Issuer data outage tolerance: `xroad.dsp.issuer-data`](#3108-issuer-data-outage-tolerance-xroaddspissuer-data)
            - [3.10.9 Identity hub provisioning parameters: `xroad.dataspace.identity-hub-provisioning.rpc`](#3109-identity-hub-provisioning-parameters-xroaddataspaceidentity-hub-provisioningrpc)
        - [3.11 Environmental monitoring parameters: `xroad.env-monitor`](#311-environmental-monitoring-parameters-xroadenv-monitor)
        - [3.12 Operational monitoring parameters](#312-operational-monitoring-parameters)
    - [4 Registry System Parameters](#4-registry-system-parameters)
        - [4.1 Common parameters](#41-common-parameters)
        - [4.2 Admin service parameters: `xroad.admin-service`](#42-admin-service-parameters-xroadadmin-service)
            - [4.2.1 General parameters: `xroad.admin-service`](#421-general-parameters-xroadadmin-service)
            - [4.2.2 TLS certificate provisioning parameters: `xroad.admin-service.tls.certificate-provisioning`](#422-tls-certificate-provisioning-parameters-xroadadmin-servicetlscertificate-provisioning)
            - [4.2.3 Complementary user role mappings: `xroad.admin-service.complementary-user-role-mappings`](#423-complementary-user-role-mappings-xroadadmin-servicecomplementary-user-role-mappings)
            - [4.2.4 Global configuration generator parameters: `xroad.admin-service.global-conf-generator`](#424-global-configuration-generator-parameters-xroadadmin-serviceglobal-conf-generator)
            - [4.2.5 Management request parameters: `xroad.admin-service.management-requests`](#425-management-request-parameters-xroadadmin-servicemanagement-requests)
            - [4.2.6 Backup encryption parameters: `xroad.backups`](#426-backup-encryption-parameters-xroadbackups)
        - [4.3 Signer parameters: `xroad.signer`](#43-signer-parameters-xroadsigner)
        - [4.4 Registration service parameters: `xroad.registration-service`](#44-registration-service-parameters-xroadregistration-service)
            - [4.4.1 General parameters: `xroad.registration-service`](#441-general-parameters-xroadregistration-service)
            - [4.4.2 HTTP client parameters: `xroad.registration-service.http-client-properties`](#442-http-client-parameters-xroadregistration-servicehttp-client-properties)
            - [4.4.3 Secret store retry parameters: `xroad.registration-service.vault-retry`](#443-secret-store-retry-parameters-xroadregistration-servicevault-retry)
        - [4.5 Management service parameters: `xroad.management-service`](#45-management-service-parameters-xroadmanagement-service)
            - [4.5.1 General parameters: `xroad.management-service`](#451-general-parameters-xroadmanagement-service)
            - [4.5.2 HTTP client parameters: `xroad.management-service.http-client-properties`](#452-http-client-parameters-xroadmanagement-servicehttp-client-properties)
            - [4.5.3 TLS certificate provisioning parameters: `xroad.management-service.tls.certificate-provisioning`](#453-tls-certificate-provisioning-parameters-xroadmanagement-servicetlscertificate-provisioning)
        - [4.6 Issuer Service parameters](#46-issuer-service-parameters)
            - [4.6.1 General parameters: `xroad.dataspace.issuer`](#461-general-parameters-xroaddataspaceissuer)
            - [4.6.2 gRPC client parameters: `xroad.dataspace.issuer-provisioning.rpc`](#462-grpc-client-parameters-xroaddataspaceissuer-provisioningrpc)
            - [4.6.3 DID resolution parameters: `xroad.dsp.did-resolution`](#463-did-resolution-parameters-xroaddspdid-resolution)
        - [4.7 Settings in the `system_parameters` table](#47-settings-in-the-system_parameters-table)
            - [4.7.1 Changing a value in the `system_parameters` table](#471-changing-a-value-in-the-system_parameters-table)
            - [4.7.2 Settings](#472-settings)
    - [5 Registry Proxy System Parameters](#5-registry-proxy-system-parameters)
        - [5.1 Registry Proxy module parameters: `xroad.configuration-proxy`](#51-registry-proxy-module-parameters-xroadconfiguration-proxy)
        - [5.2 Signer parameters: `xroad.signer`](#52-signer-parameters-xroadsigner)
    - [6 Parameters of several servers](#6-parameters-of-several-servers)
        - [6.1 Common parameters: `xroad.common`](#61-common-parameters-xroadcommon)
        - [6.2 Internal gRPC connections: `xroad.common-rpc`](#62-internal-grpc-connections-xroadcommon-rpc)
        - [6.3 Global configuration: `xroad.common-global-conf`](#63-global-configuration-xroadcommon-global-conf)
        - [6.4 OCSP verifier: `xroad.common-ocsp-verifier`](#64-ocsp-verifier-xroadcommon-ocsp-verifier)
        - [6.5 Health check: `xroad.health-check`](#65-health-check-xroadhealth-check)
        - [6.6 Configuration Client: `xroad.configuration-client`](#66-configuration-client-xroadconfiguration-client)
    - [7 Adding command line arguments](#7-adding-command-line-arguments)

<!-- tocstop -->

## License

This document is licensed under the Creative Commons Attribution-ShareAlike 3.0 Unported License. To view a copy of this license, visit http://creativecommons.org/licenses/by-sa/3.0/.

## 1 Introduction

This document describes the system parameters of the X-Road 8 components: the Connector, the Registry and the Registry Proxy. It also explains how to change the values of the system parameters.

The system parameters are configuration properties. The name of each property starts with `xroad.`. Each property has a default value that is packaged with the software. The country packages (for example `xroad-connector-ee` and `xroad-connector-fi`) can change some of the defaults.

### 1.1 Terms and abbreviations

See X-Road terms and abbreviations documentation \[[TA-TERMS](#Ref_TERMS)\].

### 1.2 References

1.  <a id="Ref_CRON"></a>\[CRON\] Quartz Scheduler
    CRON expression, [http://www.quartz-scheduler.org/documentation/quartz-2.3.0/tutorials/tutorial-lesson-06.html](http://www.quartz-scheduler.org/documentation/quartz-2.3.0/tutorials/tutorial-lesson-06.html).
2.  <a id="Ref_PR-MESS"></a>\[PR-MESS\] [X-Road Message Protocol v. 4.0](../Protocols/pr-mess_x-road_message_protocol.md).
3.  <a id="Ref_PR-TARGETSS"></a>\[PR-TARGETSS\] [Security Server Targeting Extension for the X-Road Message Protocol](../Protocols/SecurityServerExtension/pr-targetss_security_server_targeting_extension_for_the_x-road_protocol.md).
4.  <a id="Ref_PR-SECTOKEN"></a>\[PR-SECTOKEN\] [Security Token Extension for the X-Road Message Protocol](../Protocols/SecurityTokenExtension/pr-sectoken_security_token_extension_for_the_x-road_protocol.md).
5.  <a id="Ref_TERMS" class="anchor"></a>\[TA-TERMS\] [X-Road Terms and Abbreviations](../terms_x-road_docs.md).
6.  <a id="Ref_CRONMAN"></a>\[CRONMAN\] [http://linux.die.net/man/8/cron](http://linux.die.net/man/8/cron).
7.  <a id="Ref_CRONHOW"></a>\[CRONHOW\] Cron format specifications [https://help.ubuntu.com/community/CronHowto](https://help.ubuntu.com/community/CronHowto).
8.  <a id="Ref_PR-REST"></a>\[PR-REST\] [X-Road Message Protocol for REST v. 1.0](../Protocols/pr-rest_x-road_message_protocol_for_rest.md).
9.  <a id="Ref_IG-CSHA" class="anchor"></a>\[IG-CSHA\] X-Road 8. Registry High Availability Installation Guide. Document ID: [IG-CSHA](ig-csha_x-road_6_ha_installation_guide.md)
10. <a id="Ref_UG_SS" class="anchor"></a>\[UG-SS\] X-Road 8: Connector User Guide. Document ID: [UG-SS](ug-ss_x-road_6_security_server_user_guide.md)
11. <a id="Ref_UG-OPMONSYSPAR" class="anchor"></a>\[UG-OPMONSYSPAR\] X-Road: Operational Monitoring System Parameters User Guide. Document ID: [UG-OPMONSYSPAR](../OperationalMonitoring/Manuals/ug-opmonsyspar_x-road_operational_monitoring_system_parameters_Y-1099-1.md)
12. <a id="Ref_IG-SS-8-UPGRADE" class="anchor"></a>\[IG-SS-8-UPGRADE\] Security Server Upgrade Guide: X-Road 7.8 to X-Road 8. Document ID: [IG-SS-8-UPGRADE](ig-ss_x-road_v8_security_server_upgrade_guide.md)
13. <a id="Ref_IG-CS-8-UPGRADE" class="anchor"></a>\[IG-CS-8-UPGRADE\] Central Server Upgrade Guide: X-Road 7.8 to X-Road 8. Document ID: [IG-CS-8-UPGRADE](ig-cs_x-road_v8_central_server_upgrade_guide.md)
14. <a id="Ref_IG-CP-8-UPGRADE" class="anchor"></a>\[IG-CP-8-UPGRADE\] Configuration Proxy Upgrade Guide: X-Road 7.8 to X-Road 8. Document ID: [IG-CP-8-UPGRADE](ig-cp_x-road_v8_configuration_proxy_upgrade_guide.md)

## 2 Changing the System Parameter Values

The system parameters specify various characteristics of the system, such as port numbers, timeouts and limits. In X-Road 8, a system parameter is a configuration property with a name that starts with `xroad.`. The values that an administrator sets are stored in the configuration database, in the table `configuration_properties`. A parameter that has no value in the database uses its default value.

**Changing the values of the system parameters is strongly discouraged, since it may cause unexpected system behaviour.**

### 2.1 Where a value comes from

A service takes the value of each parameter from the first of these sources that has a value:

1. A row in the configuration database. A node row has priority over the shared row, see section [2.2](#22-shared-rows-and-node-rows).
2. The settings file of the external operational monitoring daemon on a native installation: `/etc/xroad/conf.d/op-monitor-settings.yaml`. The file sets only the parameters of the operational monitoring daemon, see \[[UG-SS](#Ref_UG_SS)\] and \[[UG-OPMONSYSPAR](#Ref_UG-OPMONSYSPAR)\]. The settings files of the dataspace components set only `edc.*` values, see section [3.10](#310-dataspace-parameters).
3. The country profile of the installed country package. The profile changes the default value of some parameters.
4. The container default value, when the service runs in its own container (the container image of one service). The Sidecar uses the packaged default value. Only some parameters have a container default value. It is shown in the column of the default value as `(containers: <value>)`.
5. The default value that is packaged with the software.

A service reads the value of a parameter once, when the service starts. The value of a parameter in the database must be valid: a value that cannot be parsed or is outside the allowed range stops the service from starting, unless the description of the parameter says otherwise.

### 2.2 Shared rows and node rows

A parameter can have two kinds of rows in the database:

* The shared row. Its value applies to all nodes.
* A node row. Its value applies to one node of a Registry cluster. A node row has priority over the shared row, so the node uses the value of its own row and the nodes without their own row use the shared row.

The node name is the value of the environment variable `XROAD_NODE_NAME`. When the variable is not set or is empty, the node name is `node_0`. A node of a native Registry gets the variable from the file `/etc/xroad/conf.d/node.ini`.

A service that reads node rows takes the row of its node name before the shared row. These services read node rows for all their parameters: `xroad-signer`, `xroad-confclient` and `xroad-auxiliary-service` wherever they run, and on a Registry also `xroad-registry-core`, `xroad-registry-management-service`, `xroad-registry-registration-service` and `xroad-ds-issuer-service`. The other services read node rows for some of their parameters only, so use the shared row for them.

Use node rows only on a Registry cluster, and on the secondary node of a Connector Sidecar. On the secondary node, the Sidecar sets the node name `secondary` for `xroad-auxiliary-service` only. The service reads the node row `secondary` to turn off the message log archiving on that node. On every other server use the shared row.

### 2.3 Changing a value

* **System Parameters view.** In the user interface of the Connector or the Registry, open the System Parameters view. The view shows the parameters that the user interface exposes. A change in the view saves the shared row. The Management REST API of the Connector and of the Registry works in the same way.
* **Script.** The script `/usr/share/xroad/scripts/db_property.sh` changes any parameter, including the parameters that are not shown in the System Parameters view and the parameters of a Registry Proxy. The commands are `get`, `set`, `remove` and `list`. Without `--node` a command works on the shared row. With `--node <node name>` a command works only on the row of that node. Use `--node` only on a native Registry, for the parameters of the services that read node rows, see section [2.2](#22-shared-rows-and-node-rows). The option `--node` is not available on a Registry Proxy host. The script does not check the value.

  The commands without `--node` work on the shared row of any server. The two commands with `--node` are for a Registry cluster that has a node named `node_1`.

  ```bash
  sudo /usr/share/xroad/scripts/db_property.sh set --yes -- xroad.anti-dos.max-parallel-connections 3000
  sudo /usr/share/xroad/scripts/db_property.sh set --yes --node node_1 -- xroad.configuration-client.downloader-connect-timeout 20000
  sudo /usr/share/xroad/scripts/db_property.sh list --node node_1
  sudo /usr/share/xroad/scripts/db_property.sh remove --yes -- xroad.anti-dos.max-parallel-connections
  ```

  The command `remove` deletes a row. When no row is left, the country profile value or the default value applies again.

**NB! A changed value takes effect only after the services that read the parameter are restarted.** Restart the X-Road service that reads the parameter, for example `xroad-proxy`. When several services read the parameter, or when you do not know which service reads it, restart all the X-Road services of the host. For a node row, restart the services on that node. Managing the services is explained in \[[UG-SS](#Ref_UG_SS)\].

**WARNING! The script `db_property.sh` does not validate the value, so take care when you change a value. For example, a non-numeric value for a port number stops the service from starting.**

### 2.4 Settings of X-Road 7

The files `/etc/xroad/conf.d/local.ini` and `/etc/xroad/conf.d/override-*.ini` of X-Road 7 are not read in X-Road 8. When you upgrade from X-Road 7.8, the migration tool converts the values of these files to rows in the configuration database, see \[[IG-SS-8-UPGRADE](#Ref_IG-SS-8-UPGRADE)\], \[[IG-CS-8-UPGRADE](#Ref_IG-CS-8-UPGRADE)\] and \[[IG-CP-8-UPGRADE](#Ref_IG-CP-8-UPGRADE)\].

Environment variables are not a source of system parameters. If an environment variable has the name of a registered parameter (for example `XROAD_ANTI_DOS_MAX_CPU_LOAD` for `xroad.anti-dos.max-cpu-load`), the service ignores it and writes a warning to its log. Two environment variables are exceptions:

* The environment variable `XROAD_HOST` sets the default value of the parameters `common-name` of the TLS certificate provisioning, for example `xroad.proxy.tls.certificate-provisioning.common-name`. A value in the database has priority over it.
* The environment variable `XROAD_NODE_NAME` sets the node name, see section [2.2](#22-shared-rows-and-node-rows).

The file `/etc/xroad/conf.d/local.yaml` does not set the system parameters of this guide. It affects only settings of the application framework, such as logging.

## 3 Connector System Parameters

This chapter describes the system parameters used by the components of the X-Road Security Server. For instructions on how to change the parameter values, see chapter [Changing the System Parameter Values](#2-changing-the-system-parameter-values).

### 3.1 Common parameters

The parameters of the prefixes `xroad.common`, `xroad.common-rpc`, `xroad.common-global-conf`, `xroad.common-ocsp-verifier` and `xroad.health-check` have the same default value on every server type. They are described in chapter [6](#6-parameters-of-several-servers):

* [6.1 Common parameters: `xroad.common`](#61-common-parameters-xroadcommon)
* [6.2 Internal gRPC connections: `xroad.common-rpc`](#62-internal-grpc-connections-xroadcommon-rpc)
* [6.3 Global configuration: `xroad.common-global-conf`](#63-global-configuration-xroadcommon-global-conf)
* [6.4 OCSP verifier: `xroad.common-ocsp-verifier`](#64-ocsp-verifier-xroadcommon-ocsp-verifier)
* [6.5 Health check: `xroad.health-check`](#65-health-check-xroadhealth-check)

### 3.2 Proxy parameters: `xroad.proxy`

The `xroad-proxy` service reads the parameters of the prefix `xroad.proxy`. The message log parameters of the prefix are in section [3.7](#37-message-log-parameters-xroadproxymessage-log). The parameters `xroad.proxy.addon.op-monitor.*` are in \[[UG-OPMONSYSPAR](#Ref_UG-OPMONSYSPAR)\].

#### 3.2.1 General proxy parameters: `xroad.proxy`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.proxy.admin-port` | 5566 | Port on which the proxy exposes its admin interface. |
| `xroad.proxy.ssl-enabled` | true | If true, TLS is used for connections between the service client's and service provider's Connectors. |
| `xroad.proxy.legacy-protocol-disabled` | false | If true, this Connector refuses X-Road 7 legacy calls: as a service provider it refuses access-checked requests without a valid agreement token. As a service consumer, this Connector's own outgoing unnegotiated calls also fail. The Dataspace setting published in the global configuration can also turn refusal on; this setting never lifts it. |
| `xroad.proxy.health-check-enabled` | false (containers and Sidecar: true) | Whether the health check service is started. |
| `xroad.proxy.health-check-port` | 5588 | The TCP port where the health check service listens to requests when health-check-enabled is true. |
| `xroad.proxy.health-check-interface` | 0.0.0.0 | The network interface where the health check service listens to requests. Default is all available interfaces. |
| `xroad.proxy.hsm-health-check-enabled` | false | When enabled, the health-check endpoint also verifies HSM availability. |
| `xroad.proxy.message-sign-digest-name` | SHA-512 | Digest algorithm used to sign X-Road messages. |
| `xroad.proxy.verify-client-cert` | true | When enabled, the server proxy verifies the client proxy's TLS certificate. |
| `xroad.proxy.log-client-cert` | false | Whether to log client certificate subject information. |
| `xroad.proxy.enforce-client-is-cert-validity-period-check` | false | Whether to reject a request when client information system certificate is expired or not yet valid. |
| `xroad.proxy.server-port` | 5500 | Destination TCP port for outgoing queries in the service client's Connector. |
| `xroad.proxy.xroad-tls-ciphers` | See [xroad-tls-ciphers](#ref-xroad-tls-ciphers) | TLS ciphers (comma-separated list in preferred order) accepted on requests between Connectors, and between the operational monitoring daemon and the client. |
| `xroad.proxy.batch-signing-enabled` | false | When enabled, multiple messages are signed in a single batch operation. Country profile value: `EE`, `EE-sidecar`: `true`. |
| `xroad.proxy.strict-identifier-checks` | true | Configures the validation of identifiers (Participant code, subsystem code and so on).<br/>`true` – identifiers must match the pattern `^[a-zA-Z0-9'()+,-.=?]*` and a non-matching value is rejected;<br/>`false` – a non-matching value is not rejected, but the Connector writes a warning to its log. |

#### 3.2.2 Client proxy parameters: `xroad.proxy.client-proxy`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.proxy.client-proxy.connector-host` | 0.0.0.0 | IP address on which the service client's Connector listens for connections from client applications. The value 0.0.0.0 allows listening on all IPv4 interfaces. The value 127.0.0.1 allows listening on localhost only. NB! Changing this value could make your Connector externally accessible and as such, a firewall rules should be implemented first to limit access to trusted hosts. Country profile value: `EE`: `127.0.0.1`. |
| `xroad.proxy.client-proxy.client-http-port` | 8080 | TCP port on which the service client's Connector listens for HTTP requests from client applications. Country profile value: `EE`, `EE-sidecar`: `80`. |
| `xroad.proxy.client-proxy.client-https-port` | 8443 | TCP port on which the service client's Connector listens for HTTPS requests from client applications. Country profile value: `EE`, `EE-sidecar`: `443`. |
| `xroad.proxy.client-proxy.jetty-configuration-file` | classpath:jetty/clientproxy.xml | Location of the Jetty configuration file of the service client's Connector. The value `classpath:<path>` loads the file from the classpath; any other value is the absolute file name of a file. For more information about configuring Jetty, see <https://jetty.org/docs/>. |
| `xroad.proxy.client-proxy.client-connector-initial-idle-time` | 30000 | The initial idle time (in milliseconds) that client connections are allowed to be idle before the Connector starts closing them. Value of 0 means that an infinite idle time is allowed. |
| `xroad.proxy.client-proxy.client-connector-max-idle-time` | 0 | Maximum time in milliseconds that a request being processed may stay idle before the Connector fails it; a read or write resets this time. The limit is checked only when client-connector-initial-idle-time expires, so it rounds up to a multiple of that value and has no effect if that value is 0. The value 0 means no limit, but a stalled read or write still fails after client-connector-initial-idle-time. |
| `xroad.proxy.client-proxy.client-timeout` | 30000 | Time in milliseconds that the service client's Connector waits when it connects to the service provider's Connector. |
| `xroad.proxy.client-proxy.client-httpclient-so-linger` | -1 | The SO_LINGER time (in seconds) at the service consuming Connector end for connections between Connectors. A value larger than 0 means that upon closing a connection, the system will allow SO_LINGER seconds for the transmission and acknowledgement of all data written to the peer, at which point the socket is closed gracefully. Upon reaching the linger timeout, the socket is closed forcefully, with a TCP RST. Enabling the option with a timeout of zero does a forceful close immediately. Value of -1 disables the forceful close. |
| `xroad.proxy.client-proxy.client-httpclient-timeout` | 0 | The maximum time (SO_TIMEOUT, in milliseconds) that connections from a service consuming Connector to a service providing Connector are allowed to wait for a response before the consumer end httpclient gives up. Value of 0 means that an infinite wait time is allowed. This does not affect idle connections. |
| `xroad.proxy.client-proxy.pool-total-max-connections` | 10000 | The total maximum number of connections that are allowed in the pool. |
| `xroad.proxy.client-proxy.pool-total-default-max-connections-per-route` | 2500 | The default route specific connection maximum that is set unless a route specific connection limit is set. Due to the current implementation, this is actually the total maximum limit of connections, indepedent of what the above setting is. |
| `xroad.proxy.client-proxy.pool-validate-connections-after-inactivity-of-millis` | 2000 | When reusing a pooled connection to a service providing Connector, check that the connection (the socket) is not half-closed if it has been idle for at least this many milliseconds. This method cannot detect half-open connections. Value of -1 disables the check. |
| `xroad.proxy.client-proxy.client-idle-connection-monitor-interval` | 30000 | How often (in milliseconds) should the connection monitor go through the pooled connections to see if it can clean up any idle or expired connections. This option requires the connection monitor to be enabled to have any effect. |
| `xroad.proxy.client-proxy.client-idle-connection-monitor-timeout` | 60000 | The minimum time (in milliseconds) that a pooled connection must be unused (idle) before it can be removed from the pool. Note that removal from the pool also depends on how often the connection monitor runs. This option requires the connection monitor to be enabled to have any effect. |
| `xroad.proxy.client-proxy.client-use-idle-connection-monitor` | true | Should the idle connection monitor be used to clean up idle and expired connections from the connection pool. |
| `xroad.proxy.client-proxy.fastest-connecting-ssl-uri-cache-period` | 3600 | When a service consumer's Connector finds the fastest responding service providing Connector, how long the result should be kept in the TLS session cache? The value is in seconds. 0 to disable. |
| `xroad.proxy.client-proxy.fastest-connecting-ssl-uri-unusable-period` | 180s | How long a server proxy address that failed a TLS handshake stays out of address selection. Duration, for example 180s; a number without a unit is seconds. A value below 1 second disables the exclusion. |
| `xroad.proxy.client-proxy.use-fastest-connecting-ssl-socket-autoclose` | true | On TLS connections between Connectors, should the underlying TCP-layer connection (socket) be closed on the service consumer end when the TLS layer connection is terminated. |
| `xroad.proxy.client-proxy.client-tls-protocols` | TLSv1.2 | TLS protocols (comma-separated list) enabled on the client-side interfaces (for both incoming and outgoing requests). |
| `xroad.proxy.client-proxy.client-tls-ciphers` | See [client-tls-ciphers](#ref-client-tls-ciphers) | TLS ciphers (comma-separated list) enabled on the client-side interfaces (for both incoming and outgoing requests). |
| `xroad.proxy.client-proxy.pool-enable-connection-reuse` | false | Allow pooled connections between Connectors to be used more than once on the client side. The service provider end of the connections has to have the setting server-support-clients-pooled-connections=true for the pooling to work between a provider and consumer Connectors. Country profile value: `FI`: `true`. |
| `xroad.proxy.client-proxy.enable-request-retry` | true | If true, the client proxy retries a failed request: it tries another server proxy address after a TLS handshake failure and, for Dataspace requests, another Connector when nothing was sent yet. If false, the first failure fails the request. |

#### 3.2.3 Server proxy parameters: `xroad.proxy.server`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.proxy.server.listen-address` | 0.0.0.0 | IP address on which the service provider's Connector listens for connections from the service client's Connectors. The value 0.0.0.0 allows listening on all IPv4 interfaces. |
| `xroad.proxy.server.listen-port` | 5500 | TCP port on which the service provider's Connector listens for connections from the service client's Connector. |
| `xroad.proxy.server.connector-initial-idle-time` | 30000 | The initial idle time (in milliseconds) that unauthenticated connections are allowed to be idle before the provider Connector starts closing them. Value of 0 means that an infinite idle time is allowed. |
| `xroad.proxy.server.jetty-configuration-file` | classpath:jetty/serverproxy.xml | Location of the Jetty configuration file of the service provider's Connector. The value `classpath:<path>` loads the file from the classpath; any other value is the absolute file name of a file. For more information about configuring Jetty, see <https://jetty.org/docs/>. |
| `xroad.proxy.server.support-clients-pooled-connections` | false | Whether this service providing Connector supports pooled connections from the service consumer side. If set to false, connections are to be closed immediately after each message. This may be a wanted approached for Connectors behind load balancers. Country profile value: `FI`: `true`. |
| `xroad.proxy.server.min-supported-client-version` | (empty) | Minimum version of the client Connector allowed to call services on this provider. Requests from older versions are rejected. Leave empty to allow all versions. Country profile value: `EE`, `EE-sidecar`, `FI`: `7.6.0`. |

#### 3.2.4 OCSP responder parameters: `xroad.proxy.ocsp-responder`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.proxy.ocsp-responder.listen-address` | 0.0.0.0 | IP address on which the service provider's Connector listens for requests for OCSP responses from the service client's Connector. The service client's Connector downloads OCSP responses from the service provider's Connector while establishing a secure connection between the Connectors. The value 0.0.0.0 allows listening on all IPv4 interfaces. Must match the value of `xroad.proxy.server.listen-address`. |
| `xroad.proxy.ocsp-responder.port` | 5577 | TCP port on which the service provider's Connector listens for requests for OCSP responses from the service client's Connector. The service client's Connector downloads OCSP responses from the service provider's Connector while establishing a secure connection between the Connectors. |
| `xroad.proxy.ocsp-responder.client-connect-timeout` | 20000 | Connect timeout (in milliseconds) of the OCSP responder client. The service client's Connector downloads OCSP responses from the service provider's Connector while establishing a secure connection between the Connectors. |
| `xroad.proxy.ocsp-responder.client-read-timeout` | 30000 | Read timeout (in milliseconds) of the OCSP responder client. The service client's Connector downloads OCSP responses from the service provider's Connector while establishing a secure connection between the Connectors. |
| `xroad.proxy.ocsp-responder.jetty-configuration-file` | classpath:jetty/ocsp-responder.xml | Location of the Jetty configuration file of the OCSP responder of the service provider's Connector. The value `classpath:<path>` loads the file from the classpath; any other value is the absolute file name of a file. For more information about configuring Jetty, see <https://jetty.org/docs/>. |

#### 3.2.5 Add-on parameters: `xroad.proxy.addon`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.proxy.addon.proxy-monitor.enabled` | true | Enable the proxy monitor add-on. |
| `xroad.proxy.addon.meta-services.enabled` | true | Enable the meta-services add-on. |

#### 3.2.6 TLS certificate provisioning parameters: `xroad.proxy.tls.certificate-provisioning`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.proxy.tls.certificate-provisioning.issuance-role-name` | xrd-internal | Secret store PKI role name used when provisioning the proxy TLS certificate. |
| `xroad.proxy.tls.certificate-provisioning.common-name` | localhost | Common name set on the provisioned proxy TLS certificate. The default value is the value of the environment variable `XROAD_HOST` when it is set. |
| `xroad.proxy.tls.certificate-provisioning.alt-names` | (empty) | DNS subject alternative names included in the provisioned proxy TLS certificate. |
| `xroad.proxy.tls.certificate-provisioning.ip-subject-alt-names` | 127.0.0.1 | IP subject alternative names included in the provisioned proxy TLS certificate. |
| `xroad.proxy.tls.certificate-provisioning.ttl` | 3650d | Validity period of the provisioned proxy TLS certificate, for example `3650d`. |
| `xroad.proxy.tls.certificate-provisioning.secret-store-pki-path` | xrd-pki | Secret store PKI secrets engine mount path for proxy TLS certificate provisioning. |

#### 3.2.7 Health check parameters: `xroad.proxy.health-check`

The parameters set how long the Connector caches the result of a readiness check, and the time limit of the check. The health check service itself is set by `xroad.proxy.health-check-enabled`, `xroad.proxy.health-check-port` and `xroad.proxy.health-check-interface`.

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.proxy.health-check.auth-key.success-ttl` | 2s | Time that the result of a successful authentication key OCSP readiness check is cached. |
| `xroad.proxy.health-check.auth-key.error-ttl` | 5s | Initial time that the result of a failed authentication key OCSP readiness check is cached. |
| `xroad.proxy.health-check.auth-key.max-error-ttl` | 30s | Upper limit of the cache time of a failed authentication key OCSP readiness check after repeated failures. |
| `xroad.proxy.health-check.auth-key.backoff-multiplier` | 2 | Factor by which the cache time of a failed authentication key OCSP readiness check grows after each consecutive failure. |
| `xroad.proxy.health-check.auth-key.timeout` | 5s | Time limit of one authentication key OCSP readiness check. |
| `xroad.proxy.health-check.hsm.success-ttl` | 2s | Time that the result of a successful HSM operational readiness check is cached. |
| `xroad.proxy.health-check.hsm.error-ttl` | 5s | Initial time that the result of a failed HSM operational readiness check is cached. |
| `xroad.proxy.health-check.hsm.max-error-ttl` | 30s | Upper limit of the cache time of a failed HSM operational readiness check after repeated failures. |
| `xroad.proxy.health-check.hsm.backoff-multiplier` | 2 | Factor by which the cache time of a failed HSM operational readiness check grows after each consecutive failure. |
| `xroad.proxy.health-check.hsm.timeout` | 5s | Time limit of one HSM operational readiness check. |

#### 3.2.8 gRPC server parameters: `xroad.proxy.rpc`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.proxy.rpc.enabled` | true | Enable the proxy gRPC server. |
| `xroad.proxy.rpc.listen-address` | 127.0.0.1 (containers: 0.0.0.0) | IP address on which the proxy gRPC server listens. |
| `xroad.proxy.rpc.port` | 5567 | The (localhost) port where the proxy gRPC server binds to. Used for communicating with xroad-signer and xroad-monitor. |

#### 3.2.9 Dataspace data plane parameters: `xroad.proxy.dsp`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.proxy.dsp.protocol` | http-dsp-profile-2025-1 | Identifier of the dataspace protocol profile that the Connector uses in the negotiation of asset access. |
| `xroad.proxy.dsp.listen-address` | 127.0.0.1 (containers: 0.0.0.0) | IP address on which the data plane server of the Connector listens. |
| `xroad.proxy.dsp.listen-port` | 5590 | TCP port on which the data plane server of the Connector listens. |
| `xroad.proxy.dsp.thread-pool-min` | 10 | Minimum number of threads in the thread pool of the data plane server. |
| `xroad.proxy.dsp.thread-pool-max` | 200 | Maximum number of threads in the thread pool of the data plane server. |
| `xroad.proxy.dsp.thread-pool-idle-timeout` | 60000 | Time in milliseconds after which an idle thread of the data plane server thread pool is stopped. |
| `xroad.proxy.dsp.serverproxy-endpoint` | (empty) | URL of the server proxy to which the data plane server forwards requests. When the value is empty, the Connector uses `https://localhost:<xroad.proxy.server-port>`, so the default follows the server port. |
| `xroad.proxy.dsp.acquisition-deadline` | 60s | The one time limit for acquiring asset access. All steps and all candidate service provider Connectors of one acquisition share it. The value is a duration, for example `60s`. It must be greater than 0. |
| `xroad.proxy.dsp.acquisition-deadline-margin` | 5s | Time past its share of the acquisition deadline that the Connector waits for the answer of the dataspace connector before it gives up on the call. The value is a duration, for example `5s`. It must not be negative. |
| `xroad.proxy.dsp.cache.enabled` | true | Whether the Connector caches the asset access responses that it acquired. |
| `xroad.proxy.dsp.cache.default-ttl` | 5m | Time that a cached asset access response is kept when the response does not set its own validity. The value is a duration, for example `5m`. |
| `xroad.proxy.dsp.cache.maximum-size` | 10000 | Maximum number of asset access responses in the cache. |
| `xroad.proxy.dsp.cache.margin` | 5s | How long before a cached entry expires it is treated as expired, so that a token is reloaded before it can run out during a request. Duration, for example 5s. The value must not be negative. |

#### 3.2.10 Agreement token parameters: `xroad.proxy.agreement-token`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.proxy.agreement-token.issuer` | x-road-provider-data-plane | Value of the iss claim that the Connector puts in the agreement tokens it issues. The verifying server proxy requires the same value. |
| `xroad.proxy.agreement-token.audience` | x-road-server-proxy | Value of the aud claim that the Connector puts in the agreement tokens it issues. The verifying server proxy requires the same value. |
| `xroad.proxy.agreement-token.token-ttl` | 60s | How long an agreement token is valid after it is issued. Duration, for example 60s. The value must be above 0. |
| `xroad.proxy.agreement-token.key-refresh-interval` | 30s | How often the proxy reloads the agreement token signing keys from the secret store. A new signing key starts signing within two refresh intervals. Duration, for example 30s. The value must be above 0. |
| `xroad.proxy.agreement-token.max-key-age` | 30d | How old the newest agreement token signing key may get before the proxy rotates it automatically. Duration, for example P30D. The value 0 disables automatic rotation. A non-zero value must be longer than key-refresh-interval, otherwise the proxy does not start. |
| `xroad.proxy.agreement-token.key-retention` | 1d | How long the proxy keeps an agreement token signing key after it stops signing, before it deletes the key. Duration, for example P1D. The value 0 keeps all keys. A non-zero value must be at least 10 times token-ttl, and at least 3 times key-refresh-interval plus token-ttl plus expiry-leeway. Otherwise the proxy does not start. |
| `xroad.proxy.agreement-token.expiry-leeway` | 5s | Clock-skew allowance: how long after its expiry the verifier still accepts an agreement token. Duration, for example 5s. The value must not be negative. |
| `xroad.proxy.agreement-token.grant-lookup-deadline` | 5s | Deadline for the control-plane grant lookup when a data flow starts. Duration, for example 5s. The value must be above 0. |

<a id="ref-client-tls-ciphers"></a>**Default value of `xroad.proxy.client-proxy.client-tls-ciphers`**

> TLS_ECDHE_RSA_WITH_AES_128_GCM_SHA256,
> TLS_ECDHE_RSA_WITH_AES_256_GCM_SHA384,
> TLS_ECDHE_RSA_WITH_AES_128_CBC_SHA256,
> TLS_ECDHE_RSA_WITH_AES_256_CBC_SHA384,
> TLS_DHE_RSA_WITH_AES_128_GCM_SHA256,
> TLS_DHE_RSA_WITH_AES_256_GCM_SHA384,
> TLS_DHE_RSA_WITH_AES_128_CBC_SHA256,
> TLS_DHE_RSA_WITH_AES_256_CBC_SHA256

<a id="ref-xroad-tls-ciphers"></a>**Default value of `xroad.proxy.xroad-tls-ciphers`**

> TLS_AES_256_GCM_SHA384,
> TLS_ECDHE_RSA_WITH_AES_256_GCM_SHA384,
> TLS_ECDHE_ECDSA_WITH_AES_256_GCM_SHA384

See <https://docs.oracle.com/en/java/javase/21/docs/specs/security/standard-names.html#jsse-cipher-suite-names> for the possible values.

### 3.3 Admin service parameters: `xroad.proxy-ui-api`

The admin service runs the Connector UI and the management REST API. It reads the parameters of the prefix `xroad.proxy-ui-api`, and the two parameters `xroad.acme` and `xroad.mail-notification`.

#### 3.3.1 General parameters: `xroad.proxy-ui-api`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.proxy-ui-api.rate-limit-enabled` | true | Controls whether the built-in rate limiting is enabled. |
| `xroad.proxy-ui-api.rate-limit-requests-per-second` | 20 | Rate limit of the Management REST API requests per second. The limit applies to each requesting IP address. The value `-1` disables this limit. |
| `xroad.proxy-ui-api.rate-limit-requests-per-minute` | 600 | Rate limit of the Management REST API requests per minute. The limit applies to each requesting IP address. The value `-1` disables this limit. New requests become available continuously during the period, not once at the end of it. For example, with the value 600, 10 new requests become available each second. |
| `xroad.proxy-ui-api.rate-limit-cache-size` | 10000 | Number of IP addresses that the rate limiter remembers. A bigger value uses more memory and protects better from a large attack. |
| `xroad.proxy-ui-api.rate-limit-expire-after-access-minutes` | 5 | Time in minutes after which the rate limiter forgets an IP address that has made no requests. |
| `xroad.proxy-ui-api.cache-default-ttl` | 60 | Configures default cache expiration in seconds. Cache is hit during authentication requests. Setting the value to -1 disables the cache. |
| `xroad.proxy-ui-api.cache-api-key-ttl` | 60 | Configures Api Key cache expiration in seconds. Can be used by various api services. Setting the value to -1 disables the cache. |
| `xroad.proxy-ui-api.allowed-hostnames` | (empty) | Host names that are allowed in the `Host` header of the HTTP requests. When the value is empty, any host name is allowed. The value is a comma-separated list. |
| `xroad.proxy-ui-api.strict-identifier-checks` | true | Configures the validation of the identifiers (Participant code, subsystem code and so on) that the Management REST API receives.<br/>`true` – an identifier must match the pattern `^[a-zA-Z0-9'()+,-.=?]*`;<br/>`false` – an identifier must not contain a colon (`:`), a semicolon (`;`), a slash (`/`), a backslash (`\`), a percent sign (`%`) or a control character. |
| `xroad.proxy-ui-api.request-size-limit-regular` | 50KB | Maximum size of Management REST API requests |
| `xroad.proxy-ui-api.request-size-limit-binary-upload` | 10MB | Maximum size of Management REST API requests for file uploads |
| `xroad.proxy-ui-api.reserved-service-codes` | listClients, listMethods, allowedMethods, getWsdl, getOpenAPI, getSecurityServerMetrics, getSecurityServerOperationalData, getSecurityServerHealthData | Comma-separated list of the service codes that cannot be used for a user-defined service. The codes are reserved for the metaservices. |
| `xroad.proxy-ui-api.authentication-key-algorithm` | RSA | Key algorithm that is used for an authentication certificate request. The possible values are `RSA` and `EC`. |
| `xroad.proxy-ui-api.signing-key-algorithm` | RSA | Key algorithm that is used for a signing certificate request. The possible values are `RSA` and `EC`. |
| `xroad.proxy-ui-api.authentication-provider` | PAM (containers: DATABASE) | Authentication provider used for UI login. Possible values are PAM or DATABASE. |
| `xroad.proxy-ui-api.enforce-user-password-policy` | false (containers: true) | When enabled, user passwords must meet the configured password policy. |
| `xroad.proxy-ui-api.auto-update-timestamp-service-url` | false | If enabled, makes the Connector update the timestamping service URLs when they are changed on the Registry. In case there are multiple timestamping services with the same name, the update will not be done and a warning is logged instead. |
| `xroad.proxy-ui-api.automatic-activate-auth-certificate` | false | If enabled, authentication certificates are activated automatically after they have been registered on the Registry. |
| `xroad.proxy-ui-api.allow-csr-for-key-with-certificate` | false | Controls if generating the new CSR is allowed for a key that has an existing certificate. |
| `xroad.proxy-ui-api.auth-cert-reg-signature-digest-algorithm-id` | SHA-512 | Signature digest algorithm that is used for an authentication certificate registration request. The possible values are SHA-256, SHA-384 and SHA-512. |
| `xroad.proxy-ui-api.acme-renewal-success-notification-enabled` | true | If enabled, notification e-mail is sent to the Participant when automatic certificate renewal has successfully renewed a certificate |
| `xroad.proxy-ui-api.acme-renewal-failure-notification-enabled` | true | If enabled, notification e-mail is sent to the Participant when automatic certificate renewal has failed to renew a certificate |
| `xroad.proxy-ui-api.auth-cert-registered-notification-enabled` | true | If enabled, notification e-mail is sent to the Participant when authentication certificate has been registered in global configuration |
| `xroad.proxy-ui-api.cert-auto-activation-notification-enabled` | true | If enabled, notification e-mail is sent to the Participant when automatic certificate activation was successful |
| `xroad.proxy-ui-api.cert-auto-activation-failure-notification-enabled` | true | If enabled, notification e-mail is sent to the Participant when automatic certificate activation has failed |
| `xroad.proxy-ui-api.mail-notification-locale` | (empty) | Locale for mail notifications, which determines the language of the notifications. |
| `xroad.proxy-ui-api.acme-renewal-active` | true | If enabled, the ACME automatic certificate renewal job will run periodically |
| `xroad.proxy-ui-api.acme-renewal-retry-delay` | 60 | Time in seconds between two automatic ACME certificate renewal runs when the last run failed. |
| `xroad.proxy-ui-api.acme-renewal-interval` | 3600 | Time in seconds between two checks of whether a certificate must be renewed with ACME. |
| `xroad.proxy-ui-api.acme-renewal-time-before-expiration-date` | 14 | Number of days before the expiration date of a certificate when the automatic renewal starts. The Connector uses the value when it cannot get the renewal information from the ACME server. |
| `xroad.proxy-ui-api.acme-keypair-renewal-time-before-expiration-date` | 14 | Number of days before the expiration date of the certificate of the ACME account key pair when the automatic renewal of the key pair starts. |
| `xroad.proxy-ui-api.automatic-activate-acme-sign-certificate` | false | If enabled, signing certificates are activated automatically when they have been ordered from via ACME (new or renew) |
| `xroad.proxy-ui-api.acme-authorization-wait-attempts` | 5 | Number of attempts to check whether the ACME authorizations have completed before giving up |
| `xroad.proxy-ui-api.acme-authorization-wait-interval` | 5 | Time in seconds to wait between the checks of whether the ACME authorizations are completed. |
| `xroad.proxy-ui-api.acme-certificate-wait-attempts` | 5 | Number of attempts to poll for ACME certificate issuance. |
| `xroad.proxy-ui-api.acme-certificate-wait-interval` | 5 | Time in seconds to wait between the checks of whether the ACME certificate is issued. |
| `xroad.proxy-ui-api.acme-certificate-account-key-pair-expiration` | 365 | Number of days for which the self-signed certificate of the ACME server account is valid. |
| `xroad.proxy-ui-api.acme-challenge-port-enabled` | false | If `true`, the API listens on the ACME challenge port for the ACME challenge requests. Country profile value: `FI`: `true`. |
| `xroad.proxy-ui-api.acme-challenge-port` | 80 | Port on which the API listens for the ACME challenge requests when `acme-challenge-port-enabled` is `true`. ACME servers always use port 80 for the challenge, so port 80 of the Connector host must redirect to this port when the value is not 80. |
| `xroad.proxy-ui-api.acme-key-length` | 2048 | RSA key length in bits used for ACME certificate requests. |
| `xroad.proxy-ui-api.acme-challenge-path` | /etc/xroad/acme-challenge | File system path where ACME HTTP-01 challenge tokens are served. |
| `xroad.proxy-ui-api.proxy-server-url` | (empty) | URL of the Connector proxy that the Management REST API uses. When the value is empty, the URL is `https://localhost:<client HTTPS port>`, where the client HTTPS port is the value of `xroad.proxy.client-proxy.client-https-port`. |
| `xroad.proxy-ui-api.proxy-server-connect-timeout` | 30000 | Milliseconds to wait when establishing a connection to the proxy server. |
| `xroad.proxy-ui-api.proxy-server-socket-timeout` | 0 | Milliseconds to wait for data from the proxy server socket (0 = no timeout). |
| `xroad.proxy-ui-api.proxy-server-enable-connection-reuse` | false | When enabled, HTTP connections to the proxy server are reused across requests. |
| `xroad.proxy-ui-api.proxy-tls-protocols` | TLSv1.2 | TLS protocols accepted by the Admin API proxy connection. |
| `xroad.proxy-ui-api.proxy-tls-cipher-suites` | See [client-tls-ciphers](#ref-client-tls-ciphers) | TLS cipher suites accepted by the Admin API proxy connection. |
| `xroad.proxy-ui-api.key-management-api-whitelist` | `127.0.0.0/8, ::1` | Comma-separated list of plain IP addresses or address ranges in CIDR notation, which are allowed to call key management endpoints using basic authentication |
| `xroad.proxy-ui-api.regular-api-whitelist` | `0.0.0.0/0, ::/0` | Comma-separated list of plain IP addresses or address ranges in CIDR notation, which are allowed to call regular endpoints using api key authentication |

#### 3.3.2 TLS certificate provisioning parameters: `xroad.proxy-ui-api.tls.certificate-provisioning`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.proxy-ui-api.tls.certificate-provisioning.issuance-role-name` | xrd-internal | Secret store PKI role name used when provisioning the Management REST API TLS certificate. |
| `xroad.proxy-ui-api.tls.certificate-provisioning.common-name` | localhost | Common name set on the provisioned Management REST API TLS certificate. The default value is the value of the environment variable `XROAD_HOST` when it is set. |
| `xroad.proxy-ui-api.tls.certificate-provisioning.alt-names` | (empty) | DNS subject alternative names included in the provisioned Management REST API TLS certificate. |
| `xroad.proxy-ui-api.tls.certificate-provisioning.ip-subject-alt-names` | 127.0.0.1 | IP subject alternative names included in the provisioned Management REST API TLS certificate. |
| `xroad.proxy-ui-api.tls.certificate-provisioning.ttl` | 3650d | Validity period of the provisioned Management REST API TLS certificate, for example `3650d`. |
| `xroad.proxy-ui-api.tls.certificate-provisioning.secret-store-pki-path` | xrd-pki | Secret store PKI secrets engine mount path for Management REST API TLS certificate provisioning. |

#### 3.3.3 Complementary user role mappings: `xroad.proxy-ui-api.complementary-user-role-mappings`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.proxy-ui-api.complementary-user-role-mappings.xroad-security-officer` | (empty) | Comma-separated list of additional UNIX groups that are mapped to the role Security Officer. The group `xroad-security-officer` is always mapped to the role and cannot be removed. |
| `xroad.proxy-ui-api.complementary-user-role-mappings.xroad-registration-officer` | (empty) | Comma-separated list of additional UNIX groups that are mapped to the role Registration Officer. The group `xroad-registration-officer` is always mapped to the role and cannot be removed. |
| `xroad.proxy-ui-api.complementary-user-role-mappings.xroad-service-administrator` | (empty) | Comma-separated list of additional UNIX groups that are mapped to the role Service Administrator. The group `xroad-service-administrator` is always mapped to the role and cannot be removed. |
| `xroad.proxy-ui-api.complementary-user-role-mappings.xroad-system-administrator` | (empty) | Comma-separated list of additional UNIX groups that are mapped to the role System Administrator. The group `xroad-system-administrator` is always mapped to the role and cannot be removed. |
| `xroad.proxy-ui-api.complementary-user-role-mappings.xroad-securityserver-observer` | (empty) | Comma-separated list of additional UNIX groups that are mapped to the role Security Server Observer. The group `xroad-securityserver-observer` is always mapped to the role and cannot be removed. |
| `xroad.proxy-ui-api.complementary-user-role-mappings.xroad-management-service` | (empty) | Comma-separated list of additional UNIX groups that are mapped to the role Management Service. |

#### 3.3.4 Dataspace provisioning parameters: `xroad.proxy-ui-api.dataspace`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.proxy-ui-api.dataspace.provisioning-enabled` | true | Controls whether the background job that provisions the dataspace participants runs. **Warning**: when the value is `false`, new Participants do not get a dataspace identity and credential, and the decommissioned participants are not torn down. |
| `xroad.proxy-ui-api.dataspace.control-plane-url` | (empty) | Not used by the Security Server admin service. |
| `xroad.proxy-ui-api.dataspace.identity-hub-sts-port` | 7184 | Port of the Security Token Service API of the identity hub, which the admin service uses to build the STS token URL of a participant. |
| `xroad.proxy-ui-api.dataspace.identity-hub-credentials-port` | 7185 | Port of the credential service of the identity hub, which the admin service uses to build the credential service URL of a participant. |
| `xroad.proxy-ui-api.dataspace.credential-definition-id` | xroad-membership-credential-definition | Identifier of the credential definition of the membership credential that the admin service provisions. |
| `xroad.proxy-ui-api.dataspace.identity_token` | (empty) | Not used by the Security Server admin service. |
| `xroad.proxy-ui-api.dataspace.control-plane-token` | (empty) | Not used by the Security Server admin service. |
| `xroad.proxy-ui-api.dataspace.request-timeout-millis` | 15000 | Not used by the Security Server admin service. |
| `xroad.proxy-ui-api.dataspace.poll-timeout-millis` | 30000 | Not used by the Security Server admin service. |
| `xroad.proxy-ui-api.dataspace.poll-interval-millis` | 2000 | Not used by the Security Server admin service. |
| `xroad.proxy-ui-api.dataspace.provisioning-tick-ms` | 30000 | Interval in milliseconds at which the provisioning job of the dataspace participants runs. |
| `xroad.proxy-ui-api.dataspace.provisioning-batch-size` | 100 | Number of participant contexts, including the system context and the Participants, that the provisioning job binds and provisions in one batch. The job runs all batches in each pass, so the value does not limit the amount of work in a pass. The value must be positive. |
| `xroad.proxy-ui-api.dataspace.publication-submitted-timeout-minutes` | 60 | Time in minutes after which the admin service sends a value again when the global configuration does not contain it yet. The value must be from 5 to 10080. |
| `xroad.proxy-ui-api.dataspace.tls-certificate-contacts` | (empty) | Comma-separated list of the e-mail addresses that are used as the contacts of the ACME account for the dataspace TLS certificate. |
| `xroad.proxy-ui-api.dataspace.tls-certificate-notification-contacts` | (empty) | Comma-separated list of the e-mail addresses that receive a notification about the enrollment and the renewal of the dataspace TLS certificate. |
| `xroad.proxy-ui-api.dataspace.tls-certificate-renewal-success-notification-enabled` | true | If `true`, the admin service sends a notification e-mail when a dataspace TLS certificate is enrolled or renewed successfully. |
| `xroad.proxy-ui-api.dataspace.tls-certificate-renewal-failure-notification-enabled` | true | If `true`, the admin service sends a notification e-mail when the enrollment or the renewal of a dataspace TLS certificate fails. |

#### 3.3.5 Management request parameters: `xroad.proxy-ui-api.management-requests`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.proxy-ui-api.management-requests.address-change-expiry` | 180m | Time that a requested address change waits for the global configuration to show the new address. After that time the request is dropped. The value is a duration, for example `30m` or `3h`. The minimum value is 1 minute. |

#### 3.3.6 ACME and e-mail notification parameters: `xroad.acme`, `xroad.mail-notification`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.acme` | (empty) | Complete configuration of ACME (the certificate authorities, the external account binding credentials and so on) as one YAML or JSON document. When the value is empty, ACME is disabled. |
| `xroad.mail-notification` | (empty) | Complete configuration of the e-mail notifications (the mail server, the contacts and so on) as one YAML or JSON document. When the value is empty, the Connector does not send e-mail notifications. |

### 3.4 Signer parameters

#### 3.4.1 Signer parameters: `xroad.signer`

The `xroad-signer` service reads the parameters of the prefix `xroad.signer`. The default values in the table are the default values on the Connector. The Registry and the Registry Proxy have their own default values of some parameters, see chapters [4](#4-registry-system-parameters) and [5](#5-registry-proxy-system-parameters).

Hardware token (HSM) modules are not configured through a file on disk. They are configured as one JSON document in the parameter `xroad.signer.modules`. The fields of the JSON document are described in section [2.7 Hardware Tokens](ug-cp_x-road_v8_configuration_proxy_manual.md#27-hardware-tokens) of the Registry Proxy Manual.

The parameter `xroad.signer.autologin.tokens.<token-id>.pin` holds the PIN of the token `<token-id>` for the automatic login. When the signer starts, it stores the PIN in the secret store if the secret store has no PIN for that token. The automatic login reads the PIN from the secret store. The signer does not read this parameter from the configuration database. For an example, see section [3.4 Autologin](../Sidecar/security_server_sidecar_user_guide.md#34-autologin) of the Security Server Sidecar User Guide.

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.signer.selfsigned-cert-digest-algorithm` | SHA-512 | Digest algorithm that the signer uses when it creates a self-signed certificate. |
| `xroad.signer.csr-signature-digest-algorithm` | SHA-256 | Digest algorithm of the signature of a certificate signing request.<br/>The possible values are<br/>-   SHA-256,<br/>-   SHA-384,<br/>-   SHA-512. |
| `xroad.signer.enforce-token-pin-policy` | false | Controls enforcing the token PIN policy. When the value is `true`, the PIN of the software token must have at least 10 ASCII characters from at least three character classes (lowercase letters, uppercase letters, digits, special characters). Country profile value: `EE`, `EE-sidecar`, `FI`, `FO`: `true`. |
| `xroad.signer.ocsp-response-retrieval-active` | true | Controls the periodic retrieval of OCSP responses.<br/>`false` – the signer never schedules the OCSP response retrieval jobs;<br/>`true` – the signer retrieves OCSP responses periodically, at the interval `ocspFetchInterval` of the global configuration.<br/>The Connector has authentication keys, so the default value on the Connector is `true`. The registered default value of the parameter is `false`, and the `ss` profile of the signer sets it to `true`. In a container the configuration seed of the Connector writes the value `true`. |
| `xroad.signer.ocsp-retry-delay` | 60 | Delay in seconds between two attempts to retrieve OCSP responses after an attempt failed. The signer repeats the attempt until it succeeds, and then returns to the normal OCSP refresh schedule defined by `ocspFetchInterval`. If the value is higher than `ocspFetchInterval`, the signer uses the value of `ocspFetchInterval` as the delay. |
| `xroad.signer.ocsp-cache-path` | /var/cache/xroad/ | Absolute path to the directory where the cached OCSP responses are stored. |
| `xroad.signer.ocsp-prioritization-strategy` | NONE | Strategy that determines which OCSP responders the signer uses, and in which order, to get OCSP responses.<br/>The possible values are<br/>-   **ONLY_FREE** – only free OCSP responders are used;<br/>-   **ONLY_PAID** – only paid OCSP responders are used;<br/>-   **FREE_FIRST** – free OCSP responders are used first. If no response is received, paid responders are used next, and responders with an undefined cost type last;<br/>-   **PAID_FIRST** – paid OCSP responders are used first. If no response is received, free responders are used next, and responders with an undefined cost type last;<br/>-   **NONE** – the OCSP responders are neither filtered nor reordered. |
| `xroad.signer.module-manager-update-interval` | 60 | Update interval of the hardware token (HSM) module manager, in seconds. |
| `xroad.signer.soft-token-rsa-sign-mechanism` | CKM_RSA_PKCS | PKCS#11 mechanism that the software token uses for RSA signing. |
| `xroad.signer.soft-token-ec-sign-mechanism` | CKM_ECDSA | PKCS#11 mechanism that the software token uses for EC signing. |
| `xroad.signer.soft-token-pin-keystore-algorithm` | RSA | Key algorithm that the signer uses to create the PIN keystore of the software token.<br/>The possible values are `RSA` and `EC`. |
| `xroad.signer.key-length` | 2048 | Key length of the authentication and signing keys that the signer generates. Country profile value: `EE`, `EE-sidecar`, `FI`, `FO`: `3072`. |
| `xroad.signer.key-named-curve` | secp256r1 | Named curve of the authentication and signing keys that the signer generates when it uses an EC algorithm. |
| `xroad.signer.modules` | (empty) | JSON object that maps a module type name to the settings of one hardware token (HSM) module. An empty value means that no hardware token module is configured. The settings of a module are described in section [2.7 Hardware Tokens](ug-cp_x-road_v8_configuration_proxy_manual.md#27-hardware-tokens) of the Registry Proxy Manual. |
| `xroad.signer.autologin.enabled` | false | Controls whether the signer logs in to the tokens automatically when it starts. |
| `xroad.signer.autologin.retry.retry-delay` | 3s | Initial delay between two automatic login attempts. The value is a duration, for example `3s`. |
| `xroad.signer.autologin.retry.retry-exponential-backoff-multiplier` | 1.0 | Multiplier that the signer applies to the delay of the automatic login after each failed attempt. |
| `xroad.signer.autologin.retry.retry-max-attempts` | 20 | Maximum number of automatic login retries after the first attempt. |
| `xroad.signer.autologin.retry.retry-timeout` | 60s | Time limit for all automatic login attempts together. The value is a duration, for example `60s`. |
| `xroad.signer.addon.hwtoken.enabled` | false | Controls whether the hardware token (HSM) add-on is enabled. |
| `xroad.signer.addon.hwtoken.session-pool-enabled` | false | Controls whether the signer pools the PKCS#11 sessions of the hardware token. |
| `xroad.signer.addon.hwtoken.session-pool-max-total` | 10 | Maximum number of PKCS#11 sessions in the session pool of the hardware token. |
| `xroad.signer.addon.hwtoken.session-pool-min-idle` | 2 | Minimum number of idle PKCS#11 sessions that the pool of the hardware token keeps. |
| `xroad.signer.addon.hwtoken.session-pool-max-idle` | 5 | Maximum number of idle PKCS#11 sessions that the pool of the hardware token keeps. |
| `xroad.signer.addon.hwtoken.session-acquire-timeout` | 15s | Maximum time to wait for a PKCS#11 session from the pool. The value is a duration, for example `15s`. |
| `xroad.signer.pin-hasher.iterations` | 4 | Argon2 iteration count that the signer uses when it hashes token PINs. |
| `xroad.signer.pin-hasher.memory-kb` | 19456 | Argon2 memory cost in kilobytes that the signer uses when it hashes token PINs. |
| `xroad.signer.pin-hasher.parallelism` | 4 | Argon2 parallelism degree that the signer uses when it hashes token PINs. |
| `xroad.signer.pin-hasher.hash-length` | 32 | Length in bytes of the hash that the signer creates when it hashes token PINs. |
| `xroad.signer.pin-hasher.salt-length` | 16 | Length in bytes of the random salt that the signer uses when it hashes token PINs. The possible values are 8 to 64. |
| `xroad.signer.rpc.enabled` | true | Controls whether the signer gRPC server is enabled. |
| `xroad.signer.rpc.listen-address` | 127.0.0.1 (containers: 0.0.0.0) | IP address on which the signer gRPC server listens. |
| `xroad.signer.rpc.port` | 5560 | TCP port on which the signer gRPC server listens. |

#### 3.4.2 Soft token signer parameters: `xroad.softtoken-signer`

The soft token signer (`xroad-softtoken-signer`) runs only in a containerized Connector. It reads the parameters of the prefix `xroad.softtoken-signer`. The soft token signer takes the keys of the software token from the signer.

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.softtoken-signer.keys.sync-rate` | 30s | Interval at which the soft token signer synchronizes its keys with the signer. The value is a duration, for example `30s`. |
| `xroad.softtoken-signer.health-check.key-sync.max-consecutive-failures` | 3 | Number of consecutive failed key synchronizations after which the liveness probe of the soft token signer reports DOWN. |
| `xroad.softtoken-signer.health-check.key-sync.max-sync-age` | 5m | Time since the last successful key synchronization after which the readiness probe of the soft token signer reports DOWN. The value is a duration, for example `5m`. |
| `xroad.softtoken-signer.rpc.enabled` | true | Controls whether the soft token signer gRPC server is enabled. |
| `xroad.softtoken-signer.rpc.listen-address` | 127.0.0.1 (containers: 0.0.0.0) | IP address on which the soft token signer gRPC server listens. |
| `xroad.softtoken-signer.rpc.port` | 5561 | TCP port on which the soft token signer gRPC server listens. |

### 3.5 Anti-DoS parameters: `xroad.anti-dos`

| **Parameter**                            | **Default value** | **Description**                                                                                                                                              |
|------------------------------------------|-------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `xroad.anti-dos.enabled`                  | true              | Flag for enabling or disabling the AntiDOS system.                                                                                                           |
| `xroad.anti-dos.max-cpu-load`             | 1.1               | Maximum allowed CPU load for accepting new connections. If set to &gt; 1.0, then CPU load is not checked.                                                    |
| `xroad.anti-dos.max-heap-usage`           | 1.1               | Specifies the maximum allowed Java heap usage when accepting new connections. If set to &gt; 1.0, then heap usage is not checked.                            |
| `xroad.anti-dos.max-parallel-connections` | 5000              | Maximum number of parallel connections for AntiDOS.                                                                                                          |
| `xroad.anti-dos.min-free-file-handles`    | 100               | Minimum amount of free file handles in the system for accepting new connections. At least one free file handle must be available to accept a new connection. |

### 3.6 Configuration Client parameters: `xroad.configuration-client`

The Configuration Client parameters are described in section [6.6 Configuration Client: `xroad.configuration-client`](#66-configuration-client-xroadconfiguration-client).

### 3.7 Message log parameters: `xroad.proxy.message-log`

The message log parameters belong to four prefixes: `xroad.proxy.message-log` (message logging in the proxy), `xroad.proxy.message-log.timestamper` (time-stamping), `xroad.message-log-archiver` (archiving and clean-up) and `xroad.message-log-encryption` (encryption of the archive and of the database).

#### 3.7.1 Message logging parameters: `xroad.proxy.message-log`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.proxy.message-log.enabled` | true | Enable message logging. |
| `xroad.proxy.message-log.message-body-logging` | true | Controls whether the message body is logged.<br/>`true` – the messages are logged in their original form;<br/>`false` – the message body is cleared of its contents (the SOAP body has an empty child element, the REST message body, service path and query parameters are omitted). In addition, only a specific set of the SOAP header elements and the REST HTTP headers is logged, see section [3.7.5](#375-note-on-logged-x-road-message-headers). Details such as the formatting and the namespace labels of the XML message can change, and new elements can appear for default values in the SOAP header. Removing the message body is usually done for confidentiality reasons. A message that has been changed this way cannot be verified with the `asicverifier` tool. Country profile value: `FI`, `IS`: `false`. |
| `xroad.proxy.message-log.max-loggable-message-body-size` | 10485760 | Maximum loggable size of a REST message body, in bytes. Country profile value: `EE`, `EE-sidecar`: `20971520`. |
| `xroad.proxy.message-log.truncated-body-allowed` | false | Controls what happens when a REST message body is larger than `max-loggable-message-body-size`.<br/>`true` – the body is truncated in the log;<br/>`false` – the message is rejected. |
| `xroad.proxy.message-log.hash-algo-id` | SHA-512 | Algorithm that the message log uses for hashing. The possible values are SHA-224, SHA-256, SHA-384 and SHA-512. |
| `xroad.proxy.message-log.timestamping-prioritization-strategy` | NONE | Strategy that determines which time-stamping services the proxy uses, and in which order.<br/>`ONLY_FREE` – only free services;<br/>`ONLY_PAID` – only paid services;<br/>`FREE_FIRST` – free services first, then paid services if there is no successful response, then services whose cost type is undefined;<br/>`PAID_FIRST` – paid services first, then free services if there is no successful response, then services whose cost type is undefined;<br/>`NONE` – the proxy does not reorder or filter the services. |
| `xroad.proxy.message-log.enabled-body-logging-local-producer-subsystems` | (empty) | Subsystem-specific overrides of the message body logging for local producer subsystems, that is, the subsystems of this Connector that provide services to external clients. The Connector uses the parameter when `message-body-logging` is `false`. The value is a comma-separated list of the identifiers of the subsystems for which message body logging is enabled, for example `DEV/COM/222/SUBSYSTEM_A1, DEV/COM/222/SUBSYSTEM_A2`, where `DEV` is the Dataspace, `COM` is the Participant class, `222` is the Participant code and `SUBSYSTEM_A1` is the subsystem code. The parameter works on the subsystem level only; you cannot configure message body logging per Participant. A subsystem whose code contains a slash (`/`) cannot be configured with this parameter. |
| `xroad.proxy.message-log.enabled-body-logging-remote-producer-subsystems` | (empty) | Subsystem-specific overrides of the message body logging for remote producer subsystems, that is, the remote subsystems that provide services that this Connector uses. The Connector uses the parameter when `message-body-logging` is `false`. The value has the same format as the value of `enabled-body-logging-local-producer-subsystems`. |
| `xroad.proxy.message-log.disabled-body-logging-local-producer-subsystems` | (empty) | Same as `enabled-body-logging-local-producer-subsystems`, but the Connector uses the parameter when `message-body-logging` is `true`, and the listed subsystems have message body logging disabled. |
| `xroad.proxy.message-log.disabled-body-logging-remote-producer-subsystems` | (empty) | Same as `enabled-body-logging-remote-producer-subsystems`, but the Connector uses the parameter when `message-body-logging` is `true`, and the listed subsystems have message body logging disabled. |

#### 3.7.2 Time-stamping parameters: `xroad.proxy.message-log.timestamper`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.proxy.message-log.timestamper.client-connect-timeout` | 20000 | Connect timeout of the time-stamping client, in milliseconds. A value of zero means an infinite timeout. |
| `xroad.proxy.message-log.timestamper.client-read-timeout` | 60000 | Read timeout of the time-stamping client, in milliseconds. A value of zero means an infinite timeout. |
| `xroad.proxy.message-log.timestamper.timestamp-immediately` | false | Controls when the time-stamp is created.<br/>`true` – the time-stamp is created synchronously for each request message. This guarantees the time-stamp at the time of logging the message, and some security policies require it;<br/>`false` – the time-stamps are created in batches. |
| `xroad.proxy.message-log.timestamper.records-limit` | 10000 | Maximum number of message records that the timestamper time-stamps in one batch. When the number of message records in a batch is more than 70 % of the value, the proxy writes a warning to `proxy.log`. |
| `xroad.proxy.message-log.timestamper.retry-delay` | 60 | Delay in seconds before the timestamper tries again after a batch time-stamping failed. The timestamper repeats the attempt until it gets a time-stamp, and then returns to the normal time-stamping schedule. When the value is higher than the value of the Registry system parameter `timeStampingIntervalSeconds`, the timestamper uses the value of `timeStampingIntervalSeconds`. When the value is zero, the timestamper uses the value of `timeStampingIntervalSeconds`. |
| `xroad.proxy.message-log.timestamper.acceptable-timestamp-failure-period` | 14400 | Time in seconds for which time-stamping can fail, for any reason, before the message log stops accepting messages and the Connector stops accepting requests. A value of zero disables the check. The value should not be lower than the value of the Registry system parameter `timeStampingIntervalSeconds`. Country profile value: `FI`: `172800`. |

#### 3.7.3 Archiver parameters: `xroad.message-log-archiver`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.message-log-archiver.clean-transaction-batch-size` | 10000 | Maximum number of message log records removed per database transaction during clean-up. |
| `xroad.message-log-archiver.clean-keep-records-for` | 30 | Number of days to retain archived message log records before they are deleted. |
| `xroad.message-log-archiver.max-filesize` | 33554432 | Maximum size in bytes of a single message log archive file. |
| `xroad.message-log-archiver.transaction-batch-size` | 10000 | Number of message log records processed in a single archiving transaction batch. |
| `xroad.message-log-archiver.archive-path` | /var/lib/xroad | Absolute path to the directory where archived message log files are stored. |
| `xroad.message-log-archiver.archive-transfer-command` | (empty) | Shell command executed after each archiving run to transfer archive files (e.g. to remote storage). Leave empty to disable. |
| `xroad.message-log-archiver.hash-algo-id` | SHA-512 | The algorithm identifier used for hashing in the message log archive. Possible values are SHA-224, SHA-256, SHA-384, SHA-512. |

#### 3.7.4 Encryption parameters: `xroad.message-log-encryption`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.message-log-encryption.archive.encryption-enabled` | false | When enabled, message log archive files are encrypted using OpenPGP (GnuPG). |
| `xroad.message-log-encryption.archive.default-key-id` | (empty) | Default OpenPGP key ID used to encrypt message log archive files when no Participant-specific key is configured. |
| `xroad.message-log-encryption.archive.grouping-strategy` | NONE | Strategy for grouping records into archive files. The possible values are `NONE` (no grouping), `MEMBER` (group by Participant) and `SUBSYSTEM` (group by subsystem). |
| `xroad.message-log-encryption.archive.grouping-keys` | (empty) | Encryption keys per Participant or subsystem, used with the grouping strategies `MEMBER` and `SUBSYSTEM`. The value is a JSON object whose names are the identifiers of the Participant or subsystem and whose values are lists of key identifiers, for example `{"DEV/COM/222":["key-1","key-2"]}`. |
| `xroad.message-log-encryption.db.encryption-enabled` | false | When enabled, message bodies are stored in the database in encrypted form. |
| `xroad.message-log-encryption.db.key-id` | default | Identifier of the encryption key used for database-level message log encryption. |

#### 3.7.5 Note on logged X-Road message headers

If the message log has the message body logging disabled, only a preconfigured set of the SOAP headers and/or
REST HTTP headers will be included in the message log.

**SOAP**

The logged SOAP headers are the X-Road message headers listed in [Chapter 2.2](../Protocols/pr-mess_x-road_message_protocol.md#22-message-headers) of
the X-Road Message Protocol document \[[PR-MESS](#Ref_PR-MESS)\], as well as the `representedParty` extension of the X-Road protocol described in the
extension's [XML schema](http://x-road.eu/xsd/representation.xsd). The Security Server targeting extension for the X-Road message protocol
\[[PR-TARGETSS](#Ref_PR-TARGETSS)\] or the Security Token Extension \[[PR-SECTOKEN](#Ref_PR-SECTOKEN)\] will not be included in the message log.

**REST**

The logged HTTP headers are the X-Road HTTP headers listed in [Chapter 4.3](../Protocols/pr-rest_x-road_message_protocol_for_rest.md#43-use-of-http-headers) of
the X-Road Message Protocol for REST document \[[PR-REST](#Ref_PR-REST)\], including the Security Server targeting
extension for the X-Road message protocol \[[PR-TARGETSS](#Ref_PR-TARGETSS)\]. All other HTTP headers are excluded from
the message log.

### 3.8 Server configuration cache parameters: `xroad.common-server-conf`

The proxy, the admin service, the environmental monitor and the dataspace connector cache the server configuration of the Connector (clients, services, service endpoints and access rights) that they read from the database. These parameters set how long the entries are kept and how many entries each cache holds.

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.common-server-conf.cache-period` | 60 | How long (in seconds) server configuration entries are cached before being re-read. |
| `xroad.common-server-conf.client-cache-size` | 100 | Maximum number of entries in the server configuration client cache. |
| `xroad.common-server-conf.service-cache-size` | 1000 | Maximum number of entries in the server configuration service cache. |
| `xroad.common-server-conf.service-endpoints-cache-size` | 100000 | Maximum number of service endpoint entries kept in the server configuration cache. |
| `xroad.common-server-conf.acl-cache-size` | 100000 | Maximum number of entries in the server configuration access control list (ACL) cache. |

### 3.9 Auxiliary service parameters: `xroad.auxiliary-service`

The auxiliary service creates and restores the backups and runs the archiving and the clean-up of the message log. The parameters are in four groups: `backup`, `message-log`, `rpc` and `readiness-check`.

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.auxiliary-service.backup.location` | /var/lib/xroad/backup | File system directory where backup archives are stored. |
| `xroad.auxiliary-service.backup.valid-filename-pattern` | `^(?!\.)[\w\.\-]+\.gpg$` | Regular expression that valid backup filenames must match. |
| `xroad.auxiliary-service.backup.autobackup-cron-expression` | `0 15 3 * * ?` | Quartz cron expression \[[CRON](#Ref_CRON)\] that defines when the automatic backups are created. |
| `xroad.auxiliary-service.backup.autobackup-script-path` | /usr/share/xroad/scripts/autobackup_xroad_proxy_configuration.sh (containers: /usr/share/xroad/scripts/containerised/autobackup.sh) | Path to the script executed when an automatic backup runs. |
| `xroad.auxiliary-service.backup.autobackup-delete-old-backups-cron` | `0 0 4 * * ?` | Quartz cron expression \[[CRON](#Ref_CRON)\] that defines when the old automatic backups are deleted. |
| `xroad.auxiliary-service.backup.autobackup-keep-for` | 30d | Time for which the automatic backups are kept. The value is a duration, for example `30d`. |
| `xroad.auxiliary-service.backup.script-path` | /usr/share/xroad/scripts/backup_xroad_proxy_configuration.sh (containers: /usr/share/xroad/scripts/containerised/create_backup.sh) | Path to the manual backup script. |
| `xroad.auxiliary-service.backup.restore-script-path` | /usr/share/xroad/scripts/restore_xroad_proxy_configuration.sh (containers: /usr/share/xroad/scripts/containerised/restore_backup.sh) | Path to the backup restore script. |
| `xroad.auxiliary-service.backup.create-backup-metadata-path` | /usr/share/xroad/scripts/_create_backup_metadata.sh (containers: /usr/share/xroad/scripts/containerised/create_backup_metadata.sh) | Path to the script that parses an uploaded backup's tar label and writes its ".metadata" file. |
| `xroad.auxiliary-service.backup.backup-format-version-file-path` | /usr/share/xroad/scripts/_backup_format_version (containers: /usr/share/xroad/scripts/containerised/backup_format_version) | Path to the file containing the current backup format version, used to determine backup compatibility. |
| `xroad.auxiliary-service.backup.generate-gpg-keypair-path` | /usr/share/xroad/scripts/generate_gpg_keypair.sh | Path to the script that generates a GPG key pair for backup encryption. |
| `xroad.auxiliary-service.backup.gpgkeys-home` | /etc/xroad/gpghome | Directory used as the GNUPGHOME for backup GPG operations. |
| `xroad.auxiliary-service.backup.encryption-enabled` | false | When enabled, backup archives are encrypted with GPG. |
| `xroad.auxiliary-service.backup.encryption-keyids` | (empty) | Comma-separated list of the GPG key identifiers that are used to encrypt the backup archives. |
| `xroad.auxiliary-service.message-log.archive-cron` | `0 0 0/6 1/1 * ?` | Quartz cron expression \[[CRON](#Ref_CRON)\] that defines when the time-stamped messages are archived. |
| `xroad.auxiliary-service.message-log.clean-cron` | `0 0 0/12 1/1 * ?` | Quartz cron expression \[[CRON](#Ref_CRON)\] that defines when the old message log records are cleaned up. |
| `xroad.auxiliary-service.message-log.command-path` | /usr/share/xroad/bin/xroad-message-log-archiver (containers: /usr/share/xroad/scripts/containerised/message_log_archiver.sh) | Path to the message log archiver executable. |
| `xroad.auxiliary-service.rpc.enabled` | true | Enable the auxiliary service gRPC server. |
| `xroad.auxiliary-service.rpc.listen-address` | 127.0.0.1 (containers: 0.0.0.0) | IP address on which the auxiliary service gRPC server listens. |
| `xroad.auxiliary-service.rpc.port` | 5666 | Port on which the auxiliary service gRPC server listens. |
| `xroad.auxiliary-service.readiness-check.kubernetes.service-host` | (empty) | Kubernetes API server hostname for readiness checks (leave empty to disable). |
| `xroad.auxiliary-service.readiness-check.kubernetes.service-port` | (empty) | Kubernetes API server port for readiness checks. |
| `xroad.auxiliary-service.readiness-check.kubernetes.token-path` | /var/run/secrets/kubernetes.io/serviceaccount/token | File system path to the Kubernetes service account token used for readiness checks. |
| `xroad.auxiliary-service.readiness-check.kubernetes.ca-cert-path` | /var/run/secrets/kubernetes.io/serviceaccount/ca.crt | File system path to the Kubernetes CA certificate used for readiness checks. |
| `xroad.auxiliary-service.readiness-check.kubernetes.connect-timeout-ms` | 5000 | Milliseconds to wait when connecting to the Kubernetes API for readiness checks. |
| `xroad.auxiliary-service.readiness-check.kubernetes.read-timeout-ms` | 5000 | Milliseconds to wait when reading a response from the Kubernetes API for readiness checks. |

### 3.10 Dataspace parameters

The dataspace services of the Connector are the control plane (`xroad-ds-control-plane`) and the identity hub (`xroad-ds-identity-hub`). They read the parameters of the prefix `xroad.dsp` and of its sub-prefixes. The Connector admin service reads the ports of the prefix `xroad.dsp` and the parameters of the prefix `xroad.dataspace.identity-hub-provisioning`.

The parameters of the prefix `xroad.proxy.dsp` for the data plane of the Connector are described in section [3.2.9](#329-dataspace-data-plane-parameters-xroadproxydsp). The parameters of the prefix `xroad.dsp.did-resolution` and the parameters of the Issuer Service on the Registry are described in section [4.6](#46-issuer-service-parameters).

**Settings files of the dataspace components.** On a native installation, a settings file in `/etc/xroad/conf.d/` sets the `edc.*` values of one dataspace component. The files do not set the parameters of this guide: the `xroad.*` parameters are set only as rows in the configuration database.

* `local-dsp.yaml`: the proxy (`xroad-proxy`)
* `local-ds-control-plane.yaml`: the control plane (`xroad-ds-control-plane`)
* `local-ds-identity-hub.yaml`: the identity hub (`xroad-ds-identity-hub`)
* `local-ds-issuer-service.yaml`: the Issuer Service on the Registry (`xroad-ds-issuer-service`)

The stock EDC settings of section [3.10.8](#3108-issuer-data-outage-tolerance-xroaddspissuer-data) are set in the files of the control plane and the identity hub.

#### 3.10.1 General parameters: `xroad.dsp`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.dsp.did-port` | 7183 | Port on which the identity hub serves the DID documents. The Connector also uses this port in the DIDs of the Connector. Allowed values are from 1 to 65535. |
| `xroad.dsp.dsp-port` | 8183 | Port of the Dataspace Protocol endpoint that the control plane serves. The Connector also uses this port in the Dataspace Protocol base URL of the Connector. Allowed values are from 1 to 65535. |

The installer requires different values for the two ports. A change of the ports after the DIDs are bound is not supported. For the choice of the ports at installation, see section [2.7.3 DID and DSP ports](ig-ss_x-road_v8_security_server_installation_guide.md#273-did-and-dsp-ports) of the Security Server Installation Guide for Ubuntu.

#### 3.10.2 Catalog cache parameters: `xroad.dsp.catalog.cache`

The control plane keeps the assets, policy definitions and contract definitions that it reads from the server configuration of the Connector in a cache.

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.dsp.catalog.cache.enabled` | true | Turns the cache on or off. |
| `xroad.dsp.catalog.cache.ttl-seconds` | 60 | Time in seconds after which an entry of the cache expires. The value must be above 0. |
| `xroad.dsp.catalog.cache.find-by-id-max-size` | 10000 | Maximum number of entries in the cache for single lookups (by ID and by data address). The value must be at least 1. |

#### 3.10.3 Built-in service parameters: `xroad.dsp.builtin-services`

The control plane adds catalog entries for the built-in services of the Security Server, although these services are not in the server configuration.

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.dsp.builtin-services.proxyMonitor.enabled` | true | When true, the catalog has an entry for the built-in service `getSecurityServerMetrics`. |
| `xroad.dsp.builtin-services.opMonitor.enabled` | true | When true, the catalog has entries for the built-in services `getSecurityServerOperationalData` and `getSecurityServerHealthData`. |
| `xroad.dsp.builtin-services.metaservices.enabled` | true | When true, the catalog has entries for the built-in services `listMethods`, `allowedMethods`, `getWsdl` and `getOpenAPI`. |
| `xroad.dsp.builtin-services.server-proxy-url` | http://localhost:5500/ | Base URL in the data address of the built-in services. The value must not be empty. |

#### 3.10.4 Issuer trust parameters: `xroad.dsp.issuer-trust`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.dsp.issuer-trust.refresh-interval-seconds` | 60 | How often, in seconds, the control plane reloads the trusted Issuer DIDs from the global configuration. A DID that is removed from the global configuration loses trust within one interval. The value must be above 0. A value of 0 or less stops the control plane from starting. |

#### 3.10.5 Task polling parameters: `xroad.dsp.task-poll`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.dsp.task-poll.workers` | 4 | Number of worker threads that run the contract negotiation and data transfer tasks from the task store. The value must be at least 1. A value in the database below 1 stops the service from starting. |

#### 3.10.6 Outbound HTTP client parameters: `xroad.dsp.outbound-http`

The control plane and the identity hub on the Connector, and the Issuer Service on the Registry, use one HTTP client for all their outbound dataspace connections: DID resolution, Secure Token Service calls, Dataspace Protocol calls, and credential and statuslist downloads. The control plane and the identity hub on the Connector stop when a value in the database is outside the allowed range of a parameter. The Issuer Service on the Registry writes a warning and uses the default value.

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.dsp.outbound-http.max-requests` | 64 | Maximum number of requests that the client runs at the same time. The value must be at least 1. |
| `xroad.dsp.outbound-http.max-requests-per-host` | 8 | Maximum number of requests to one host that the client runs at the same time. The value must be at least 1. |
| `xroad.dsp.outbound-http.connect-timeout-ms` | 10000 | Time in milliseconds to wait when the client opens a connection. The value must be above 0. |
| `xroad.dsp.outbound-http.read-timeout-ms` | 10000 | Time in milliseconds to wait for data when the client reads a response. The value must be above 0. |

#### 3.10.7 Control plane database pool parameters: `xroad.dsp.control-plane.pool`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.dsp.control-plane.pool.max-total` | 16 | Maximum number of database connections of the control plane. The value must be at least 1. The control plane logs a warning when the value is below 2 × `xroad.dsp.task-poll.workers` + 2. |
| `xroad.dsp.control-plane.pool.max-idle` | 16 | Maximum number of idle database connections of the control plane. The value must be at least 1. We recommend the same value as `xroad.dsp.control-plane.pool.max-total`. |

#### 3.10.8 Issuer data outage tolerance: `xroad.dsp.issuer-data`

These parameters control how the control plane and the identity hub keep and refresh the statuslists and issuer DID documents that they download from an Issuer Service, and the cleanup of expired issuer data. Both services use the same value of each parameter.

| **Parameter**                                              | **Default value** | **Description** |
|------------------------------------------------------------|-------------------|-----------------|
| `xroad.dsp.issuer-data.download-wait`                      | PT2S              | When no fresh copy of a statuslist or an issuer DID document is in memory, a check starts a download from the Issuer Service and waits for it up to this time. Checks that need the same data at the same time share one download. When the download does not finish in this time, the check uses the copy stored in the database until the copy expires (see *issuerDataFreshnessSeconds* in section [4.7.2](#472-settings)). A longer wait gives a slow Issuer Service more time to answer, but a check that needs a download can take this long. The value must be above 0. Reasonable values are from 1 to 10 seconds. Accepted formats are an ISO-8601 duration (for example `PT2S`), a number with the unit `ms`, `s`, `m`, `h` or `d` (for example `2s`) and a bare number of seconds (for example `2`). |
| `xroad.dsp.issuer-data.download-retry-seconds`             | 5,10,15,20,30,60  | After a failed download, the service waits this number of seconds before it downloads the same data again. During the wait, checks use the stored copy and do not call the Issuer Service, so an outage does not cause a download for each check. Entry n of the comma-separated list is the wait after failure n in a row. The last entry repeats for all later failures. With the default value, the waits are 5, 10, 15, 20 and 30 seconds, and then 60 seconds after each later failure. Every entry is a positive whole number. An entry longer than `download-expire-after` has no effect. When *issuerDataFreshnessSeconds* is 0, this wait also decides how long the checks fail after a failed download (see section [4.7.2](#472-settings)). |
| `xroad.dsp.issuer-data.download-expire-after`              | PT10M             | The longest time that the service remembers the failed downloads of the same data. The time starts at the check that started the first of these downloads. After this time the failures expire: the next check starts a new download, and the wait starts again from the first entry of `download-retry-seconds`. A download that still runs at that time does not stop, but the next check starts another download. The value must be above 0. Reasonable values are from PT5M to PT10M. Accepted formats are an ISO-8601 duration (for example `PT10M`), a number with the unit `ms`, `s`, `m`, `h` or `d` (for example `10m`) and a bare number of seconds (for example `600`). |
| `xroad.dsp.issuer-data.download-timeout`                   | PT30S             | The longest time that one download of a statuslist or an issuer DID document takes, from the start of the request to the end of the response. The limit covers the whole download, also when the Issuer Service sends the answer slowly. A download that takes longer stops and counts as a failed download. The service does not repeat a download within the limit; the wait in `download-retry-seconds` applies after it. The value must be above 0. Reasonable values are from PT10S to PT30S. A DID document of a participant is not affected by this limit. Accepted formats are an ISO-8601 duration (for example `PT30S`), a number with the unit `ms`, `s`, `m`, `h` or `d` (for example `30s`) and a bare number of seconds (for example `30`). |
| `xroad.dsp.issuer-data.cache.statuslist.size`              | 1000              | The most statuslists that the service keeps in memory. A statuslist in memory is used without a new download for the time `edc.iam.credential.revocation.cache.validity` (see the second table below). When memory holds this number of statuslists, the service removes one from memory to add a new one. The removed statuslist stays in the database. With the value 0, the service keeps no statuslist in memory. Outage tolerance still works: every check needs a download, but checks that run at the same time share one download, after a failed download the checks use the stored copy, and the wait of `download-retry-seconds` still limits the calls to the Issuer Service. Allowed values are whole numbers of 0 or more. |
| `xroad.dsp.issuer-data.cache.statuslist-download.size`     | 10000             | The most statuslists whose download runs or waits for a retry at one time. The service remembers each download for the time `download-expire-after`. When the limit is full, the service pushes out an entry: the checks that wait for it fail with a retryable error unless a usable copy is in the database, its retry wait is forgotten, its finished copy goes only to the database, and the next check starts a new download. A pushed-out download is not stopped. Reasonable values are at least double `xroad.dsp.issuer-data.cache.statuslist.size`; a lower value causes more retryable errors and more calls to the Issuer Service. Allowed values are whole numbers of 1 or more. |
| `xroad.dsp.issuer-data.cache.did-download.size`            | 10000             | The most issuer DID documents whose download runs or waits for a retry at one time. The service downloads only the issuer DIDs listed in global configuration. The service remembers each download for the time `download-expire-after`. When the limit is full, the service pushes out an entry: the checks that wait for it fail with a retryable error unless a usable copy is in the database, its retry wait is forgotten, its finished copy goes only to the database, and the next check starts a new download. A pushed-out download is not stopped. Reasonable values are at least double `edc.did.resolver.cache.size` (see the second table below); a lower value causes more retryable errors and more calls to the Issuer Service. Allowed values are whole numbers of 1 or more. |
| `xroad.dsp.issuer-data.cleanup.interval`                   | PT10M             | The time between runs of the cleanup. The cleanup removes the expired statuslists and issuer DID documents from the database, so that the table does not grow. Allowed values are 5 minutes or more. Accepted formats are an ISO-8601 duration (for example `PT10M`), a number with the unit `ms`, `s`, `m`, `h` or `d` (for example `10m`) and a bare number of seconds (for example `600`). |
| `xroad.dsp.issuer-data.cleanup.enabled`                    | true              | When *false*, the cleanup does not run, and expired statuslists and issuer DID documents stay in the database. A check never uses an expired copy. |

The issuer data mechanism also uses the following stock EDC settings. They are not X-Road parameters and they are not rows in the database. The packaged configuration does not set them, so the default values apply unless a settings file sets them, see the note at the start of section [3.10](#310-dataspace-parameters). Times are in milliseconds, as whole numbers without a unit.

| **EDC setting**                                | **Default value**        | **What it controls for issuer data** |
|------------------------------------------------|--------------------------|--------------------------------------|
| `edc.iam.credential.revocation.cache.validity` | 900000 (15 minutes)      | The time after a download during which a statuslist in memory is used without a new download, in milliseconds. |
| `edc.iam.credential.revocation.mimetype`       | `*/*`                    | The content types accepted for a downloaded statuslist. Use a comma-separated list. |
| `edc.iam.did.web.use.https`                    | true                     | When *false*, the address of an issuer DID document uses `http` instead of `https`. |
| `edc.webdid.doh.url`                           | not set                  | The DNS over HTTPS server that the service uses to download issuer DID documents. When not set, the service uses normal DNS. |
| `edc.did.resolver.cache.expiry`                | 300000 (5 minutes)       | The DID cache time, in milliseconds. The stock DID cache reuses a resolved DID document for this time. For an issuer DID document, this is also the time after a download during which the copy is used without a new download, and it is part of the expiry of the copy (see *issuerDataFreshnessSeconds* in section [4.7.2](#472-settings)). |
| `edc.did.resolver.cache.size`                  | 50                       | The most DID documents that the stock DID cache keeps. The cache holds every DID that the service resolves, not only issuer DIDs. With the value 0, the cache is off. This value also sets the most issuer DID documents that the service keeps in memory. With the value 0, outage tolerance for issuer DID documents still works, as described for the value 0 of `xroad.dsp.issuer-data.cache.statuslist.size`. |

#### 3.10.9 Identity hub provisioning parameters: `xroad.dataspace.identity-hub-provisioning.rpc`

The Connector admin service calls the identity hub through a gRPC connection. These parameters configure the gRPC client of the Connector admin service.

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.dataspace.identity-hub-provisioning.rpc.host` | 127.0.0.1 (containers: ds-identity-hub) | Host name or IP address that the Connector admin service uses to connect to the gRPC server of the identity hub. |
| `xroad.dataspace.identity-hub-provisioning.rpc.port` | 5460 | Port that the Connector admin service uses to connect to the gRPC server of the identity hub. The value must match the gRPC server port of the identity hub. |
| `xroad.dataspace.identity-hub-provisioning.rpc.deadline-after` | 60000 | Time in milliseconds after which a gRPC call to the identity hub times out. |

### 3.11 Environmental monitoring parameters: `xroad.env-monitor`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.env-monitor.certificate-info-sensor-interval` | 1d | Interval at which the certificate information sensor collects data. The sensor first collects data 10 seconds after the start. The value is a duration, for example `1d`. |
| `xroad.env-monitor.disk-space-sensor-interval` | 60s | Interval at which the disk space sensor collects data. The value is a duration, for example `60s`. |
| `xroad.env-monitor.exec-listing-sensor-interval` | 60s | Interval at which the sensor that runs an external command collects data. The value is a duration, for example `60s`. |
| `xroad.env-monitor.system-metrics-sensor-interval` | 5s | Interval at which the system metrics sensor collects data. The value is a duration, for example `5s`. |
| `xroad.env-monitor.limit-remote-data-set` | false | Controls the data set that the environmental monitoring returns to a remote requester.<br/>`true` – only the owner of the Connector can request and get the full data set;<br/>`false` – the optional monitoring data is not filtered out. |
| `xroad.env-monitor.rpc.enabled` | true | Enable the env-monitor gRPC server. |
| `xroad.env-monitor.rpc.listen-address` | 127.0.0.1 (containers: 0.0.0.0) | IP address on which the env-monitor gRPC server listens. |
| `xroad.env-monitor.rpc.port` | 2552 | Port on which the env-monitor gRPC server listens. |

### 3.12 Operational monitoring parameters

The parameters of the operational monitoring, including the parameters `xroad.proxy.addon.op-monitor.*`, are in \[[UG-OPMONSYSPAR](#Ref_UG-OPMONSYSPAR)\].

## 4 Registry System Parameters

This chapter describes the system parameters used by the Registry. The settings file of the Issuer Service is described in section [3.10](#310-dataspace-parameters). For instructions on how to change a parameter value, see chapter [2](#2-changing-the-system-parameter-values). The settings in the `system_parameters` table, which section [4.7](#47-settings-in-the-system_parameters-table) describes, are changed in another way.

The admin service runs as the service `xroad-registry-core` (launch property `XROAD_CS_ADMIN_SERVICE_PARAMS`, "Registry admin API" in chapter [7](#7-adding-command-line-arguments)), the registration service as `xroad-registry-registration-service` (`XROAD_CS_REGISTRATION_SERVICE_PARAMS`) and the management service as `xroad-registry-management-service` (`XROAD_CS_MANAGEMENT_SERVICE_PARAMS`).

### 4.1 Common parameters

The parameters of the prefixes `xroad.common`, `xroad.common-rpc`, `xroad.common-global-conf`, `xroad.common-ocsp-verifier`, `xroad.health-check` and `xroad.configuration-client` have the same default value on every server type. They are described in chapter [6](#6-parameters-of-several-servers):

* [6.1 Common parameters: `xroad.common`](#61-common-parameters-xroadcommon)
* [6.2 Internal gRPC connections: `xroad.common-rpc`](#62-internal-grpc-connections-xroadcommon-rpc)
* [6.3 Global configuration: `xroad.common-global-conf`](#63-global-configuration-xroadcommon-global-conf)
* [6.4 OCSP verifier: `xroad.common-ocsp-verifier`](#64-ocsp-verifier-xroadcommon-ocsp-verifier)
* [6.5 Health check: `xroad.health-check`](#65-health-check-xroadhealth-check)
* [6.6 Configuration Client: `xroad.configuration-client`](#66-configuration-client-xroadconfiguration-client)

### 4.2 Admin service parameters: `xroad.admin-service`

The admin service runs the Registry UI and the management REST API. It reads the parameters of the prefix `xroad.admin-service` and of its sub-prefixes.

#### 4.2.1 General parameters: `xroad.admin-service`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.admin-service.global-configuration-generation-rate-in-seconds` | 60 | How often, in seconds, the Registry generates the global configuration.<br/>Change the value with extreme care. A wrong value can hinder the operation of the whole X-Road instance.<br/>The value must be shorter than the expiration interval of the global configuration (`confExpireIntervalSeconds`, see section [4.7](#47-settings-in-the-system_parameters-table)). Otherwise the global configuration that the configuration clients (Connectors and Registry Proxies) download always expires before a valid one is available. The value should be many times smaller than the expiration interval. |
| `xroad.admin-service.rate-limit-enabled` | true | Controls whether the built-in rate limiting of the management REST API is enabled. The service keeps the limit for each client IP address, as the service sees it. |
| `xroad.admin-service.rate-limit-requests-per-second` | 20 | Rate limit of the management REST API requests per second. The limit applies to each requesting IP address. The value `-1` disables this limit. |
| `xroad.admin-service.rate-limit-requests-per-minute` | 600 | Rate limit of the management REST API requests per minute. The limit applies to each requesting IP address. The value `-1` disables this limit. New requests become available continuously during the period, not once at the end of it. For example, with the value 600, 10 new requests become available each second. |
| `xroad.admin-service.rate-limit-cache-size` | 10000 | Number of IP addresses that the rate limiter remembers. A bigger value uses more memory and protects better from a large attack. |
| `xroad.admin-service.rate-limit-expire-after-access-minutes` | 5 | Time in minutes after which the rate limiter forgets an IP address that has made no requests. |
| `xroad.admin-service.cache-default-ttl` | 60 | Configures default cache expiration in seconds. Cache is hit during authentication requests. Setting the value to -1 disables the cache. |
| `xroad.admin-service.cache-api-key-ttl` | 60 | Configures API key cache expiration in seconds. Setting the value to -1 disables the cache. |
| `xroad.admin-service.allowed-hostnames` | (empty) | Host names that are allowed in the `Host` header of the HTTP requests. When the value is empty, any host name is allowed. The value is a comma-separated list. |
| `xroad.admin-service.strict-identifier-checks` | true | Configures the validation of the identifiers (Participant code, subsystem code and so on) that the management REST API receives.<br/>`true` – an identifier must match the pattern `^[a-zA-Z0-9'()+,-.=?]*`;<br/>`false` – an identifier must not contain a colon (`:`), a semicolon (`;`), a slash (`/`), a backslash (`\`), a percent sign (`%`) or a control character. |
| `xroad.admin-service.request-size-limit-regular` | 50KB | Maximum size of management REST API requests. |
| `xroad.admin-service.request-size-limit-binary-upload` | 10MB | Maximum size of management REST API requests for file uploads. |
| `xroad.admin-service.certificate-allowed-extensions` | der,crt,pem,cer | File extensions that are allowed when a certificate file is uploaded. To disable this check, leave the value empty. |
| `xroad.admin-service.certificate-allowed-content-types` | application/x-x509-cert,text/plain | Content types that are allowed when a certificate file is uploaded. The service finds the content type from the file extension and the file contents. To disable this check, leave the value empty. |
| `xroad.admin-service.xml-allowed-extensions` | xml | File extensions that are allowed when an XML file is uploaded. To disable this check, leave the value empty. |
| `xroad.admin-service.xml-allowed-content-types` | text/xml,application/xml | Content types that are allowed when an XML file is uploaded. The service finds the content type from the file extension and the file contents. To disable this check, leave the value empty. |
| `xroad.admin-service.backup-allowed-content-types` | application/pgp-encrypted | Content types that are allowed when a backup file is uploaded. The service finds the content type from the file extension and the file contents. To disable this check, leave the value empty. |
| `xroad.admin-service.authentication-provider` | PAM | Authentication provider used for UI login. Possible values are PAM or DATABASE. |
| `xroad.admin-service.enforce-user-password-policy` | false | When enabled, user passwords must meet the configured password policy. |
| `xroad.admin-service.trusted-anchors-allowed` | true | If enabled, allows uploading additional trusted configuration anchors besides the Registry's own. |
| `xroad.admin-service.conf-backup-path` | /var/lib/xroad/backup/ | Absolute path to the directory where the configuration backups are stored. |
| `xroad.admin-service.app-log-path` | /var/log/xroad/ | Absolute path to the directory where the Registry writes the status file of the global configuration generation. |
| `xroad.admin-service.backup-format-version-file-path` | /usr/share/xroad/scripts/_backup_format_version | Absolute path to the file that holds the backup format version. |
| `xroad.admin-service.create-backup-metadata-path` | /usr/share/xroad/scripts/_create_backup_metadata.sh | Absolute path to the script that creates the metadata of a backup. |
| `xroad.admin-service.key-management-api-whitelist` | `127.0.0.0/8, ::1` | Comma-separated list of plain IP addresses or address ranges in CIDR notation, which are allowed to call key management endpoints using basic authentication. |
| `xroad.admin-service.regular-api-whitelist` | `0.0.0.0/0, ::/0` | Comma-separated list of plain IP addresses or address ranges in CIDR notation, which are allowed to call regular endpoints using API key authentication. |
| `xroad.admin-service.internal-key-algorithm` | (not set) | Key algorithm of the signing keys of the internal configuration. Possible values are `RSA` and `EC`. When the value is not set, the Registry generates RSA keys. |
| `xroad.admin-service.external-key-algorithm` | (not set) | Key algorithm of the signing keys of the external configuration. Possible values are `RSA` and `EC`. When the value is not set, the Registry generates RSA keys. |
| `xroad.admin-service.acme-renewal-retry-delay` | 60 | Time in seconds between two automatic ACME certificate renewal runs when the last run failed. |
| `xroad.admin-service.acme-renewal-interval` | 3600 | Time in seconds between two checks of whether a certificate must be renewed with ACME. |
| `xroad.admin-service.acme-renewal-time-before-expiration-date` | 14 | Number of days before the expiration date of a certificate when the automatic renewal starts. The Registry uses the value when it cannot get the renewal information from the ACME server. |
| `xroad.admin-service.acme-keypair-renewal-time-before-expiration-date` | 14 | Number of days before the expiration date of the certificate of the ACME account key pair when the automatic renewal of the key pair starts. |
| `xroad.admin-service.acme-authorization-wait-attempts` | 5 | Number of attempts to check whether the ACME authorizations have completed before giving up. |
| `xroad.admin-service.acme-authorization-wait-interval` | 5 | Time in seconds to wait between the checks of whether the ACME authorizations are completed. |
| `xroad.admin-service.acme-certificate-wait-attempts` | 5 | Number of attempts to poll for ACME certificate issuance. |
| `xroad.admin-service.acme-certificate-wait-interval` | 5 | Time in seconds to wait between the checks of whether the ACME certificate is issued. |
| `xroad.admin-service.acme-certificate-account-key-pair-expiration` | 365 | Number of days for which the self-signed certificate of the ACME server account is valid. |
| `xroad.admin-service.acme-challenge-port-enabled` | false | If `true`, the admin service listens on the ACME challenge port for the ACME challenge requests. |
| `xroad.admin-service.acme-challenge-bind-address` | 127.0.0.1 | IP address on which the admin service listens for the ACME challenge requests when `acme-challenge-port-enabled` is `true`. |
| `xroad.admin-service.acme-challenge-port` | 5987 | Port on which the admin service listens for the ACME challenge requests when `acme-challenge-port-enabled` is `true`. The web server of the Registry forwards the challenge requests to this port. |
| `xroad.admin-service.acme-key-length` | 2048 | RSA key length in bits used for ACME certificate requests. |
| `xroad.admin-service.acme-challenge-path` | /etc/xroad/acme-challenge | File system path where ACME HTTP-01 challenge tokens are served. |
| `xroad.admin-service.acme` | (empty) | Configuration of the ACME external account binding credentials as one YAML or JSON document. When the value is empty, no credentials are configured. |

#### 4.2.2 TLS certificate provisioning parameters: `xroad.admin-service.tls.certificate-provisioning`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.admin-service.tls.certificate-provisioning.issuance-role-name` | xrd-internal | Secret store PKI role name used when provisioning the management REST API TLS certificate. |
| `xroad.admin-service.tls.certificate-provisioning.common-name` | localhost | Common name set on the provisioned management REST API TLS certificate. The default value is the value of the environment variable `XROAD_HOST` when it is set. |
| `xroad.admin-service.tls.certificate-provisioning.alt-names` | (empty) | DNS subject alternative names included in the provisioned management REST API TLS certificate. |
| `xroad.admin-service.tls.certificate-provisioning.ip-subject-alt-names` | 127.0.0.1 | IP subject alternative names included in the provisioned management REST API TLS certificate. |
| `xroad.admin-service.tls.certificate-provisioning.ttl` | 3650d | Validity period of the provisioned management REST API TLS certificate, for example `3650d`. |
| `xroad.admin-service.tls.certificate-provisioning.secret-store-pki-path` | xrd-pki | Secret store PKI secrets engine mount path for management REST API TLS certificate provisioning. |

#### 4.2.3 Complementary user role mappings: `xroad.admin-service.complementary-user-role-mappings`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.admin-service.complementary-user-role-mappings.xroad-security-officer` | (empty) | Comma-separated list of additional UNIX groups that are mapped to the role Security Officer. The group `xroad-security-officer` is always mapped to the role and cannot be removed. |
| `xroad.admin-service.complementary-user-role-mappings.xroad-registration-officer` | (empty) | Comma-separated list of additional UNIX groups that are mapped to the role Registration Officer. The group `xroad-registration-officer` is always mapped to the role and cannot be removed. |
| `xroad.admin-service.complementary-user-role-mappings.xroad-service-administrator` | (empty) | Comma-separated list of additional UNIX groups that are mapped to the role Service Administrator. The role has no permission on the Registry. |
| `xroad.admin-service.complementary-user-role-mappings.xroad-system-administrator` | (empty) | Comma-separated list of additional UNIX groups that are mapped to the role System Administrator. The group `xroad-system-administrator` is always mapped to the role and cannot be removed. |
| `xroad.admin-service.complementary-user-role-mappings.xroad-securityserver-observer` | (empty) | Comma-separated list of additional UNIX groups that are mapped to the role Security Server Observer. The role has no permission on the Registry. |
| `xroad.admin-service.complementary-user-role-mappings.xroad-management-service` | (empty) | Comma-separated list of additional UNIX groups that are mapped to the role Management Service. |

#### 4.2.4 Global configuration generator parameters: `xroad.admin-service.global-conf-generator`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.admin-service.global-conf-generator.internal-directory` | internalconf | Name of the signed internal configuration directory that is distributed to the configuration clients (Connectors and Registry Proxies) of this X-Road instance. |
| `xroad.admin-service.global-conf-generator.external-directory` | externalconf | Name of the signed external configuration directory that is distributed to the configuration clients (Connectors and Registry Proxies) of this and federated X-Road instances. |
| `xroad.admin-service.global-conf-generator.generated-conf-dir` | /var/lib/xroad/public | Absolute path to the directory where both the private and shared parameter files are created for distribution. |
| `xroad.admin-service.global-conf-generator.minimum-global-configuration-version` | 2 | The minimum supported global configuration version on the Registry. The Registry uses this value when it needs to generate several versions of the global configuration. Allowed values are from 1 to 7. The support for global configuration version 1 has been dropped, so use a value of at least 2. |

#### 4.2.5 Management request parameters: `xroad.admin-service.management-requests`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.admin-service.management-requests.auto-approve-auth-cert-reg-requests` | false | If enabled, authentication certificate registration requests are approved automatically instead of waiting for administrator approval. Only for existing Participants and only for requests from a Connector. |
| `xroad.admin-service.management-requests.auto-approve-client-reg-requests` | false | If enabled, client registration requests are approved automatically instead of waiting for administrator approval. Only for existing Participants and only for requests from a Connector. |
| `xroad.admin-service.management-requests.auto-approve-owner-change-requests` | false | If enabled, owner change requests are approved automatically instead of waiting for administrator approval. Only for existing Participants. |
| `xroad.admin-service.management-requests.member-did-reg-max-entries` | 100 | Maximum number of entries in one *memberDidReg* management request. A request with more entries is refused with the *request_too_large* fault. Allowed values are from 1 to 1000. The management service also limits the size of every management request body, so a high value does not raise that limit. |

#### 4.2.6 Backup encryption parameters: `xroad.backups`

The script `backup_xroad_center_configuration.sh`, which creates the backups of the Registry, reads these parameters. The admin service does not read them. The script reads only the shared row. A node row has no effect.

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.backups.backup-encryption-enabled` | (not set) | When the value is `true`, the script encrypts the backups with GPG. With any other value or when the parameter is not set, the script only signs the backups. |
| `xroad.backups.backup-encryption-keyids` | (empty) | Comma-separated list of the identifiers of additional GPG keys, with no space after a comma. The script encrypts the backups for these keys also. Each key must be in the GPG keyring, or the backup fails. |

### 4.3 Signer parameters: `xroad.signer`

The signer of the Registry manages the keys and the certificates of the Registry. It reads the parameters of the prefix `xroad.signer` and of its sub-prefixes.

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.signer.selfsigned-cert-digest-algorithm` | SHA-512 | Digest algorithm that the signer uses when it creates a self-signed certificate. |
| `xroad.signer.csr-signature-digest-algorithm` | SHA-256 | Digest algorithm of the signature of a certificate signing request.<br/>The possible values are<br/>-   SHA-256,<br/>-   SHA-384,<br/>-   SHA-512. |
| `xroad.signer.enforce-token-pin-policy` | false | Controls enforcing the token PIN policy. When the value is `true`, the PIN of the software token must have at least 10 ASCII characters from at least three character classes (lowercase letters, uppercase letters, digits, special characters). |
| `xroad.signer.ocsp-response-retrieval-active` | false | Controls the periodic retrieval of OCSP responses.<br/>`false` – the signer never schedules the OCSP response retrieval jobs;<br/>`true` – the signer retrieves OCSP responses periodically, at the interval `ocspFetchInterval` of the global configuration.<br/>The default value on the Registry is `false`. |
| `xroad.signer.ocsp-retry-delay` | 60 | Delay in seconds between two attempts to retrieve OCSP responses after an attempt failed. The signer repeats the attempt until it succeeds, and then returns to the normal OCSP refresh schedule defined by `ocspFetchInterval`. If the value is higher than `ocspFetchInterval`, the signer uses the value of `ocspFetchInterval` as the delay. |
| `xroad.signer.ocsp-cache-path` | /var/cache/xroad/ | Absolute path to the directory where the cached OCSP responses are stored. |
| `xroad.signer.ocsp-prioritization-strategy` | NONE | Strategy that determines which OCSP responders the signer uses, and in which order, to get OCSP responses.<br/>The possible values are<br/>-   **ONLY_FREE** – only free OCSP responders are used;<br/>-   **ONLY_PAID** – only paid OCSP responders are used;<br/>-   **FREE_FIRST** – free OCSP responders are used first. If no response is received, paid responders are used next, and responders with an undefined cost type last;<br/>-   **PAID_FIRST** – paid OCSP responders are used first. If no response is received, free responders are used next, and responders with an undefined cost type last;<br/>-   **NONE** – the OCSP responders are neither filtered nor reordered. |
| `xroad.signer.module-manager-update-interval` | 60 | Update interval of the hardware token (HSM) module manager, in seconds. |
| `xroad.signer.soft-token-rsa-sign-mechanism` | CKM_RSA_PKCS | PKCS#11 mechanism that the software token uses for RSA signing. |
| `xroad.signer.soft-token-ec-sign-mechanism` | CKM_ECDSA | PKCS#11 mechanism that the software token uses for EC signing. |
| `xroad.signer.soft-token-pin-keystore-algorithm` | RSA | Key algorithm that the signer uses to create the PIN keystore of the software token.<br/>The possible values are `RSA` and `EC`. |
| `xroad.signer.key-length` | 2048 | Key length of the authentication and signing keys that the signer generates. |
| `xroad.signer.key-named-curve` | secp256r1 | Named curve of the authentication and signing keys that the signer generates when it uses an EC algorithm. |
| `xroad.signer.modules` | (empty) | JSON object that maps a module type name to the settings of one hardware token (HSM) module. An empty value means that no hardware token module is configured. The settings of a module are described in section [2.7 Hardware Tokens](ug-cp_x-road_v8_configuration_proxy_manual.md#27-hardware-tokens) of the Registry Proxy Manual. |
| `xroad.signer.autologin.enabled` | false | Controls whether the signer logs in to the tokens automatically when it starts. |
| `xroad.signer.autologin.retry.retry-delay` | 3s | Initial delay between two automatic login attempts. The value is a duration, for example `3s`. |
| `xroad.signer.autologin.retry.retry-exponential-backoff-multiplier` | 1.0 | Multiplier that the signer applies to the delay of the automatic login after each failed attempt. |
| `xroad.signer.autologin.retry.retry-max-attempts` | 20 | Maximum number of automatic login retries after the first attempt. |
| `xroad.signer.autologin.retry.retry-timeout` | 60s | Time limit for all automatic login attempts together. The value is a duration, for example `60s`. |
| `xroad.signer.addon.hwtoken.enabled` | false | Controls whether the hardware token (HSM) add-on is enabled. |
| `xroad.signer.addon.hwtoken.session-pool-enabled` | false | Controls whether the signer pools the PKCS#11 sessions of the hardware token. |
| `xroad.signer.addon.hwtoken.session-pool-max-total` | 10 | Maximum number of PKCS#11 sessions in the session pool of the hardware token. |
| `xroad.signer.addon.hwtoken.session-pool-min-idle` | 2 | Minimum number of idle PKCS#11 sessions that the pool of the hardware token keeps. |
| `xroad.signer.addon.hwtoken.session-pool-max-idle` | 5 | Maximum number of idle PKCS#11 sessions that the pool of the hardware token keeps. |
| `xroad.signer.addon.hwtoken.session-acquire-timeout` | 15s | Maximum time to wait for a PKCS#11 session from the pool. The value is a duration, for example `15s`. |
| `xroad.signer.pin-hasher.iterations` | 4 | Argon2 iteration count that the signer uses when it hashes token PINs. |
| `xroad.signer.pin-hasher.memory-kb` | 19456 | Argon2 memory cost in kilobytes that the signer uses when it hashes token PINs. |
| `xroad.signer.pin-hasher.parallelism` | 4 | Argon2 parallelism degree that the signer uses when it hashes token PINs. |
| `xroad.signer.pin-hasher.hash-length` | 32 | Length in bytes of the hash that the signer creates when it hashes token PINs. |
| `xroad.signer.pin-hasher.salt-length` | 16 | Length in bytes of the random salt that the signer uses when it hashes token PINs. The possible values are 8 to 64. |
| `xroad.signer.rpc.enabled` | true | Controls whether the signer gRPC server is enabled. |
| `xroad.signer.rpc.listen-address` | 127.0.0.1 (containers: 0.0.0.0) | IP address on which the signer gRPC server listens. |
| `xroad.signer.rpc.port` | 5560 | TCP port on which the signer gRPC server listens. |

### 4.4 Registration service parameters: `xroad.registration-service`

The registration service uses the management REST API of the admin service. It reads the parameters of the prefix `xroad.registration-service` and of its sub-prefixes.

#### 4.4.1 General parameters: `xroad.registration-service`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.registration-service.rate-limit-enabled` | true | Enables request rate limiting for the registration service. The service keeps the limit for each client IP address, as the service sees it. |
| `xroad.registration-service.rate-limit-requests-per-second` | -1 | Registration service request rate limit per second. The limit applies to each requesting IP address. The value `-1` disables this limit. |
| `xroad.registration-service.rate-limit-requests-per-minute` | 10 | Registration service request rate limit per minute. The limit applies to each requesting IP address. The value `-1` disables this limit. New requests become available continuously during the period, not once at the end of it. |
| `xroad.registration-service.rate-limit-cache-size` | 10000 | Number of IP addresses that the rate limiter remembers. A bigger value uses more memory and protects better from a large attack. |
| `xroad.registration-service.rate-limit-expire-after-access-minutes` | 2 | Time in minutes after which the rate limiter forgets an IP address that has made no requests. |
| `xroad.registration-service.api-base-url` | https://127.0.0.1:4000/api/v1 | Base URL of the management REST API of the admin service. |
| `xroad.registration-service.api-token` | (not set) | API token for the management REST API of the admin service (required). The token needs the role Management Service and, for security, no other role. |

#### 4.4.2 HTTP client parameters: `xroad.registration-service.http-client-properties`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.registration-service.http-client-properties.max-connections-per-route` | 50 | Maximum number of simultaneous connections that the HTTP client of the registration service keeps open per route. |
| `xroad.registration-service.http-client-properties.max-connections-total` | 50 | Maximum number of simultaneous connections that the HTTP client of the registration service keeps open in total. |
| `xroad.registration-service.http-client-properties.connection-timeout-seconds` | 5 | Seconds to wait when establishing a connection to the management REST API of the admin service. |
| `xroad.registration-service.http-client-properties.connection-request-timeout-seconds` | 10 | Seconds to wait for a connection to become available from the connection pool. |
| `xroad.registration-service.http-client-properties.response-timeout-seconds` | 5 | Seconds to wait for a response from the management REST API of the admin service. |

#### 4.4.3 Secret store retry parameters: `xroad.registration-service.vault-retry`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.registration-service.vault-retry.retry-max-attempts` | 5 | Maximum number of retries of a failed secret store (OpenBao) request, after the first attempt. |
| `xroad.registration-service.vault-retry.retry-delay` | 2s | Delay before the first retry of a failed secret store (OpenBao) request. The value is a duration, for example `2s`. |
| `xroad.registration-service.vault-retry.retry-exponential-backoff-multiplier` | 2.0 | Multiplier applied to the retry delay after each failed secret store (OpenBao) request attempt. |

### 4.5 Management service parameters: `xroad.management-service`

The management service handles the SOAP management requests of the Connectors. It reads the parameters of the prefix `xroad.management-service` and of its sub-prefixes.

#### 4.5.1 General parameters: `xroad.management-service`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.management-service.rate-limit-enabled` | true | Enables request rate limiting for the management service. The service keeps the limit for each client IP address, as the service sees it. |
| `xroad.management-service.rate-limit-requests-per-second` | -1 | Management service request rate limit per second. The limit applies to each requesting IP address. The value `-1` disables this limit. |
| `xroad.management-service.rate-limit-requests-per-minute` | 10 | Management service request rate limit per minute. The limit applies to each requesting IP address. The value `-1` disables this limit. New requests become available continuously during the period, not once at the end of it. |
| `xroad.management-service.rate-limit-cache-size` | 10000 | Number of IP addresses that the rate limiter remembers. A bigger value uses more memory and protects better from a large attack. |
| `xroad.management-service.rate-limit-expire-after-access-minutes` | 2 | Time in minutes after which the rate limiter forgets an IP address that has made no requests. |
| `xroad.management-service.api-base-url` | https://127.0.0.1:4000/api/v1 | Base URL of the management REST API of the admin service. |
| `xroad.management-service.api-token` | (not set) | API token for the management REST API of the admin service (required). The token needs the role Management Service and, for security, no other role. |

#### 4.5.2 HTTP client parameters: `xroad.management-service.http-client-properties`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.management-service.http-client-properties.max-connections-per-route` | 50 | Maximum number of simultaneous connections that the HTTP client of the management service keeps open per route. |
| `xroad.management-service.http-client-properties.max-connections-total` | 50 | Maximum number of simultaneous connections that the HTTP client of the management service keeps open in total. |
| `xroad.management-service.http-client-properties.connection-timeout-seconds` | 5 | Seconds to wait when establishing a connection to the management REST API of the admin service. |
| `xroad.management-service.http-client-properties.connection-request-timeout-seconds` | 10 | Seconds to wait for a connection to become available from the connection pool. |
| `xroad.management-service.http-client-properties.response-timeout-seconds` | 5 | Seconds to wait for a response from the management REST API of the admin service. |

#### 4.5.3 TLS certificate provisioning parameters: `xroad.management-service.tls.certificate-provisioning`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.management-service.tls.certificate-provisioning.issuance-role-name` | xrd-internal | Secret store PKI role name used when provisioning the TLS certificate of the management service. |
| `xroad.management-service.tls.certificate-provisioning.common-name` | localhost | Common name set on the provisioned TLS certificate of the management service. The default value is the value of the environment variable `XROAD_HOST` when it is set. |
| `xroad.management-service.tls.certificate-provisioning.alt-names` | (empty) | DNS subject alternative names included in the provisioned TLS certificate of the management service. |
| `xroad.management-service.tls.certificate-provisioning.ip-subject-alt-names` | 127.0.0.1 | IP subject alternative names included in the provisioned TLS certificate of the management service. |
| `xroad.management-service.tls.certificate-provisioning.ttl` | 3650d | Validity period of the provisioned TLS certificate of the management service, for example `3650d`. |
| `xroad.management-service.tls.certificate-provisioning.secret-store-pki-path` | xrd-pki | Secret store PKI secrets engine mount path for TLS certificate provisioning of the management service. |

### 4.6 Issuer Service parameters

The Issuer Service (`xroad-ds-issuer-service`) issues the membership credentials of the Participants. The Registry admin service reads the parameters of the prefixes `xroad.dataspace.issuer` and `xroad.dataspace.issuer-provisioning`. The Issuer Service reads some of the values of the prefix `xroad.dataspace.issuer` and the parameters of the prefix `xroad.dsp.did-resolution`.

The Issuer Service also reads the parameters of the prefix `xroad.dsp.outbound-http`. They are described in section [3.10.6](#3106-outbound-http-client-parameters-xroaddspoutbound-http). The default values are the same on the Registry.

#### 4.6.1 General parameters: `xroad.dataspace.issuer`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.dataspace.issuer.did-port` | 6183 | Port in the Issuer DID that the Registry publishes. The Issuer Service listens on port 6183, whatever the value of this parameter. When you change the value, the published address points to a port on which the Issuer Service does not listen, unless a proxy forwards the new port to port 6183. The Issuer Service also reads this parameter, from the shared row only. A node row gives the Issuer Service a different DID port than the Registry. |
| `xroad.dataspace.issuer.issuance-port` | 6185 | Port in the issuance URL `https://<host>:<port>/api/issuance/v1/participants/issuer` that the Registry publishes. The Issuer Service listens on port 6185, whatever the value of this parameter. When you change the value, the published address points to a port on which the Issuer Service does not listen, unless a proxy forwards the new port to port 6185. |
| `xroad.dataspace.issuer.statuslist-port` | 6187 | Port in the statuslist base URL `https://<host>:<port>/statuslist` that the Registry publishes. The Issuer Service listens on port 6187, whatever the value of this parameter. When you change the value, the published address points to a port on which the Issuer Service does not listen, unless a proxy forwards the new port to port 6187. |
| `xroad.dataspace.issuer.credential-json-schema-url` | https://example.com/schema/XRoadMembershipCredential.json | URL of the JSON schema in the definition of the membership credential that the Registry provisions to the Issuer Service. |
| `xroad.dataspace.issuer.listen-address` | 0.0.0.0 | IP address of the interface on which the Issuer Service listens on its public ports 6183, 6185 and 6187. The values `0.0.0.0` and `::` listen on every interface, IPv4 and IPv6. An empty value also listens on every interface. Port 6181 always listens on 127.0.0.1. A value other than `0.0.0.0`, `::` or a loopback address takes the public ports off loopback, which can break a HAProxy backend that connects to these ports on loopback. The value is not validated. See section [2.2.1](ig-cs_x-road_8_central_server_installation_guide.md#221-network-diagram) of the Registry installation guide. |
| `xroad.dataspace.issuer.health-check-listen-address` | 127.0.0.1 | IP address of the interface on which the health check endpoint of the Issuer Service listens. The endpoint uses plain HTTP and has no authentication. See section [2.2.2](ig-cs_x-road_8_central_server_installation_guide.md#222-issuer-service-health-endpoint) of the Registry installation guide. |
| `xroad.dataspace.issuer.health-check-port` | 6189 | Port of the health check endpoint of the Issuer Service. See section [2.2.2](ig-cs_x-road_8_central_server_installation_guide.md#222-issuer-service-health-endpoint) of the Registry installation guide. |
| `xroad.dataspace.issuer.acme-renewal-active` | true | When false, the Registry does not schedule the job that renews the dataspace TLS certificate of the Issuer Service through ACME. A secondary node of a cluster never schedules the job. |

#### 4.6.2 gRPC client parameters: `xroad.dataspace.issuer-provisioning.rpc`

The Registry admin service calls the Issuer Service through a gRPC connection. These parameters configure the gRPC client of the Registry admin service.

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.dataspace.issuer-provisioning.rpc.host` | 127.0.0.1 | Host name or IP address that the Registry admin service uses to connect to the gRPC server of the Issuer Service. |
| `xroad.dataspace.issuer-provisioning.rpc.port` | 5460 | Port that the Registry admin service uses to connect to the gRPC server of the Issuer Service. The value must match the gRPC server port of the Issuer Service. |
| `xroad.dataspace.issuer-provisioning.rpc.deadline-after` | 60000 | Time in milliseconds after which a provisioning gRPC call to the Issuer Service times out. |
| `xroad.dataspace.issuer-provisioning.rpc.did-resolution-deadline-after` | 4000 | Time in milliseconds after which a DID resolution gRPC call to the Issuer Service times out. The value must be at least 1. The download of one DID document in the Issuer Service has its own time limit, see section [4.6.3](#463-did-resolution-parameters-xroaddspdid-resolution). |

#### 4.6.3 DID resolution parameters: `xroad.dsp.did-resolution`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.dsp.did-resolution.fetch-timeout-ms` | 3000 | Time in milliseconds after which the Issuer Service stops the download of one DID document. The Issuer Service resolves the DIDs that Participants submit when it registers and checks member DIDs and system DIDs. The value must be above 0. A value of 0 or less gives a warning, and the default value applies. |

### 4.7 Settings in the `system_parameters` table

The Registry reads the settings of this section from the table `system_parameters` of the Registry database. They are not configuration properties with the prefix `xroad.`. The section [2.3](#23-changing-a-value) does not apply to them: the System Parameters view, the Management REST API and the script `db_property.sh` do not change them.

The settings of this section are:

* the settings of the global configuration that the Registry distributes to the Connectors and the Registry Proxies;
* the settings of the SOAP message protocol and of the legacy calls.

The Registry sets the other rows of the table (for example the Registry address and the instance identifier) when it is installed or when you change them in the Registry UI. Do not change these rows.

The values of *ocspFreshnessSeconds* and *timeStampingIntervalSeconds* are distributed to the Connectors via the global configuration. They determine the interval of calling OCSP responder services and time-stamping services (respectively) by the Connectors.

The value of *issuerDataFreshnessSeconds* is also distributed to the Connectors via the global configuration, starting from global configuration version 7. It determines how long the Connectors keep using the last good Issuer Service data when the Issuer Service cannot be reached.

#### 4.7.1 Changing a value in the `system_parameters` table

The table has the columns `id`, `key`, `value`, `created_at`, `updated_at` and `ha_node_name`. The pair (`key`, `ha_node_name`) is unique, but the database allows several rows with the same `key` when `ha_node_name` is empty (NULL), and the Registry then uses the first row that it finds. The table in section [4.7.2](#472-settings) lists the keys that you can change. To change a value, connect to the Registry database with a PostgreSQL client, for example `psql`, and change the row of the key.

First check whether the table has a row for the key:

```sql
SELECT key, value, ha_node_name FROM system_parameters WHERE key = 'parameter_name';
```

If the query returns a row, use the UPDATE statement below. If the query returns no row, add a row with the key and the value to override the default value of the setting:

```sql
INSERT INTO system_parameters (key, value, created_at, updated_at) VALUES ('parameter_name', 'parameter_value', (now() at time zone 'utc'), (now() at time zone 'utc'));
```

To change the value of a setting that already has a row:

```sql
UPDATE system_parameters SET value = 'parameter_value', updated_at = (now() at time zone 'utc') WHERE key = 'parameter_name';
```

The Registry adds rows for `confHashAlgoUri`, `confSignDigestAlgoId` and `confSignCertHashAlgoUri` when it is initialized. To change these settings, use the UPDATE statement. Do not add a second row with INSERT.

To restore the default value of a setting, delete its row:

```sql
DELETE FROM system_parameters WHERE key = 'parameter_name';
```

The Registry reads the table each time it needs a value, so a restart is not needed. The Registry applies a changed value to the global configuration when it generates the global configuration next time, at the interval `xroad.admin-service.global-configuration-generation-rate-in-seconds` (60 seconds by default). A value that cannot be parsed as the value type, for example text in an integer setting, causes errors in the Registry. An algorithm that the Registry does not know causes an error when the Registry uses it.

**NB! Modifying or deleting rows of the table `system_parameters` other than the ones listed in this section can make the Registry stop working.**

#### 4.7.2 Settings

| **Name**                    | **Value type** | **Default value**                       | **Description**                                                                                                                                                                                                                                 |
|-----------------------------|----------------|-----------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| confExpireIntervalSeconds   | integer        | 600                                     | Time in seconds of the validity of the configuration after creation.                                                                                                                                                                            |
| confHashAlgoUri             | string         | http://www.w3.org/2001/04/xmlenc#sha512 | URI of the algorithm used for calculating the hash values of the global configuration files.<br/>Possible values are<br/>http://www.w3.org/2001/04/xmlenc#sha256,<br/>http://www.w3.org/2001/04/xmldsig-more#sha384,<br/>http://www.w3.org/2001/04/xmlenc#sha512. |
| confSignDigestAlgoId        | string         | SHA-512                                 | Identifier of the digest algorithm used for signing the global configuration.<br/>Possible values are<br/>-   SHA-256,<br/>-   SHA-384,<br/>-   SHA-512.                                                                                        |
| confSignCertHashAlgoUri     | string         | http://www.w3.org/2001/04/xmlenc#sha512 | URI of the algorithm used for calculating the hash value of the certificate used to sign the global configuration.<br/>Possible values are<br/>http://www.w3.org/2001/04/xmlenc#sha256,<br/>http://www.w3.org/2001/04/xmldsig-more#sha384,<br/>http://www.w3.org/2001/04/xmlenc#sha512. |
| ocspFreshnessSeconds        | integer        | 3600                                    | Defines the validity period (in seconds) for the OCSP responses retrieved from the OCSP responders. OCSP responses older than the validity period are considered expired and cannot be used for certificate verification.                       |
| timeStampingIntervalSeconds | integer        | 60                                      | Defines the interval of time-stamping service calls. Interval in seconds after which message log records must be timestamped. The interval must be between 60 and 86400 seconds. **Note: this value must be less than *ocspFreshnessSeconds.*** |
| issuerDataFreshnessSeconds  | integer        | 600                                     | How long Connectors keep using the last good Issuer Service data after it should have been refreshed, when the Issuer Service cannot be reached. 0 = a stored copy is not used after the cache time ends. The value 0 does not give the stock EDC behaviour: after a failed download, the checks fail until the next download, which starts after the wait in `xroad.dsp.issuer-data.download-retry-seconds`, also when the Issuer Service is back. A negative value is treated as 0. A stored copy has a latest end time (`valid_until` in the database), set when the copy is stored from the maximum age at that time. The Connector never uses a copy after this time. A lower value in global configuration ends the use of the copy earlier, so a copy with a `valid_until` in the future can be unusable. |
| legacyProtocolDisabled      | boolean        | false                                   | If true, every Connector of this X-Road instance refuses legacy calls, that is, calls that made an unnegotiated call. Distributed in global configuration version 7. |
| soapProtocolVersions        | string         | 4                                       | Comma-separated list of the SOAP message protocol major versions that this X-Road instance enables, for example `4,5`. Distributed in global configuration version 7. A blank or invalid value is replaced by the default value 4 and a warning is written to the log. The value is changed in the database only (see section [4.7.1](#471-changing-a-value-in-the-system_parameters-table)). Connectors of X-Road 8.0 accept only version 4 of the SOAP message protocol. |

## 5 Registry Proxy System Parameters

This chapter describes the system parameters used by the X-Road Registry Proxy.

The Registry Proxy also reads the parameters of the prefixes `xroad.common`, `xroad.common-rpc`, `xroad.common-global-conf`, `xroad.common-ocsp-verifier`, `xroad.health-check` and `xroad.configuration-client`. They have the same default value on every server type and are described in chapter [6](#6-parameters-of-several-servers). Of the prefix `xroad.configuration-client`, the Registry Proxy reads only the six parameters that are named in section [6.6](#66-configuration-client-xroadconfiguration-client).

### 5.1 Registry Proxy module parameters: `xroad.configuration-proxy`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.configuration-proxy.address` | 0.0.0.0 | The public IP address, NAT address or DNS name from which the clients download the distributed global configuration. The Registry Proxy uses it in the configuration URLs of its instances and in the anchors that it generates. The default value `0.0.0.0` means that the address is not set: the instances have no configuration URLs, and the generation of the anchor fails. |
| `xroad.configuration-proxy.configuration-path` | /etc/xroad/confproxy | Absolute path to the directory that holds one subdirectory with the configuration files of each Registry Proxy instance. |
| `xroad.configuration-proxy.generated-conf-path` | /var/lib/xroad/public | Absolute path to the public web server directory where the Registry Proxy puts the global configuration files that it generates for distribution. |
| `xroad.configuration-proxy.global-conf-download-path` | /etc/xroad/globalconf | Absolute path to the directory where the Registry Proxy keeps the global configuration that it downloads, in one subdirectory for each instance and global configuration version. |
| `xroad.configuration-proxy.update-interval` | 60s | Time between two runs of the job that downloads the global configuration of the instances and generates the distributed files. The value is a duration, for example `60s` or `5m`. |
| `xroad.configuration-proxy.signature-digest-algorithm-id` | SHA-512 | Identifier of the digest algorithm that the Registry Proxy uses when it signs the global configuration. When the parameter is not set or is blank, the Registry Proxy uses SHA-512.<br/>The possible values are<br/>-   SHA-256,<br/>-   SHA-384,<br/>-   SHA-512.<br/>A value that is not the identifier of a known algorithm makes the generation of the global configuration fail. |
| `xroad.configuration-proxy.hash-algorithm-uri` | http://www.w3.org/2001/04/xmlenc#sha512 | URI of the algorithm that the Registry Proxy uses when it calculates the hash values of the global configuration files. When the parameter is not set or is blank, the Registry Proxy uses SHA-512.<br/>The possible values are<br/>http://www.w3.org/2001/04/xmlenc#sha256,<br/>http://www.w3.org/2001/04/xmldsig-more#sha384,<br/>http://www.w3.org/2001/04/xmlenc#sha512.<br/>A value that is not a URI of a known algorithm makes the generation of the global configuration fail. |
| `xroad.configuration-proxy.minimum-global-configuration-version` | 2 | The lowest global configuration version that the Registry Proxy generates for its clients. It generates each version from the newest one down to this one. The possible values are 1 to 7. A value below 2 is handled as 2, because X-Road does not support global configuration version 1 since version 6.20.0. |
| `xroad.configuration-proxy.auto-init-soft-token` | (not set) | PIN of the software token. When the Registry Proxy starts and the software token is not initialized, the Registry Proxy initializes the token with this PIN and activates it. |
| `xroad.configuration-proxy.instances` | {} | JSON object of the proxy instances that the Registry Proxy creates when it starts, for example `{"PROXY":{"tokenId":"0","sourceAnchorFileUri":"file:///var/lib/xroad/source-anchor.xml"}}`. Each key is the name of an instance. The fields of an instance are:<br/>`tokenId` – the token on which the Registry Proxy generates a new signing key, or<br/>`signingKeyId` – an existing signing key;<br/>`keyAlgorithm` – the algorithm of a new signing key, `RSA` (default) or `EC`;<br/>`sourceAnchorFileUri` – necessary, the HTTP, HTTPS or file URI, or the file path, of the source anchor;<br/>`validityInterval` – the validity interval of the instance in seconds, default 600.<br/>The Registry Proxy does not change an instance that exists already. |
| `xroad.configuration-proxy.rate-limit-enabled` | true | Controls whether rate limiting of the administration REST API (`/api/` paths) is enabled. The rate limit key is the TCP peer address of the connection. Forwarded headers are not used, so clients behind NAT or a load balancer share one limit. |
| `xroad.configuration-proxy.rate-limit-requests-per-second` | 20 | Administration REST API request rate limit per second. A value of 0 or less turns this limit off. Greedy refill strategy is used: new requests become available continuously during the period. |
| `xroad.configuration-proxy.rate-limit-requests-per-minute` | 600 | Administration REST API request rate limit per minute. A value of 0 or less turns this limit off. Greedy refill strategy is used: new requests become available continuously during the period. |
| `xroad.configuration-proxy.rate-limit-cache-size` | 10000 | Maximum number of IP addresses in the rate-limit cache. A larger value uses more memory and gives better protection from a large attack. The minimum value is 1. |
| `xroad.configuration-proxy.rate-limit-expire-after-access-minutes` | 5 | Time in minutes that a rate-limit cache entry is kept after the last request from its IP address. The minimum value is 1. |
| `xroad.configuration-proxy.tls.certificate-provisioning.issuance-role-name` | xrd-internal | Role of the secret store PKI secrets engine that issues the TLS certificate of the Registry Proxy. |
| `xroad.configuration-proxy.tls.certificate-provisioning.common-name` | localhost | Common Name (CN) of the issued TLS certificate. The default value is the value of the environment variable `XROAD_HOST` when it is set. |
| `xroad.configuration-proxy.tls.certificate-provisioning.alt-names` | (empty) | Comma-separated list of DNS names that the issued TLS certificate has as subject alternative names. |
| `xroad.configuration-proxy.tls.certificate-provisioning.ip-subject-alt-names` | 127.0.0.1 | Comma-separated list of IP addresses that the issued TLS certificate has as subject alternative names. |
| `xroad.configuration-proxy.tls.certificate-provisioning.ttl` | 3650d | Validity period of the issued TLS certificate. |
| `xroad.configuration-proxy.tls.certificate-provisioning.secret-store-pki-path` | xrd-pki | Mount path of the secret store PKI secrets engine that issues the TLS certificate. |

### 5.2 Signer parameters: `xroad.signer`

| **Parameter** | **Default value** | **Description** |
|---|---|---|
| `xroad.signer.selfsigned-cert-digest-algorithm` | SHA-512 | Digest algorithm that the signer uses when it creates a self-signed certificate. |
| `xroad.signer.csr-signature-digest-algorithm` | SHA-256 | Digest algorithm of the signature of a certificate signing request.<br/>The possible values are<br/>-   SHA-256,<br/>-   SHA-384,<br/>-   SHA-512. |
| `xroad.signer.enforce-token-pin-policy` | false | Controls enforcing the token PIN policy. When the value is `true`, the PIN of the software token must have at least 10 ASCII characters from at least three character classes (lowercase letters, uppercase letters, digits, special characters). |
| `xroad.signer.ocsp-response-retrieval-active` | false | Controls the periodic retrieval of OCSP responses.<br/>`false` – the signer never schedules the OCSP response retrieval jobs;<br/>`true` – the signer retrieves OCSP responses periodically, at the interval `ocspFetchInterval` of the global configuration.<br/>The Registry Proxy has no authentication keys, so the default value is `false`. |
| `xroad.signer.ocsp-retry-delay` | 60 | Delay in seconds between two attempts to retrieve OCSP responses after an attempt failed. The signer repeats the attempt until it succeeds, and then returns to the normal OCSP refresh schedule defined by `ocspFetchInterval`. If the value is higher than `ocspFetchInterval`, the signer uses the value of `ocspFetchInterval` as the delay. |
| `xroad.signer.ocsp-cache-path` | /var/cache/xroad/ | Absolute path to the directory where the cached OCSP responses are stored. |
| `xroad.signer.ocsp-prioritization-strategy` | NONE | Strategy that determines which OCSP responders the signer uses, and in which order, to get OCSP responses.<br/>The possible values are<br/>-   **ONLY_FREE** – only free OCSP responders are used;<br/>-   **ONLY_PAID** – only paid OCSP responders are used;<br/>-   **FREE_FIRST** – free OCSP responders are used first. If no response is received, paid responders are used next, and responders with an undefined cost type last;<br/>-   **PAID_FIRST** – paid OCSP responders are used first. If no response is received, free responders are used next, and responders with an undefined cost type last;<br/>-   **NONE** – the OCSP responders are neither filtered nor reordered. |
| `xroad.signer.module-manager-update-interval` | 60 | Update interval of the hardware token (HSM) module manager, in seconds. |
| `xroad.signer.soft-token-rsa-sign-mechanism` | CKM_RSA_PKCS | PKCS#11 mechanism that the software token uses for RSA signing. |
| `xroad.signer.soft-token-ec-sign-mechanism` | CKM_ECDSA | PKCS#11 mechanism that the software token uses for EC signing. |
| `xroad.signer.soft-token-pin-keystore-algorithm` | RSA | Key algorithm that the signer uses to create the PIN keystore of the software token.<br/>The possible values are `RSA` and `EC`. |
| `xroad.signer.key-length` | 2048 | Key length of the authentication and signing keys that the signer generates. |
| `xroad.signer.key-named-curve` | secp256r1 | Named curve of the authentication and signing keys that the signer generates when it uses an EC algorithm. |
| `xroad.signer.modules` | (empty) | JSON object that maps a module type name to the settings of one hardware token (HSM) module. An empty value means that no hardware token module is configured. The settings of a module are described in section [2.7 Hardware Tokens](ug-cp_x-road_v8_configuration_proxy_manual.md#27-hardware-tokens) of the Registry Proxy Manual. |
| `xroad.signer.autologin.enabled` | false | Controls whether the signer logs in to the tokens automatically when it starts. |
| `xroad.signer.autologin.retry.retry-delay` | 3s | Initial delay between two automatic login attempts. The value is a duration, for example `3s`. |
| `xroad.signer.autologin.retry.retry-exponential-backoff-multiplier` | 1.0 | Multiplier that the signer applies to the delay of the automatic login after each failed attempt. |
| `xroad.signer.autologin.retry.retry-max-attempts` | 20 | Maximum number of automatic login retries after the first attempt. |
| `xroad.signer.autologin.retry.retry-timeout` | 60s | Time limit for all automatic login attempts together. The value is a duration, for example `60s`. |
| `xroad.signer.addon.hwtoken.enabled` | false | Controls whether the hardware token (HSM) add-on is enabled. |
| `xroad.signer.addon.hwtoken.session-pool-enabled` | false | Controls whether the signer pools the PKCS#11 sessions of the hardware token. |
| `xroad.signer.addon.hwtoken.session-pool-max-total` | 10 | Maximum number of PKCS#11 sessions in the session pool of the hardware token. |
| `xroad.signer.addon.hwtoken.session-pool-min-idle` | 2 | Minimum number of idle PKCS#11 sessions that the pool of the hardware token keeps. |
| `xroad.signer.addon.hwtoken.session-pool-max-idle` | 5 | Maximum number of idle PKCS#11 sessions that the pool of the hardware token keeps. |
| `xroad.signer.addon.hwtoken.session-acquire-timeout` | 15s | Maximum time to wait for a PKCS#11 session from the pool. The value is a duration, for example `15s`. |
| `xroad.signer.pin-hasher.iterations` | 4 | Argon2 iteration count that the signer uses when it hashes token PINs. |
| `xroad.signer.pin-hasher.memory-kb` | 19456 | Argon2 memory cost in kilobytes that the signer uses when it hashes token PINs. |
| `xroad.signer.pin-hasher.parallelism` | 4 | Argon2 parallelism degree that the signer uses when it hashes token PINs. |
| `xroad.signer.pin-hasher.hash-length` | 32 | Length in bytes of the hash that the signer creates when it hashes token PINs. |
| `xroad.signer.pin-hasher.salt-length` | 16 | Length in bytes of the random salt that the signer uses when it hashes token PINs. The possible values are 8 to 64. |
| `xroad.signer.rpc.enabled` | true | Controls whether the signer gRPC server is enabled. |
| `xroad.signer.rpc.listen-address` | 127.0.0.1 (containers: 0.0.0.0) | IP address on which the signer gRPC server listens. |
| `xroad.signer.rpc.port` | 5560 | TCP port on which the signer gRPC server listens. |

## 6 Parameters of several servers

This chapter describes the parameters that have the same default value on every server type. Each section names the servers that read the parameters. The Connector, the Registry and the Registry Proxy read their own values of these parameters.

### 6.1 Common parameters: `xroad.common`

Read on: Connector, Registry and Registry Proxy.

| **Parameter**                                 | **Default value** | **Description** |
|-----------------------------------------------|-------------------|-----------------|
| `xroad.common.temp-files-path`                | /var/tmp/xroad/   | Absolute path to the directory where temporary files are stored. |
| `xroad.common.vault-retry.budget`             | 30s               | Total time a call to the secret store (OpenBao) is retried before it fails. Allowed values are from 0 to 5 minutes. With the value 0, a call makes one attempt and is not retried. If the secret store is not available, the call still fails with the error code `secret_store_unavailable`. Accepted formats are a number with the unit `ms`, `s`, `m`, `h` or `d` (for example `500ms`, `30s` or `5m`), an ISO-8601 duration (for example `PT30S`) and a bare number of seconds (for example `30`). |
| `xroad.common.vault-token-renewal.interval`   | 24h               | Time between renewals of the secret store token. The first renewal runs when the service starts. Allowed values are from 10 minutes to 7 days. Accepted formats are the same as for `xroad.common.vault-retry.budget`. See *Token renewal* below. |

**Secret store retry.** The retry covers the calls that the X-Road services make to the secret store through their key-value client: secrets, token PINs, TLS credentials and message log keys. The reload of the dataspace HTTPS keystore is the exception among the TLS credentials: `xroad.common.vault-retry.budget` does not cover it. After the first load, each periodic reload makes up to 3 attempts, 2 s apart, and then waits for the next periodic reload. The calls that issue certificates (PKI) are not covered either. They make one attempt and fail on the first error.

The dataspace connector (`xroad-ds-control-plane`), the identity hub (`xroad-ds-identity-hub`) and the Issuer Service (`xroad-ds-issuer-service`) are built on EDC. They access the secret store through the X-Road EDC Vault, which uses the same retrying client as the other services, so the retry time limit covers them. When the time limit is used up, a read fails with the error code `secret_store_unavailable`, and a write or a delete returns a failure that can be retried. A missing secret is not an error: a read returns no value.

When a call to the secret store fails because the secret store is not available, the service waits and tries again until the time limit is used up. The time limit is the total elapsed time. An attempt that fails just before the limit is still followed by one more wait (up to 5 s) and one more attempt (up to the connect timeout of 5 s plus the read timeout of 10 s). With the default values, a call fails after about 50 s at most. The wait between attempts grows from 500 ms, doubles after each attempt and stays at 5 s at most. Each failed attempt writes one WARN line to the log of the service. When the time limit is used up, the call fails with the error code `secret_store_unavailable`. The details of the failure contain the last cause.

These failures are retried: HTTP status 5xx and 307 (for example, a secret store that is sealed, starting up or has no leader), refused connections and timeouts. Other failures are never retried: the status 404 for a missing secret, any other 4xx status, and TLS handshake failures, for example a certificate that the client rejects.

Each HTTP request to the secret store has a connect timeout of 5 s and a read timeout of 10 s. They apply to every call of the X-Road services to the secret store, including the calls that issue certificates. The services based on Quarkus, including the dataspace connector, the identity hub and the Issuer Service, use the Quarkus properties `quarkus.vault.connect-timeout` and `quarkus.vault.read-timeout`. The services based on Spring Boot use `spring.cloud.vault.connection-timeout` and `spring.cloud.vault.read-timeout`. Both are part of the packaged defaults of the services.

**Token renewal.** The services share one secret store token on each node. Every long-running service that uses the secret store renews this token when it starts and then at the interval set by `xroad.common.vault-token-renewal.interval`. An operator whose token has a period shorter than 24 hours must lower the interval to less than that period, because a token that is not renewed in time expires. The command-line tools, such as the Signer console, do not renew it. A renewal is retried within the time limit above, and each failed attempt writes a WARN line as described above. If the renewal still fails, the service writes one more WARN line with the cause and the time limit, and the next scheduled renewal still runs. A token that cannot be renewed, for example an external token supplied by the operator for an external secret store, makes the service write this WARN line at every renewal. The WARN does not stop the service. It is not retried, because the secret store refuses the request. To stop the warnings, supply a renewable token.

### 6.2 Internal gRPC connections: `xroad.common-rpc`

Read on: Connector, Registry and Registry Proxy. The Registry management service and the Registry registration service do not use gRPC.

Services with different values of these parameters cannot connect to each other.

| **Parameter**                                                              | **Default value**                       | **Description** |
|----------------------------------------------------------------------------|-----------------------------------------|-----------------|
| `xroad.common-rpc.use-tls`                                                 | true                                    | For testing only; do not set to *false* in production. When enabled, mutual TLS is used for all gRPC communication between the internal services of the server, including the connection to the operational monitoring daemon. When *false*, every internal gRPC connection is unencrypted, and the imported Operational Monitoring CA and the allowed client names are not applied. |
| `xroad.common-rpc.certificate-provisioning.issuance-role-name`             | xrd-internal                            | Role of the secret store PKI secrets engine that issues the TLS certificates of the internal gRPC connections. |
| `xroad.common-rpc.certificate-provisioning.common-name`                    | localhost                               | Common Name (CN) of the issued TLS certificate. The default value is the value of the environment variable `XROAD_HOST` when it is set. |
| `xroad.common-rpc.certificate-provisioning.alt-names`                      | (empty)                                 | Comma-separated list of DNS names that the issued TLS certificate has as subject alternative names. |
| `xroad.common-rpc.certificate-provisioning.ip-subject-alt-names`           | 127.0.0.1                               | Comma-separated list of IP addresses that the issued TLS certificate has as subject alternative names. |
| `xroad.common-rpc.certificate-provisioning.ttl`                            | 3650d                                   | Validity period of the issued TLS certificate. |
| `xroad.common-rpc.certificate-provisioning.secret-store-pki-path`          | xrd-pki                                 | Mount path of the secret store PKI secrets engine that issues the TLS certificate. |
| `xroad.common-rpc.certificate-provisioning.refresh-interval`               | 5h                                      | How often a service checks whether its gRPC TLS certificate must be renewed. |
| `xroad.common-rpc.certificate-provisioning.wait-duration`                  | 5s                                      | Delay before the first retry after a failed load of the gRPC TLS certificate from the secret store. |
| `xroad.common-rpc.certificate-provisioning.exponential-backoff-multiplier` | 1.5                                     | Multiplier applied to the retry delay after each consecutive failed load of the gRPC TLS certificate. |
| `xroad.common-rpc.certificate-provisioning.exponential-max-wait-duration`  | 5m                                      | Upper limit for the retry delay after failed loads of the gRPC TLS certificate. |
| `xroad.common-rpc.channel.signer.host`                                     | 127.0.0.1 (containers: signer)          | Host name or IP address that the services use to connect to the Signer gRPC server. |
| `xroad.common-rpc.channel.signer.port`                                     | 5560                                    | Port that the services use to connect to the Signer gRPC server. |
| `xroad.common-rpc.channel.signer.deadline-after`                           | 60000                                   | Time in milliseconds after which a gRPC call to the Signer times out. |
| `xroad.common-rpc.channel.softtoken-signer.host`                           | 127.0.0.1 (containers: softtoken-signer) | Host name or IP address that the services use to connect to the soft token signer gRPC server. |
| `xroad.common-rpc.channel.softtoken-signer.port`                           | 5561                                    | Port that the services use to connect to the soft token signer gRPC server. |
| `xroad.common-rpc.channel.softtoken-signer.deadline-after`                 | 60000                                   | Time in milliseconds after which a gRPC call to the soft token signer times out. |
| `xroad.common-rpc.channel.softtoken-signer.enabled`                        | false                                   | When *true*, the services send the signing requests for keys on a software token to the soft token signer instead of the Signer. |
| `xroad.common-rpc.channel.op-monitor.host`                                 | 127.0.0.1 (containers: op-monitor)      | Host name or IP address that the services use to connect to the operational monitoring daemon gRPC server. |
| `xroad.common-rpc.channel.op-monitor.port`                                 | 2081                                    | Port that the services use to connect to the operational monitoring daemon gRPC server. |
| `xroad.common-rpc.channel.op-monitor.deadline-after`                       | 60000                                   | Time in milliseconds after which a gRPC call to the operational monitoring daemon times out. |
| `xroad.common-rpc.channel.op-monitor.max-inbound-message-size`             | 16777216                                | Maximum size in bytes of a response that the operational monitoring daemon channel accepts, for example the response of a monitoring query. The minimum value is 4194304 (4 MiB). A query response over the limit fails with an error: lower `xroad.op-monitor.max-records-in-payload` or raise this limit. |
| `xroad.common-rpc.channel.env-monitor.host`                                | 127.0.0.1 (containers: monitor)         | Host name or IP address that the services use to connect to the environmental monitoring gRPC server. |
| `xroad.common-rpc.channel.env-monitor.port`                                | 2552                                    | Port that the services use to connect to the environmental monitoring gRPC server. |
| `xroad.common-rpc.channel.env-monitor.deadline-after`                      | 60000                                   | Time in milliseconds after which a gRPC call to the environmental monitoring times out. |
| `xroad.common-rpc.channel.configuration-client.host`                       | 127.0.0.1 (containers: configuration-client) | Host name or IP address that the services use to connect to the Configuration Client gRPC server. |
| `xroad.common-rpc.channel.configuration-client.port`                       | 5665                                    | Port that the services use to connect to the Configuration Client gRPC server. |
| `xroad.common-rpc.channel.configuration-client.deadline-after`             | 60000                                   | Time in milliseconds after which a gRPC call to the Configuration Client times out. |
| `xroad.common-rpc.channel.proxy.host`                                      | 127.0.0.1 (containers: proxy)           | Host name or IP address that the services use to connect to the proxy gRPC server. |
| `xroad.common-rpc.channel.proxy.port`                                      | 5567                                    | Port that the services use to connect to the proxy gRPC server. |
| `xroad.common-rpc.channel.proxy.deadline-after`                            | 60000                                   | Time in milliseconds after which a gRPC call to the proxy times out. |
| `xroad.common-rpc.channel.auxiliary-service.host`                          | 127.0.0.1 (containers: auxiliary-service) | Host name or IP address that the services use to connect to the Auxiliary Service gRPC server. |
| `xroad.common-rpc.channel.auxiliary-service.port`                          | 5666                                    | Port that the services use to connect to the Auxiliary Service gRPC server. |
| `xroad.common-rpc.channel.auxiliary-service.deadline-after`                | 60000                                   | Time in milliseconds after which a gRPC call to the Auxiliary Service times out. |
| `xroad.common-rpc.channel.control-plane.host`                              | 127.0.0.1 (containers: ds-control-plane) | Host name or IP address that the services use to connect to the dataspace control plane gRPC server. |
| `xroad.common-rpc.channel.control-plane.port`                              | 5461                                    | Port that the services use to connect to the dataspace control plane gRPC server. |
| `xroad.common-rpc.channel.control-plane.deadline-after`                    | 65000                                   | Time in milliseconds after which a gRPC call to the dataspace control plane times out. |

### 6.3 Global configuration: `xroad.common-global-conf`

Read on: Connector, Registry and Registry Proxy.

| **Parameter**                                  | **Default value**                         | **Description** |
|------------------------------------------------|-------------------------------------------|-----------------|
| `xroad.common-global-conf.source`              | FILESYSTEM (containers: REMOTE)           | Where a service reads the global configuration from. *FILESYSTEM* reads the files in `xroad.common-global-conf.configuration-path`. *REMOTE* requests the global configuration from the Configuration Client over gRPC. The value is not case-sensitive. |
| `xroad.common-global-conf.refresh-rate`        | 60s                                       | Time between two refreshes of the global configuration that a service keeps in memory. |
| `xroad.common-global-conf.configuration-path`  | /etc/xroad/globalconf                     | Absolute path to the directory where the global configuration is stored. |

### 6.4 OCSP verifier: `xroad.common-ocsp-verifier`

Read on: Connector, Registry and Registry Proxy.

| **Parameter**                                   | **Default value** | **Description** |
|-------------------------------------------------|-------------------|-----------------|
| `xroad.common-ocsp-verifier.cache-period`       | 60                | Time in seconds that a service keeps the result of an OCSP response verification before it verifies the response again. A value over 180 is handled as 180. |

### 6.5 Health check: `xroad.health-check`

Read on: Connector, Registry and Registry Proxy. The Signer reads the parameter on all three servers, the Configuration Client on the Connector and the Registry. On the Connector the proxy, the environmental monitoring, the operational monitoring daemon, the Auxiliary Service and the soft token signer read it as well.

| **Parameter**                                  | **Default value**                | **Description** |
|------------------------------------------------|----------------------------------|-----------------|
| `xroad.health-check.memory.threshold-percent`  | (not set) (containers: 95)       | Maximum percentage (0 to 100) of used heap memory before the liveness health check reports DOWN. When the parameter is not set, the heap liveness check never reports DOWN. |

### 6.6 Configuration Client: `xroad.configuration-client`

Read on: Connector and Registry. The Registry Proxy reads only these six parameters: `allowed-federations`, `global-conf-tls-cert-verification`, `global-conf-hostname-verification`, `downloader-connect-timeout`, `downloader-read-timeout` and `global-conf-dir`.

| **Parameter**                                                  | **Default value**                                  | **Description** |
|----------------------------------------------------------------|----------------------------------------------------|-----------------|
| `xroad.configuration-client.update-interval`                   | 60                                                 | Global configuration download interval in seconds. |
| `xroad.configuration-client.allowed-federations`               | NONE                                               | A comma-separated list of case-insensitive Dataspace Identifiers that fetching configuration anchors is allowed for. This enables federation with the listed Dataspaces if the Dataspace is already federated at the Registry level. The special value *NONE*, if present, disables all federation (the default value), while *ALL* allows all federations if *NONE* is not present. Example: `ee,sv` allows federation with the example Dataspaces *EE* and *SV*, while `all,none` disables federation. |
| `xroad.configuration-client.global-conf-tls-cert-verification` | true                                               | Whether the TLS certificate of the global configuration download is verified. Must be *true* in a production environment. |
| `xroad.configuration-client.global-conf-hostname-verification` | true                                               | Whether the host name in the URL of the global configuration download must match the Common Name (CN) of the TLS certificate of the Registry. Must be *true* in a production environment. |
| `xroad.configuration-client.downloader-connect-timeout`        | 10000                                              | Maximum time in milliseconds that the global configuration downloader waits to connect to the remote server. |
| `xroad.configuration-client.downloader-read-timeout`           | 30000                                              | Maximum time in milliseconds that the global configuration downloader waits to read data from the remote server after the connection is established. |
| `xroad.configuration-client.global-conf-dir`                   | /etc/xroad/globalconf                              | Absolute path to the directory where the downloaded global configuration is stored. |
| `xroad.configuration-client.configuration-anchor-file`         | /etc/xroad/configuration-anchor.xml                | Absolute file name of the configuration anchor that is used to download the global configuration. |
| `xroad.configuration-client.configuration-anchor-storage`      | DB                                                 | Storage of the configuration anchor: *DB* or *FILE*. |
| `xroad.configuration-client.rpc.enabled`                       | true                                               | Whether the Configuration Client starts its gRPC server. |
| `xroad.configuration-client.rpc.listen-address`                | 127.0.0.1 (containers: 0.0.0.0)                    | IP address on which the Configuration Client gRPC server listens. |
| `xroad.configuration-client.rpc.port`                          | 5665                                               | Port on which the Configuration Client gRPC server listens. |

## 7 Adding command line arguments

This chapter applies to the native packages. Sometimes you may need to provide command line arguments for a service of the Connector, the Registry or the Registry Proxy, for example to increase the maximum Java heap size. Add the arguments to the properties file `/etc/xroad/services/local.properties`. The launch script of the service reads the file when the service starts, so restart the service after a change.

The contents of the `local.properties` file consists of key-value pairs such as `XROAD_SIGNER_PARAMS=-XX:MaxMetaspaceSize=100m`. Notice that you cannot use quotes in the values. If you have multiple values for one key, use space to separate the values, for example `XROAD_SIGNER_PARAMS=-Xmx100m -XX:MaxMetaspaceSize=100m`. The value of a service-specific property, such as `XROAD_SIGNER_PARAMS`, is added to the default arguments of the service, so you cannot remove the default arguments of the service with it. The value of `XROAD_PARAMS` replaces the default value of `XROAD_PARAMS`, so include in it every default argument that you want to keep.

Example of `/etc/xroad/services/local.properties` with modifications that override the default Java memory parameters for the Connector:

```properties
XROAD_PROXY_PARAMS=-Xms200m -Xmx1024m
```

Example of `/etc/xroad/services/local.properties` with modifications that override the default Java memory parameters for the Registry:

```properties
XROAD_CS_ADMIN_SERVICE_PARAMS=-Xms200m -Xmx1024m
```

All possible properties to adjust in this file:

| Property                             | Details                                                  |
|--------------------------------------|----------------------------------------------------------|
| XROAD_PARAMS                         | Parameters for all processes                             |
| XROAD_SIGNER_PARAMS                  | Parameters for the Signer                                |
| XROAD_SIGNER_CONSOLE_PARAMS          | Parameters for the Signer Console                        |
| XROAD_CONFCLIENT_PARAMS              | Parameters for the Configuration Client                  |
| XROAD_PROXY_PARAMS                   | Parameters for the Connector proxy                       |
| XROAD_PROXY_UI_API_PARAMS            | Parameters for the Connector admin API                   |
| XROAD_MONITOR_PARAMS                 | Parameters for the Environmental Monitor                 |
| XROAD_OPMON_PARAMS                   | Parameters for the Operational Monitor                   |
| XROAD_MESSAGE_LOG_ARCHIVER_PARAMS    | Parameters for the Message Log Archiver                  |
| XROAD_AUXILIARY_SERVICE_PARAMS       | Parameters for the Auxiliary Service                     |
| XROAD_DS_CONTROL_PLANE_PARAMS        | Parameters for the dataspace control plane               |
| XROAD_DS_IDENTITY_HUB_PARAMS         | Parameters for the dataspace identity hub                |
| XROAD_DS_ISSUER_SERVICE_PARAMS       | Parameters for the Issuer Service                        |
| XROAD_CS_ADMIN_SERVICE_PARAMS        | Parameters for the Registry admin API                    |
| XROAD_CS_REGISTRATION_SERVICE_PARAMS | Parameters for the Registry registration API             |
| XROAD_CS_MANAGEMENT_SERVICE_PARAMS   | Parameters for the Registry management API               |
| XROAD_CONFPROXY_PARAMS               | Parameters for the Registry Proxy                        |
| XROAD_CONFPROXY_CLI_PARAMS           | Parameters for the Registry Proxy command line tools     |
