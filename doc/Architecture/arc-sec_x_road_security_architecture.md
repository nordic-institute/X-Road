# X-Road Security Architecture

**Technical Specification**

Version: 0.14
23.12.2026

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
 23.12.2026 | 0.14    | Updated the document for X-Road 8 | Ovidijus Narkevicius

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
  - [15 Connector](#15-connector)
  - [16 Certificates and Keys Management](#16-certificates-and-keys-management)
    - [16.1 Dataspace Certificates and Keys](#161-dataspace-certificates-and-keys)
    - [16.2 Key Storage](#162-key-storage)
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

Figure 1 X-Road Security Architecture depicts the X-Road environment and its actors and the data exchanges between them. 

<a id="_X_Road_security_architecture" class="anchor"></a>
![](img/arc-sec_x-road_security_architecture_diagram.svg)

Figure 1. X-Road security architecture. The figure does not show federation (see chapter 12).

The identity of each organisation (X-Road Service Provider or Service Consumer) and technical entry point (Connector) is verified using certificates that are issued by a trusted Certification Authority (CA) when an organisation joins an X-Road ecosystem. The identities are maintained centrally, but all the data is exchanged directly between a consumer and provider. Message routing is based on organisation and service level identifiers that are mapped to physical network locations of the services by X-Road. All the evidence regarding data exchange is stored locally by the data exchange parties, and no third parties have access to the data. Time-stamping and digital signature together guarantee non-repudiation of the data sent via X-Road.

X-Road 8 has two kinds of calls:

  * An unnegotiated call works like a call in X-Road 7. The provider's Connector checks the access rights when the call arrives.
  * A negotiated call uses the Dataspace Protocol (DSP). The Connectors first agree on access, and then the message is exchanged.

The client Connector selects the kind of call (see chapter 7.1).

For negotiated calls, trust also rests on participant DIDs (decentralised identifiers) and membership credentials. Each Participant that a Connector serves in the Dataspace Protocol has a participant DID. The Issuer Service in the Registry issues a membership credential to that DID. The credential states that the Participant is a member of the Dataspace. For details, refer to \[[ARC-G](#Ref_ARC-G)\] sections 2.1, 2.2 and 3.3.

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
4. <a id="Ref_UG-SS" class="anchor"></a>\[UG-SS\] X-Road: Connector User Guide. Document ID: [UG-SS](../Manuals/ug-ss_x-road_6_security_server_user_guide.md)
5. <a id="Ref_UG-CS" class="anchor"></a>\[UG-CS\] X-Road: Registry User Guide. Document ID: [UG-CS](../Manuals/ug-cs_x-road_6_central_server_user_guide.md)
6. <a id="Ref_EIDAS" class="anchor"></a>\[EIDAS\] EU Regulation No 910/2014 – Regulation (EU) No 910/2014 of the European Parliament and of the Council of 23 July 2014 on electronic identification and trust services for electronic transactions in the internal market and repealing Directive 1999/93/EC
7. <a id="Ref_BATCH-TS" class="anchor"></a>\[BATCH-TS\] Freudenthal, Margus. Using Batch Hashing for Signing and Time-Stamping. Cybernetica Research Reports, T-4-20, 2013.
8. <a id="Ref_UC-FED" class="anchor"></a>\[UC-FED\] X-Road: Use Case Model for Federation. Document ID: [UC-FED](../UseCases/uc-fed_x-road_use_case_model_for_federation_1.1_Y-883-7.md)
9. <a id="Ref_ARC-CS" class="anchor"></a>\[ARC-CS\] X-Road: Registry Architecture. Document ID: [ARC-CS](arc-cs_x-road_central_server_architecture.md). 
10. <a id="Ref_ARC-SS" class="anchor"></a>\[ARC-SS\] X-Road: Connector Architecture. Document ID: [ARC-SS](arc-ss_x-road_security_server_architecture.md)
11. <a id="Ref_ARC-ENVMON" class="anchor"></a>\[ARC-ENVMON\] X-Road: Environmental Monitoring Architecture. Document ID: [ARC-ENVMON](../EnvironmentalMonitoring/Monitoring-architecture.md).
12. <a id="Ref_ARC-OPMOND" class="anchor"></a>\[ARC-OPMOND\] X-Road: Operational Monitoring Daemon Architecture. Document ID: [ARC-OPMOND](../OperationalMonitoring/Architecture/arc-opmond_x-road_operational_monitoring_daemon_architecture_Y-1096-1.md).
13. <a id="Ref_GDPR" class="anchor"></a>\[GDPR\] EU Regulation No 679/2016 – Regulation (EU) 2016/679 of the European Parliament and of the Council of 27 April 2016 on the protection of natural persons with regard to the processing of personal data and on the free movement of such data, and repealing Directive 95/46/EC
14. <a id="Ref_UG-SEC" class="anchor"></a>\[UG-SEC\] X-Road: Security hardening guidelines. Document ID: [UG-SEC](../Manuals/ug-sec_x_road_security_hardening.md)
15. <a id="Ref_ACME" class="anchor"></a>\[ACME\] RFC8555: Automatic Certificate Management Environment (ACME), <https://datatracker.ietf.org/doc/html/rfc8555>
16. <a id="Ref_ARC-TM" class="anchor"></a>\[ARC-TM\] X-Road Threat Model. Document ID: [ARC-TM](arc-tm_x-road_threat_model.md).
17. <a id="Ref_EIDAS-AM" class="anchor"></a>\[EIDAS-AM\] Regulation (EU) 2024/1183 of the European Parliament and of the Council of 11 April 2024 amending Regulation (EU) No 910/2014 as regards establishing the European Digital Identity Framework, <https://eur-lex.europa.eu/eli/reg/2024/1183/oj/eng>
18. <a id="Ref_NIS2" class="anchor"></a>\[NIS2\] Directive (EU) 2022/2555 (NIS2 Directive), <https://digital-strategy.ec.europa.eu/en/policies/nis2-directive>
19. <a id="Ref_FI-IMA" class="anchor"></a>\[FI-IMA\] Act on Information Management in Public Administration (906/2019), <https://www.finlex.fi/en/legislation/translations/2019/eng/906>
20. <a id="Ref_JULKRI" class="anchor"></a>\[JULKRI\] Assessment criteria for information security in public administration (Julkri), <https://kehittajille.suomi.fi/services/digital-security/assessment-criteria-and-tools/assessment-criteria/assessment-criteria-for-public-administration-julkri>
21. <a id="Ref_E-ITS" class="anchor"></a>\[E-ITS\] Eesti infoturbestandard (E-ITS), <https://eits.ria.ee/>

## 2 Environment Assumptions

X-Road facilitates a data bridge infrastructure between a variety of organisational actors, such as government registers, financial institutions, and telecommunications service providers. X-Road is therefore a critical information infrastructure (CII) system essential for the operation and sustainability of data exchange between such Participant organisations. Disruption of CII may be caused by a variety of human-induced actions or technical failures. 

X-Road security is therefore designed with CII-equivalence resilience in mind. Organisations must register with and be affiliated to X-Road, and acquire identity and signing certificates and keys, before they can perform data exchange. For negotiated calls, joining also includes an identity in the Dataspace Protocol: a participant DID and a membership credential.

The security of X-Road depends on the following assumptions about its environment:

  * The host of each Connector, Registry and Registry Proxy is trusted. The `root` account and the `xroad` service account on the host are trusted. A person who can run code as one of these accounts can read the configuration and the keys on the host.
  * The database and the secret store (OpenBao) of each component are trusted. The operator protects them from unauthorised access.

For the trust boundaries, refer to \[[ARC-TM](#Ref_ARC-TM)\] section 3.

## 3 Confidentiality

For compliance with the security principle of confidentiality, the objective is to limit visibility of X-Road assets (organisational data) to the actors (registered X-Road organisational Participants) that are authenticated and authorised to see the data. With assurance of confidentiality, the threat being mitigated is the unintended revealing of X-Road assets to unauthorised third parties. 
    
X-Road messages transmitted over the public Internet are secured using digital signatures and encryption. The motivation for bidirectional HTTP over Transport Layer Security (TLS) is to enforce anti-eavesdropping and anti-tampering protections to ensure the integrity and privacy of the messages exchanged between X-Road actors. 

The connections are protected as follows:

  * **Message transport between Connectors** uses mutual TLS with the authentication certificates of the Connectors. This applies to unnegotiated and negotiated calls.
  * **Dataspace Protocol (DSP) connections** between Connectors, used to agree on access, use server-side TLS with a Dataspace TLS certificate. The server does not ask for a client certificate. The caller proves its identity with a token of the Decentralised Claims Protocol (DCP). A Connector accepts a Dataspace TLS certificate only from a certification authority that the Dataspace approves for this purpose. Otherwise, the connection fails. For details, refer to \[[ARC-G](#Ref_ARC-G)\] section 3.3.
  * **Connections for credential requests, credential delivery, DID documents and status lists** use server-side TLS with a Dataspace TLS certificate. Credential requests and credential delivery carry DCP tokens. DID documents and status lists are public.
  * **Connections between the Connector and information systems** that provide and consume services can use HTTP, HTTPS without client authentication, or HTTPS with client certificate authentication. The Connector administrator selects the connection type. HTTPS uses X-Road-internal TLS certificates. HTTP does not protect the data.
  * **Internal connections between X-Road services** over gRPC use mutual TLS by default.

Backups are always signed. Encryption of backups is off by default. When it is on, the encryption keys are kept in a GPG keyring on the host. For details, refer to \[[UG-SS](#Ref_UG-SS)\] section 13.4.

## 4 Integrity

For compliance with the security principle of integrity, the objective is to ensure that X-Road assets are not modified and do not become corrupted. With assurance of integrity, the threat being mitigated is unauthorised access to and unauthorised actions upon X-Road assets. 

X-Road incorporates a public key infrastructure (PKI) whereby a certification authority (CA) issues authentication certificates to Connectors and signing certificates to Participant organisations. The CA processes certificate signing requests conforming to \[[PKCS10](#Ref_PKCS10)\].

All X-Road messages are signed by the signing key of the organisations that send the messages. Message logging is enabled by default. Message headers and message bodies are logged by default, but some country profiles turn off the logging of message bodies. Logging of message bodies may be disabled on Connector level or for selected subsystems. By default, the logs are stored as plaintext on the Connector, but encryption can be enabled by the Connector administrator. The message log is a built-in part of the Connector. It can be turned off with the setting `xroad.proxy.message-log.enabled=false`.

The configuration of the Dataspace (global configuration) is signed by the Registry, or by the Registry Proxy that serves it. A Connector checks the signature with the information in its configuration anchor before it uses the configuration. The global configuration has a validity period. After it expires, the Connector stops processing requests.

For negotiated calls, the following data is also signed:

  * The membership credential is signed by the Issuer Service.
  * The agreement token is signed by the provider's Connector. A token that fails the check is refused.

## 5 Availability

For compliance with the security principle of availability, the objective is to ensure that X-Road assets are readily available to authorised X-Road actors that require them. With assurance of availability, the threat being mitigated is the denial to authorised actors of X-Road services.

Availability is a cornerstone of critical infrastructure. X-Road is designed so that no component is a system-wide bottleneck or point of failure. Connectors remain operational for a limited time even if the Registry, OCSP service and/or time-stamping service fail. The grace period depends on the failing component and configuration of the Dataspace:

  * The Connector uses its cached global configuration until the validity period of the configuration ends.
  * Negotiated calls also depend on data that the Issuer Service in the Registry publishes: the DID document of the issuer and the credential status lists. Connectors keep a copy of this data. If the Issuer Service does not answer, a Connector uses the copy for up to 10 minutes (by default) after its normal cache time ends. With the default settings, a copy is used for at most 15 minutes (DID document) or 25 minutes (status list) after the download. After that, negotiated calls that need the data fail.
  * When the message log is on, message exchange stops if time-stamping fails for longer than the configured period (4 hours by default). Country profiles can set a different period. A period of 0 turns this check off.
  * The Connector uses a cached OCSP response for at most the maximum lifetime that the global configuration sets (1 hour by default, counted from the time of the response). The next update time of the response can end this earlier. Without a newer response, the certificate check fails (see chapter 15).

A Connector also depends on its own database and secret store (OpenBao). The secret store keeps the PIN of a token from login until the token is logged out or its PIN is changed. At start-up, the Signer also copies PINs from its configuration to the secret store, even when token autologin is off. The Signer opens a software token when its PIN is in the secret store, also after a restart. Token autologin, off by default, logs in the tokens at start-up with the stored PINs. Without a PIN in the secret store or in the Signer configuration, signing waits until an administrator enters the PIN. When token autologin is off, an administrator must also log in to a hardware token after each restart.

X-Road Connectors incorporate denial-of-service mitigation functionality on the port that receives messages from other Connectors. By default, it limits the number of parallel connections and requires a minimum number of free file handles. Limits for CPU load and memory use also exist, but with their default values they never take effect. The administration APIs limit the number of requests from one IP address. X-Road services restart automatically if they fail. 

To fortify the availability of the entire X-Road system, the service consumer’s/user's and service provider's Connectors may be set up in a redundant configuration as follows:

  * One service user can use multiple Connectors in parallel to perform requests.
  * If a service provider connects multiple Connectors to the network to provide the same services, the client Connector uses the Connector that responds first. For a negotiated call, a Connector with which an agreement already exists is tried first. The load is not divided evenly between the Connectors.
  * If one of the service provider's Connectors is offline, it does not respond, and the client Connector uses another available Connector.
  * A negotiated call that fails with a connection error before any data is sent can be retried on another Connector of the service provider. This requires that the retry setting is on (the default) and that the request can be sent again. The client Connector negotiates access with the other Connector, and that Connector applies its own access rights.

A Registry Proxy can also increase availability, because it is an additional source of the global configuration. For details, refer to \[[ARC-G](#Ref_ARC-G)\] section 2.6.

## 6 Authentication

For compliance with the security principle of authentication, the objective is to ensure that the provenance (identity) of the X-Road asset or X-Road actor is known and verified. This is accomplished in a standardised manner using authentication keys and certificates. With assurance of authentication, the threat being mitigated is unauthorised access to X-Road infrastructure and assets therein.

X-Road enforces organisation-level authentication (and authorization) mechanisms. It also authenticates the users of the X-Road Administrator web application and direct calls to the backend for configuration and maintenance automation purposes:

  * With native packages and in the Sidecar, web application users are operating system accounts, authenticated with Pluggable Authentication Modules (PAM). Container images that run each service separately use user accounts stored in the database.
  * Automation tools authenticate with API keys.
  * X-Road has no built-in account lockout after failed login attempts. For details, refer to \[[UG-SEC](#Ref_UG-SEC)\] section 2.1.1.

An X-Road organisation’s client information system Connector acts as the entry point to all the X-Road services. The client information system is responsible for implementing an end user authentication and access control mechanism that complies with the requirements of the particular Dataspace. The identity of the end user may be made available to the service provider by including it in the service request. 

In a negotiated call, the two Connectors authenticate each other with the Decentralised Claims Protocol (DCP). Each Connector presents a token signed with the key of its DID, and its membership credential. The DID keys are kept in the secret store. A Connector accepts credentials only from the trusted issuers that the global configuration lists. If the check fails, access is not granted. For details, refer to \[[ARC-G](#Ref_ARC-G)\] sections 2.2 and 3.3.

In case a Connector becomes compromised, its message traffic can be blocked by revoking its authentication certificate or removing it from the Registry's configuration. Similarly, a selected Participant organisation or subsystem can be blocked out centrally without affecting other Connectors, Participants or subsystems.

Removing a Participant or Connector from the Registry stops message exchange with the removed party. It does not revoke the membership credential. Other Connectors do not check the registration in the catalog and contract negotiation of DSP. They can therefore accept these requests from the removed party while its credential is valid. A credential is valid for 30 days, and it can be renewed while the signing certificate of the Participant is valid. To prevent renewal, the certification authority must also revoke the signing certificate. Renewal then stops when the last good OCSP response for the certificate expires.

For details on X-Road Administrator web application user management-related authentication, refer to \[[UG-SS](#Ref_UG-SS)\] section 2.

For details on configuring a Connector’s authentication key and certificate, refer to \[[UG-SS](#Ref_UG-SS)\] section 3.2.

For details on registering a Connector’s authentication key and certificate in the Registry, refer to \[[UG-CS](#Ref_UG-CS)\] section 8.3.

## 7 Access Control
 
For compliance with the security principle of least privilege, the objective is to ensure that X-Road actors, processes and controls must be able to access only the X-Road information and resources that are limited to and necessary for the legitimate and intended purpose.

### 7.1 Messaging Access Control

X-Road handles access control during data exchange between registered Participants. A service provider is responsible for managing access rights to its services. Publishing services via X-Road does not automatically provide other Participants access to the services. Metadata services are an exception: a Connector answers them for every Participant, without an access rights check.

Access rights are granted separately for each subsystem of the service provider. They can cover a whole service or single endpoints of a service (method and path). They can be granted to subsystems, global groups and local groups.

The client Connector selects the kind of call. It negotiates when the provider has published a participant DID. For monitoring requests, and for management requests that go through the Management Connector, it negotiates when the provider's Connector has published a system DID. Otherwise, the call is unnegotiated. Calls to metadata services are never negotiated. A failed negotiation never becomes an unnegotiated call. While unnegotiated calls are not refused (the default), a provider's Connector also accepts one from a Connector that could negotiate.

How access is checked depends on the kind of call:

  * **Unnegotiated call:** the service provider's Connector checks the access rights when the request arrives. Connectors cache access rights for up to 60 seconds by default.
  * **Negotiated call:** the Connectors first agree on access over the Dataspace Protocol (DSP). The call is then authorised by a short-lived agreement token that is signed on the service provider side. The token is valid for 60 seconds by default. For details, refer to \[[ARC-G](#Ref_ARC-G)\] section 3.3.
    * A token for one subsystem carries the endpoints that the access rights granted when the token was issued. At call time, the provider checks the token only. A removed access right therefore stops negotiated calls within about the validity time of the token.
    * For a token that covers a group, or that names only a service, the provider also checks the access rights at call time. The same cache applies to the access rights.

A presented agreement token is authoritative. If the token fails the check, the call is refused. The Connector does not fall back to the access rights. The access rights alone decide only when no token is presented, or the provider has no key to verify it, and unnegotiated calls are not refused.

Administrators can refuse unnegotiated calls. There is a setting for the whole Dataspace on the Registry and a setting for each Connector. A call is refused if either setting applies to it. Both settings are off by default. A service provider's Connector exempts metaservice and monitoring requests. A client Connector exempts only metaservice requests, so it refuses an unnegotiated monitoring request. For details, refer to \[[UG-CS](#Ref_UG-CS)\] section 5.11.2. For access rights in DSP, refer to \[[UG-SS](#Ref_UG-SS)\] section 7.4.

### 7.2 Web UI Access Control

When the end user is successfully authenticated, least privilege-based access control is enforced for access to system resources whereby the frontend receives information about current user's roles and permissions using /api/v1/user resource. The backend defines authorisation rules based on permissions.

Details on user roles and associated access controls are described in \[[UG-SS](#Ref_UG-SS)\] section 2 for the Connector and in \[[UG-CS](#Ref_UG-CS)\] section 2 for the Registry.

In X-Road, access control starts by denying all access by default. API requests require authentication, except for the API description, and the creation of the first administrator user and its status check. That creation is possible only with database user accounts, before the first administrator exists. In addition, most API controllers by convention deny all access, and each operation then allows only the users who have the required permission. A few controllers have a wider rule. With this convention, a new operation that has no authorisation rule is not available to any role. The convention is applied in the code of each controller. The common security filter only requires that the caller is authenticated.

### 7.3 Minimum Supported Client Connector Version

To increase the security of the X-Road ecosystem, it is recommended to limit the minimum version of the client Connector that is allowed to access a service. Service providers can configure a minimum client Connector version that's required to consume their services. For details, refer to \[[UG-SEC](#Ref_UG-SEC)\] section 3.1.1.

## 8 Input Validation

For compliance with the principle of sanitised input, it is security best practice to validate all inputs at the server. X-Road has two validation aspects; a) web UI input validation and b) messaging validation.

### 8.1 Web UI Input Validation

The input from the Registry UI and the Connector UI is validated in the backend. The same checks therefore apply to direct calls to the administration APIs. The principles are:

  * Leading and trailing whitespace is removed, and mandatory fields are checked.
  * Most text fields have a length limit.
  * Identifiers, such as Participant and subsystem codes, must follow character rules.
  * The size of requests, including file uploads, is limited.

### 8.2 Messaging Validation 

Input is checked at the earliest point where it crosses a trust boundary. The checks depend on the type of the input:

  * The global configuration and XML signatures are validated against their XML schemas.
  * SOAP messages are parsed with hardened XML parser settings, for example document type definitions are not allowed. The X-Road headers of the message are checked. SOAP messages are not validated against an XML schema.
  * For REST messages, the Connector checks the request URI, the protocol version and the X-Road identifiers in the request. It does not validate the message body against a schema.

Validating the business content of a message is the task of the information system that receives it.

## 9 Logging

For compliance with the security principle of non-repudiation, messages that the message log records in full are usable as digital evidence. The technical solution complies with requirements for electronic seals according to regulation for electronic identification and trust services for electronic transactions \[[EIDAS](#Ref_EIDAS)\]. EIDAS defines three levels of electronic seals: 1) electronic seal, 2) advanced electronic seal and 3) qualified electronic seal. A qualified electronic seal is an advanced electronic seal that is created by a qualified electronic seal creation device and is based on a qualified certificate for electronic seals. A qualified certificate is issued by a provider on an EU trusted list. A hardware security module (HSM) meets the device requirement only if it is a qualified device. X-Road supports HSMs, and Dataspace Operators can choose the CAs that are used in their environments. Whether the seals are advanced or qualified depends on the keys and certificates that the Participant uses.

X-Road incorporates the following logs:

  * **Audit log** – log where user-configured changes to the system state or configuration (via the user interface or the administration API) are logged, regardless of whether the outcome was a success or failure.
  * **Message log** – provides the means to prove the reception of a regular request or response message to a third party. Messages exchanged between Connectors are signed, and TLS encrypts them while they are transmitted. While the message log is on, the Connector produces a signed and timestamped document for every regular request and response. By default, the message log record contains the message body, unless a country profile turns this off. A log record without the message body cannot be verified later and cannot be used as evidence. By default, each message is signed separately. Batch signing, where one signature covers several messages, is a setting that some country profiles turn on. The Connector messagelog saves each request and response message sent through the Connector to the messagelog database. The request and the response are saved as separate log records. Periodically (by default every six hours), the log archiver reads all time-stamped records that are not archived from the database, writes them to disk, and updates the records in the database, marking them as archived. By default, all the message archives on the disk are grouped together, but it's possible to group them by Participant or subsystem by adjusting the settings.  Every twelve hours, the log cleaner executes a bulk delete removal of all archived records that are older than a configurable age; the default is thirty days. Message archiving interval lengths are configurable via configuration settings. The stored messages can be encrypted at rest; the configuration settings allow switching on encryption for messagelog and message archives separately. The encryption keys are kept in the secret store (OpenBao). The Connector administrator is responsible for transferring the archived log files into long term storage. Such storage components are organisation-specific.
  * **System service log** – log which is made from a running system service of a Connector, for example from the proxy, signer, configuration client, administration, auxiliary, monitoring, DSP control plane and identity hub services, and from the secret store.

If a message log audit is required, the signed document of a message can be downloaded from the Connector while its record is in the message log database, using the query identifier of the message and the client identifier. After the log cleaner removes the record, the signed document is only in the message log archives. The message log archives are ZIP files that contain linking information (a hash chain) between the archived records. When archive encryption is on, the archive files are also encrypted.

## 10 Time-Stamping

Also related to the security principle of non-repudiation (and integrity), a time-stamping authority enforces use of a time-stamping protocol by Connectors to ensure long-term proof value of exchanged messages. The issued time stamps certify the existence of the messages at a certain point of time. While the message log is on, the Connectors log the messages and their signatures. These logs are periodically time-stamped to create long-term proof.

X-Road uses batch time-stamping (refer to \[[BATCH-TS](#Ref_BATCH-TS)\]). This reduces the load of the time-stamping service. The load depends mainly on the number of Connectors in the system, not on the number of messages exchanged over the X-Road.

X-Road supports creating time-stamps synchronously for each message too. Using synchronous time-stamping may be a security policy requirement to guarantee the time-stamp at the time of logging the message. However, batch time-stamping is the default for performance and availability reasons.

The time-stamping feature is directly related to message logging. If the message log is turned off, no time-stamping will occur. However, disabling only message body logging does not affect time-stamping.

While the message log is on, a time-stamping authority must be configured on the Connector. Without it, the Connector refuses messages. Chapter 5 describes what happens when time-stamping keeps failing.

## 11 Updatability

X-Road is designed to enable reliable installation of software updates including security updates. RPM packages are signed individually; Debian packages are distributed through a repository whose index is signed, so that the origin of both is traceable. This statement covers the native packages only. It does not cover container images, such as the Sidecar image.

## 12 Trust Federation

The trust federation of Dataspaces allows for the Participants of one Dataspace to use the services provided by Participants of the other Dataspace, thus making the X-Road systems interoperable.

To make the federating systems aware of each other, the external configuration anchor of the federation partner must be uploaded as a trusted anchor to the Registries of the federating Dataspaces.

The trusted anchors are distributed to the Connectors as a part of the internal configuration. A Connector uses the trusted anchors to download external configuration from the federation partners only when the Connector administrator allows it. By default, a Connector does not allow any federation partner. The external configuration contains the information that the Connectors of the partner Dataspaces need to communicate with each other. For details, refer to \[[UG-SS](#Ref_UG-SS)\] section 18.

Dataspace trust for negotiated calls covers only the credential issuers and the Dataspace TLS certification authorities of the own Dataspace. Negotiated calls to a federated Dataspace are therefore not supported in X-Road 8.0. Except for metaservice requests, a Connector always negotiates when the provider's Connector has published the DID that applies to the call (see chapter 7.1). Calls between X-Road 8 Connectors of federated Dataspaces can therefore fail, even when unnegotiated calls are allowed. A service provider that refuses unnegotiated calls (see chapter 7) cannot serve consumers of a federated Dataspace.

To end a federation relationship with a Dataspace, the trusted anchor of that Dataspace must be deleted from the Registry.

For further information on X-Road Trust Federation, refer to \[[UC-FED](#Ref_UC-FED)\].

## 13 Standardised Protocols

For compliance with security principle of economy of mechanism, Participant organisations are not required to implement security-dependent methods for data exchange; they are able to connect to any number of service providers via the following standardized protocols that ensure security-supportive functional consistency. For details of X-Road protocols, refer to the X-Road Architecture \[[ARC-G](#Ref_ARC-G)\]. Summaries of the protocols are as follows:

  * Message Protocol is used by service client and service provider information systems for communicating with the X-Road Connector. It has a SOAP and a REST variant.
  * Message Transport Protocol is used by Connector to exchange service requests and service responses. The protocol is based on HTTPS and uses mutual certificate-based TLS authentication. A negotiated call also carries an agreement token.
  * Configuration Download Protocol is a synchronous protocol that is offered by the Registry. Configuration clients download the generated global configuration files from the Registry. It is used by configuration clients such as Connectors and Registry Proxies. A Registry Proxy also serves the global configuration. Configuration clients try HTTPS first and fall back to HTTP. The signature of the global configuration protects its integrity in both cases. For details, refer to \[[UG-SEC](#Ref_UG-SEC)\] section 4.1.
  * Service Metadata Protocol may be used by the service client information systems to gather information about the Dataspace and may be used to find Participants. The catalog of the Dataspace Protocol is a second way to find services. Calls to the metadata services are never negotiated.
  * Download Signed Document Protocol may be used by the information systems to download signed containers from the Connector's message log. In addition, the service provides a convenience method for downloading global configuration that may be used to verify the signed containers.
  * Management Services Protocol is used by Connectors to perform management tasks such as registering a Connector client or deleting an authentication certificate. The Management Services Protocol is implemented by two web services: Participant Management Web Service and Registration Web Service. The Participant Management Web Service is implemented as a standard X-Road service that is offered by the organisation managing the Dataspace. The Participant Management Web Service is accessed by Connectors through the Management Connector. Instead, the Registration Web Service is implemented as a separate web service that is accessed directly by Connectors. Both web services translate the incoming SOAP requests to REST calls for the Registry management REST API. Management requests also register the DIDs that a Connector uses. The registration of the system DID goes to the Registration Web Service. The registration of a participant DID goes through the Management Connector. 
  * Online Certificate Status Protocol (OCSP) is used by the Connectors to query the validity information about the signing and authentication certificates. OCSP protocol is a synchronous protocol that is offered by the OCSP responder belonging to a certification authority. In X-Road, each Connector is responsible for downloading and caching the validity information about its certificates. The OCSP responses are sent to the other Connectors as part of the message transport protocol to ensure that the Connectors do not need to discover the OCSP service used by the other party. The Issuer Service also checks the OCSP response in a request for a membership credential. 
  * Time-Stamping Protocol is used by Connectors to ensure long-term proof value of  exchanged messages. While the message log is on, the Connectors log the messages and their signatures. These logs are periodically time-stamped to create long-term proof. By default, time-stamping is used in an asynchronous manner, so a short unavailability of the time-stamping service does not directly affect the X-Road message exchange (see chapter 5). With synchronous time-stamping, each message depends on the time-stamping service.
  * Automated Certificate Management Environment \[[ACME](#Ref_ACME)\] protocol is used by the Connectors to partly automate certificate management of the authentication and signing certificates. The Connectors and the Registry can also use it for Dataspace TLS certificates.
  * Dataspace Protocol (DSP) is used between Connectors to find services and to agree on access before a negotiated call. The messages of the call are exchanged over the Message Transport Protocol.
  * Decentralised Claims Protocol (DCP) is used in DSP to prove identity and membership. It also carries the request and the delivery of membership credentials. It uses participant DIDs and the system DID of the `did:web` method, membership credentials and credential status lists.
  * gRPC is used for internal calls between X-Road services, with mutual TLS by default.

## 14 Registry

The Registry manages the database of Participants and Connectors. In addition, the Registry contains the security policy of the Dataspace. The security policy consists of the following: 

  * list of trusted certification authorities,
  * list of trusted time-stamping authorities,
  * list of certification authorities that are approved for Dataspace TLS certificates,
  * list of trusted credential issuers,
  * global groups that service providers can use in access rights,
  * tuneable parameters such as maximum allowed lifetime of an OCSP response, and how long Connectors can use cached issuer data,
  * the setting that refuses unnegotiated calls in the whole Dataspace.

The Participant database also holds the data that negotiated calls need, such as the system DID and the DSP address of each Connector, and the participant DIDs.
   
Both the Participant database and the security policy are made available to the Connectors over HTTPS or HTTP. HTTPS is preferred. This distributed set of data forms the global configuration. The integrity of the global configuration is guaranteed using digital signatures - the Registry, or the Registry Proxy that serves it, signs the global configuration, and the signature is verified by the Connectors.

The set of information that is needed to access the configuration source and to verify the downloaded global configuration is distributed to the Connectors using the configuration anchor. The configuration anchor is an XML file, and it is uploaded to the Connector by the Connector administrator during the initialization process. The Dataspace Operator is responsible for providing the configuration anchor to the new Participant organisations.

The Registry also runs the Issuer Service. The Issuer Service issues membership credentials to Participants and signs them with its own key, which is kept in the secret store. Before it issues a credential, it checks a claim that is signed with the X-Road signing key of the Participant, including the certificate chain and the OCSP response. The Issuer Service also publishes its DID document and the credential status lists. Connectors trust only the issuers that the global configuration lists. If the Issuer Service is not available, it cannot issue or renew credentials. Connectors keep using the data that it has published only for a limited time (see chapter 5).

For details on the Issuer Service, refer to \[[ARC-CS](#Ref_ARC-CS)\] sections 2.5 and 4.4, and \[[UG-CS](#Ref_UG-CS)\] sections 4.5 and 4.6. For Dataspace TLS certification authorities, refer to \[[UG-CS](#Ref_UG-CS)\] section 10.4.

For Registry components, refer to \[[ARC-CS](#Ref_ARC-CS)\] section 2.

For Registry roles, refer to \[[UG-CS](#Ref_UG-CS)\] section 2.

## 15 Connector

The main function of a Connector is to mediate requests in a way that preserves their evidential value. The Connector is connected to the public Internet from one side and to the information system within the organisation's internal network from the other side (refer to Figure 1 X-Road Security Architecture). The Connector is equipped with the functionality required to secure the message exchange between a client and a service provider.

For negotiated calls, a Connector also runs a Dataspace Protocol (DSP) control plane and an identity hub. The control plane agrees on access with other Connectors. The identity hub serves the DID documents of the Participants of the Connector and holds their membership credentials. Both have their own interfaces that other Connectors connect to from the Internet. The Issuer Service also connects to the identity hub, to deliver credentials. The messages of a call are still exchanged over the message transport, with mutual TLS and message signatures.

A Connector has one participant DID for each Participant that it serves in the Dataspace Protocol, and one system DID for the Connector itself. For details, refer to \[[ARC-G](#Ref_ARC-G)\] section 2.2.

A Connector instance is an independent and separately identifiable entity. A Connector identity consist of a server identifier (Participant id + server code). For each server identifier there may be multiple authentication certificates present locally, each of which must be unique. Several authentication certificates can be registered on the Registry for one server identifier. The Signer selects one usable certificate from them. In addition, each Connector has an address (DNS name or IP address) which is not required to be unique. The global configuration binds together the authentication certificate(s), server identifier and address. The server address and the common name or alternate subject names in the authentication certificate may be different. The Dataspace TLS certificate is different in this respect: its subject alternative name must contain the registered Connector address.

Messages transmitted over the public Internet are secured using digital signatures and TLS (HTTPS) encryption. On every message transport connection, the Connector verifies that the authentication certificate of the other Connector:

  * is issued by an approved certification authority
  * matches the authentication certificate registered to the Connector on the global configuration
  * has a valid OCSP response available.
  
If any of the above verifications fail, the message is not processed further and an error message is returned.

The service provider's Connector applies access control to incoming messages, thus ensuring that only those Participants (consumer information systems) that have been explicitly allowed access can access a service. For an unnegotiated call, it checks the access rights. For a negotiated call, it checks the agreement token (see chapter 7). Metadata services are an exception (see chapter 7.1). For access to monitoring queries, see chapter 17.3. Managing access rights of a service is the responsibility of the administrator of the service provider's Connector.

For Connector components, refer to \[[ARC-SS](#Ref_ARC-SS)\] section 2.

For Connector roles, refer to \[[UG-SS](#Ref_UG-SS)\] section 2.

## 16 Certificates and Keys Management

Only certificates issued by approved certification authorities can be used as authentication and signing certificates in X-Road. Approved certification authorities are defined on the Registry and the configuration is environment specific. It is possible to have multiple approved certification authorities within a Dataspace. 

Connector authentication key and certificate are stored on a software token. Registry and Connector signing keys and certificates can be stored on a software token or an HSM device. For details, refer to \[[ARC-SS](#Ref_ARC-SS)\] sections 2.6 and 2.12.

Connector authentication and signing certificate management can be partly automated using the \[[ACME](#Ref_ACME)\] protocol. However, the ACME protocol can be used only if the Certification Authority issuing the certificates supports it and the Dataspace Operator has enabled the use of the protocol on the Registry.

The signer component is responsible for managing signing keys and certificates. The signer is called by other components when creating signatures. The signer does not verify message signatures. The user interface also calls the signer when generating authentication and signing keys or certificate requests.

By default, X-Road utilises 2048 bit RSA keys as authentication and signing keys/certificates. Some country profiles set 3072 bits. ECDSA keys (secp256r1) are also supported. In version 8.0, a membership credential can be requested only with an RSA signing key (PKCS #1 v1.5). A Participant that signs with ECDSA gets no membership credential, so it cannot use negotiated calls. It therefore cannot call the services of a provider that has published a participant DID, except metadata services. The key length may be configured using the Connector system parameters. Longer keys may be utilised in X-Road without compatibility issues; 2k, 3k and 4k keys may be simultaneously utilised.

The TLS certificate of the administration application and the internal TLS certificate for connections with information systems are separate. By default, both are issued by the internal certification authority that is kept in the secret store (OpenBao). An administrator can replace the internal TLS certificate with one from another certification authority. The internal gRPC connections also use certificates from the internal certification authority.

### 16.1 Dataspace Certificates and Keys

A Connector uses a Dataspace TLS certificate for its Dataspace Protocol (DSP) and identity hub interfaces. The Registry uses one for the Issuer Service interfaces. These certificates have their own list of approved certification authorities on the Registry, separate from the list for authentication and signing certificates.

Dataspace TLS certificates can be obtained and renewed over ACME. The first enrolment needs an action from an administrator. The private key is kept in the secret store, not on an HSM. For details, refer to \[[ARC-G](#Ref_ARC-G)\] section 2.5 and \[[UG-CS](#Ref_UG-CS)\] sections 4.5.3 and 10.4.

Negotiated calls also use these keys and credentials:

  * The keys of the participant DIDs and of the system DID sign the tokens with which the Connector identifies itself to other Connectors. For details, refer to \[[ARC-G](#Ref_ARC-G)\] section 2.2.
  * The membership credential is signed with the key of the Issuer Service. It is valid for 30 days. By default, the Connector renews it 7 days before it expires.
  * The agreement token is signed with the token signing key of the service provider's Connector. For details, refer to \[[UG-SS](#Ref_UG-SS)\] section 26.

### 16.2 Key Storage

The keys of a software token are kept in the database of the Signer, encrypted with the token PIN.

The secret store (OpenBao) keeps the following:

  * token PINs,
  * the internal certification authority, which issues the certificates for gRPC and, by default, the administration and internal TLS certificates,
  * the administration, internal and management TLS keys,
  * message log keys,
  * ACME account keys,
  * DID keys,
  * client secrets of the token service of the identity hub,
  * the Dataspace TLS key,
  * the agreement token signing key,
  * the key of the Issuer Service.

Some keys are outside the secret store: the TLS key for global configuration download, the TLS key of OpenBao itself, and the GPG keyring for backups. With native packages, and in the Sidecar with its built-in secret store, the keys that unseal OpenBao and its root token are kept in files that only the `root` account can read. The credentials for ACME external account binding are in the configuration database of the Connector.

For details, refer to \[[ARC-TM](#Ref_ARC-TM)\] section 4, \[[ARC-SS](#Ref_ARC-SS)\] section 2.11 and \[[ARC-CS](#Ref_ARC-CS)\] section 2.9.

## 17 Monitoring

X-Road monitoring is conceptually split into environmental and operational monitoring. 

### 17.1 Environmental Monitoring
   
Environmental monitoring provides details of the Connectors such as operating system, memory, disk space, CPU load, running processes, installed packages, X-Road version information etc.

It is possible to limit the environmental monitoring data set that is returned to the central monitoring client. The limited data set includes certificate, operating system and X-Road version information.

X-Road does not provide a JMX interface for monitoring data.

For more in-depth technical details of the environmental monitoring architecture, refer to \[[ARC-ENVMON](#Ref_ARC-ENVMON)\].

### 17.2 Operational Monitoring

Operational monitoring is an optional component of the Connector. It collects data about request exchange between Connectors. The data includes, but is not limited to:

  * ID-s of the client and the service
  * various attributes of the message read from the message header
  * request and response timestamps
  * message size and processing time

The records can also include the identifier of the end user that the message carries. By default, the records are kept for 7 days.

For more in-depth technical details of the operation monitoring architecture, refer to \[[ARC-OPMOND](#Ref_ARC-OPMOND)\].

### 17.3 Controlling Access to Monitoring 

Queries for environmental monitoring data and for operational records are allowed from

  * a client that is the owner of the Connector
  * a central monitoring client (if any have been configured)
  
In addition, a regular client is allowed to query its own operational monitoring records - records that are associated with the client sending the query.

The central monitoring client is configured via Registry administrator user interface. Attempts to query environmental monitoring data from other clients result in an AccessDenied system response. A regular client that queries operational records gets only its own records.

Health data of operational monitoring is different: any client can query it. It holds statistics for the services of the Connector.

## 18 Privacy

Security best practice supports and facilitates privacy best practice. Privacy involves Personally Identifiable Information (PII) which is any data (including IP addresses) that allow the identification of a person, any data that the person has disclosed to a Dataspace Operator, or the person’s or other person’s data that are in their possession, including Personal data. 

Operators and Participants that process personal data with X-Road must comply with the General Data Protection Regulation (GDPR). It stipulates how personal data must be processed in any operation performed on personal data, including collection, recording, organization, storage, alteration, disclosure, granting access to personal data, consultation and retrieval, use of personal data, communication, cross-usage, combination, closure, erasure, destruction, or several of the aforementioned operations, regardless of the manner in which the operations are carried out or the means used. X-Road gives operators and Participants technical controls that support compliance. X-Road does not limit the data by itself.

When GDPR (or any other rule/regulation) must be applied, a Participant organisation is responsible for maintaining and operating its Connector(s) in a manner that is compliant with the rule/regulation. 

### 18.1 Purpose Limitation

Data must be communicated, processed and stored only for the specified, explicit and legitimate intended purposes and not in any manner that is incompatible with X-Road data purposes and X-Road security policy. The Participants and the Dataspace Operator are responsible for this. X-Road does not check the purpose of a request. Access rights limit which clients can use a service (see chapter 7).

X-Road data purposes and X-Road security policy are Participant organisation and Dataspace specific, and they may be influenced by local interpretations of both national and international legislation.

### 18.2 Data Minimisation

Data must be limited to what is adequate, relevant and necessary in relation to the purposes for which data are processed. The Participants are responsible for the content of their messages. The following defaults and controls affect the data that X-Road keeps:

  * The message log records message bodies by default. Some country profiles turn body logging off. It can be disabled on Connector level or for selected subsystems. Chapter 9 describes the effect on evidence.
  * Message log encryption is off by default.
  * By default, archived message log records are removed from the database after 30 days. The Connector administrator is responsible for the archive files.

## 19 Regulatory Compliance

Dataspace Operators and Participants must comply with the security requirements of the regulations that apply to them. These requirements depend on the Dataspace and on the organisation. The regulations and standards below are examples.

### 19.1 Common Regulations

Common European Union (EU) regulations and directives:

  * EIDAS – Regulation (EU) No 910/2014 of the European Parliament and of the Council of 23 July 2014 on electronic identification and trust services for electronic transactions in the internal market. Refer to \[[EIDAS](#Ref_EIDAS)\]. 
  * EIDAS amendment – Regulation (EU) 2024/1183 establishing the European Digital Identity Framework. It amends Regulation (EU) No 910/2014. Refer to \[[EIDAS-AM](#Ref_EIDAS-AM)\].
  * GDPR – General Data Protection Regulation (EU) 2016/679 of the European Parliament and of the Council of 27 April 2016 on the protection of natural persons with regard to the processing of personal data and on the free movement of such data. Refer to \[[GDPR](#Ref_GDPR)\].
  * NIS2 – Directive (EU) 2022/2555 on cybersecurity. It sets risk management and incident reporting duties for organisations in critical sectors. It is relevant for an operator whose organisation falls within its scope. Refer to \[[NIS2](#Ref_NIS2)\].

### 19.2 Environment and Country-Specific Regulations

Environment and country-specific regulations and standards:

  * Information Management Act (906/2019) – the Finnish act on information management in public administration. Refer to \[[FI-IMA](#Ref_FI-IMA)\].
  * Julkri – Finnish assessment criteria for information security in public administration, recommended by the Information Management Board. Refer to \[[JULKRI](#Ref_JULKRI)\].
  * E-ITS – the Estonian information security standard. Refer to \[[E-ITS](#Ref_E-ITS)\].
