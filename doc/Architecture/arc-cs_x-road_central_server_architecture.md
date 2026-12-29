# X-Road: Registry Architecture
**Technical Specification**

Version: 2.13  
Doc. ID: ARC-CS


## Version history

| Date       | Version | Description                                                                                          | Author             |
|------------|---------|------------------------------------------------------------------------------------------------------|--------------------|
| 02.06.2015 | 0.1     | Initial version                                                                                      | Ilja Kromonov      |
| 02.07.2015 | 0.2     | Comments and editorial changes                                                                       | Margus Freudenthal |
| 03.07.2015 | 0.3     | Component diagram updated; configuration generation sequence and simple deployment diagrams added    | Ilja Kromonov      |
| 09.07.2015 | 0.4     | Minor fixes; Data model reference                                                                    | Ilja Kromonov      |
| 27.08.2015 | 0.5     | Section on high availability added                                                                   | Marju Ignatjeva    |
| 10.09.2015 | 0.6     | Format and captions of figures edited                                                                | Marju Ignatjeva    |
| 10.09.2015 | 0.7     | Technology matrix added; editorial changes                                                           | Ilja Kromonov      |
| 15.09.2015 | 0.8     | Audit log added                                                                                      | Kristo Heero       |
| 16.09.2015 | 0.9     | Incorporated feedback from Vitali                                                                    | Margus Freudenthal |
| 16.09.2015 | 1.0     | Editorial changes made                                                                               | Imbi Nõgisto       |
| 16.09.2015 | 1.1     | Postgres new number                                                                                  | Margus Freudenthal |
| 17.09.2015 | 2.0     | Editorial changes made                                                                               | Imbi Nõgisto       |
| 21.10.2015 | 2.1     | SSCD and password store related information added                                                    | Ilja Kromonov      |
| 24.02.2017 | 2.2     | Converted to Github flavoured Markdown, added license text, adjusted tables for better output in PDF | Toomas Mölder      |
| 19.01.2018 | 2.3     | Matrix of technologies moved to ARC-TEC-file and chapters reordered                                  | Antti Luoma        |
| 02.03.2018 | 2.4     | Moved terms and abbreviations into the terms document                                                | Tatu Repo          |
| 11.08.2021 | 2.5     | Update chapter 5.2 about high-availability setup                                                     | Ilkka Seppälä      |
| 23.09.2022 | 2.6     | Added new Registration Web Service                                                                   | Eneli Reimets      |
| 01.06.2023 | 2.7     | Update references                                                                                    | Petteri Kivimäki   |
| 20.06.2023 | 2.8     | Updated to reflect changes in version 7.3.0                                                          | Madis Loitmaa      |
| 21.03.2025 | 2.9     | Syntax and styling                                                                                   | Pauline Dimmek     |
| 14.12.2026 | 2.10    | Updated terminology: Connector, Registry, Registry Proxy, Participant and Dataspace                  | Egidijus Milierius |
| 15.12.2026 | 2.11    | Replaced the Password Store section with the Secret store section                                    | Ričardas Bučiūnas  |
| 16.12.2026 | 2.12    | Updated to reflect X-Road 8: components, process view, interfaces and figures                        | Justas Samuolis    |
| 29.12.2026 | 2.13    | Updated terminology: Connector, Registry, Registry Proxy, Participant and Dataspace                  | Egidijus Milierius |

## Table of Contents

<!-- toc -->

- [X-Road: Registry Architecture](#x-road-registry-architecture)
  - [Version history](#version-history)
  - [Table of Contents](#table-of-contents)
  - [License](#license)
  - [1 Introduction](#1-introduction)
    - [1.1 Overview](#11-overview)
    - [1.2 Terms and Abbreviations](#12-terms-and-abbreviations)
    - [1.3 References](#13-references)
  - [2 Component View](#2-component-view)
    - [2.1 Administration Service](#21-administration-service)
    - [2.2 Web Server](#22-web-server)
    - [2.3 Management Services](#23-management-services)
    - [2.4 Registration Service](#24-registration-service)
    - [2.5 Issuer Service](#25-issuer-service)
    - [2.6 Signer](#26-signer)
    - [2.7 Database](#27-database)
    - [2.8 User Interface Frontend](#28-user-interface-frontend)
    - [2.9 Secret store](#29-secret-store)
    - [2.10 SSCD](#210-sscd)
  - [3 Process View](#3-process-view)
  - [4 Interfaces](#4-interfaces)
    - [4.1 Management Services](#41-management-services)
      - [4.1.1 Participant Management Web Service](#411-participant-management-web-service)
      - [4.1.2 Registration Web Service](#412-registration-web-service)
    - [4.2 Download Configuration](#42-download-configuration)
    - [4.3 Administration Service REST API](#43-administration-service-rest-api)
    - [4.4 Issuer Service Public Endpoints](#44-issuer-service-public-endpoints)
  - [5 Configuration Creation Workflow](#5-configuration-creation-workflow)
  - [6 Deployment View](#6-deployment-view)
    - [6.1 Simple Deployment](#61-simple-deployment)
    - [6.2 Deployment in High Availability Setup](#62-deployment-in-high-availability-setup)

<!-- tocstop -->

## License

This document is licensed under the Creative Commons Attribution-ShareAlike 3.0 Unported License. To view a copy of this license, visit http://creativecommons.org/licenses/by-sa/3.0/

## 1 Introduction

This document describes the architecture of the X-Road Registry. For more information about X-Road and the role of the Registry see \[[ARC-G](#Ref_ARC-G)\].

This document presents an overview of the components of the Registry and the interfaces between these components. It is aimed at technical readers who want to acquire an overview of inner workings of the Registry.


### 1.1 Overview

The Registry manages the database of Participants and Connectors. In addition, the Registry contains the security policy of the Dataspace. The security policy consists of the following items:

-   list of trusted certification authorities,

-   list of trusted time-stamping authorities,

-   tunable parameters such as maximum allowed lifetime of an OCSP response.

The Registry also holds the Dataspace data that Connectors need to find and trust each other:

-   the DIDs of the Participants,

-   the system DID and the DSP base URL of each Connector,

-   the trusted issuers,

-   the Dataspace TLS certification authorities.

The Participant database, the security policy and the Dataspace data are made available to the Connectors. The Connectors download them over HTTP and HTTPS (see [Section 4.2](#42-download-configuration)). This distributed set of data forms the global configuration.

In addition to configuration distribution, the Registry provides interface for performing management tasks such as adding and removing Connector clients. These tasks are invoked by the Connectors. The management services are implemented as standard X-Road services and are offered via the Management Connector. See [Section 4.1](#41-management-services) for details. Connectors call the Registration Service directly, not through the Management Connector, to register their authentication certificates and system DIDs.


### 1.2 Terms and Abbreviations

See X-Road terms and abbreviations documentation \[[TA-TERMS](#Ref_TERMS)\].

### 1.3 References

1. <a id="Ref_ARC-G" class="anchor"></a>\[ARC-G\] X-Road Architecture. Document ID: [ARC-G](arc-g_x-road_arhitecture.md).

2. <a id="Ref_DM-CS" class="anchor"></a>\[DM-CS\] X-Road: Registry Configuration. Document ID: [DM-CS](../DataModels/dm-cs_x-road_central_server_configuration_data_model.md).

3. <a id="Ref_PR-GCONF" class="anchor"></a>\[PR-GCONF\] X-Road: Protocol for Downloading Configuration. Document ID: [PR-GCONF](../Protocols/pr-gconf_x-road_protocol_for_downloading_configuration.md).

4. <a id="Ref_PR-MSERV" class="anchor"></a>\[PR-MSERV\] X-Road: Management Services Protocol. Document ID: [PR-MSERV](../Protocols/pr-mserv_x-road_protocol_for_management_services.md).

5. <a id="Ref_SPEC-AL" class="anchor"></a>\[SPEC-AL\] X-Road: Audit log events. Document ID: [SPEC-AL](spec-al_x-road_audit_log_events.md).

6. <a id="Ref_PKCS11" class="anchor"></a>\[PKCS11\] Cryptographic Token Interface Standard. RSA Laboratories, PKCS\#11.

7. <a id="Ref_ARC-TEC" class="anchor"></a>\[ARC-TEC\] X-Road technologies. Document ID: [ARC-TEC](arc-tec_x-road_technologies.md).

8. <a id="Ref_TERMS" class="anchor"></a>\[TA-TERMS\] X-Road Terms and Abbreviations. Document ID: [TA-TERMS](../terms_x-road_docs.md).

9. <a id="Ref_IG-CS" class="anchor"></a>\[IG-CS\] X-Road 8: Registry Installation Guide. Document ID: [IG-CS-8](../Manuals/ig-cs_x-road_8_central_server_installation_guide.md).

10. <a id="Ref_IG-CSHA" class="anchor"></a>\[IG-CSHA\] Registry High Availability Installation Guide. Document ID: [IG-CSHA](../Manuals/ig-csha_x-road_6_ha_installation_guide.md).

11. <a id="Ref_UG-CS" class="anchor"></a>\[UG-CS\] X-Road: Registry User Guide. Document ID: [UG-CS](../Manuals/ug-cs_x-road_6_central_server_user_guide.md).

12. <a id="Ref_OPENAPI" class="anchor"></a>\[OPENAPI\] OpenAPI Specification 3.0.0. 26th July 2017.

13. <a id="Ref_ADMIN-SERVICE-API" class="anchor"></a>\[ADMIN-SERVICE-API\] X-Road Registry Admin API OpenAPI Specification, <https://github.com/nordic-institute/X-Road/blob/develop/src/central-server/openapi-model/src/main/resources/openapi-definition.yaml>.

## 2 Component View

[Figure 1](#Ref_Components_and_interfaces_of_the_X_Road_central_server) shows the main components and interfaces of the X-Road Registry. The components and the interfaces are described in detail in the following sections. The figure shows the main calls. The table in [Section 3](#3-process-view) lists the caller of each process.


<a id="Ref_Components_and_interfaces_of_the_X_Road_central_server" class="anchor"></a>
![](img/arc-cs_components_and_interfaces_of_the_x_road_central_server.svg)

Figure 1. Components and interfaces of the X-Road Registry

Technologies used in the Registry can be found here: \[[ARC-TEC](#Ref_ARC-TEC)\]

### 2.1 Administration Service

Registry Administration Service allows management of Participants and Connectors and defines the global configuration parameters that are distributed to the Connectors. 

The Administration Service:

-   generates the global configuration on a schedule and has the signer sign it over gRPC (see [Section 5](#5-configuration-creation-workflow)),

-   calls the Issuer Service over gRPC to initialize it, to check its state and to resolve DIDs,

-   serves the User Interface Frontend and the Administration Service REST API (see [Section 4.3](#43-administration-service-rest-api)).

The Administration Service also does the following.

-   Backup and restore of the Registry configuration. The user guide \[[UG-CS](#Ref_UG-CS)\] describes how to do it: [Configuration Backup and Restore](../Manuals/ug-cs_x-road_6_central_server_user_guide.md#12-configuration-backup-and-restore).

-   ACME certificate renewal: the Administration Service renews the Dataspace TLS certificate of the Issuer Service with ACME. The user guide \[[UG-CS](#Ref_UG-CS)\] describes how to request the certificate: [Getting a Dataspace TLS Certificate](../Manuals/ug-cs_x-road_6_central_server_user_guide.md#453-getting-a-dataspace-tls-certificate).

-   Authentication of users and API keys. The user guide \[[UG-CS](#Ref_UG-CS)\] describes how to set it up: [LDAP User Authentication](../Manuals/ug-cs_x-road_6_central_server_user_guide.md#23-ldap-user-authentication) and [Managing API Keys](../Manuals/ug-cs_x-road_6_central_server_user_guide.md#24-managing-api-keys).

User action events that change the system state or configuration are logged into the audit log. The actions are logged regardless of whether the outcome was a success or a failure. The complete list of the audit log events is described in \[[SPEC-AL](#Ref_SPEC-AL)\].

Administration Service is a Spring Boot\[[1](#Ref_1)\] application with embedded Tomcat servlet container.

<a id="Ref_1" class="anchor"></a>
\[1\] See <https://spring.io/projects/spring-boot> for details.

### 2.2 Web Server

The global configuration files generated by the Registry need to be made available to configuration clients. The HTTP-based protocol used for downloading configuration is described in \[[PR-GCONF](#Ref_PR-GCONF)\]. Technically, the configuration consists of a set of files that are shared out using standard web server (nginx\[[2](#Ref_2)\] web server is used). The web server serves the files over HTTP and HTTPS. It also passes ACME challenge requests from port 80 to the ACME challenge listener of the Administration Service. The listener is disabled by default.

The web server does not stand in front of the management services and the Registration Service. These services end TLS on their own ports.

<a id="Ref_2" class="anchor"></a>
\[2\] See <http://nginx.org/> for details.


### 2.3 Management Services

A collection of services that are used by Connectors, through the Management Connector, to perform management tasks such as registering a Connector client or deleting an authentication certificate. Management services make requests to Administration Service REST API to modify configuration.

The management services run as their own process. The Management Connector calls them. The protocol is described in \[[PR-MSERV](#Ref_PR-MSERV)\].


### 2.4 Registration Service

The Registration Service receives registration requests from Connectors. It handles the authentication certificate registration request (*authCertReg*) and the system DID registration request (*systemDidReg*). The protocol is described in \[[PR-MSERV](#Ref_PR-MSERV)\].

The Registration Service runs as its own process. Connectors call it directly, not through the Management Connector. It validates each request and passes it on to the Administration Service REST API.


### 2.5 Issuer Service

The Issuer Service issues membership credentials to Participants. A membership credential proves that a Participant is registered in the Dataspace.

The Issuer Service runs as its own process. The Administration Service calls it over gRPC. Its public endpoints are for Connectors: Connectors fetch the Issuer Service DID document, request membership credentials and check the credential status lists.

The user guide \[[UG-CS](#Ref_UG-CS)\] describes how to set up the Issuer Service: [Setting Up the Issuer Service](../Manuals/ug-cs_x-road_6_central_server_user_guide.md#45-setting-up-the-issuer-service).


### 2.6 Signer

The signer component is responsible for managing the keys and certificates used for signing the global configuration. The Administration Service calls the signer over gRPC to create the signature for the configuration. The signer keeps the certificates and the keys of software tokens in the Registry database and the token PINs in the Secret store.


### 2.7 Database

The Registry holds the X-Road configuration in a PostgreSQL\[[3](#Ref_3)\] database. The database contains the security policy of the Dataspace as well as a list of Participants, Connectors, global groups and management services. It also contains the Dataspace data that [Section 1.1](#11-overview) lists: the DIDs of the Participants, the system DID and the DSP base URL of each Connector, the trusted issuers and the Dataspace TLS certification authorities. For a detailed description of the Registry configuration refer to \[[DM-CS](#Ref_DM-CS)\]. The configuration can be modified through the Registry user interface and management services.

The signer, the Issuer Service and a locally installed Secret store keep their data on the same database server. The database server can be local or remote. The installation guide \[[IG-CS](#Ref_IG-CS)\] describes both setups.


<a id="Ref_3" class="anchor"></a>
\[3\] See <http://www.postgresql.org/> for details.


### 2.8 User Interface Frontend

User Interface allows a user to manage Participants and Connectors and define the global configuration parameters that are distributed to the Connectors.

User Interface Frontend is a single page web application that makes requests to Administration Service REST API to read and modify configuration. The Administration Service serves the User Interface Frontend.

### 2.9 Secret store

The Secret store holds the keys and secrets of the Registry, for example the security token PINs. It is an OpenBao instance, installed locally with the Registry or used as a remote service. A locally installed Secret store keeps its data on the database server of the Registry.


### 2.10 SSCD

The SSCD (Secure Signature Creation Device) is an optional hardware component that provides secure cryptographic signature creation capability to the signer.

The SSCD needs to be a PKCS \#11 (see \[[PKCS11](#Ref_PKCS11)\]) compliant hardware device that can be optionally used by the Registry for signing the generated global configuration files it generates. The use of the interface requires that a PKCS \#11 compliant device driver is installed and configured in the Registry system.


## 3 Process View

The table lists the processes of the Registry, with the default ports and network interfaces. A process that listens on the local host only is not reachable from other hosts.

| Process | Framework | Port | Protocol | Caller |
|---------|-----------|------|----------|--------|
| Administration Service | Spring Boot | 4000 | HTTPS (REST API and user interface) | Administrators, API clients, Management Services and Registration Service |
| Administration Service, ACME challenge listener | Spring Boot | 5987 (local host only; disabled by default) | HTTP | Web Server |
| Management Services | Spring Boot | 4002 | HTTPS POST (X-Road SOAP message, plain or in a multipart message) | Management Connector |
| Registration Service | Spring Boot | 4001 | HTTPS POST (X-Road SOAP message in a multipart message) | Connectors |
| Signer | Quarkus | 5560 (local host only) | gRPC | Administration Service |
| Issuer Service | Quarkus | 6183 (DID document), 6185 (credential issuance), 6187 (credential status lists) | HTTPS | Connectors |
| Issuer Service, provisioning | Quarkus | 5460 (local host only) | gRPC | Administration Service |
| Web Server | nginx | 80, 443 | HTTP, HTTPS | Connectors, Registry Proxies and the ACME server |
| Secret store | OpenBao | 8200 (local host only by default) | HTTPS | X-Road services of the Registry |
| Database | PostgreSQL | 5432 (local host only by default) | PostgreSQL protocol | Administration Service, Signer, Issuer Service and a locally installed Secret store |

The installation guide \[[IG-CS](#Ref_IG-CS)\] lists the ports of the Registry, including the ports that this table leaves out: [Network Diagram](../Manuals/ig-cs_x-road_8_central_server_installation_guide.md#221-network-diagram).


## 4 Interfaces


### 4.1 Management Services

The Registry has two web services for management tasks. The Management Services component provides the Participant management web service. The Registration Service component provides the registration web service. Each web service runs as its own process.


#### 4.1.1 Participant Management Web Service

Participant management web service is called by the Management Connector to perform management tasks such as registering a Connector client, deleting an authentication certificate or registering the DIDs of Participants (*memberDidReg*). The full list of the management services is in \[[PR-MSERV](#Ref_PR-MSERV)\].

The Participant management web service interface is a synchronous RPC-style interface provided by the Management Services component. It validates the requests and forwards them to the Administration Service REST API. The interface uses HTTPS POST (X-Road SOAP message, plain or in a multipart message) on port 4002. Connectors other than the Management Connector do not call the service directly.

The interface is described in more detail in \[[ARC-G](#Ref_ARC-G)\], \[[PR-MSERV](#Ref_PR-MSERV)\].


#### 4.1.2 Registration Web Service

Registration web service is called directly by Connectors to register an authentication certificate (*authCertReg*) and a system DID (*systemDidReg*).

The registration web service interface is a synchronous RPC-style interface provided by the Registration Service component. It validates the requests and forwards them to the Administration Service REST API. The interface uses HTTPS POST (X-Road SOAP message in a multipart message) on port 4001.

The interface is described in more detail in \[[ARC-G](#Ref_ARC-G)\], \[[PR-MSERV](#Ref_PR-MSERV)\].


### 4.2 Download Configuration

Configuration clients download the generated global configuration files from the Registry.

The configuration download interface is a synchronous interface provided by the Registry. It is used by configuration clients such as Connectors and Registry Proxies. The web server provides the interface over HTTP on port 80 and over HTTPS on port 443.

The interface is described in more detail in \[[ARC-G](#Ref_ARC-G)\], \[[PR-GCONF](#Ref_PR-GCONF)\].

### 4.3 Administration Service REST API

Administration Service provides a REST API that is documented using OpenAPI 3 definition: \[[ADMIN-SERVICE-API](#Ref_ADMIN-SERVICE-API)\]. For more information on OpenAPI 3, see \[[OPENAPI](#Ref_OPENAPI)\]. The API also covers the dataspace functions, such as DID registration requests, trusted issuers and the set-up of the Issuer Service. The interface uses HTTPS on port 4000. Administration Service REST API is internally used by User Interface Frontend, Management Services and Registration Service components and it may be used by external components.


### 4.4 Issuer Service Public Endpoints

The Issuer Service provides three public endpoints. Each endpoint has its own port.

| Port | Serves |
|------|--------|
| 6183 | The DID document of the Issuer Service |
| 6185 | Credential issuance |
| 6187 | Credential status lists |

The interface uses HTTPS on the three ports. The provider is the Issuer Service. The callers are Connectors.

The Issuer Service opens the three ports only after it has a Dataspace TLS certificate. Before that, the ports refuse connections.

The user guide \[[UG-CS](#Ref_UG-CS)\] describes how to set up the Issuer Service: [Setting Up the Issuer Service](../Manuals/ug-cs_x-road_6_central_server_user_guide.md#45-setting-up-the-issuer-service).


## 5 Configuration Creation Workflow

X-Road Registry periodically assembles the global configuration, consisting of XML files describing private and shared parameters, as well as any additional configuration parts installed by add-ons (see \[[PR-GCONF](#Ref_PR-GCONF)\] for detailed information about configuration structure).

Configuration files are distributed in accordance with the protocol for downloading configuration (see [Section 4.2](#42-download-configuration)). MIME messages are generated to represent internal and external configuration directories of the Dataspace.

The Registry implements two configuration sources. The internal source distributes files to Connectors belonging to the same Dataspace as the Registry. The external source distributes configuration files to Connectors of other federated Dataspaces. Both sources can contain different set of configuration files, depending on the Registry's configuration.

The process of generating and distributing the configuration is the same for both configuration sources.

The Administration Service also writes a local copy of the global configuration, because the configuration client is installed but does not run on the Registry.

1.  A scheduled task initiates the global configuration generation.

2.  The contents of the files are taken from Registry's database. The files are saved to a temporary location.

3.  Administration service component generates configuration directory referencing the generated files.

4.  Administration service component sends a signing request (containing hash of the directory) to the signer component. Signer signs the hash and responds with the signature.

5.  Administration service component updates the configuration directory to contain the received signature.

6.  Administration service component moves the configuration files to the distribution directory of the web server.

7.  Connectors make HTTP or HTTPS requests and download the configuration.

This process is illustrated in the sequence diagram in [Figure 2](#Ref_The_process_of_global_configuration_and_distribution).


<a id="Ref_The_process_of_global_configuration_and_distribution" class="anchor"></a>
![](img/arc-cs_the_process_of_global_configuration_and_distribution.svg)

Figure 2. The process of global configuration generation and distribution


## 6 Deployment View


### 6.1 Simple Deployment

This section describes a simple scenario where the Registry is installed on a standalone server without the use of redundancy. The signing key is stored on a software token by default. This setup is useful for testing environments and for Dataspaces where availability is not of critical concern.


<a id="Ref_Simple_deployment_of_the_central_server" class="anchor"></a>
![](img/arc-cs_simple_deployment_of_the_central_server.svg)

Figure 3. Simple deployment of the Registry

Optionally, an SSCD can be connected with the Registry if global configuration signatures are to be provided by a cryptographic hardware device.


### 6.2 Deployment in High Availability Setup

This section describes the deployment of the Registry in a cluster, for achieving high availability.

The High Availability (HA) solution for the X-Road Registry relies on a shared, optionally highly available database. There can be multiple Registry nodes each connecting to the same database instance. Furthermore, the database can be set up in high-availability mode where there is the primary node with read/write access and one or more secondary read-only nodes replicating the primary data as it changes.

In a high availability setup, the configuration clients can use any of the nodes for downloading configuration. It is up to the client implementations to choose the algorithm for selecting this node at each particular download attempt.

The Registry's high availability is described in more detail in the document \[[IG-CSHA](#Ref_IG-CSHA)\].
