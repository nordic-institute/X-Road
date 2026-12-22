# X-Road Security Architecture

**Technical Specification**

Version: 0.14
16.12.2026

Doc. ID: ARC-SEC

---

## Version history

 Date       | Version | Description                                      | Author
 ---------- |---------|--------------------------------------------------| --------------------
 20.06.2019 | 0.1     | Initial version                                  | Niall O’Donoghue
 27.06.2019 | 0.2     | Converted to Github flavoured Markdown           | Petteri Kivimäki
 29.06.2019 | 0.3     | Editorial changes, updated chapters 5-7, 14-18   | Petteri Kivimäki
 28.02.2021 | 0.4     | Update X-Road security architecture diagram      | Petteri Kivimäki
 25.08.2021 | 0.5     | Update X-Road references from version 6 to 7     | Caro Hautamäki
 07.09.2021 | 0.6     | Update with the new message log features         | Ilkka Seppälä
 23.09.2022 | 0.7     | Added new Registration Web Service               | Eneli Reimets
 01.06.2023 | 0.8     | Update references                                | Petteri Kivimäki
 24.08.2023 | 0.9     | Minimum supported client Security Server version | Eneli Reimets
 12.06.2024 | 0.10    | Update with the new ACME features                | Petteri Kivimäki
 21.03.2025 | 0.11    | Syntax and styling                               | Pauline Dimmek
 12.08.2026 | 0.12    | Add reference to X-Road Threat Model; correct package signing description | Petteri Kivimäki
 14.12.2026 | 0.13    | Updated terminology: Connector, Registry, Registry Proxy, Participant and Dataspace | Egidijus Milierius 
 16.12.2026 | 0.14    | Add the X-Road 8 references, introduce the dataspace trust model, access control and the OpenBao key inventory, redraw Figure 1, and state the 8.0.0 availability, updatability and monitoring facts | Ovidijus Narkevicius

## Table of Contents

<!-- toc -->

- [X-Road Security Architecture](#x-road-security-architecture)
  - [Version history](#version-history)
  - [Table of Contents](#table-of-contents)
  - [License](#license)
  - [1 Introduction](#1-introduction)
    - [1.1 Terms and Abbreviations](#11-terms-and-abbreviations)
    - [1.2 References](#12-references)
  - [2 Environment Assumptions](#2-environment-assumptions)
  - [3 Confidentiality](#3-confidentiality)
  - [4 Integrity](#4-integrity)
  - [5 Availability](#5-availability)
  - [6 Authentication](#6-authentication)
  - [7 Access Control](#7-access-control)
    - [7.1 Messaging Access Control](#71-messaging-access-control)
    - [7.2 Web UI Access Control](#72-web-ui-access-control)
    - [7.3 Minimum Supported Client Connector Version](#73-minimum-supported-client-connector-version)
  - [8 Input Validation](#8-input-validation)
    - [8.1 Web UI Input Validation](#81-web-ui-input-validation)
    - [8.2 Messaging Validation](#82-messaging-validation)
  - [9 Logging](#9-logging)
  - [10 Time-Stamping](#10-time-stamping)
  - [11 Updatability](#11-updatability)
  - [12 Trust Federation](#12-trust-federation)
  - [13 Standardised Protocols](#13-standardised-protocols)
  - [14 Registry](#14-registry)
    - [14.1 Dataspace](#141-dataspace)
  - [15 Connector](#15-connector)
    - [15.1 Dataspace](#151-dataspace)
  - [16 Certificates and Keys Management](#16-certificates-and-keys-management)
    - [16.1 Dataspace](#161-dataspace)
  - [17 Monitoring](#17-monitoring)
    - [17.1 Environmental Monitoring](#171-environmental-monitoring)
    - [17.2 Operational Monitoring](#172-operational-monitoring)
    - [17.3 Controlling Access to Monitoring](#173-controlling-access-to-monitoring)
  - [18 Privacy](#18-privacy)
    - [18.1 Purpose Limitation](#181-purpose-limitation)
    - [18.2 Data Minimisation](#182-data-minimisation)
  - [19 Regulatory Compliance](#19-regulatory-compliance)
    - [19.1 Common Regulations](#191-common-regulations)
    - [19.2 Environment and Country-Specific Regulations](#192-environment-and-country-specific-regulations)

<!-- tocstop -->

## License

This document is licensed under the Creative Commons Attribution-ShareAlike 3.0 Unported License. To view a copy of this license, visit http://creativecommons.org/licenses/by-sa/3.0/

## 1 Introduction

X-Road is an open source data exchange layer solution that enables organizations to exchange information over the Internet. X-Road is a centrally managed distributed data exchange layer between information systems that provides a standardized and secure way to produce and consume services. For a more in-depth introduction to X-Road, refer to the X-Road Architecture \[[ARC-G](../Architecture/arc-g_x-road_arhitecture.md)\].

This document describes the X-Road security architecture and how it fulfills security and privacy principles and best practices. Technical descriptions and guides for X-Road components and protocols are found in separate documents. 

Figure 1 X-Road Security Architecture depicts the X-Road environment and its actors, the data exchanges between them, and, next to the certificate trust elements, the Issuer Service, OpenBao as the secret store of the Connector and the Registry, the dataspace TLS certificate authority, each Connector's DSP control plane and the data plane of a negotiated call, the credential flow, and the unnegotiated call kept from X-Road 7.

<a id="_X_Road_security_architecture" class="anchor"></a>
![](img/arc-sec_x-road_security_architecture_diagram.svg)

Figure 1. X-Road security architecture.

The identity of each organisation (X-Road Service Provider or Service Consumer) and technical entry point (Connector) is verified using certificates that are issued by a trusted Certification Authority (CA) when an organisation joins an X-Road ecosystem. The identities are maintained centrally, but all the data is exchanged directly between a consumer and provider. Message routing is based on organisation and service level identifiers that are mapped to physical network locations of the services by X-Road. All the evidence regarding data exchange is stored locally by the data exchange parties, and no third parties have access to the data. Time-stamping and digital signature together guarantee non-repudiation of the data sent via X-Road.

X-Road 8 adds a second trust model next to this certificate-based one. A Connector agrees a data exchange with a counterpart Connector using the Dataspace Protocol (DSP) \[[DSP](#Ref_DSP)\]. A Participant proves its identity with a membership credential issued by the Issuer Service on the Registry, using the Decentralised Claims Protocol (DCP) \[[DCP](#Ref_DCP)\]. A call made this way is a negotiated call, authorised by the agreement the negotiation produces. The X-Road 7 call path described above stays supported for a call that is not negotiated: an unnegotiated call. An unnegotiated call is authorised by mutual TLS, the signed message and the service provider's Connector's access control list, as before.

This document describes the security architecture of X-Road 8.0.0. It covers a Participant exchanging data with another Participant, whether over the unnegotiated call path or a negotiated call, within one Dataspace or across federated Dataspaces.

Please see the X-Road Threat Model \[[ARC-TM](#Ref_ARC-TM)\] for more detailed information on:

  * Trust boundaries and entry points.
  * Assets that need protection.
  * Prioritised threat scenarios that cross those boundaries.
  * Automated tests that verify the corresponding controls.

### 1.1 Terms and Abbreviations

See X-Road terms and abbreviations documentation \[[TA-TERMS](#Ref_TERMS)\].


### 1.2 References

1. <a id="Ref_ARC-G" class="anchor"></a>\[ARC-G\] X-Road Architecture. Document ID: [ARC-G](arc-g_x-road_arhitecture.md).
2. <a id="Ref_TERMS" class="anchor"></a>\[TA-TERMS\] X-Road Terms and Abbreviations. Document ID: [TA-TERMS](../terms_x-road_docs.md).
3. <a id="Ref_PKCS10" class="anchor"></a>\[PKCS10\] Certification Request Syntax Standard. RSA Laboratories, PKCS \#10.
4. <a id="Ref_UG-SS" class="anchor"></a>\[UG-SS\] X-Road 7. Connector User Guide. Document ID: [UG-SS](../Manuals/ug-ss_x-road_6_security_server_user_guide.md)
5. <a id="Ref_UG-CS" class="anchor"></a>\[UG-CS\] X-Road 7. Registry User Guide. Document ID: [UG-CS](../Manuals/ug-cs_x-road_6_central_server_user_guide.md)
6. <a id="Ref_IG-SS" class="anchor"></a>\[IG-SS\] X-Road 8: Connector Installation Guide for Ubuntu. Document ID: [IG-SS-8](../Manuals/ig-ss_x-road_v8_security_server_installation_guide.md).
7. <a id="Ref_IG-CS" class="anchor"></a>\[IG-CS\] X-Road 8: Registry Installation Guide. Document ID: [IG-CS-8](../Manuals/ig-cs_x-road_8_central_server_installation_guide.md).
8. <a id="Ref_EIDAS" class="anchor"></a>\[EIDAS\] EU Regulation No 910/2014 – Regulation (EU) No 910/2014 of the European Parliament and of the Council of 23 July 2014 on electronic identification and trust services for electronic transactions in the internal market and repealing Directive 1999/93/EC
9. <a id="Ref_BATCH-TS" class="anchor"></a>\[BATCH-TS\] Freudenthal, Margus. Using Batch Hashing for Signing and Time-Stamping. Cybernetica Research Reports, T-4-20, 2013.
10. <a id="Ref_UC-FED" class="anchor"></a>\[UC-FED\] X-Road 7. Use Case Model for Federation. Document ID: [UC-FED](../UseCases/uc-fed_x-road_use_case_model_for_federation_1.1_Y-883-7.md)
11. <a id="Ref_ARC-CS" class="anchor"></a>\[ARC-CS\] X-Road: Registry Architecture. Document ID: [ARC-CS](arc-cs_x-road_central_server_architecture.md). 
12. <a id="Ref_ARC-SS" class="anchor"></a>\[ARC-SS\] X-Road: Connector Architecture. Document ID: [ARC-SS](arc-ss_x-road_security_server_architecture.md)
13. <a id="Ref_ARC-ENVMON" class="anchor"></a>\[ARC-ENVMON\] X-Road: Environmental Monitoring Architecture. Document ID: [ARC-ENVMON](../EnvironmentalMonitoring/Monitoring-architecture.md).
14. <a id="Ref_ARC-OPMOND" class="anchor"></a>\[ARC-OPMOND\] X-Road: Operational Monitoring Daemon Architecture. Document ID: [ARC-OPMOND](../OperationalMonitoring/Architecture/arc-opmond_x-road_operational_monitoring_daemon_architecture_Y-1096-1.md).
15. <a id="Ref_GDPR" class="anchor"></a>\[GDPR\] EU Regulation No 679/2016 – Regulation (EU) 2016/679 of the European Parliament and of the Council of 27 April 2016 on the protection of natural persons with regard to the processing of personal data and on the free movement of such data, and repealing Directive 95/46/EC
16. <a id="Ref_UG-SEC" class="anchor"></a>\[UG-SEC\] X-Road: Security hardening guidelines. Document ID: [UG-SEC](../Manuals/ug-sec_x_road_security_hardening.md)
17. <a id="Ref_ACME" class="anchor"></a>\[ACME\] RFC8555: Automatic Certificate Management Environment (ACME), <https://datatracker.ietf.org/doc/html/rfc8555>
18. <a id="Ref_ARC-TM" class="anchor"></a>\[ARC-TM\] X-Road Threat Model. Document ID: [ARC-TM](arc-tm_x-road_threat_model.md).
19. <a id="Ref_UG-SS-SEC-SIDECAR" class="anchor"></a>\[UG-SS-SEC-SIDECAR\] X-Road: Connector Sidecar Security Guide. Document ID: [UG-SS-SEC-SIDECAR](../Sidecar/security_server_sidecar_security_guide.md).
20. <a id="Ref_UG-K-SS-SEC-SIDECAR" class="anchor"></a>\[UG-K-SS-SEC-SIDECAR\] X-Road: Kubernetes Connector Sidecar Security User Guide. Document ID: [UG-K-SS-SEC-SIDECAR](../Sidecar/kubernetes_security_guide.md).
21. <a id="Ref_DSP" class="anchor"></a>\[DSP\] Eclipse Dataspace Working Group: Dataspace Protocol, <https://eclipse-dataspace-protocol-base.github.io/DataspaceProtocol/>.
22. <a id="Ref_DCP" class="anchor"></a>\[DCP\] Eclipse Dataspace Working Group: Decentralised Claims Protocol, <https://eclipse-dataspace-dcp.github.io/decentralized-claims-protocol/>.
23. <a id="Ref_UG-SYSPAR" class="anchor"></a>\[UG-SYSPAR\] X-Road: System Parameters User Guide. Document ID: [UG-SYSPAR](../Manuals/ug-syspar_x-road_v6_system_parameters.md).
24. <a id="Ref_PR-GCONF" class="anchor"></a>\[PR-GCONF\] X-Road: Protocol for Downloading Configuration. Document ID: [PR-GCONF](../Protocols/pr-gconf_x-road_protocol_for_downloading_configuration.md).

## 2 Environment Assumptions

X-Road facilitates a data bridge infrastructure between a variety of organisational actors, such as government registers, financial institutions, and telecommunications service providers. X-Road is therefore a critical information infrastructure (CII) system essential for the operation and sustainability of data exchange between such Participant organisations. Disruption of CII may be caused by a variety of human-induced actions or technical failures. 

X-Road security is therefore designed with CII-equivalence resilience in mind. Organisations must register with and be affiliated to X-Road, and acquire identity and signing certificates and keys, before they can perform data exchange. For a negotiated call, each Participant also needs a participant identity (DID) bound on its Connector and a membership credential issued by the Issuer Service.

## 3 Confidentiality

For compliance with the security principle of confidentiality, the objective is to limit visibility of X-Road assets (organisational data) to the actors (registered X-Road organisational Participants) that are authenticated and authorised to see the data. With assurance of confidentiality, the threat being mitigated is the unintended revealing of X-Road assets to unauthorised third parties. 
    
X-Road messages transmitted over the public Internet are secured using digital signatures and encryption. The motivation for bidirectional HTTP over Transport Layer Security (TLS) is to enforce anti-eavesdropping and anti-tampering protections to ensure the integrity and privacy of the messages exchanged between X-Road actors. X-Road-internal TLS certificates are used for setting up the TLS connection between the Connector and information systems that provide and consume services. 

The DSP and DCP traffic that precedes a negotiated call (contract negotiation and identity checks) runs over HTTPS secured by the dataspace TLS certificate; the call itself crosses the existing Connector-to-Connector TLS with authentication certificates \[[ARC-TM](#Ref_ARC-TM)\]. The encryption keys that protect the message log and its archives at rest are held in OpenBao; see Certificates and Keys Management (16.1).

## 4 Integrity

For compliance with the security principle of integrity, the objective is to ensure that X-Road assets are not modified and do not become corrupted. With assurance of integrity, the threat being mitigated is unauthorised access to and unauthorised actions upon X-Road assets. 

X-Road incorporates a public key infrastructure (PKI) whereby a certification authority (CA) issues authentication certificates to Connectors and signing certificates to Participant organisations. The CA processes certificate signing requests conforming to \[[PKCS10](#Ref_PKCS10)\].

All X-Road messages are signed by the signing key of the organisations that send the messages and all messages are logged. Message logging is enabled by default. This means that both message headers and message bodies are logged. Logging of message bodies may be disabled on Connector level or for selected subsystems. By default, the logs are stored as plaintext on the Connector, but encryption can be enabled by the Connector administrator. It's also possible to install a Connector with the message log add-on fully disabled.

Participant identity for a negotiated call is proven with a membership credential, a verifiable credential signed by the Issuer Service, presented under the Decentralised Claims Protocol \[[DCP](#Ref_DCP)\]. A negotiated call also carries an agreement token, signed by the provider Connector, that ties the call to the Dataspace Protocol agreement it was negotiated under; the token authorises the call, as described under Access Control (7.1).

## 5 Availability

For compliance with the security principle of availability, the objective is to ensure that X-Road assets are readily available to authorised X-Road actors that require them. With assurance of availability, the threat being mitigated is the denial to authorised actors of X-Road services.

Availability is a cornerstone of critical infrastructure. X-Road is designed so that no component is a system-wide bottleneck or point of failure. Connectors remain operational even if Registry, OCSP service and/or time-stamping service would fail. The grace period depends on the failing component and configuration of the Dataspace.

X-Road Connectors incorporate denial-of-service mitigation functionality. X-Road Linux services will automatically restart after a local system crash. 

To fortify the availability of the entire X-Road system, the service consumer’s/user's and service provider's Connectors may be set up in a redundant configuration as follows:

  * One service user can use multiple Connectors in parallel to perform requests.
  * If a service provider connects multiple Connectors to the network to provide the same services, the requests are load-balanced amongst the Connectors.
  * If one of the service provider's Connectors goes offline, the requests are automatically redirected to other available Connectors.

For a negotiated call, the provider Connector is selected when the consumer acquires access to the service, and the data-plane call goes only to the Connector that granted that acquisition; the consumer fails over to a sibling Connector, by acquiring access again, only on a transport fault, as described under Connector (15.1). The Issuer Service has no failover in 8.0.0.

Clustering the Registry for X-Road 8, with one DNS name, a main node and one OpenBao cluster, is the proposed design direction; it is not accepted. Clustering the Connector for X-Road 8 is undecided.

The Connector's containerised (Kubernetes) deployment is in progress under Epic XRDDEV-3347 and is not described as done in this document.

## 6 Authentication

For compliance with the security principle of authentication, the objective is to ensure that the provenance (identity) of the X-Road asset or X-Road actor is known and verified. This is accomplished in a standardised manner using authentication keys and certificates. With assurance of integrity, the threat being mitigated is unauthorised access to X-Road infrastructure and assets therein.

X-Road enforces organisation-level authentication (and authorization) mechanisms and for X-Road Administrator web application frontend-to-backend connections and direct calls to the backend for configuration and maintenance automation purposes.

An X-Road organisation’s client information system Connector acts as the entry point to all the X-Road services. The client information system is responsible for implementing an end user authentication and access control mechanism that complies with the requirements of the particular Dataspace. The identity of the end user may be made available to the service provider by including it in the service request. 

In case a Connector becomes compromised, it can be blocked from the Dataspace by revoking its authentication certificate or removing it from the Registry's configuration. Similarly, a selected Participant organisation or subsystem can be blocked out centrally without affecting other Connectors, Participants or subsystems.

Before a negotiated call is sent, the two Connectors authenticate each other as Participants during Dataspace Protocol negotiation, in both directions: each presents its participant identity (DID) and a membership credential from its own Identity Hub, issued by the Issuer Service, and the other verifies it \[[DCP](#Ref_DCP)\]. The call itself stays authenticated by mutual TLS and the message signature, the same as an unnegotiated call.

Administrator user interface login uses Pluggable Authentication Modules (PAM) by default; the containerised Connector deployment defaults to a database.

For details on X-Road Administrator web application user management-related authentication, refer to \[[UG-SS](#Ref_UG-SS)\] section 2.

For details on configuring a Connector’s authentication key and certificate, refer to \[[UG-SS](#Ref_UG-SS)\] section 3.2.

For details on registering a Connector’s authentication key and certificate in the Registry, refer to \[[UG-CS](#Ref_UG-SS)\] section 8.3.

## 7 Access Control
 
For compliance with the security principle of least privilege, the objective is to ensure that X-Road actors, processes and controls must be able to access only the X-Road information and resources that are limited to and necessary for the legitimate and intended purpose.

### 7.1 Messaging Access Control

X-Road core handles access control on the organisation level during data exchange between registered Participants. A service provider is responsible for managing access rights to its services. Publishing services via X-Road does not automatically provide other Participants access to the services. 

For a negotiated call, the provider Connector's control plane first negotiates a contract over the Dataspace Protocol, then mints the agreement token from the agreement and its live access control list; the agreement token decides the service the call may use, and the live access control list decides what the token does not carry. An unnegotiated call is authorised by mutual TLS, the signed message and the service provider's Connector's access control list, as before, and is accepted by default in X-Road 8.0.0. A Connector administrator can refuse unnegotiated calls with a per-Connector setting, and the Dataspace can refuse them through the global configuration; both are off by default in 8.0.0. Ending X-Road 7 support for the whole Dataspace is the proposed design direction.

### 7.2 Web UI Access Control

When the end user is successfully authenticated, least privilege-based access control is enforced for access to system resources whereby the frontend receives information about current user's roles and permissions using /api/user resource. The backend defines authorisation rules based on permissions.

Details on Connector user roles and associated access controls are described in section 15 Connector Roles.

In X-Road, access control starts by denying all access by default. Access will not be allowed to all roles if a new resource is added and authorisation is somehow configured incorrectly.

### 7.3 Minimum Supported Client Connector Version

To increase the security of the X-Road ecosystem, it is recommended to limit the minimum version of the client Connector that is allowed to access a service. Service providers can configure a minimum client Connector version that's required to consume their services. For details, refer to \[[UG-SEC](#Ref_UG-SEC)\] section 3.1.1.

## 8 Input Validation

For compliance with the principle of sanitised input, it is security best practice to validate all inputs at the server. X-Road has two validation aspects; a) web UI input validation and b) messaging validation.

### 8.1 Web UI Input Validation

User input parsing is enforced in the Registry UI and the Connector UI, whereby there is removal of leading and trailing whitespaces, verification that that all mandatory fields are filled, and verification that the user input does not exceed 255 characters.

If one or more mandatory fields are not filled, it results in a “Missing parameter: 'X'" error message. If  user input exceeds 255 characters, it results in a “Parameter 'X' input exceeds 255 characters” error message.

### 8.2 Messaging Validation 

When input contains XML, it must be validated against its schema before using it. XML injection attacks are mitigated by ensuring that XML input follows the rules specified in the schema. Down-stream errors that might be caused from invalid XML input are mitigated by validating the XML at the earliest point where it crosses a trust boundary.

Dataspace Protocol and Decentralised Claims Protocol messages are JSON-LD documents carried over REST; the Connector expands the JSON-LD and checks the message type and mandatory properties before use \[[DSP](#Ref_DSP)\]\[[DCP](#Ref_DCP)\].

## 9 Logging

For compliance with the security principle of non-repudiation, all messages processed by X-Road are usable as digital evidence. The technical solution complies with requirements for digital seals according to regulation for electronic identification and trust services for electronic transactions \[[EIDAS](#Ref_EIDAS)\]. EIDAS defines two levels for digital seals: 1) advanced and 2) qualified. Qualified digital seals require that a hardware security module (HSM) device must be used for storing private keys and the CA issuing the certificates must be present in the EU’s list of trusted trust service providers. X-Road supports HSMs and Dataspace Operators can choose the CAs that are used in their environments. If these requirements are not met, then the digital seals created by X-Road are advanced instead of qualified.

X-Road incorporates the following logs:

  * **Audit log** – log where user-configured changes to the system state or configuration (via the user interface) are logged, regardless of whether the outcome was a success or failure.
  * **Message log** – provides the means to prove the reception of a regular request or response message to a third party. Messages exchanged between Connectors are signed and encrypted. For every regular request and response, the Connector produces a complete signed and timestamped document. Messages are logged with a signature, non-batch by default for new installations and batch where configured; see Trust Federation (12) and Certificates and Keys Management (16). The purpose of the message log is to provide the means to prove to a third party the reception of a request/response message. The Connector messagelog saves each request and response message sent through the Connector to the messagelog database. There is one log record inserted per transaction. Periodically (by default every six hours), the log archiver reads all non-archived records from the database, writes them to disk, and updates the records in the database, marking them as archived. By default, all the message archives on the disk are grouped together, but it's possible to group them by Participant or subsystem by adjusting the settings.  Every twelve hours, the log cleaner executes a bulk delete removal of all archived records that are older than a configurable age; the default is thirty days. Message archiving interval lengths are configurable via configuration settings. The stored messages can be encrypted at rest; the configuration settings allow switching on encryption for messagelog and message archives separately. The Connector administrator is responsible for transferring the archived log files into long term storage. Such storage components are organisation-specific.
  * **System service log** – log which is made from a running system service of a Connector, for example from xroad-confclient, -proxy, signer services.

The message log and, when archive encryption is enabled, its archives are protected by encryption keys held in OpenBao; see Certificates and Keys Management (16.1).

If a message log audit is required, message logs for some time period may be queried; this creates a zip file that contains the logs in a tamper-resistant format (signed hash of the log tree). 

When a provider Connector rejects the consumer's identity under the Decentralised Claims Protocol, a DCP identity rejection, the consumer Connector logs a warning that the provider rejected its identity, and the client receives a generic access denied error that does not name the cause; the provider records the reason at debug level only.

## 10 Time-Stamping

Also related to the security principle of non-repudiation (and integrity), a time-stamping authority enforces use of a time-stamping protocol by Connectors to ensure long-term proof value of exchanged messages. The issued time stamps certify the existence of the messages at a certain point of time and the Connectors log all of the messages and their signatures. These logs are periodically time-stamped to create long-term proof.

X-Road uses batch time-stamping (refer to \[[BATCH-TS](#Ref_BATCH-TS)\]). This reduces the load of the time-stamping service. The load does not depend on the number of messages exchanged over the X-Road, rather it depends on the number of Connectors in the system.

X-Road supports creating time-stamps synchronously for each message too. Using synchronous time-stamping may be a security policy requirement to guarantee the time-stamp at the time of logging the message. However, batch time-stamping is the default for performance and availability reasons.

The time-stamping feature is directly related to message logging. If the message log add-on is disabled, no time-stamping will occur. However, disabling only message body logging does not affect time-stamping.

## 11 Updatability

X-Road is designed to enable reliable installation of software updates including security updates. RPM packages are signed individually; Debian packages are distributed through a repository whose index is signed, so that the origin of both is traceable.

Container images and Helm charts are additional distribution channels, for the containerised deployment and the Sidecar. They are pulled over HTTPS, from the NIIS Artifactory registry for the containerised deployment and from Docker Hub for the Sidecar; unlike the native packages, their integrity rests on that transport security rather than on a package-style signature \[[ARC-TM](#Ref_ARC-TM)\]. In the containerised deployment, the global configuration distribution service runs behind separate Nginx instances for the Registry and the Configuration Proxy; splitting it into per-component containers is undecided for 8.0.0.

For the security of the Sidecar and Kubernetes container platforms themselves, see \[[UG-SS-SEC-SIDECAR](#Ref_UG-SS-SEC-SIDECAR)\] and \[[UG-K-SS-SEC-SIDECAR](#Ref_UG-K-SS-SEC-SIDECAR)\].

## 12 Trust Federation

The trust federation of Dataspaces allows for the Participants of one Dataspace to use the services provided by Participants of the other Dataspace, thus making the X-Road systems interoperable.

To make the federating systems aware of each other, the external configuration anchor of the federation partner must be uploaded as a trusted anchor to the Registries of the federating Dataspaces.

The trusted anchors are distributed to the Connectors as a part of the internal configuration. The Connectors use the trusted anchors to download external configuration from the federation partners. The external configuration contains the information that the Connectors of the partner Dataspaces need to communicate with each other.

To end a federation relationship with a Dataspace, the trusted anchor of that Dataspace must be deleted from the Registry.

Federation requires two independent opt-ins, and is off by default until both are made: the Registry administrator uploads the partner Dataspace's trusted anchor as described above, and each Connector separately names the partner Dataspace in `allowed-federations`, which defaults to `none`, before it fetches that partner's external configuration \[[ARC-TM](#Ref_ARC-TM)\]\[[UG-SYSPAR](#Ref_UG-SYSPAR)\].

A Connector accepts a Participant's membership credential only from a credential issuer listed as a `credentialIssuer` entry in its own instance's global configuration. Across federated Dataspaces, the issuer must instead be listed for the holder's home instance, in that instance's global configuration; this is the proposed design direction. An X-Road 7 Connector validates non-batch signatures from version 7.6.0 onward; an older X-Road 7 partner is not compatible with an X-Road 8 Connector that signs non-batch messages, the default for new installations.

For further information on X-Road Trust Federation, refer to \[[UC-FED](#Ref_UC-FED)\].

## 13 Standardised Protocols

For compliance with security principle of economy of mechanism, Participant organisations are not required to implement security-dependent methods for data exchange; they are able to connect to any number of service providers via the following standardized protocols that ensure security-supportive functional consistency. For details of X-Road protocols, refer to the Technical Architecture \[[ARC-G](#Ref_ARC-G)\]. Summaries of the protocols are as follows:

  * Message Protocol is used by service client and service provider information systems for communicating with the X-Road Connector.
  * Message Transport Protocol is used by Connector to exchange service requests and service responses. The protocol is based on HTTPS and uses mutual certificate-based TLS authentication.
  * Configuration Download Protocol is a synchronous protocol that is offered by the Registry. Configuration clients download the generated global configuration files from the Registry. It is used by configuration clients such as Connectors and Registry Proxies.
  * Service Metadata Protocol may be used by the service client information systems to gather information about the Dataspace and may be used to find Participants.
  * Download Signed Document Protocol may be used by the information systems to download signed containers from the Connector's message log. In addition, the service provides a convenience method for downloading global configuration that may be used to verify the signed containers.
  * Management Services Protocol is used by Connectors to perform management tasks such as registering a Connector client or deleting an authentication certificate. The Management Services Protocol is implemented by two web services: Participant Management Web Service and Registration Web Service. The Participant Management Web Service is implemented as a standard X-Road service that is offered by the organisation managing the Dataspace. The Participant Management Web Service is accessed by Connectors through the Management Connector. Instead, the Registration Web Service is implemented as a separate web service that is accessed directly by Connectors. Both web services translate the incoming SOAP requests to REST calls for the Registry management REST API. 
  * Online Certificate Status Protocol (OCSP) is used by the Connectors to query the validity information about the signing and authentication certificates. OCSP protocol is a synchronous protocol that is offered by the OCSP responder belonging to a certification authority. In X-Road, each Connector is responsible for downloading and caching the validity information about its certificates. The OCSP responses are sent to the other Connectors as part of the message transport protocol to ensure that the Connectors do not need to discover the OCSP service used by the other party. 
  * Time-Stamping Protocol is used by Connectors to ensure long-term proof value of  exchanged messages. The Connectors log all messages and their signatures. These logs are periodically time-stamped to create long-term proof. Time-stamping is used in an asynchronous manner, so temporary unavailability of the time-stamping service does not directly affect the X-Road message exchange.
  * Automated Certificate Management Environment \[[ACME](#Ref_ACME)\] protocol is used by the Connectors to partly automate certificate management of the authentication and signing certificates.
  * Dataspace Protocol (DSP) is used by Connectors to discover catalogs, negotiate contracts and start transfers with a counterpart Connector \[[DSP](#Ref_DSP)\].
  * Decentralised Claims Protocol (DCP) is used by Connectors to resolve DID documents and to request, present and verify membership credentials \[[DCP](#Ref_DCP)\].

The public endpoints of the Dataspace Protocol and the Decentralised Claims Protocol are REST over HTTPS, behind the dataspace TLS certificate, as their specifications require. Management and provisioning calls into the EDC services inside a deployment use gRPC over mutual TLS, the same as other internal X-Road services. Message protocol versions 4 and 5 are not translated: a service consumer and a service provider must use the same protocol version for a given call. Mapping Dataspace Protocol errors onto the existing X-Road fault codes is the proposed design direction.

## 14 Registry

The Registry manages the database of Participants and Connectors. In addition, the Registry contains the security policy of the Dataspace. The security policy consists of the following: 

  * list of trusted certification authorities,
  * list of trusted time-stamping authorities,
  * tuneable parameters such as maximum allowed lifetime of an OCSP response.
   
Both the Participant database and the security policy are made available to the Connectors via the HTTP protocol. This distributed set of data forms the global configuration. The integrity of the global configuration is guaranteed using digital signatures - the Registry signs the global configuration, and the signature is verified by the Connectors.

The set of information that is needed to access the configuration source and to verify the downloaded global configuration is distributed to the Connectors using the configuration anchor. The configuration anchor is an XML file, and it is uploaded to the Connector by the Connector administrator during the initialization process. The Dataspace Operator is responsible for providing the configuration anchor to the new Participant organisations.

For Registry components, refer to \[[ARC-CS](#Ref_ARC-CS)\] section 2.

For Registry roles, refer to \[[UG-CS](#Ref_UG-CS)\] section 2.

For Registry installation, refer to \[[IG-CS](#Ref_IG-CS)\].

### 14.1 Dataspace

Next to the security policy above, the global configuration carries the Dataspace trust data: the approved dataspace TLS certificate authorities and the trusted credential issuers \[[ARC-TM](#Ref_ARC-TM)\], published as `credentialIssuer` entries of the shared parameters \[[PR-GCONF](#Ref_PR-GCONF)\]. The global configuration publishes each Connector's participant identities (DIDs) and its Dataspace Protocol endpoint, so that a counterparty need not derive them from the Connector's address. A consumer Connector makes a negotiated call only when the provider Connector has a published DID, and falls back to an unnegotiated call otherwise.

The Issuer Service runs on the Registry. It issues membership credentials to the Participants a Connector serves, over the Decentralised Claims Protocol \[[DCP](#Ref_DCP)\], and publishes the credential status list that every relying party checks. Running the Issuer Service as an active instance on every Registry node, under one issuer identity, is the proposed design direction.

## 15 Connector

The main function of a Connector is to mediate requests in a way that preserves their evidential value. The Connector is connected to the public Internet from one side and to the information system within the organisation's internal network from the other side (refer to Figure 1 X-Road Security Architecture). The Connector is equipped with the functionality required to secure the message exchange between a client and a service provider.

A Connector instance is an independent and separately identifiable entity. A Connector identity consist of a server identifier (Participant id + server code). For each server identifier there may be multiple authentication certificates present locally, each of which must be unique. However, only one authentication certificate must be active and registered on the Registry at a time. In addition, each Connector has an address (DNS name or IP address) which is not required to be unique. The global configuration binds together the authentication certificate(s), server identifier and address. The authentication certificate may contain information about the service identifier; however this is optional. Also, the server address and the common name or alternate subject names in the authentication certificate may be different.

Messages transmitted over the public Internet are secured using digital signatures and TLS (HTTPS) encryption. On every connection, the Connector verifies that the authentication certificate of the other Connector:

  * is issued by an approved certification authority
  * matches the authentication certificate registered to the Connector on the global configuration
  * has a valid OCSP response available.
  
If any of the above verifications fail, the message is not processed further and an error message is returned.

The service provider's Connector applies access control to incoming messages, thus ensuring that only those Participants (consumer information systems) that have been explicitly allowed access can access a service. Managing access rights of a service is the responsibility of the administrator of the service provider's Connector.

For Connector components, refer to \[[ARC-SS](#Ref_ARC-SS)\] section 2.

For Connector roles, refer to \[[UG-SS](#Ref_UG-SS)\] section 2.

For Connector installation, refer to \[[IG-SS](#Ref_IG-SS)\].

### 15.1 Dataspace

The Connector runs a Dataspace Protocol control plane and an Identity Hub next to the components described above. The control plane discovers catalogs, negotiates contracts and starts transfers with a counterpart Connector; the Identity Hub serves the DID documents of the Connector's Participants and holds their credentials \[[DSP](#Ref_DSP)\]\[[DCP](#Ref_DCP)\].

For a negotiated call, each Connector checks the other by its participant identity (DID): it resolves the DID document and verifies the presented membership credential against the trusted credential issuers before negotiation proceeds. The service provider's Connector's server proxy then checks the agreement token, which comes from the transfer that follows negotiation: a client-specific token carries the scope captured when it was minted and is accepted without a further access control list check, while a group or service-only token is also checked against the live access control list, as described under Access Control (7.1).

When a service provider's Participant runs more than one Connector, the consumer's Connector selects a provider Connector when it acquires access to the service, and the negotiated call goes only to the Connector that granted that acquisition. The consumer fails over to a sibling Connector, by acquiring access again, only on a transport fault; an application fault or a protocol rejection is returned as is, with no failover.

## 16 Certificates and Keys Management

Only certificates issued by approved certification authorities can be used in X-Road. Approved certification authorities are defined on the Registry and the configuration is environment specific. It is possible to have multiple approved certification authorities within a Dataspace. 

Connector authentication key and certificate are stored on a software token. Registry and Connector signing keys and certificates can be stored on a software token or an HSM device.

Connector authentication and signing certificate management can be partly automated using the \[[ACME](#Ref_ACME)\] protocol. However, the ACME protocol can be used only if the Certification Authority issuing the certificates supports it and the Dataspace Operator has enabled the use of the protocol on the Registry. An administrator enrols the first dataspace TLS certificate, through ACME or a manual certificate signing request, from a certification authority approved for dataspace TLS in the global configuration. When that certification authority has an ACME server, the Connector renews the certificate by itself; otherwise the administrator renews it; see 16.1.

The signer component is responsible for managing signing keys and certificates. The signer is called by other components when creating or verifying signatures. The user interface also calls the signer when generating authentication and signing keys or certificate requests.

By default, X-Road utilises 2048 bit RSA keys as authentication and signing keys/certificates. The key length may be configured using the Connector system parameters. Longer keys may be utilised in X-Road without compatibility issues; 2k, 3k and 4k keys may be simultaneously utilised.

X-Road 8 moves configuration data (configuration properties, signer data, the keys listed in 16.1 and the configuration anchor) from the file system to the database, except the backup encryption and signing key pair, which stays on the file system, as described in 16.1; the local OpenBao secret store is itself backed by PostgreSQL.

X-Road 8 supports both batch and non-batch message signatures; non-batch is the default for new installations.

### 16.1 Dataspace

OpenBao holds the message log database encryption keys (several, kept by identifier) and, when archive encryption is enabled, the archive signing key and the per-Participant archive encryption public keys \[[ARC-TM](#Ref_ARC-TM)\]. Backup encryption and signing use a separate OpenPGP key pair kept on the file system, not in OpenBao.

OpenBao holds a token's PIN while the token is logged in, and the PINs configured for the signer's built-in auto-login feature. Auto-login is off by default; when an administrator enables it, the signer logs in at start-up every token whose PIN is in OpenBao, including a token an administrator logged in and did not log out \[[ARC-TM](#Ref_ARC-TM)\].

OpenBao holds the dataspace TLS key and certificate of each Connector and Registry host, one pair per host, which the server's own TLS module reads and reloads without a restart when the certificate is renewed. The certificate is issued by a certification authority approved for dataspace TLS in the global configuration, from a certificate signing request or over ACME; OpenBao also holds the ACME account key used for ACME enrolment \[[ARC-TM](#Ref_ARC-TM)\].

For a negotiated call, OpenBao holds the Connector's participant identity (DID) keys and its Security Token Service client secrets: the DID key signs the tokens with which the Connector authenticates itself in the dataspace, and the client secret authenticates the Connector to its own Security Token Service \[[ARC-TM](#Ref_ARC-TM)\]. OpenBao also holds the agreement-token signing keys with which a provider Connector signs the agreement tokens it issues; its server proxy reads them to verify an incoming agreement token \[[ARC-TM](#Ref_ARC-TM)\].

The Issuer Service signing key is held in OpenBao on the Registry; it signs every membership credential and credential status list of the Dataspace \[[ARC-TM](#Ref_ARC-TM)\]. Rotating it without downtime, using OpenBao key states in 8.0 and moving the key to the signer behind the same UI in 8.1, is the proposed design direction.

## 17 Monitoring

X-Road monitoring is conceptually split into environmental and operational monitoring. In the containerised deployment, the components also expose HTTP health checks for the Kubernetes platform to probe, separate from the monitoring described below.

### 17.1 Environmental Monitoring
   
Environmental monitoring provides details of the Connectors such as operating system, memory, disk space, CPU load, running processes, installed packages, X-Road version information etc.

It is possible to limit the environmental monitoring data set that is returned to the central monitoring client. The limited data set includes certificate, operating system and X-Road version information.

X-Road 8 removes the JMX interface through which environmental monitoring data was also available.

For more in-depth technical details of the environmental monitoring architecture, refer to \[[ARC-ENVMON](#Ref_ARC-ENVMON)\].

### 17.2 Operational Monitoring

Operational monitoring collects data about request exchange between Connectors. The data includes, but is not limited to:

  * ID-s of the client and the service
  * various attributes of the message read from the message header
  * request and response timestamps
  * message size and processing time

X-Road 8 removes the JMX interface through which operational monitoring data was also available. The operational monitoring service can run on an external host, separate from the Connector.

For more in-depth technical details of the operation monitoring architecture, refer to \[[ARC-OPMOND](#Ref_ARC-OPMOND)\].

### 17.3 Controlling Access to Monitoring 

Both environmental and operational monitoring queries are allowed from

  * a client that is the owner of the Connector
  * a central monitoring client (if any have been configured)
  
In addition, a regular client is allowed to query its own operational monitoring records - records that are associated with the client sending the query.

The central monitoring client is configured via Registry administrator user interface. Attempts to query monitoring data from other clients results in an AccessDenied system response.

## 18 Privacy

Security best practice supports and facilitates privacy best practice. Privacy involves Personally Identifiable Information (PII) which is any data (including IP addresses) that allow the identification of a person, any data that the person has disclosed to a Dataspace Operator, or the person’s or other person’s data that are in their possession, including Personal data. 

X-Road is obligated to comply with the General Protection Data Regulation (GDPR) that stipulates how personal data must be processed in any operation performed on personal data, including collection, recording, organization, storage, alteration, disclosure, granting access to personal data, consultation and retrieval, use of personal data, communication, cross-usage, combination, closure, erasure, destruction, or several of the aforementioned operations, regardless of the manner in which the operations are carried out or the means used.

When GDPR (or any other rule/regulation) must be applied, a Participant organisation is responsible for maintaining and operating its Connector(s) in a manner that is compliant with the rule/regulation. 

### 18.1 Purpose Limitation

X-Road data is communicated, processed and stored only for the specified, explicit and legitimate intended purposes and not in any manner that is incompatible with X-Road data purposes and X-Road security policy.

X-Road data purposes and X-Road security policy are Participant organisation and Dataspace specific, and they may be influenced by local interpretations of both national and international legislation.

### 18.2 Data Minimisation

X-Road data is limited to what is adequate, relevant and necessary in relation to the purposes for which data are processed.

## 19 Regulatory Compliance

X-Road is obligated to comply with security requirements stipulated by the following regulatory bodies:

### 19.1 Common Regulations

Common European Union (EU) regulations:

  * EIDAS – Regulation (EU) No 910/2014 of the European Parliament and of the Council of 23 July 2014 on electronic identification and trust services for electronic transactions in the internal market. Refer to \[[EIDAS](#Ref_EIDAS)\]. 
  * GDPR – General Data Protection Regulation (EU) 2016/679 of the European Parliament and of the Council of 27 April 2016 on the protection of natural persons with regard to the processing of personal data and on the free movement of such data. Refer to \[[GDPR](#Ref_GDPR)\].

### 19.2 Environment and Country-Specific Regulations

Environment and country-specific regulations:

  * VAHTI – Information security standard that is developed for the Finnish public sector. VAHTI is compulsory for Finnish state and local government organisations who handle databases/registers.
  * ISKE - Information security standard that is developed for the Estonian public sector. ISKE is compulsory for Estonian state and local government organisations who handle databases/registers.
