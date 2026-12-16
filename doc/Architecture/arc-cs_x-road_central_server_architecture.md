# X-Road: Registry Architecture
**Technical Specification**

Version: 2.11  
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
    - [2.4 Signer](#24-signer)
    - [2.5 Database](#25-database)
    - [2.6 User Interface Frontend](#26-user-interface-frontend)
    - [2.7 Secret store](#27-secret-store)
    - [2.8 SSCD](#28-sscd)
  - [3 Interfaces](#3-interfaces)
    - [3.1 Management Services](#31-management-services)
    - [3.1.1 Participant Management Web Service](#311-participant-management-web-service)
    - [3.1.2 Registration Web Service](#312-registration-web-service)
    - [3.2 Download Configuration](#32-download-configuration)
    - [3.3 Administration Service REST API](#33-administration-service-rest-api)
  - [4 Configuration Creation Workflow](#4-configuration-creation-workflow)
  - [5 Deployment View](#5-deployment-view)
    - [5.1 Simple Deployment](#51-simple-deployment)
    - [5.2 Deployment in High Availability Setup](#52-deployment-in-high-availability-setup)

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

Both the Participant database and the security policy are made available to the Connectors via HTTP protocol (see [Section 3.2](#32-download-configuration)). This distributed set of data forms the global configuration.

In addition to configuration distribution, the Registry provides interface for performing management tasks such as adding and removing Connector clients. These tasks are invoked from the user interface of the Connectors. The management services are implemented as standard X-Road services and are offered via the Management Connector. See [Section 3.1](#31-management-services) for details.


### 1.2 Terms and Abbreviations

See X-Road terms and abbreviations documentation \[[TA-TERMS](#Ref_TERMS)\].

### 1.3 References

1. <a id="Ref_ARC-G" class="anchor"></a>\[ARC-G\] X-Road Architecture. Document ID: [ARC-G](arc-g_x-road_arhitecture.md).

2. <a id="Ref_DM-CS" class="anchor"></a>\[DM-CS\] X-Road: Registry Configuration. Document ID: [DM-CS](../DataModels/dm-cs_x-road_central_server_configuration_data_model.md).

3. <a id="Ref_PR-GCONF" class="anchor"></a>\[PR-GCONF\] X-Road: Protocol for Downloading Configuration. Document ID: [PR-GCONF](../Protocols/pr-gconf_x-road_protocol_for_downloading_configuration.md).

4. <a id="Ref_PR-MESS" class="anchor"></a>\[PR-MESS\] X-Road: Profile of Messages. Document ID: [PR-MESS](../Protocols/pr-mess_x-road_message_protocol.md).

5. <a id="Ref_PR-MSERV" class="anchor"></a>\[PR-MSERV\] X-Road: Management Services Protocol. Document ID: [PR-MSERV](../Protocols/pr-mserv_x-road_protocol_for_management_services.md).

6. <a id="Ref_SPEC-AL" class="anchor"></a>\[SPEC-AL\] X-Road: Audit log events.

7. <a id="Ref_PKCS11" class="anchor"></a>\[PKCS11\] Cryptographic Token Interface Standard. RSA Laboratories, PKCS\#11.

8. <a id="Ref_ARC-TEC" class="anchor"></a>\[ARC-TEC\] X-Road technologies. Document ID: [ARC-TEC](arc-tec_x-road_technologies.md).

9. <a id="Ref_TERMS" class="anchor"></a>\[TA-TERMS\] X-Road Terms and Abbreviations. Document ID: [TA-TERMS](../terms_x-road_docs.md).

10. <a id="Ref_IG-CSHA" class="anchor"></a>\[IG-CSHA\] Registry High Availability Installation Guide. Document ID: [IG-CSHA](../Manuals/ig-csha_x-road_6_ha_installation_guide.md).

11. <a id="Ref_OPENAPI" class="anchor"></a>\[OPENAPI\] OpenAPI Specification 3.0.0. 26th July 2017.

12. <a id="Ref_ADMIN-SERVICE-API" class="anchor"></a>\[ADMIN-SERVICE-API\] X-Road Registry Admin API OpenAPI Specification, <https://github.com/nordic-institute/X-Road/blob/develop/src/central-server/openapi-model/src/main/resources/openapi-definition.yaml>.

## 2 Component View

[Figure 1](#Ref_Components_and_interfaces_of_the_X_Road_central_server) shows the main components and interfaces of the X-Road Registry. The components and the interfaces are described in detail in the following sections.


<a id="Ref_Components_and_interfaces_of_the_X_Road_central_server" class="anchor"></a>
![](img/arc-cs_components_and_interfaces_of_the_x_road_central_server.svg)

Figure 1. Components and interfaces of the X-Road Registry

Technologies used in the Registry can be found here: \[[ARC-TEC](#Ref_ARC-TEC)\]

### 2.1 Administration Service

Registry Administration Service allows management of Participants and Connectors and defines the global configuration parameters that are distributed to the Connectors. 

User action events that change the system state or configuration are logged into the audit log. The actions are logged regardless of whether the outcome was a success or a failure. The complete list of the audit log events is described in \[[SPEC-AL](#Ref_SPEC-AL)\].

Administration Service is a Spring Boot\[[1](#Ref_1)\] application with embedded Tomcat servlet container.

<a id="Ref_1" class="anchor"></a>
\[1\] See <https://spring.io/projects/spring-boot> for details.

### 2.2 Web Server

The global configuration files generated by the Registry need to be made available to configuration clients. The HTTP-based protocol used for downloading configuration is described in \[[PR-GCONF](#Ref_PR-GCONF)\]. Technically, the configuration consists of a set of files that are shared out using standard web server (nginx\[[2](#Ref_2)\] web server is used). The global configuration generation is handled by the management services component.

<a id="Ref_2" class="anchor"></a>
\[2\] See <http://nginx.org/> for details.


### 2.3 Management Services

A collection of services that are used by Connectors to perform management tasks such as registering a Connector client or deleting an authentication certificate. Management services make requests to Administration Service REST API to modify configuration.


### 2.4 Signer

The signer component is responsible for managing the keys and certificates used for signing the global configuration. The signer is called from the management services component to create the signature for the configuration.


### 2.5 Database

The Registry holds the X-Road configuration in a PostgreSQL\[[3](#Ref_3)\] database. The database contains the security policy of the Dataspace as well as a list of Participants, Connectors, global groups and management services. For a detailed description of the Registry configuration refer to \[[DM-CS](#Ref_DM-CS)\]. The configuration can be modified through the Registry user interface and management services.


<a id="Ref_3" class="anchor"></a>
\[3\] See <http://www.postgresql.org/> for details.


### 2.6 User Interface Frontend

User Interface allows a user to manage Participants and Connectors and define the global configuration parameters that are distributed to the Connectors.

User Interface Frontend is a single page web application that makes requests to Administration Service REST API to read and modify configuration.

### 2.7 Secret store

The Secret store holds the keys and secrets of the Registry, for example the security token PINs. It is an OpenBao instance, installed locally with the Registry or used as a remote service.


### 2.8 SSCD

The SSCD (Secure Signature Creation Device) is an optional hardware component that provides secure cryptographic signature creation capability to the signer.

The SSCD needs to be a PKCS \#11 (see \[[PKCS11](#Ref_PKCS11)\]) compliant hardware device that can be optionally used by the Registry for signing the generated global configuration files it generates. The use of the interface requires that a PKCS \#11 compliant device driver is installed and configured in the Registry system.


## 3 Interfaces


### 3.1 Management Services


### 3.1.1 Participant Management Web Service

Participant management web service is called by Connectors to perform management tasks such as registering a Connector client or deleting an authentication certificate.

The Participant management web service interface is a synchronous RPC-style interface provided by the Participant management web service component. It validates the requests and forwards them to the Registry management REST API. The service is called by Connectors.

The interface is described in more detail in \[[ARC-G](#Ref_ARC-G)\], \[[PR-MSERV](#Ref_PR-MSERV)\].


### 3.1.2 Registration Web Service

Registration web service is called by Connectors to register an authentication certificate.

The registration web service interface is a synchronous RPC-style interface provided by the registration web service component. It validates the requests and forwards them to the Registry management REST API. The service is called by Connectors.

The interface is described in more detail in \[[ARC-G](#Ref_ARC-G)\], \[[PR-MSERV](#Ref_PR-MSERV)\].


### 3.2 Download Configuration

Configuration clients download the generated global configuration files from the Registry.

The configuration download interface is a synchronous interface provided by the Registry. It is used by configuration clients such as Connectors and Registry Proxies.

The interface is described in more detail in \[[ARC-G](#Ref_ARC-G)\], \[[PR-GCONF](#Ref_PR-GCONF)\].

### 3.3 Administration Service REST API

Administration Service provides a REST API that is documented using OpenAPI 3 definition: \[[ADMIN-SERVICE-API](#Ref_ADMIN-SERVICE-API)\]. For more information on OpenAPI 3, see \[[OPENAPI](#Ref_OPENAPI)\]. Administration Service REST API is internally used by User Interface Frontend and Management Services components and it may be used by external components.


## 4 Configuration Creation Workflow

X-Road Registry periodically assembles the global configuration, consisting of XML files describing private and shared parameters, as well as any additional configuration parts installed by add-ons (see \[[PR-GCONF](#Ref_PR-GCONF)\] for detailed information about configuration structure).

Configuration files are distributed in accordance with the protocol for downloading configuration (see [Section 3.2](#32-download-configuration)). MIME messages are generated to represent internal and external configuration directories of the Dataspace.

The Registry implements two configuration sources. The internal source distributes files to Connectors belonging to the same Dataspace as the Registry. The external source distributes configuration files to Connectors of other federated Dataspaces. Both sources can contain different set of configuration files, depending on the Registry's configuration.

The process of generating and distributing the configuration is the same for both configuration sources.

1.  A scheduled task initiates the global configuration generation.

2.  The contents of the files are taken from Registry's database. The files are saved to a temporary location.

3.  Administration service component generates configuration directory referencing the generated files.

4.  Administration service component sends a signing request (containing hash of the directory) to the signer component. Signer signs the hash and responds with the signature.

5.  Administration service component updates the configuration directory to contain the received signature.

6.  Administration service component moves the configuration files to the distribution directory of the web server.

7.  Connectors make HTTP requests and download the configuration.

This process is illustrated in the sequence diagram in [Figure 2](#Ref_The_process_of_global_configuration_and_distribution).


<a id="Ref_The_process_of_global_configuration_and_distribution" class="anchor"></a>
![](img/arc-cs_the_process_of_global_configuration_and_distribution.svg)

Figure 2. The process of global configuration generation and distribution


## 5 Deployment View


### 5.1 Simple Deployment

This section describes a simple scenario where the Registry is installed on a standalone server without the use of redundancy. The signing key is stored on a HSM device. This setup is useful for testing environments and for Dataspaces where availability is not of critical concern.


<a id="Ref_Simple_deployment_of_the_central_server" class="anchor"></a>
![](img/arc-cs_simple_deployment_of_the_central_server.svg)

Figure 3. Simple deployment of the Registry

Optionally, an SSCD can be connected with the Registry if global configuration signatures are to be provided by a cryptographic hardware device.


### 5.2 Deployment in High Availability Setup

This section describes the deployment of the Registry in a cluster, for achieving high availability.

The High Availability (HA) solution for the X-Road Registry relies on a shared, optionally highly available database. There can be multiple Registry nodes each connecting to the same database instance. Furthermore, the database can be set up in high-availability mode where there is the primary node with read/write access and one or more secondary read-only nodes replicating the primary data as it changes.

In a high availability setup, the configuration clients can use any of the nodes for downloading configuration. It is up to the client implementations to choose the algorithm for selecting this node at each particular download attempt.

The Registry's high availability is described in more detail in the document \[[IG-CSHA](#Ref_IG-CSHA)\].
