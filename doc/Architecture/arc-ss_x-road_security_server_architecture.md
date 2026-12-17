# X-Road: Connector Architecture <!-- omit in toc -->

**Technical Specification** <!-- omit in toc -->

Version: 1.24
16.12.2026
<!-- 15 pages -->
Doc. ID: ARC-SS

---

## Version history <!-- omit in toc -->

| Date       | Version | Description                                                                                          | Author             |
|------------|---------|------------------------------------------------------------------------------------------------------|--------------------|
| 09.07.2015 | 0.1     | Initial version                                                                                      | Ilja Kromonov      |
| 08.09.2015 | 0.2     | Rearranged references, made some editorial changes                                                   | Margus Freudenthal |
| 09.09.2015 | 0.3     | Editorial changes, simplified deployment, technology matrix                                          | Margus Freudenthal |
| 15.09.2015 | 0.4     | Audit log                                                                                            | Kristo Heero       |
| 15.09.2015 | 0.5     | Message log updated                                                                                  | Kristo Heero       |
| 16.09.2015 | 0.6     | Incorporated feedback from Vitali                                                                    | Margus Freudenthal |
| 17.09.2015 | 1.0     | Editorial changes made                                                                               | Imbi Nõgisto       |
| 21.10.2015 | 1.1     | SSCD and password store related information added                                                    | Ilja Kromonov      |
| 16.12.2015 | 1.2     | Incorporated environmental monitoring                                                                | Ilkka Seppälä      |
| 19.12.2016 | 1.3     | Added operational monitoring                                                                         | Kristo Heero       |
| 20.02.2017 | 1.4     | Converted to Github flavoured Markdown, added license text, adjusted tables for better output in PDF | Toomas Mölder      |
| 19.01.2018 | 1.5     | Matrix of technologies moved to ARC-TEC-file and chapters reordered                                  | Antti Luoma        |
| 02.03.2018 | 1.6     | Moved terms and abbreviations to terms document, added terms reference and document links            | Tatu Repo          |
| 17.04.2019 | 1.7     | Added X-Road Message Protocol for REST                                                               | Petteri Kivimäki   |
| 31.10.2019 | 1.8     | Added chapter 3 [process view](#3-process-view)                                                      | Ilkka Seppälä      |
| 21.08.2020 | 1.9     | Update for RHEL 8                                                                                    | Jarkko Hyöty       |
| 10.09.2020 | 1.10    | Updates for API based UI                                                                             | Janne Mattila      |
| 07.09.2021 | 1.11    | Update for encryption features                                                                       | Ilkka Seppälä      |
| 24.11.2021 | 1.12    | Fixed broken links and duplicate heading                                                             | Raido Kaju         |
| 03.05.2022 | 1.13    | Update `xroad-addon-messagelog` process section                                                      | Petteri Kivimäki   |
| 01.06.2023 | 1.14    | Update references                                                                                    | Petteri Kivimäki   |
| 20.06.2023 | 1.15    | Fixed Security Server Admin API OpenAPI specification link                                           | Madis Loitmaa      |
| 03.10.2023 | 1.16    | Remove Akka references                                                                               | Ričardas Bučiūnas  |
| 12.06.2024 | 1.17    | Add information about ACME support                                                                   | Petteri Kivimäki   |
| 23.09.2024 | 1.18    | Added mail server connection                                                                         | Mikk-Erik Bachmann |
| 21.03.2025 | 1.19    | Syntax and styling                                                                                   | Pauline Dimmek     |
| 11.11.2025 | 1.20    | Drop JMX interfaces                                                                                  | Justas Samuolis    |
| 19.10.2026 | 1.21    | Operational monitoring store and query over gRPC                                                     | Eneli Reimets      |
| 14.12.2026 | 1.22    | Updated terminology: Connector, Registry, Registry Proxy, Participant and Dataspace                  | Egidijus Milierius |
| 15.12.2026 | 1.23    | Replaced the Password Store section with the Secret store section                                    | Ričardas Bučiūnas  |
| 16.12.2026 | 1.24    | Corrected X-Road 7 statements; added the X-Road 8 components, interfaces and the Sidecar; rewrote the redundant deployment section and added the clustered deployment section | Andres Rosenthal   |



## Table of Contents <!-- omit in toc -->

<!-- toc -->

- [License](#license)
- [1 Introduction](#1-introduction)
  - [1.1 Overview](#11-overview)
  - [1.2 Terms and Abbreviations](#12-terms-and-abbreviations)
  - [1.3 References](#13-references)
- [2 Component View](#2-component-view)
  - [2.1 Proxy](#21-proxy)
  - [2.2 Message Log](#22-message-log)
  - [2.3 Metadata Services](#23-metadata-services)
  - [2.4 Operational Monitoring Services](#24-operational-monitoring-services)
  - [2.5 Opmonitor](#25-opmonitor)
  - [2.6 Signer](#26-signer)
  - [2.7 Database](#27-database)
  - [2.8 User Interface Frontend](#28-user-interface-frontend)
  - [2.9 Management REST API](#29-management-rest-api)
  - [2.10 Configuration Client](#210-configuration-client)
  - [2.11 Secret Store](#211-secret-store)
  - [2.12 SSCD](#212-sscd)
  - [2.13 Environmental Monitoring Service](#213-environmental-monitoring-service)
  - [2.14 Monitor](#214-monitor)
  - [2.15 Auxiliary Service](#215-auxiliary-service)
  - [2.16 Message Log Archiver](#216-message-log-archiver)
  - [2.17 DS Control Plane](#217-ds-control-plane)
  - [2.18 DS Identity Hub](#218-ds-identity-hub)
- [3 Process View](#3-process-view)
  - [3.1 xroad-proxy-ui-api](#31-xroad-proxy-ui-api)
    - [3.1.1 Role and responsibilities](#311-role-and-responsibilities)
    - [3.1.2 Encapsulated data](#312-encapsulated-data)
    - [3.1.3 Messaging](#313-messaging)
    - [3.1.4 Input/output ports](#314-inputoutput-ports)
    - [3.1.5 Persistent data](#315-persistent-data)
  - [3.2 xroad-signer](#32-xroad-signer)
    - [3.2.1 Role and responsibilities](#321-role-and-responsibilities)
    - [3.2.2 Encapsulated data](#322-encapsulated-data)
    - [3.2.3 Messaging](#323-messaging)
    - [3.2.4 Input/output ports](#324-inputoutput-ports)
    - [3.2.5 Persistent data](#325-persistent-data)
  - [3.3 xroad-confclient](#33-xroad-confclient)
    - [3.3.1 Role and responsibilities](#331-role-and-responsibilities)
    - [3.3.2 Encapsulated data](#332-encapsulated-data)
    - [3.3.3 Messaging](#333-messaging)
    - [3.3.4 Input/output ports](#334-inputoutput-ports)
    - [3.3.5 Persistent data](#335-persistent-data)
  - [3.4 xroad-proxy](#34-xroad-proxy)
    - [3.4.1 Role and responsibilities](#341-role-and-responsibilities)
    - [3.4.2 Encapsulated data](#342-encapsulated-data)
    - [3.4.3 Messaging](#343-messaging)
    - [3.4.4 Input/output ports](#344-inputoutput-ports)
    - [3.4.5 Persistent data](#345-persistent-data)
  - [3.5 postgresql](#35-postgresql)
    - [3.5.1 Role and responsibilities](#351-role-and-responsibilities)
    - [3.5.2 Encapsulated data](#352-encapsulated-data)
    - [3.5.3 Messaging](#353-messaging)
    - [3.5.4 Input/output ports](#354-inputoutput-ports)
    - [3.5.5 Persistent data](#355-persistent-data)
  - [3.6 xroad-monitor](#36-xroad-monitor)
    - [3.6.1 Role and responsibilities](#361-role-and-responsibilities)
    - [3.6.2 Encapsulated data](#362-encapsulated-data)
    - [3.6.3 Messaging](#363-messaging)
    - [3.6.4 Input/output ports](#364-inputoutput-ports)
    - [3.6.5 Persistent data](#365-persistent-data)
  - [3.7 xroad-opmonitor](#37-xroad-opmonitor)
    - [3.7.1 Role and responsibilities](#371-role-and-responsibilities)
    - [3.7.2 Encapsulated data](#372-encapsulated-data)
    - [3.7.3 Messaging](#373-messaging)
    - [3.7.4 Input/output ports](#374-inputoutput-ports)
    - [3.7.5 Persistent data](#375-persistent-data)
  - [3.8 xroad-message-log-archiver](#38-xroad-message-log-archiver)
    - [3.8.1 Role and responsibilities](#381-role-and-responsibilities)
    - [3.8.2 Encapsulated data](#382-encapsulated-data)
    - [3.8.3 Persistent data](#383-persistent-data)
  - [3.9 xroad-auxiliary-service](#39-xroad-auxiliary-service)
    - [3.9.1 Role and responsibilities](#391-role-and-responsibilities)
    - [3.9.2 Encapsulated data](#392-encapsulated-data)
    - [3.9.3 Messaging](#393-messaging)
    - [3.9.4 Input/output ports](#394-inputoutput-ports)
    - [3.9.5 Persistent data](#395-persistent-data)
  - [3.10 secret store (OpenBao)](#310-secret-store-openbao)
    - [3.10.1 Role and responsibilities](#3101-role-and-responsibilities)
    - [3.10.2 Encapsulated data](#3102-encapsulated-data)
    - [3.10.3 Messaging](#3103-messaging)
    - [3.10.4 Input/output ports](#3104-inputoutput-ports)
    - [3.10.5 Persistent data](#3105-persistent-data)
  - [3.11 xroad-ds-control-plane](#311-xroad-ds-control-plane)
    - [3.11.1 Role and responsibilities](#3111-role-and-responsibilities)
    - [3.11.2 Encapsulated data](#3112-encapsulated-data)
    - [3.11.3 Messaging](#3113-messaging)
    - [3.11.4 Input/output ports](#3114-inputoutput-ports)
    - [3.11.5 Persistent data](#3115-persistent-data)
  - [3.12 xroad-ds-identity-hub](#312-xroad-ds-identity-hub)
    - [3.12.1 Role and responsibilities](#3121-role-and-responsibilities)
    - [3.12.2 Encapsulated data](#3122-encapsulated-data)
    - [3.12.3 Messaging](#3123-messaging)
    - [3.12.4 Input/output ports](#3124-inputoutput-ports)
    - [3.12.5 Persistent data](#3125-persistent-data)
- [4 Interfaces](#4-interfaces)
  - [4.1 Management Services](#41-management-services)
  - [4.2 Download Configuration](#42-download-configuration)
  - [4.3 Message Protocol](#43-message-protocol)
  - [4.4 Message Transport Protocol](#44-message-transport-protocol)
  - [4.5 Service Metadata Protocol](#45-service-metadata-protocol)
  - [4.6 Downloading Signed Documents](#46-downloading-signed-documents)
  - [4.7 TSP](#47-tsp)
  - [4.8 OCSP](#48-ocsp)
  - [4.9 Operational Monitoring Protocol](#49-operational-monitoring-protocol)
  - [4.10 Store Operational Monitoring Data](#410-store-operational-monitoring-data)
  - [4.11 Operational Monitoring Query](#411-operational-monitoring-query)
  - [4.12 Environmental Monitoring Protocol](#412-environmental-monitoring-protocol)
  - [4.13 Interface and Port Table](#413-interface-and-port-table)
- [5 Deployment View](#5-deployment-view)
  - [5.1 Simple Deployment](#51-simple-deployment)
  - [5.2 Redundant Deployment](#52-redundant-deployment)
  - [5.3 Clustered Deployment](#53-clustered-deployment)
  - [5.4 Sidecar Deployment](#54-sidecar-deployment)

<!-- tocstop -->

## License

This document is licensed under the Creative Commons Attribution-ShareAlike 3.0 Unported License. To view a copy of this license, visit http://creativecommons.org/licenses/by-sa/3.0/

## 1 Introduction

This document describes the architecture of the X-Road Connector. For more information about X-Road and the role of the Connector see \[[ARC-G](#Ref_ARC-G)\].

This document presents an overview of the components of the Connector and the interfaces between these components. It is aimed at technical readers who want to acquire an overview of inner workings of the Connector.

Only the technical specification of the Connector components is provided, for specific examples of interoperability between these components see \[[UC-MESS](#Ref_UC-MESS)\].


### 1.1 Overview

The main function of a Connector is to mediate requests between a service client and a service provider. Both the client and the provider communicate with the Connector that is connected to their Information System and the secure message exchange between the two parties is then handled by the Connectors.

-   Messages transmitted over the public Internet are secured using digital signatures and encryption.

-   The service provider's Connector applies access control to incoming messages, thus ensuring that only those users that have signed an appropriate agreement with the service provider can access the data.

The Connector also depends on a Registry, which provides the global configuration.


### 1.2 Terms and Abbreviations

See X-Road terms and abbreviations documentation \[[TA-TERMS](#Ref_TERMS)\].

### 1.3 References

1. <a id="Ref_ARC-G" class="anchor"></a>\[ARC-G\] X-Road Architecture. Document ID: [ARC-G](arc-g_x-road_arhitecture.md).

2. <a id="Ref_ARC-OPMOND" class="anchor"></a>\[ARC-OPMOND\] X-Road: Operational Monitoring Daemon Architecture. Document ID: [ARC-OPMOND](../OperationalMonitoring/Architecture/arc-opmond_x-road_operational_monitoring_daemon_architecture_Y-1096-1.md).

3. <a id="Ref_BATCH-TS" class="anchor"></a>\[BATCH-TS\] Freudenthal, Margus. Using Batch Hashing for Signing and Time-Stamping. Cybernetica Research Reports, T-4-20, 2013.

4. <a id="Ref_DM-SS" class="anchor"></a>\[DM-SS\] X-Road: Connector Configuration. Document ID: [DM-SS](../DataModels/dm-ss_x-road_security_server_configuration_data_model.md).

5. <a id="Ref_SPEC-AL" class="anchor"></a>\[SPEC-AL\] X-Road: Audit log events. Document ID: [SPEC-AL](https://github.com/nordic-institute/X-Road/blob/master/doc/Architecture/spec-al_x-road_audit_log_events.md).

6. <a id="Ref_OCSP" class="anchor"></a>\[OCSP\] X.509 Internet Public Key Infrastructure Online Certificate Status Protocol - OCSP. Internet Engineering Task Force, RFC 6960, 2013.

7. <a id="Ref_PKCS11" class="anchor"></a>\[PKCS11\] Cryptographic Token Interface Standard. RSA Laboratories, PKCS\#11.

8. <a id="Ref_PR-GCONF" class="anchor"></a>\[PR-GCONF\] X-Road: Protocol for Downloading Configuration. Document ID: [PR-GCONF](../Protocols/pr-gconf_x-road_protocol_for_downloading_configuration.md).

9. <a id="Ref_PR-MSERV" class="anchor"></a>\[PR-MSERV\] X-Road: Management Services Protocol. Document ID: [PR-MSERV](../Protocols/pr-mserv_x-road_protocol_for_management_services.md).

10. <a id="Ref_PR-MESS" class="anchor"></a>\[PR-MESS\] X-Road: Profile of Messages. Document ID: [PR-MESS](../Protocols/pr-mess_x-road_message_protocol.md).

11. <a id="Ref_PR-MESSTRANSP" class="anchor"></a>\[PR-MESSTRANSP\] X-Road: Message Transport Protocol. Document ID: [PR-MESSTRANSP](../Protocols/pr-messtransp_x-road_message_transport_protocol.md).

12. <a id="Ref_PR-META" class="anchor"></a>\[PR-META\] X-Road: Service Metadata Protocol. Document ID: [PR-META](../Protocols/pr-meta_x-road_service_metadata_protocol.md).

13. <a id="Ref_PR-OPMON" class="anchor"></a>\[PR-OPMON\] X-Road: Operational Monitoring Protocol. Document ID: [PR-OPMON](../OperationalMonitoring/Protocols/pr-opmon_x-road_operational_monitoring_protocol_Y-1096-2.md).

14. <a id="Ref_TSP" class="anchor"></a>\[TSP\] Internet X.509 Public Key Infrastructure Time-Stamp Protocol (TSP). Intenet Engineering Task Force, RFC 3161, 2001.

15. <a id="Ref_UG-SIGDOC" class="anchor"></a>\[UG-SIGDOC\] X-Road: Signed Document Download and Verification Manual. Document ID: [UG-SIGDOC](../Manuals/ug-sigdoc_x-road_signed_document_download_and_verification_manual.md).

16. <a id="Ref_UC-MESS" class="anchor"></a>\[UC-MESS\] X-Road: Participant Communication Use Case Model. Document ID: [UC-MESS](../UseCases/uc-mess_x-road_member_communication_use_case_model.md).

17. <a id="Ref_ARC-ENVMON" class="anchor"></a>\[ARC-ENVMON\] X-Road: Monitoring Architecture. Document ID: [ARC-ENVMON](../EnvironmentalMonitoring/Monitoring-architecture.md).

18. <a id="Ref_ARC-TEC" class="anchor"></a>\[ARC-TEC\] X-Road technologies. Document ID: [ARC-TEC](arc-tec_x-road_technologies.md).

19. <a id="Ref_TERMS" class="anchor"></a>\[TA-TERMS\] X-Road Terms and Abbreviations. Document ID: [TA-TERMS](../terms_x-road_docs.md).

20. <a id="Ref_PR-REST" class="anchor"></a>\[PR-REST\] X-Road Message Protocol for REST. Document ID: [PR-REST](../Protocols/pr-rest_x-road_message_protocol_for_rest.md).
    
21. <a id="Ref_IG-SS" class="anchor"></a>\[IG-SS\] Security Server Installation Guide for Ubuntu (X-Road 8). Document ID: [IG-SS-8](../Manuals/ig-ss_x-road_v8_security_server_installation_guide.md).

22. <a id="Ref_IG-SS-RHEL" class="anchor"></a>\[IG-SS-RHEL\] Security Server Installation Guide for RHEL (X-Road 8). Document ID: [IG-SS-RHEL-8](../Manuals/ig-ss_x-road_v8_security_server_installation_guide_for_rhel.md).

23. <a id="Ref_IG-XLB" class="anchor"></a>\[IG-XLB\] X-Road: External Load Balancer Installation Guide. Document ID: [IG-XLB](../Manuals/LoadBalancing/ig-xlb_x-road_external_load_balancer_installation_guide.md).

24. <a id="Ref_UG-OPMONSYSPAR" class="anchor"></a>\[UG-OPMONSYSPAR\] X-Road: Operational Monitoring System Parameters. Document ID: [UG-OPMONSYSPAR](../OperationalMonitoring/Manuals/ug-opmonsyspar_x-road_operational_monitoring_system_parameters_Y-1099-1.md).

25. <a id="Ref_OPENAPI" class="anchor"></a>\[OPENAPI\] OpenAPI Specification 3.0.0. 26th July 2017.

26. <a id="Ref_REST_UI-API" class="anchor"></a>\[REST_UI-API\] X-Road Connector Admin API OpenAPI Specification, <https://github.com/nordic-institute/X-Road/blob/develop/src/security-server/openapi-model/src/main/resources/META-INF/openapi-definition.yaml>.

27. <a id="Ref_ACME" class="anchor"></a>\[ACME\] RFC8555: Automatic Certificate Management Environment (ACME), <https://datatracker.ietf.org/doc/html/rfc8555>

28. <a id="Ref_DSP" class="anchor"></a>\[DSP\] Eclipse Dataspace Protocol, <https://eclipse-dataspace-protocol-base.github.io/DataspaceProtocol/>

29. <a id="Ref_DCP" class="anchor"></a>\[DCP\] Eclipse Decentralized Claims Protocol, <https://eclipse-dataspace-dcp.github.io/decentralized-claims-protocol/>

30. <a id="Ref_DID-WEB" class="anchor"></a>\[DID-WEB\] did:web Method Specification. W3C Credentials Community Group, <https://w3c-ccg.github.io/did-method-web/>.

31. <a id="Ref_OPENBAO-API" class="anchor"></a>\[OPENBAO-API\] OpenBao documentation: HTTP API.

32. <a id="Ref_ARC-TM" class="anchor"></a>\[ARC-TM\] X-Road Threat Model. Document ID: [ARC-TM](arc-tm_x-road_threat_model.md).

33. <a id="Ref_UG-SS-SIDECAR" class="anchor"></a>\[UG-SS-SIDECAR\] Security Server Sidecar User Guide. Document ID: [UG-SS-SIDECAR](../Sidecar/security_server_sidecar_user_guide.md).

## 2 Component View

[Figure 1](#Ref_Security_server_component_diagram) shows the main components and interfaces of the X-Road Connector. The components and the interfaces are described in detail in the following sections. The `xroad-securityserver` meta-package includes the auxiliary service, the message log archiver, the DS Control Plane and the DS Identity Hub.


<a id="Ref_Security_server_component_diagram" class="anchor"></a>
![](img/arc-ss_security_server_component_diagram.svg?6)

Figure 1. Connector component diagram

Technologies used in the Connector can be found here: \[[ARC-TEC](#Ref_ARC-TEC)\]

### 2.1 Proxy

The proxy is responsible for mediating messages between service clients and service providers. The messages are transmitted over the public Internet and the proxy ensures that the communication is secured using digital signatures and encryption.

The component is a standalone Java daemon application. The message log, the metadata services, the operational monitoring services and the environmental monitoring service are built into the proxy. They are not separate packages or processes. Configuration keys switch them on or off.

The proxy also carries the data of the data flows that the DS Control Plane starts with the Dataspace Protocol (DSP, see \[[DSP](#Ref_DSP)\]). The proxy offers the DSP data plane interface for this (see section 2.17).


### 2.2 Message Log

Records all regular messages passing through the Connector into the database. The messages are stored together with their signatures and signatures are timestamped. The purpose of the message log is to provide means to prove the reception of a request/response message to a third party.

The message log archiver (`xroad-message-log-archiver`) periodically archives log records from the database as signed documents on the disk and removes archived log records from the database. See section 2.16 for how the archiver runs. By default, all the signed documents on the disk are grouped together, but grouping them by Participant or subsystem is also supported.

Both the records in the messagelog database and the message archives can be optionally encrypted (opt-in). The encryption keys are stored in the secret store.

Provides a service that allows the retrieval of signed documents (from database) containing the stored information.

The component is built into the proxy. It is on by default. The configuration key `xroad.proxy.message-log.enabled` switches it on or off.


### 2.3 Metadata Services

Provides methods that can be used by X-Road participants to discover what services are available from the Connector.

The component is built into the proxy. It is on by default. The configuration key `xroad.proxy.addon.meta-services.enabled` switches it on or off.


### 2.4 Operational Monitoring Services

Provides methods that can be used by X-Road participants to get operational monitoring information of the Connector.
It requests the data from the opmonitor service over gRPC and mediates the SOAP XML response to the caller.

The component is built into the proxy. The configuration key `xroad.proxy.addon.op-monitor.enabled` switches it on or off. It is off by default. The country profiles of the Connector switch it on.


### 2.5 Opmonitor

Opmonitor component collects operational monitoring information such as which services have been called, how many times, what was the size of the response, etc. 
The monitoring data is stored and queried over gRPC. The Connector publishes it to external monitoring systems via SOAP XML.

The component is a separate daemon process. It is optional. The `xroad-securityserver` meta-package does not include it, and the country meta-packages add it. The daemon can run on another host than the Connector (see \[[IG-SS](#Ref_IG-SS)\]).

### 2.6 Signer

The signer component is responsible for managing keys and certificates used for signing messages. The signer is called from the proxy component when signing messages or verifying their validity. The user interface also calls the signer when generating authentication and signing keys or certificate requests.

The signer stores the tokens, keys, certificates and certificate requests in the database. Keys on a hardware security module (HSM) stay on the device. The token PINs are stored in the secret store.

The component is a standalone Java daemon application.


### 2.7 Database

The Connector configuration is held in a PostgreSQL\[[1](#Ref_1)\] database. For a detailed description of the Connector configuration refer to \[[DM-SS](#Ref_DM-SS)\]. The configuration can be modified through the Connector user interface.

The serverconf database also holds the data of the signer (tokens, keys, certificates and certificate requests), the configuration properties and, by default, the configuration anchor. The DS Control Plane reads the serverconf database to build the assets, the contract definitions and the policy definitions of the Dataspace Protocol from the services and access rights of the Connector. The message log, the operational monitoring data, the DS Control Plane, the DS Identity Hub and the secret store each use a separate database.


<a id="Ref_1" class="anchor"></a>
\[1\] See <http://www.postgresql.org/> for details.


### 2.8 User Interface Frontend

The Connector user interface allows a user to manage the Connector configuration. 

The user interface is a single page web application that makes requests to the management REST API to read and modify configuration.

The user interface fetches it's resources (images, stylesheets, javascript files) from the web application which
hosts the management REST API.

### 2.9 Management REST API

The management REST API offers endpoints that can be used to read and modify the Connector configuration.
These endpoints are used by the user interface frontend, and can be used by standalone API clients.
The management REST API is packaged in an executable Spring Boot\[[2](#Ref_2)\] *jar* archive.
This Spring Boot application starts an embedded Tomcat\[[3](#Ref_3)\] servlet engine, which also serves the resources for the user interface frontend.
Embedded Tomcat listens on port 4000 by default (see \[[IG-SS](#Ref_IG-SS)\]).
When the ACME challenge port is enabled, the application also listens to incoming \[[ACME](#Ref_ACME)\] challenge requests from the ACME server on port 80 by default. The challenge port is off by default (configuration keys `xroad.proxy-ui-api.acme-challenge-port-enabled` and `xroad.proxy-ui-api.acme-challenge-port`).

Management REST API endpoints are documented using an OpenAPI 3 definition: \[[REST_UI-API](#Ref_REST_UI-API)\].
For more information on OpenAPI 3, see \[[OPENAPI](#Ref_OPENAPI)\].


Certain API operations attempt to modify the X-Road global configuration and require management requests to be sent to the X-Road Registry. These requests need to be approved by the Registry administrator before they are reflected in the global configuration.

Some operations might also trigger sending an e-mail notification to the mail server which must be configured beforehand in the configuration property `xroad.mail-notification` in the database (e.g. host, port, username etc.).

User action events that change the system state or configuration are logged into the audit log. The actions are logged regardless of whether the outcome was a success or a failure. The complete list of the audit log events is described in \[[SPEC-AL](#Ref_SPEC-AL)\].

<a id="Ref_2" class="anchor"></a>
\[2\] See <https://spring.io/projects/spring-boot> for details.

<a id="Ref_3" class="anchor"></a>
\[3\] See <http://tomcat.apache.org/> for details.


### 2.10 Configuration Client

The configuration client is responsible for downloading remote global configuration files. The source location of the global configuration is taken from the configuration anchor that was uploaded from the Connector user interface. The anchor is stored in the database by default.

The component is a standalone Java daemon application.


### 2.11 Secret Store

The secret store (OpenBao) stores the secrets of the Connector. It replaces the password store of earlier X-Road versions, which kept the security token PINs in a shared memory segment. The secret store keeps the token PINs, the message log encryption keys, the TLS keys and certificates of the internal interface, the admin interface and the Dataspace, the ACME account keys, the agreement token signing keys, and the keys that the internal gRPC connections use.

The secret store is a separate daemon process. It keeps its data in a PostgreSQL database. The package `xroad-secret-store-local` installs and initializes a local secret store, and the package `xroad-secret-store-remote` replaces it when the secret store is on another host.


### 2.12 SSCD

The SSCD (Secure Signature Creation Device) is an optional hardware component that provides secure cryptographic signature creation capability to the signer.

The SSCD needs to be a PKCS \#11 (see \[[PKCS11](#Ref_PKCS11)\]) compliant hardware device that can be optionally used by the Connector for signing messages that it exchanges. The use of the interface requires that a PKCS \#11 compliant device driver is installed and configured in the Connector system.


### 2.13 Environmental Monitoring Service

Provides methods that can be used by X-Road participants to get environmental data of the Connector. It requests the data from the local monitoring service via gRPC interface and translates it to a SOAP XML response.

The component is built into the proxy. It is on by default. The configuration key `xroad.proxy.addon.proxy-monitor.enabled` switches it on or off.

### 2.14 Monitor

Monitor component collects environmental monitoring information such as running processes, available disk space, installed packages etc. The monitoring data is published via gRPC.

The component is a separate daemon process.

### 2.15 Auxiliary Service

The auxiliary service (`xroad-auxiliary-service`) does the housekeeping jobs of the Connector. It creates, restores, lists, uploads, downloads and deletes configuration backups, it generates the GnuPG key of the backups, and it starts the message log archiver on a schedule. The user interface backend calls it over gRPC.

The component is a separate daemon process.

### 2.16 Message Log Archiver

The message log archiver (`xroad-message-log-archiver`) archives and cleans the message log records. See section 2.2.

The component is a command-line tool, not a daemon. It has its own package. The auxiliary service starts it (see section 2.15).

### 2.17 DS Control Plane

The DS Control Plane (`xroad-ds-control-plane`) talks to other Connectors. It sends and receives the DSP messages, negotiates contracts and starts the data flows. It starts each data flow by calling the DSP data plane interface of the proxy, which carries the data (see section 2.1).

The component is a separate daemon process. It has its own database. The user interface backend provisions it over gRPC.

### 2.18 DS Identity Hub

The DS Identity Hub (`xroad-ds-identity-hub`) holds the identities of the Connector in the Dataspace. It keeps one participant context for each Participant that the Connector serves and one system context for the Connector itself. It publishes the documents of the Decentralized Identifiers (DID) of these identities, issues the access tokens through its Security Token Service (STS), and stores and presents the verifiable credentials through its Credentials API. It gets the credentials from the Issuer Service of the Registry.

The component is a separate daemon process. It has its own database. The user interface backend provisions it over gRPC.

## 3 Process View

<a id="Ref_Security_Server_process_diagram" class="anchor"></a>
![](img/arc-ss_security_server_process_diagram.svg?2)

Figure 2. Connector process diagram

The gRPC interfaces F, H, P, L, K, V, Y and AA use mutual TLS. The ports of the internal interfaces are configuration keys. The port tables of \[[IG-SS](#Ref_IG-SS)\] list their defaults.

### 3.1 xroad-proxy-ui-api

#### 3.1.1 Role and responsibilities

Xroad-proxy-ui-api provides the Connector user interface. It also provides the REST API that can be used for management operations. In addition, it provides the \[[ACME](#Ref_ACME)\] interface for receiving incoming ACME challenge requests from the ACME server.

#### 3.1.2 Encapsulated data

Xroad-proxy-ui-api reads and modifies Connector configuration using postgresql database serverconf. The configuration properties and, by default, the configuration anchor are also stored in this database.
The database model is specified in \[[DM-SS](#Ref_DM-SS)\].

Xroad-proxy-ui-api reads global configuration from the file system by default.

Data related to token keys, certificates and CSRs is accessed through xroad-signer.

Configuration backups are created and restored through xroad-auxiliary-service. The TLS keys and certificates of the internal, admin and Dataspace interfaces are kept in the secret store.

#### 3.1.3 Messaging

Xroad-proxy-ui-api accepts https traffic to interface A in \[[Figure 2](#Ref_Security_Server_process_diagram)\].
Interface A handles both requests to serve content for the UI and requests for REST API calls.
Interface A must not be accessible from the internet. Only the internal network may reach it (see \[[IG-SS](#Ref_IG-SS)\]).

Xroad-proxy-ui-api accepts http traffic to interface E in \[[Figure 2](#Ref_Security_Server_process_diagram)\].
Interface E handles incoming ACME challenge requests from the Certification Authority's ACME server (see \[[ACME](#Ref_ACME)\]).
Interface E is off by default. It is open only when the ACME challenge port is enabled. When it is open, it is directly exposed to outside world.

Xroad-proxy-ui-api communicates with Certification Authority's ACME interface R (see \[[ACME](#Ref_ACME)\]).

Xroad-proxy-ui-api communicates with a mail server interface Q when sending notifications about ACME automatic certificate renewal process. The connection can use either STARTTLS or SSL/TLS protocol for added security.

Xroad-proxy-ui-api communicates with Registry's management services interface M (see \[[PR-MSERV](#Ref_PR-MSERV)\]).

Global configuration is downloaded from Registry (or Registry Proxy in some cases) utilizing xroad-confclient and stored on disk.

Xroad-proxy-ui-api communicates with xroad-confclient over the gRPC interface H in \[[Figure 2](#Ref_Security_Server_process_diagram)\] in three different scenarios:
- When configuration anchor is uploaded to Connector, it sends the anchor to the anchor service of xroad-confclient, which verifies and stores it. After it stores the anchor, the anchor service starts the download of global conf.
- To get the status of global configuration fetching for diagnostics, it accesses the admin service of xroad-confclient.
- Xroad-proxy-ui-api also reads the global configuration files on disk directly.

Xroad-proxy-ui-api communicates with xroad-signer interface F to manage token, key, and certificate information.
The signer API is a protobuf service. Its definition is internal to the Connector.

Xroad-proxy-ui-api communicates with xroad-proxy interface P to query diagnostics, to manage the internal TLS key and certificate and to manage the agreement token signing keys, with xroad-monitor interface L to query environmental monitoring data, and with xroad-opmonitor interface K to query operational monitoring data.

Xroad-proxy-ui-api communicates with xroad-auxiliary-service interface V to manage configuration backups.

Xroad-proxy-ui-api reads and writes the TLS key and certificate of the admin interface in the secret store through interface W, under the path `tls/admin-service`. It manages the TLS key and certificate of the internal interface through interface P of xroad-proxy. Xroad-proxy keeps them in the secret store under the path `tls/internal`.

Xroad-proxy-ui-api also manages the Dataspace TLS certificate. It creates a certificate signing request, accepts an uploaded certificate, or orders the certificate over ACME. It stores the key and the certificate in the secret store through interface W, under the path `tls/ds-https`. The DS Control Plane and the DS Identity Hub serve HTTPS with this certificate.

Xroad-proxy-ui-api also uses gRPC to provision the DS Control Plane (interface Y) and the DS Identity Hub (interface AA).

Finally Xroad-proxy-ui-api reads/writes data to postgresql interface D.

#### 3.1.4 Input/output ports

Xroad-proxy-ui-api has listening ports for incoming https traffic (interface A) and, when ACME challenges are enabled, for incoming http traffic (interface E). The Connector ports are described in \[[IG-SS](#Ref_IG-SS)\] and \[[IG-SS-RHEL](#Ref_IG-SS-RHEL)\].

Xroad-proxy-ui-api uses the ports of these interfaces:
- xroad-confclient gRPC port (interface H);
- xroad-signer gRPC port (interface F);
- xroad-proxy gRPC port (interface P);
- xroad-monitor gRPC port (interface L);
- xroad-opmonitor gRPC port (interface K);
- xroad-auxiliary-service gRPC port (interface V);
- the secret store port (interface W).

Xroad-proxy-ui-api accesses postgresql using the port specified in /etc/xroad/db.properties.

Xroad-proxy-ui-api accesses Certification Authority's ACME interface R (see \[[ACME](#Ref_ACME)\]) to manage authentication and signing certificates. The output port is defined on the Registry and distributed to the Connectors using global configuration.

Xroad-proxy-ui-api accesses mail server interface Q when sending notifications about ACME automatic certificate renewal process. The output port is set in the mail server settings, which are stored in the configuration property `xroad.mail-notification` in the database.

#### 3.1.5 Persistent data

Xroad-proxy-ui-api has no data store of its own. The Connector configuration, the configuration properties and, by default, the configuration anchor are persisted in the postgresql database serverconf. The TLS keys and certificates of the internal, admin and Dataspace interfaces are persisted in the secret store. Configuration backups are persisted by xroad-auxiliary-service.

Data related to token keys, certificates and CSRs is persisted by xroad-signer.

### 3.2 xroad-signer

#### 3.2.1 Role and responsibilities

Xroad-signer is responsible for managing tokens, keys and certificates.

#### 3.2.2 Encapsulated data

Xroad-signer encapsulates the tokens, keys, certificates and certificate requests of the Connector. They are stored in the database. No other process reads them directly: the other processes access them through xroad-signer.

Xroad-signer encapsulates the token PINs. They are stored in the secret store.

#### 3.2.3 Messaging

Xroad-signer fetches information from Certification Authority's OCSP responder using interface U.

Xroad-signer offers the gRPC interface F in \[[Figure 2](#Ref_Security_Server_process_diagram)\] for signing requests and for commanding xroad-signer. It is used by xroad-proxy, xroad-proxy-ui-api, xroad-monitor and xroad-ds-identity-hub. The signer API is a protobuf service.

Xroad-signer reads and writes the token PINs in the secret store through interface W, and the tokens, keys and certificates in the postgresql database through interface D.

#### 3.2.4 Input/output ports

Xroad-signer has one input port, for interface F. The default port is 5560 and it listens on the loopback interface.

Xroad-signer has output port for accessing OCSP responder. The port number is configured in Registry and xroad-signer reads it from the global configuration.

#### 3.2.5 Persistent data

Xroad-signer persists the tokens, keys, certificates and certificate requests in the serverconf database. There is no key configuration file. The private keys of a hardware security module (HSM) stay on the device.

Xroad-signer persists the PIN of a token in the secret store when the token is logged in with a PIN, and it clears the PIN when the token is logged out. When token PIN auto-login is on, xroad-signer uses the stored PINs to log in the tokens at startup. The auto-login is off by default. It can be switched on when the Connector is initialized.

### 3.3 xroad-confclient

#### 3.3.1 Role and responsibilities

Xroad-confclient is responsible for fetching global configuration from a configuration source. Configuration source can be Registry or Registry Proxy.

#### 3.3.2 Encapsulated data

Xroad-confclient downloads the global configuration and stores it to local disk. Other processes, such as xroad-proxy and xroad-proxy-ui-api, access the files on the disk directly by default.

Xroad-confclient also encapsulates the configuration anchor. It is stored in the database by default.

#### 3.3.3 Messaging

Xroad-confclient downloads global configuration from a configuration source, namely Registry or Registry Proxy, through interface G in \[[Figure 2](#Ref_Security_Server_process_diagram)\]. The protocol used in downloading configuration is specified in \[[PR-GCONF](#Ref_PR-GCONF)\]. Xroad-confclient tries the HTTPS locations of a configuration source before the HTTP locations.

Xroad-confclient offers the gRPC interface H for commands and queries. The interface has an admin service, an anchor service and a global configuration service. It is used by xroad-proxy-ui-api to upload the configuration anchor, to start the download of global configuration and to fetch diagnostics information. It is also used by xroad-proxy.

Xroad-confclient takes the TLS credentials of its gRPC interface from the secret store through interface W. It reads and writes the configuration anchor in the postgresql database through interface D.

#### 3.3.4 Input/output ports

Xroad-confclient has single input port for interface H. The default port is 5665 and it listens on the loopback interface.

#### 3.3.5 Persistent data

Xroad-confclient downloads and persists global configuration on disk.

Xroad-confclient persists the configuration anchor in the serverconf database. The configuration key `xroad.configuration-client.configuration-anchor-storage` can change the storage to a file.

### 3.4 xroad-proxy

#### 3.4.1 Role and responsibilities

Xroad-proxy is the most significant process on the Connector. It is responsible for transmitting messages.

Also, xroad-proxy process handles message logging and timestamping. The message log, the metadata services, the operational monitoring services and the environmental monitoring service are built into this process. Instead, message log archiving and cleaning of the message logs is handled by the message log archiver (`xroad-message-log-archiver`), which xroad-auxiliary-service starts (see section 3.8).

#### 3.4.2 Encapsulated data

Xroad-proxy configuration is stored in postgresql database.

The message log records are stored in the postgresql database messagelog. The encryption keys of the message log are stored in the secret store.

#### 3.4.3 Messaging

Xroad-proxy accepts messages from local trusted network through interface C in \[[Figure 2](#Ref_Security_Server_process_diagram)\].

Xroad-proxy accepts messages from untrusted network through interface S. Related to this interface there is another interface O that allows downloading of OCSP responses from Connector.

Additionally xroad-proxy offers the gRPC interface P for admin commands and queries. It is used by xroad-proxy-ui-api to query diagnostics (timestamping status, add-on status, message log encryption status and memory status), to manage the internal TLS key and certificate, to clear the configuration cache and to rotate and query the agreement token signing key, and by xroad-monitor.

Xroad-proxy offers the HTTP maintenance interface J. J listens on the loopback interface only, so an operator on the Security Server calls it, for example before an upgrade. It has only the `/maintenance` endpoint. The parameter `targetState=true` sets the readiness state of the health check to 503 on `/q/health` and `/q/health/ready`, so a load balancer that uses the readiness check stops sending traffic. The parameter `targetState=false` sets it back. The liveness check `/q/health/live` and the message traffic are not affected. The endpoint has no effect unless `xroad.proxy.health-check-enabled` is true. This key is off by default on native packages and on in containers and the Sidecar.

Xroad-proxy offers the DSP data plane interface N. The DS Control Plane calls it to start the data flows.

Xroad-proxy calls xroad-signer interface F, xroad-confclient interface H, xroad-monitor interface L, xroad-opmonitor interface K and xroad-ds-control-plane interface Y. It requests time-stamps from the timestamp authority through interface T (see \[[TSP](#Ref_TSP)\]). It uses the secret store (interface W) and the postgresql databases (interface D).

#### 3.4.4 Input/output ports

Xroad-proxy has input ports for message exchange from internal and external network (C and S) and one input port meant for uploading OCSP responses (O). The Connector ports are described in \[[IG-SS](#Ref_IG-SS)\] and \[[IG-SS-RHEL](#Ref_IG-SS-RHEL)\].

Additionally there is an input port for the gRPC admin queries and commands (P) and an input port for the HTTP maintenance interface (J). The default ports are 5567 for P and 5566 for J, and both listen on the loopback interface.

The DSP data plane input port (N) has the default 5590 and is called by the DS Control Plane.

The output port for the timestamp authority (T) is part of its address, which the Registry distributes in the global configuration.

The proxy also has an optional health check port for monitoring systems. It is off by default on native packages. The default port is 5588 when it is enabled.

#### 3.4.5 Persistent data

Xroad-proxy uses postgresql for persistent data storage. The database model is specified in \[[DM-SS](#Ref_DM-SS)\].

### 3.5 postgresql

#### 3.5.1 Role and responsibilities

Postgresql is the primary persistent data storage used by Connector.

#### 3.5.2 Encapsulated data

Postgresql stores databases, tables, and triggers.

#### 3.5.3 Messaging

Postgresql is used by xroad-proxy-ui-api, xroad-proxy, xroad-signer, xroad-confclient, xroad-monitor, xroad-auxiliary-service, xroad-message-log-archiver, xroad-opmonitor, xroad-ds-control-plane, xroad-ds-identity-hub and the secret store for persistent data storage through interface D. The databases are serverconf, messagelog, op-monitor, ds-control-plane, ds-identity-hub and openbao. The default database users are listed in the annexes of \[[IG-SS](#Ref_IG-SS)\].

#### 3.5.4 Input/output ports

Postgresql has single input port for querying and storing data. The Connector installation uses the default port of PostgreSQL, but it is possible to customize.

The package `xroad-database-local` installs and initializes a local PostgreSQL server. The package `xroad-database-remote` replaces it when the database server is on another host.

#### 3.5.5 Persistent data

Postgresql persists databases, tables, and triggers based on the needs of its clients.

### 3.6 xroad-monitor

#### 3.6.1 Role and responsibilities

Xroad-monitor is responsible for environmental monitoring of Connector. It gathers statistics about different things like running processes, memory usage, certificate statuses etc. using its sensors.

#### 3.6.2 Encapsulated data

The sensor data is stored in memory of the xroad-monitor process.

#### 3.6.3 Messaging

Xroad-monitor offers the gRPC interface L in \[[Figure 2](#Ref_Security_Server_process_diagram)\]. Its sensor data is queried by xroad-proxy and xroad-proxy-ui-api.

Xroad-monitor calls xroad-proxy interface P and xroad-signer interface F to gather information. It also reads the serverconf database through interface D. It takes the TLS credentials of its gRPC interface from the secret store through interface W.

#### 3.6.4 Input/output ports

The input port for querying sensor data (L) is a gRPC port. The default port is 2552 and it listens on the loopback interface.

#### 3.6.5 Persistent data

Xroad-monitor doesn't persist the sensor data, but rather stores it in the process memory only.

### 3.7 xroad-opmonitor

#### 3.7.1 Role and responsibilities

Xroad-opmonitor is responsible for operational monitoring of Connector. Operational monitoring means gathering statistics about service calls, successes and failures etc. The process is optional. See section 2.5.

#### 3.7.2 Encapsulated data

Xroad-opmonitor stores the operational data in postgresql database. There is also a buffer for this data in xroad-proxy process.

#### 3.7.3 Messaging

Xroad-opmonitor communicates with xroad-proxy through the operational monitoring query and store interface K in \[[Figure 2](#Ref_Security_Server_process_diagram)\]. Both operations are served by one gRPC service. The query operation carries the messages of the operational monitoring protocol described in \[[PR-OPMON](#Ref_PR-OPMON)\]. Xroad-proxy-ui-api also uses interface K to read operational monitoring data. Xroad-opmonitor takes the TLS credentials of its gRPC interface from the secret store through interface W.

#### 3.7.4 Input/output ports

The gRPC input port of xroad-opmonitor for query and store operational monitoring data is 2081 by default. The listening address and the port are specified in \[[UG-OPMONSYSPAR](#Ref_UG-OPMONSYSPAR)\].

#### 3.7.5 Persistent data

Xroad-opmonitor persists data to postgresql database.

### 3.8 xroad-message-log-archiver

#### 3.8.1 Role and responsibilities

Xroad-message-log-archiver handles message log archiving and cleaning of the message logs from the messagelog database. Instead, message logging and timestamping is handled by the xroad-proxy process.

The archiver is a command-line tool, not a daemon. Xroad-auxiliary-service starts it (see section 3.9.3).

#### 3.8.2 Encapsulated data

Xroad-message-log-archiver operates on the shared data in the postgresql messagelog database, through interface D. When the message log encryption is on, it reads the encryption keys from the secret store through interface W.

#### 3.8.3 Persistent data

Xroad-message-log-archiver persists the archive files on the disk and removes the archived records from the postgresql messagelog database.

### 3.9 xroad-auxiliary-service

#### 3.9.1 Role and responsibilities

Xroad-auxiliary-service does the housekeeping jobs of the Connector. It creates, restores, lists, uploads, downloads and deletes configuration backups, it generates the GnuPG key of the backups, and it starts the message log archiver (xroad-message-log-archiver) on a schedule.

#### 3.9.2 Encapsulated data

Xroad-auxiliary-service encapsulates the configuration backup files and the backup and restore scripts. The backup files are in the directory `/var/lib/xroad/backup` by default. The GnuPG keys are in the directory `/etc/xroad/gpghome`. Xroad-auxiliary-service always signs the backups with them. The backup encryption is optional and off by default.

#### 3.9.3 Messaging

Xroad-auxiliary-service offers the gRPC interface V in \[[Figure 2](#Ref_Security_Server_process_diagram)\] for backup commands. It is used by xroad-proxy-ui-api. The service definition is the proto file [backup_service.proto](../../src/service/auxiliary-service/auxiliary-service-rpc-client/src/main/proto/backup_service.proto).

Xroad-auxiliary-service starts the command `/usr/share/xroad/bin/xroad-message-log-archiver` with the `archive` and `cleanup` commands. The schedules are the configuration keys `xroad.auxiliary-service.message-log.archive-cron` and `xroad.auxiliary-service.message-log.clean-cron`. Their defaults are every 6 hours and every 12 hours. An archival job is off when its schedule is off or when the message log is switched off (`xroad.proxy.message-log.enabled`). Xroad-auxiliary-service also runs both commands when it shuts down.

The automatic backup schedule is the configuration key `xroad.auxiliary-service.backup.autobackup-cron-expression`. The default is every day at 03:15.

Xroad-auxiliary-service takes the TLS certificate of its gRPC interface from the secret store through interface W. It uses the postgresql databases through interface D.

#### 3.9.4 Input/output ports

Xroad-auxiliary-service has one input port, for interface V. The default port is 5666. On native packages and in the Sidecar it listens on the loopback interface. The port and the listen address are configuration keys (`xroad.auxiliary-service.rpc.port` and `xroad.auxiliary-service.rpc.listen-address`).

#### 3.9.5 Persistent data

Xroad-auxiliary-service persists the configuration backups on the disk. It has no database of its own.

### 3.10 secret store (OpenBao)

#### 3.10.1 Role and responsibilities

The secret store is the OpenBao server of the Connector. It stores the secrets of the Connector, as described in section 2.11.

#### 3.10.2 Encapsulated data

The secret store encapsulates the token PINs of xroad-signer, the message log encryption keys, the TLS keys and certificates of the internal, admin and Dataspace interfaces, the ACME account keys, the agreement token signing keys and the keys of the internal gRPC connections.

#### 3.10.3 Messaging

The secret store offers its HTTPS API as interface W in \[[Figure 2](#Ref_Security_Server_process_diagram)\]. The API is the HTTP API of OpenBao (see \[[OPENBAO-API](#Ref_OPENBAO-API)\]). These Connector processes use it: xroad-proxy-ui-api, xroad-signer, xroad-confclient, xroad-proxy, xroad-opmonitor, xroad-monitor, xroad-auxiliary-service, xroad-message-log-archiver, xroad-ds-control-plane and xroad-ds-identity-hub.

When the secret store starts, a script unseals it. The secret store calls only its own PostgreSQL database, through interface D.

#### 3.10.4 Input/output ports

The secret store has one input port, for interface W. The default port is 8200. On native packages, it listens on the loopback interface with TLS. In the Sidecar, it listens on all network interfaces with TLS. The port is a configuration key of the OpenBao server.

The package `xroad-secret-store-local` runs the secret store on the same host. The package `xroad-secret-store-remote` replaces it when the secret store is on another host.

#### 3.10.5 Persistent data

The secret store persists its data in the postgresql database openbao.

### 3.11 xroad-ds-control-plane

#### 3.11.1 Role and responsibilities

Xroad-ds-control-plane talks to other Connectors. It sends and receives the DSP messages, negotiates contracts and starts the data flows. See section 2.17.

#### 3.11.2 Encapsulated data

Xroad-ds-control-plane encapsulates the contract negotiation records of the Connector in its own postgresql database ds-control-plane. It reads the services and the access rights of the Connector from the serverconf database and offers them as assets, contract definitions and policy definitions.

#### 3.11.3 Messaging

Xroad-ds-control-plane offers the DSP interface X in \[[Figure 2](#Ref_Security_Server_process_diagram)\] to other Connectors. The DSP is specified in \[[DSP](#Ref_DSP)\]. The interface is directly exposed to the outside world.

Xroad-ds-control-plane offers three gRPC services on interface Y. The provisioning service is used by xroad-proxy-ui-api. The asset access service and the agreement grant service are used by xroad-proxy. The service definitions are the proto files [control_plane_provisioning_service.proto](../../src/service/ds-control-plane/ds-xroad-provisioning-protocol/src/main/proto/control_plane_provisioning_service.proto), [asset_access_service.proto](../../src/service/ds-control-plane/ds-xroad-asset-access-protocol/src/main/proto/asset_access_service.proto) and [agreement_grant_service.proto](../../src/service/ds-control-plane/ds-xroad-agreement-grant-protocol/src/main/proto/agreement_grant_service.proto).

Xroad-ds-control-plane sends DSP messages to the DSP interface X of other Connectors. It starts the data flows by calling the DSP data plane interface N of xroad-proxy.

Xroad-ds-control-plane requests access tokens from the Security Token Service (interface B) of its own Connector. It calls the STS through the public hostname of the Connector, not through the loopback interface. The STS is described in section 3.12.

Xroad-ds-control-plane reads and writes secrets in the secret store through interface W, and reads and writes the postgresql databases through interface D.

All the HTTP interfaces of xroad-ds-control-plane use HTTPS, with the Dataspace TLS certificate that xroad-proxy-ui-api manages (see section 3.1.3). The process opens its HTTPS ports, such as the DSP port, only after the certificate is stored in the secret store.

#### 3.11.4 Input/output ports

Xroad-ds-control-plane has these input ports:
- the DSP port (interface X), default 8183, configuration key `xroad.dsp.dsp-port`;
- the gRPC port (interface Y), default 5461;
- the web API port, default 8181, and the data flow signalling port, default 8185.

The gRPC port and the data flow signalling port listen on all network interfaces by default, although only local components use them. Block them from the external network with a firewall (see \[[IG-SS](#Ref_IG-SS)\]).

The output ports are the DSP port of other Connectors (default 8183), the DSP data plane port of xroad-proxy (5590) and the STS port of the own Connector (7184). The Connector ports are described in \[[IG-SS](#Ref_IG-SS)\].

#### 3.11.5 Persistent data

Xroad-ds-control-plane persists its data in the postgresql database ds-control-plane.

### 3.12 xroad-ds-identity-hub

#### 3.12.1 Role and responsibilities

Xroad-ds-identity-hub holds the identities of the Connector in the Dataspace. It publishes their DID documents, runs the Security Token Service (STS) and the Credentials API, and gets the credentials of the Connector from the Issuer Service of the Registry. See section 2.18.

#### 3.12.2 Encapsulated data

Xroad-ds-identity-hub encapsulates the identity data of the Connector, such as the participant contexts and the credentials, in its own postgresql database ds-identity-hub. It uses xroad-signer for signing, and it keeps its secrets in the secret store.

#### 3.12.3 Messaging

Xroad-ds-identity-hub offers three HTTPS interfaces in \[[Figure 2](#Ref_Security_Server_process_diagram)\]:
- the DID interface Z, which other Connectors and the Registry use to get the DID documents (the did:web method);
- the Credentials API interface I, which other Connectors use to get the credentials of the Connector, and which the Registry uses to deliver issued credentials (see \[[DCP](#Ref_DCP)\]);
- the Security Token Service interface B, which xroad-ds-control-plane uses to get access tokens (see \[[DCP](#Ref_DCP)\]).

Interfaces Z and I are directly exposed to the outside world.

Xroad-ds-identity-hub offers the gRPC interface AA for provisioning. It is used by xroad-proxy-ui-api. The service definition is the proto file [identity_hub_provisioning_service.proto](../../src/service/ds-identity-hub/ds-identity-hub-provisioning-protocol/src/main/proto/identity_hub_provisioning_service.proto).

Xroad-ds-identity-hub calls the Issuer Service of the Registry to request its credentials. The Issuer Service has no interface letter in \[[Figure 2](#Ref_Security_Server_process_diagram)\].

Xroad-ds-identity-hub calls xroad-signer interface F. It reads and writes secrets in the secret store through interface W, and reads and writes the postgresql database through interface D.

All the HTTP interfaces of xroad-ds-identity-hub use HTTPS, with the Dataspace TLS certificate that xroad-proxy-ui-api manages (see section 3.1.3). The process opens its HTTPS ports, such as the DID port, only after the certificate is stored in the secret store.

#### 3.12.4 Input/output ports

Xroad-ds-identity-hub has these input ports:
- the DID port (interface Z), default 7183, configuration key `xroad.dsp.did-port`;
- the STS port (interface B), default 7184;
- the Credentials API port (interface I), default 7185;
- the gRPC port (interface AA), default 5460;
- the web API port, default 7181.

The gRPC port listens on all network interfaces by default, although only local components use it. Block it from the external network with a firewall (see \[[IG-SS](#Ref_IG-SS)\]).

The output port is the port of the Issuer Service of the Registry, which is 6185. The installation guide also lists the ports 6183 and 6187 (see \[[IG-SS](#Ref_IG-SS)\]).

#### 3.12.5 Persistent data

Xroad-ds-identity-hub persists its data in the postgresql database ds-identity-hub.


## 4 Interfaces

### 4.1 Management Services

The management services are called by Connectors to perform management tasks such as registering a Connector client, deleting an authentication certificate, or registering the system DID of the Connector or the DID of a Participant that it serves.

The management service interface is a synchronous RPC-style interface that is required by the Connector. The service is provided by Registries.

The interface is described in more detail in \[[ARC-G](#Ref_ARC-G)\], \[[PR-MSERV](#Ref_PR-MSERV)\].


### 4.2 Download Configuration

The Connector downloads the generated global configuration files from a configuration source.

The configuration download interface is a synchronous interface that is required by the Connector. It is provided by a configuration source such as a Registry or a Registry Proxy.

The interface is described in more detail in \[[ARC-G](#Ref_ARC-G)\], \[[PR-GCONF](#Ref_PR-GCONF)\].


### 4.3 Message Protocol

The X-Road Message Protocol is used by service client and service provider Information Systems for communicating with the X-Road Connector.

X-Road supports two message protocols: message protocol for SOAP and message protocol for REST. Both protocols are synchronous, and they're initiated by the client Information System or by the service provider's Connector.

The interface is described in more detail in \[[ARC-G](#Ref_ARC-G)\], \[[PR-MESS](#Ref_PR-MESS)\], \[[PR-REST](#Ref_PR-REST)\].


### 4.4 Message Transport Protocol

The X-Road Message Transport Protocol is used by Connector to exchange service requests and service responses.

The protocol is synchronous RPC style protocol that is initiated by the Connector of the service client.

A request can carry an agreement token in the header `x-road-agreement-token`. The provider's Connector then uses a valid token in place of the access rights check of the service, and it refuses the request when the token is not valid. A request without the header is checked against the access rights, unless a switch refuses such legacy calls. There are two switches: the configuration key `xroad.proxy.legacy-protocol-disabled` on the Connector, and the setting `legacyProtocolDisabled` that the Registry can set for the instance in global configuration version 7. When either switch is set, the provider's Connector refuses a request without the header. The token does not use a new port.

The interface is described in more detail in \[[ARC-G](#Ref_ARC-G)\], \[[PR-MESSTRANSP](#Ref_PR-MESSTRANSP)\].


### 4.5 Service Metadata Protocol

The X-Road Service Metadata Protocol can be used by the service client Information Systems to gather information about the Dataspace. In particular, the protocol can be used to find Participants, services offered by these Participants and the WSDL service descriptions.

The protocol is synchronous RPC style protocol that is initiated by the service client Information System.

The interface is described in more detail in \[[ARC-G](#Ref_ARC-G)\], \[[PR-META](#Ref_PR-META)\].


### 4.6 Downloading Signed Documents

The service for downloading signed documents can be used by the Information Systems to download signed containers from the Connector's message log. The containers can be transferred to third parties and verified offline. In addition, the service provides a convenience method for downloading global configuration that can be used to verify the signed containers.

The protocol is a synchronous RPC-style protocol that is initiated by the Information System.

The interface is described in more detail in \[[ARC-G](#Ref_ARC-G)\].


### 4.7 TSP

The Time-Stamp Protocol (see \[[TSP](#Ref_TSP)\]) is used by Connectors to ensure long-term proof value of the exchanged messages. The Connectors log all the messages and their signatures. These logs are periodically time-stamped to create long-term proof.

The Time-Stamp Protocol is a synchronous protocol provided by the timestamp authority.

The interface is described in more detail in \[[ARC-G](#Ref_ARC-G)\].


### 4.8 OCSP

The OCSP protocol (see \[[OCSP](#Ref_OCSP)\]) is used by the Connectors to query the validity information about the signing and authentication certificates.

The OCSP protocol is synchronous protocol provided by the OCSP responder belonging to a certification authority.

The interface is described in more detail in \[[ARC-G](#Ref_ARC-G)\].


### 4.9 Operational Monitoring Protocol

The X-Road Operational Monitoring Protocol can be used by the external monitoring systems to gather operational information of the Connector. The protocol is synchronous RPC style protocol that is initiated by the external monitoring system.

The protocol is described in more detail in \[[PR-OPMON](#Ref_PR-OPMON)\].


### 4.10 Store Operational Monitoring Data

The Connector uses this protocol to store operational monitoring data into the operational monitoring daemon. The protocol is synchronous RPC style protocol based on gRPC that is initiated by the Connector.

The interface is described in more detail in \[[ARC-OPMOND](#Ref_ARC-OPMOND)\].


### 4.11 Operational Monitoring Query

The Connector uses this protocol to mediate operational monitoring requests to the operational monitoring daemon. The protocol is synchronous RPC style protocol based on gRPC that is initiated by the Connector when it receives a request from the external monitoring system.

The interface is described in more detail in \[[ARC-OPMOND](#Ref_ARC-OPMOND)\].


### 4.12 Environmental Monitoring Protocol

The Environmental Monitoring Protocol can be used by the external monitoring systems to gather environmental monitoring information about the Connector.


### 4.13 Interface and Port Table

The table lists the interfaces of the Connector, except the web API ports and the data flow signalling port of the two DS processes (see sections 3.11.4 and 3.12.4). The letters are the interface letters of \[[Figure 2](#Ref_Security_Server_process_diagram)\]. The ports are the defaults, and the port tables of \[[IG-SS](#Ref_IG-SS)\] are the authoritative list. The *Entry point* column gives the identifier in the entry point register of \[[ARC-TM](#Ref_ARC-TM)\]. A dash in that column means that the register has no entry for the interface. A dash in the *Specification* column means that the interface has no specification document. The gRPC interfaces use mutual TLS.

| Letter | Interface | Provider | Port | Protocol | Entry point | Specification |
|--------|-----------|----------|------|----------|-------------|---------------|
| A | Admin user interface and management REST API | xroad-proxy-ui-api | 4000 | HTTPS | EP-05 | \[[REST_UI-API](#Ref_REST_UI-API)\] |
| E | ACME challenge, off by default | xroad-proxy-ui-api | 80 | HTTP | EP-03 | \[[ACME](#Ref_ACME)\] |
| C | Message Protocol access points | xroad-proxy | 8080, 8443 | HTTP, HTTPS | EP-04 | \[[PR-MESS](#Ref_PR-MESS)\], \[[PR-REST](#Ref_PR-REST)\] |
| S | X-Road data plane (message transport with the agreement token) | xroad-proxy | 5500 | HTTPS | EP-01 | \[[PR-MESSTRANSP](#Ref_PR-MESSTRANSP)\]; the agreement token is in [section 4.4](#44-message-transport-protocol) |
| O | OCSP response relay | xroad-proxy | 5577 | HTTP | EP-02 | \[[OCSP](#Ref_OCSP)\], \[[PR-MESSTRANSP](#Ref_PR-MESSTRANSP)\] section 2.2 |
| — | Health check, off by default on native packages | xroad-proxy | 5588 | HTTP | EP-06 | \[[IG-SS](#Ref_IG-SS)\] |
| J | Maintenance | xroad-proxy | 5566 | HTTP | — | — |
| P | Proxy admin and internal TLS | xroad-proxy | 5567 | gRPC | — | [admin_service.proto](../../src/service/proxy/proxy-rpc-client/src/main/proto/admin_service.proto), [internal_tls_service.proto](../../src/service/proxy/proxy-rpc-client/src/main/proto/internal_tls_service.proto) |
| N | DSP data plane | xroad-proxy | 5590 | HTTP | — | — |
| F | Signer | xroad-signer | 5560 | gRPC | EP-12 | [admin_service.proto](../../src/service/signer/signer-api/src/main/proto/admin_service.proto), [certificate_service.proto](../../src/service/signer/signer-api/src/main/proto/certificate_service.proto), [key_service.proto](../../src/service/signer/signer-api/src/main/proto/key_service.proto), [ocsp_service.proto](../../src/service/signer/signer-api/src/main/proto/ocsp_service.proto), [token_service.proto](../../src/service/signer/signer-api/src/main/proto/token_service.proto) |
| H | Configuration client | xroad-confclient | 5665 | gRPC | — | [admin_service.proto](../../src/service/configuration-client/configuration-client-model/src/main/proto/admin_service.proto), [anchor_service.proto](../../src/service/configuration-client/configuration-client-model/src/main/proto/anchor_service.proto), [globalconf_service.proto](../../src/service/configuration-client/configuration-client-model/src/main/proto/globalconf_service.proto) |
| K | Operational monitoring store and query | xroad-opmonitor | 2081 | gRPC | — | \[[ARC-OPMOND](#Ref_ARC-OPMOND)\], [opmonitor_service.proto](../../src/service/op-monitor/op-monitor-api/src/main/proto/opmonitor_service.proto) |
| L | Environmental monitoring | xroad-monitor | 2552 | gRPC | — | [monitor_service.proto](../../src/service/monitor/monitor-api/src/main/proto/monitor_service.proto) |
| V | Backup and restore | xroad-auxiliary-service | 5666 | gRPC | — | [backup_service.proto](../../src/service/auxiliary-service/auxiliary-service-rpc-client/src/main/proto/backup_service.proto) |
| W | Secret store API | OpenBao | 8200 | HTTPS | — | \[[OPENBAO-API](#Ref_OPENBAO-API)\] |
| D | Database | postgresql | 5432 | PostgreSQL | — | — |
| X | Dataspace Protocol (DSP) | xroad-ds-control-plane | 8183 | HTTPS | EP-16 | \[[DSP](#Ref_DSP)\] |
| Y | Control plane provisioning, asset access and agreement grants | xroad-ds-control-plane | 5461 | gRPC | — | [control_plane_provisioning_service.proto](../../src/service/ds-control-plane/ds-xroad-provisioning-protocol/src/main/proto/control_plane_provisioning_service.proto), [asset_access_service.proto](../../src/service/ds-control-plane/ds-xroad-asset-access-protocol/src/main/proto/asset_access_service.proto), [agreement_grant_service.proto](../../src/service/ds-control-plane/ds-xroad-agreement-grant-protocol/src/main/proto/agreement_grant_service.proto) |
| Z | DID | xroad-ds-identity-hub | 7183 | HTTPS | EP-13 | \[[DID-WEB](#Ref_DID-WEB)\] |
| B | Security Token Service | xroad-ds-identity-hub | 7184 | HTTPS | EP-14 | \[[DCP](#Ref_DCP)\] |
| I | Credentials API | xroad-ds-identity-hub | 7185 | HTTPS | EP-15 | \[[DCP](#Ref_DCP)\] |
| AA | Identity hub provisioning | xroad-ds-identity-hub | 5460 | gRPC | — | [identity_hub_provisioning_service.proto](../../src/service/ds-identity-hub/ds-identity-hub-provisioning-protocol/src/main/proto/identity_hub_provisioning_service.proto) |
| G | Global configuration download | Registry or Registry Proxy | 80, 443 | HTTP, HTTPS | EP-07, EP-11 | \[[PR-GCONF](#Ref_PR-GCONF)\] |
| M | Management services. The authentication certificate and system DID registrations use this port. The other management services use interface S | Registry | 4001 | HTTPS | EP-08 | \[[PR-MSERV](#Ref_PR-MSERV)\] |
| — | Issuer Service, credential requests (the guide also lists 6183 and 6187) | Registry | 6185 | HTTPS | EP-17, EP-18 | \[[DCP](#Ref_DCP)\] |
| T | Time-Stamp Protocol | Timestamp authority | 80, 443 | HTTP, HTTPS | — | \[[TSP](#Ref_TSP)\] |
| U | OCSP | Certification authority | 80, 443 | HTTP, HTTPS | — | \[[OCSP](#Ref_OCSP)\] |
| R | ACME | Certification authority | 80, 443 | HTTP, HTTPS | — | \[[ACME](#Ref_ACME)\] |
| Q | Mail notifications | Mail server | 587 | SMTP | — | — |

The table and the entry point register of \[[ARC-TM](#Ref_ARC-TM)\] agree on the interface, the port and the protocol of every entry that they share. They differ in two points:
- The register lists network entry points only.
- The health check has the entry EP-06 but no interface letter in \[[Figure 2](#Ref_Security_Server_process_diagram)\].


## 5 Deployment View


### 5.1 Simple Deployment

Sections 5.1 to 5.3 describe the native packages. Section 5.4 describes the Sidecar.

In scenarios where availability is not a critical concern (such as testing environments) a single Connector can be used. The authentication and signing keys are stored in the database or on a HSM device. [Figure 3](#Ref_Simple_security_server_deployment) shows the corresponding deployment diagram.

<a id="Ref_Simple_security_server_deployment" class="anchor"></a>
![](img/arc-ss_simple_security_server_deployment.svg?2)

Figure 3. Simple Connector deployment

Optionally, an SSCD can be connected with the Connector if message signatures are to be provided by a cryptographic hardware device.


### 5.2 Redundant Deployment

The availability of a service can be increased by offering it through more than one Connector. A service provider installs and registers several Connectors, connects its Information System to each of them, and configures the same service (the same service provider and service code) on all of them. Redundancy is then handled by the built-in internal load balancing of the service client's Connector. Without Dataspace negotiation, this is part of the X-Road message transport protocol: the service client's Connector chooses the first available Connector of the service provider. In the Dataspace, the DS Control Plane of the service client's Connector chooses the Connector of the service provider before the message is sent. It races TLS handshakes to the Connectors of the service provider and negotiates with the fastest one. If that Connector is not available, it negotiates with another one. No external load balancer is needed, and the service client's Information System is not affected: it sends requests to its own Connector as usual.

Each Connector in a redundant deployment is a separate Connector with its own identity, authentication and signing keys and certificates, and is registered separately. Each Connector also has its own Dataspace identity (DID) and credentials. The Connectors do not share negotiation state, so after a failover the client negotiates again with the other Connector, unless it already has an agreement with that Connector. The other Connector applies its own access rights. Services and access rights are not synchronized between the Connectors. The Connector administrators must keep the configuration consistent on all of them.

Internal load balancing provides high availability but not even load distribution. A service provider that needs scalability or control over load distribution can instead run a cluster of Connectors that share one identity behind an external load balancer (see section 5.3).


### 5.3 Clustered Deployment

A service provider that needs scalable performance in addition to high availability can cluster Connectors behind an external load balancer. The load balancer receives incoming requests and distributes them across the nodes of the cluster using its configured load balancing algorithm. The load balancer must support TCP-level load balancing with TLS passthrough, and HTTP health checks. \[[IG-XLB](#Ref_IG-XLB)\] describes the setup and its limitations.

All nodes in the cluster share the same identity, including the Dataspace identity, and the same authentication and signing keys and certificates. The cluster is registered only once. To other Connectors the cluster appears as a single Connector. The cluster uses a primary-secondary model with a statically configured primary node. All nodes use one shared remote PostgreSQL server (the serverconf, DS Control Plane and DS Identity Hub databases) and one shared remote secret store. Configuration changes, including services, access rights and keys, are made on the primary node and are shared between the nodes. Each node keeps its own message log.

Deployment on Kubernetes is not covered in this document yet.


### 5.4 Sidecar Deployment

The Sidecar (see \[[UG-SS-SIDECAR](#Ref_UG-SS-SIDECAR)\]) runs the Connector in one container, in which supervisord starts the processes. The container image has the packages of xroad-proxy, xroad-proxy-ui-api, xroad-database-remote, xroad-secret-store-remote, xroad-monitor, xroad-opmonitor, xroad-auxiliary-service, xroad-message-log-archiver, xroad-ds-control-plane and xroad-ds-identity-hub. It also has the secret store (OpenBao). The packages xroad-base, xroad-confclient and xroad-signer are dependencies of xroad-proxy. The X-Road processes of the image are the same as on native packages, with these differences:
- The archiver has no supervisord program of its own. Xroad-auxiliary-service starts it, as described in section 3.9.
- The image runs a PostgreSQL server and the secret store by default. The Connector can use an external database and an external secret store instead.
- The secret store is initialized when the container starts for the first time.
- Supervisord also starts cron and `xroad-secret-store-gate`. The gate unseals the embedded secret store and then starts the X-Road processes.
- The Sidecar switches the health check interface (port 5588) of xroad-proxy on. The Docker health check of the image uses it.
- The gRPC interfaces and their listen addresses are the same as on native packages. For example, the signer interface (F) listens on the loopback interface. The threat model entry EP-12, which says that it listens on all interfaces in a container, does not apply to the Sidecar.
- The secret store listens on all network interfaces (port 8200), not only on the loopback interface.
- The container needs persistent storage for the directories `/etc/xroad`, `/var/lib/xroad` and the database files. The configuration backups do not contain the secret store files in `/etc/xroad/secret-store/` or the secret store client token. They also do not contain the OpenBao database, because the image has the package `xroad-secret-store-remote`, which has no OpenBao dump script. The operator must back up the secret store separately (see the [automatic backups section of the Sidecar user guide](../Sidecar/security_server_sidecar_user_guide.md#28-automatic-backups)).
- Scripts in the directory `/etc/xroad/entrypoint.d/` run once, when the container starts for the first time.
- The container must also publish the DID, STS, Credentials API and DSP ports (defaults 7183, 7184, 7185 and 8183). See the [network section of the Sidecar user guide](../Sidecar/security_server_sidecar_user_guide.md#23-network).
