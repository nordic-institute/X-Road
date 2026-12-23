# X-Road: Operational Monitoring System Parameters

# User Guide

Version: 0.13  
Doc ID: UG-OPMONSYSPAR

| Date       | Version | Description                                                                                                             | Author             |
|------------|---------|-------------------------------------------------------------------------------------------------------------------------|--------------------|
|            | 0.2     | Initial version                                                                                                         |                    |
| 23.01.2017 | 0.3     | Added license text, table of contents and version history                                                               | Sami Kallio        |
| 17.03.2017 | 0.4     | Added new parameters *op-monitor-buffer.connection-timeout-seconds* and *op-monitor-service.connection-timeout-seconds* | Kristo Heero       |
| 05.03.2018 | 0.5     | Added reference to terms and abbreviations doc                                                                          | Tatu Repo          | 
| 01.06.2023 | 0.6     | Update references                                                                                                       | Petteri Kivimäki   |
| 10.07.2025 | 0.7     | Added grpc related properties                                                                                           | Mikk-Erik Bachmann |
| 19.10.2026 | 0.8     | Operational monitoring parameters of X-Road 8: store and query over gRPC                                                | Eneli Reimets      |
| 06.11.2026 | 0.9     | Added trust settings of the operational monitoring connection                                                           | Eneli Reimets      |
| 11.11.2026 | 0.10    | Added the parameters of the file-based TLS identity of an external operational monitoring daemon                        | Eneli Reimets      |
| 23.11.2026 | 0.11    | Added the column *Set on*. Documented the default of *xroad.proxy.addon.op-monitor.enabled* in the country profiles     | Eneli Reimets      |
| 14.12.2026 | 0.12    | Updated terminology: Connector, Registry, Registry Proxy, Participant and Dataspace                                     | Egidijus Milierius |
| 23.12.2026 | 0.13    | Updated the references to the X-Road 8: System Parameters User Guide                                                    | Eneli Reimets      |

## Table of Contents

<!-- toc -->

- [License](#license)
- [1 Introduction](#1-introduction)
  * [1.1 Terms and abbreviations](#11-terms-and-abbreviations)
  * [1.2 References](#12-references)
- [2 Operational Monitoring System Parameters](#2-operational-monitoring-system-parameters)

<!-- tocstop -->

## License

This document is licensed under the Creative Commons Attribution-ShareAlike 3.0 Unported License. To view a copy of this license, visit http://creativecommons.org/licenses/by-sa/3.0/.


## 1 Introduction

This document describes the system parameters of the X-Road operational monitoring system components – the operational monitoring daemon, the operational monitoring buffer and the operational monitoring service. Changing the default values of the system parameters is explained in [Chapter 2](#2-operational-monitoring-system-parameters).

### 1.1 Terms and abbreviations

See X-Road terms and abbreviations documentation \[[TA-TERMS](#Ref_TERMS)\].

### 1.2 References

<a name="UG-SS"></a>**UG-SS** -- X-Road: Connector User Guide. Document ID: [UG-SS](../../Manuals/ug-ss_x-road_6_security_server_user_guide.md).  
<a name="UG-SYSPAR-8"></a>**UG-SYSPAR-8** -- X-Road 8: System Parameters User Guide. Document ID: [UG-SYSPAR-8](../../Manuals/ug-syspar_x-road_v8_system_parameters.md).  
<a name="CRON"></a>**CRON** -- Quartz Scheduler Cron Trigger Tutorial,  http://www.quartz-scheduler.org/documentation/quartz-2.2.2/tutorials/crontrigger.html  
<a name="Ref_TERMS" class="anchor"></a>**TA-TERMS** -- X-Road Terms and Abbreviations. Document ID: [TA-TERMS](../../terms_x-road_docs.md).

## 2 Operational Monitoring System Parameters

This chapter describes the system parameters used by the X-Road 8 operational monitoring system. The parameters are configuration properties whose names start with `xroad.`. On the Connector host, change a value in the System Parameters view of the Connector user interface or with the script `/usr/share/xroad/scripts/db_property.sh`. A changed value takes effect when the services that use it are restarted. Managing the system services is explained in \[[UG-SS](#UG-SS)\].

* To change the parameters `xroad.op-monitor.*`, the service *xroad-opmonitor* must be restarted. This includes the identity parameters `xroad.op-monitor.rpc.identity-source` and `xroad.op-monitor.rpc.file-identity.*`, which are for an external operational monitoring daemon host. The identity parameters are not shown in the System Parameters view. They are described in section [15.3.1](../../Manuals/ug-ss_x-road_6_security_server_user_guide.md#1531-installing-and-configuring-an-external-operational-monitoring-daemon) of \[[UG-SS](#UG-SS)\].
* To change the parameters `xroad.common-rpc.channel.op-monitor.*`, the services *xroad-proxy* and *xroad-proxy-ui-api* must be restarted. Both services connect to the operational monitoring daemon.
* To change the parameters `xroad.proxy.addon.op-monitor.*`, the service *xroad-proxy* must be restarted.
* The parameter `xroad.common-rpc.use-tls` is described in section [6.2](../../Manuals/ug-syspar_x-road_v8_system_parameters.md#62-internal-grpc-connections-xroadcommon-rpc) of \[[UG-SYSPAR-8](#UG-SYSPAR-8)\].

The column *Set on* of the table shows the host on which a parameter is set: *Connector host* or *Operational Monitoring host*. On a Connector with a local operational monitoring daemon, both are the same host. On an external operational monitoring daemon host, set the parameters of the operational monitoring daemon in its settings file, see section [15.3.1](../../Manuals/ug-ss_x-road_6_security_server_user_guide.md#1531-installing-and-configuring-an-external-operational-monitoring-daemon) of \[[UG-SS](#UG-SS)\].

The Connector and the operational monitoring daemon communicate over gRPC on port 2081 by default. Operational data is stored and queried over this connection.

The parameter `xroad.op-monitor.rpc.port` is the port on which the daemon listens. The parameter `xroad.common-rpc.channel.op-monitor.port` is the port to which *xroad-proxy* and *xroad-proxy-ui-api* connect. Both must have the same value.

The parameter `xroad.common-rpc.channel.op-monitor.deadline-after` is the time in milliseconds a call of the Connector to the operational monitoring daemon may take. The channel waits for the daemon to become ready, so a query to a stopped or unreachable daemon fails only when this time has passed. The parameter replaces the HTTP client timeouts of earlier versions.

The parameter `xroad.op-monitor.max-records-in-payload` must be set with the message size limit of the channel in mind. If a query response is larger than `xroad.common-rpc.channel.op-monitor.max-inbound-message-size`, the query fails with the fault code `server.serverproxy.service_failed.operational_data_response_too_large`. The size of a response depends on the number and the size of its records. `max-records-in-payload` is not a strict limit on the response size: a response that reaches `max-records-in-payload` also includes all further records that have the same timestamp second as its last record, so it can contain more records than `max-records-in-payload`. Many records can share one timestamp second, for example, when the Connector sends a backlog of buffered records after the operational monitoring daemon has been unavailable. Therefore the default values of both parameters do not guarantee that every response fits the limit.

These settings can help avoid the fault:

* A lower `max-records-in-payload` can reduce response size when records are spread over several seconds. It cannot split records that have the same timestamp second: all records from the final second are included.
* A higher `xroad.common-rpc.channel.op-monitor.max-inbound-message-size` lets the channel accept larger responses, including responses with many records from one second. Raising the limit alone is not enough. The operational monitoring daemon builds the whole response in memory before the proxy checks its size, and the proxy holds each in-flight response in memory. Both services need enough Java heap. For the native packages, see the properties `XROAD_OPMON_PARAMS` and `XROAD_PROXY_PARAMS` in chapter 21 of \[[UG-SS](#UG-SS)\].

If a response still exceeds the configured limit, the query fails with the fault code above. If the operational monitoring daemon runs out of memory while it builds a large response, the query fails with the fault code `server.serverproxy.opmonitor.internal_error` instead. A monitoring client that retries the same query without advancing its position cannot progress until it receives a response that fits. Records that become older than `xroad.op-monitor.keep-records-for-days` before they are collected are deleted and are no longer available for collection.

The parameter `xroad.proxy.addon.op-monitor.buffer.max-message-size` must be lower than `xroad.op-monitor.rpc.max-inbound-message-size` of the operational monitoring daemon. If the limit of the daemon is not set, the gRPC default of 4 MiB applies.

| Server Component   | Set on                | Parameter                                                   | Default Value                | Explanation |
|--------------------|-----------------------|-------------------------------------------------------------|------------------------------|-------------|
| op-monitor | Operational Monitoring host | `xroad.op-monitor.clean-interval` | 0 0 0/12 1/1 \* ? \* | CRON expression \[[CRON](#CRON)\] defining the interval of deleting any operational data records that are older than *xroad.op-monitor.keep-records-for-days* from the operational monitoring database. |
| op-monitor | Operational Monitoring host | `xroad.op-monitor.health-statistics-period-seconds` | 600 | The period for gathering health statistics about services in seconds. |
| op-monitor | Operational Monitoring host | `xroad.op-monitor.keep-records-for-days` | 7 | Number of days to keep operational data records in the operational monitoring database. If a record is older than this value, the record is deleted from the database. |
| op-monitor | Operational Monitoring host | `xroad.op-monitor.max-records-in-payload` | 10000 | Maximum number of operational data records in the operational data response payload, not counting further records with the same timestamp second as the last record. See the message size limit above. |
| op-monitor | Operational Monitoring host | `xroad.op-monitor.records-available-timestamp-offset-seconds` | 60 | The offset used to calculate the timestamp to which the operational data records are available in seconds. Only records with earlier timestamp than *'currentSeconds - offset'* are available. |
| op-monitor | Operational Monitoring host | `xroad.op-monitor.rpc.listen-address` | 127.0.0.1 | The IP address on which the gRPC server of the operational monitoring daemon listens. In the container deployment the default is 0.0.0.0. |
| op-monitor | Operational Monitoring host | `xroad.op-monitor.rpc.port` | 2081 | The TCP port on which the gRPC server of the operational monitoring daemon listens. |
| op-monitor | Operational Monitoring host | `xroad.op-monitor.rpc.max-inbound-message-size` | not set (gRPC default, 4 MiB) | Maximum size in bytes of a request the gRPC server of the operational monitoring daemon accepts, for example a batch of stored operational data records. The minimum is 65536. |
| op-monitor | Operational Monitoring host | `xroad.op-monitor.rpc.allowed-client-names` | empty (any client with a certificate from the Connector CA) | Comma-separated client names the gRPC server of the operational monitoring daemon accepts. A client is accepted when the CN or a DNS SAN of its certificate equals an entry. Matching is exact and case-insensitive. IP SANs are never matched. Wildcards are not supported: an entry that contains `*` (for example `*` or `*.example.org`) is invalid and prevents the operational monitoring daemon from starting, and so does an empty entry (for example `proxy,,ui`). With an empty list, any component with a certificate from the Connector RPC CA can connect. The list does not protect against a compromised component. It is read once, when the daemon starts. In package installations and the Connector Sidecar, leave the list empty: every component presents the same name, `localhost`, so the list cannot tell the components apart. On an external operational monitoring daemon host, set the list in the settings file. |
| op-monitor | Operational Monitoring host | `xroad.op-monitor.rpc.identity-source` | openbao | Where the operational monitoring daemon gets its TLS identity: *openbao* (the secret store of its host) or *file* (the files named by the three parameters below). The value is case-insensitive. Any other value stops the daemon at startup; the error names the parameter. Use *file* only on an external operational monitoring daemon host. In file mode, op-monitor does not use or connect to OpenBao for its TLS identity. |
| op-monitor | Operational Monitoring host | `xroad.op-monitor.rpc.file-identity.private-key-path` | empty | Path of the unencrypted PKCS#8 private key file of the daemon. Required when `xroad.op-monitor.rpc.identity-source` is *file*. |
| op-monitor | Operational Monitoring host | `xroad.op-monitor.rpc.file-identity.certificate-path` | empty | Path of the certificate file of the daemon. The first certificate must match the private key. Required when `xroad.op-monitor.rpc.identity-source` is *file*. |
| op-monitor | Operational Monitoring host | `xroad.op-monitor.rpc.file-identity.trusted-ca-path` | empty | Path of the file with the Connector RPC CA. The file must hold exactly one CA certificate. Required when `xroad.op-monitor.rpc.identity-source` is *file*. |
| op-monitor channel | Connector host | `xroad.common-rpc.channel.op-monitor.host` | 127.0.0.1 | The host name or address used to connect to the gRPC server of the operational monitoring daemon. In the container deployment the default is *op-monitor*. |
| op-monitor channel | Connector host | `xroad.common-rpc.channel.op-monitor.port` | 2081 | The port used to connect to the gRPC server of the operational monitoring daemon. |
| op-monitor channel | Connector host | `xroad.common-rpc.channel.op-monitor.deadline-after` | 60000 | Milliseconds before a gRPC call to the operational monitoring daemon times out. The channel waits for the daemon to become ready within this time. |
| op-monitor channel | Connector host | `xroad.common-rpc.channel.op-monitor.max-inbound-message-size` | 16777216 | Maximum size in bytes of a response the channel accepts, for example the response of a monitoring query. The minimum is 4194304 (4 MiB). A query response over the limit fails; see the message size limit above. |
| op-monitor-buffer | Connector host | `xroad.proxy.addon.op-monitor.enabled` | false | Enables the operational monitoring add-on of the proxy. The country profiles EE, FI, IS and FO set the value to *true*. A value saved in the System Parameters view or with the script `db_property.sh` has priority over the country profile. After a change, restart the *xroad-proxy* service. To enable the add-on on a Connector without a country package, see section [15.1.2](../../Manuals/ug-ss_x-road_6_security_server_user_guide.md#1512-enabling-operational-monitoring-on-a-connector) of \[[UG-SS](#UG-SS)\]. |
| op-monitor-buffer | Connector host | `xroad.proxy.addon.op-monitor.buffer.max-message-size` | 3145728 | Maximum size in bytes of one store request sent by the operational monitoring buffer to the operational monitoring daemon. Larger batches are split into several requests. The minimum is 65536. |
| op-monitor-buffer | Connector host | `xroad.proxy.addon.op-monitor.buffer.max-records-in-message` | 100 | Maximum number of operational data records in a message sent by the operational monitoring buffer to the operational monitoring daemon. |
| op-monitor-buffer | Connector host | `xroad.proxy.addon.op-monitor.buffer.sending-interval-seconds` | 5 | The interval in seconds at which the operational monitoring buffer (re)tries to send records to the operational monitoring daemon. Normally, the buffer triggers the sending mechanism immediately when it receives a new record. In case of heavy load or sending failures the records are accumulating in the buffer and need periodical attention. |
| op-monitor-buffer | Connector host | `xroad.proxy.addon.op-monitor.buffer.size` | 20000 | Maximum number of records in the operational monitoring buffer. When it is exceeded, the oldest record is removed. In case buffer size < 1, operational monitoring data is not stored and sent to the operational monitoring daemon. |
