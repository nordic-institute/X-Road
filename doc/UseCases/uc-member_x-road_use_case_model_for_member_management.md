# X-Road: Use Case Model for Participant Management
**Analysis**

Version: 1.11  
14.12.2026
<!--  63 pages -->
Doc. ID: UC-MEMBER


---


## Version history

 Date       | Version | Description                                                     | Author
 ---------- | ------- | --------------------------------------------------------------- | --------------------
 06.07.2015 | 0.1     | Initial draft                                                   | Anna Laaneväli
 18.08.2015 | 0.2     | Initial version                                                 | Anna Laaneväli
 31.08.2015 | 0.3     | Additions done                                                  | Anna Laaneväli
 21.09.2015 | 0.4     | Rewrite                                                         | Riin Saarmäe
 21.09.2015 | 1.0     | Editorial changes made                                          | Riin Saarmäe
 27.09.2015 | 1.1     | Summary use cases added; member class management use cases added; internal TLS certificate use cases added; global group use cases moved to [UC-SERVICE](#Ref_UC-SERVICE); use cases for management services updated. | Riin Saarmäe
 08.11.2015 | 1.2     | Minor corrections done                                          | Riin Saarmäe
 16.12.2015 | 1.3     | [UC MEMBER\_56](#2311-uc-member_56-add-a-subsystem-to-a-participant) and [UC MEMBER\_57](#2332-uc-member_57-register-the-management-service-provider-as-a-connector-client) added. Only subsystems (and not members) can be added and registered as security server clients. [UC MEMBER\_32](#2330-uc-member_32-view-the-configuration-for-management-services) and [UC MEMBER\_28](#2326-uc-member_28-handle-an-authentication-certificate-registration-request) updated. Minor corrections done.  | Riin Saarmäe
 24.11.2016 | 1.4     | XTE-297: Internal Servers tab is displayed to security server owner | Meril Vaht
 23.02.2017 | 1.6     | Converted to Github flavoured Markdown, added license text, adjusted tables and identification for better output in PDF | Toomas Mölder 
 06.03.2018 | 1.7     | Moved terms to term doc, added term doc reference and link, added internal MD-doc links | Tatu Repo
 06.02.2019 | 1.8     | Minor update to [UC_MEMBER\_48](#245-uc-member_48-register-a-connector-client) | Petteri Kivimäki
 25.08.2021 | 1.9     | Update X-Road references from version 6 to 7 | Caro Hautamäki
 06.11.2026 | 1.10    | [UC MEMBER\_22](#2320-uc-member_22-edit-the-address-of-a-connector) logs the events Edit security server and Edit security server failed; new [UC MEMBER\_58](#2343-uc-member_58-edit-the-did-of-a-participant-on-a-connector); [UC MEMBER\_06](#233-uc-member_06-view-the-connectors-owned-by-a-participant) and [UC MEMBER\_08](#235-uc-member_08-view-the-connectors-used-by-a-participant) display the member DID | Justas Samuolis
 14.12.2026 | 1.11    | Updated terminology: Connector, Registry, Registry Proxy, Participant and Dataspace | Egidijus Milierius

## Table of Contents

<!-- toc -->

- [License](#license)
- [1 Introduction](#1-introduction)
  * [1.1 Purpose](#11-purpose)
  * [1.2 Terms and Abbreviations](#12-terms-and-abbreviations)
  * [1.3 References](#13-references)
- [2 Use Case Model](#2-use-case-model)
  * [2.1 Summary Use Cases](#21-summary-use-cases)
    + [2.1.1 UC MEMBER\_01: Configure and Register a Connector](#211-uc-member_01-configure-and-register-a-connector)
    + [2.1.2 UC MEMBER\_02: Configure and Register a Subsystem of the Connector Owner as a Connector Client](#212-uc-member_02-configure-and-register-a-subsystem-of-the-connector-owner-as-a-connector-client)
    + [2.1.3 UC MEMBER\_03: Interface an Organisation with the X-Road System](#213-uc-member_03-interface-an-organisation-with-the-x-road-system)
  * [2.2 Actors](#22-actors)
  * [2.3 Registry Use Cases](#23-registry-use-cases)
    + [2.3.1 UC MEMBER\_04: View Participants](#231-uc-member_04-view-participants)
    + [2.3.2 UC MEMBER\_05: View the Details of a Participant](#232-uc-member_05-view-the-details-of-a-participant)
    + [2.3.3 UC MEMBER\_06: View the Connectors Owned by a Participant](#233-uc-member_06-view-the-connectors-owned-by-a-participant)
    + [2.3.4 UC MEMBER\_07: View the Subsystems of a Participant](#234-uc-member_07-view-the-subsystems-of-a-participant)
    + [2.3.5 UC MEMBER\_08: View the Connectors Used by a Participant](#235-uc-member_08-view-the-connectors-used-by-a-participant)
    + [2.3.6 UC MEMBER\_09: View the Management Requests Associated with a Participant](#236-uc-member_09-view-the-management-requests-associated-with-a-participant)
    + [2.3.7 UC MEMBER\_10: Add a Participant](#237-uc-member_10-add-a-participant)
    + [2.3.8 UC MEMBER\_11: Edit the Name of a Participant](#238-uc-member_11-edit-the-name-of-a-participant)
    + [2.3.9 UC MEMBER\_12: Add an Owned Connector to a Participant](#239-uc-member_12-add-an-owned-connector-to-a-participant)
    + [2.3.10 UC MEMBER\_13: Set Registration Request Status](#2310-uc-member_13-set-registration-request-status)
    + [2.3.11 UC MEMBER\_56: Add a Subsystem to a Participant](#2311-uc-member_56-add-a-subsystem-to-a-participant)
    + [2.3.12 UC MEMBER\_14: Delete a Participant's Subsystem](#2312-uc-member_14-delete-a-participants-subsystem)
    + [2.3.13 UC MEMBER\_15: Create a Connector Client Registration Request](#2313-uc-member_15-create-a-connector-client-registration-request)
    + [2.3.14 UC MEMBER\_16: Create a Connector Client Deletion Request](#2314-uc-member_16-create-a-connector-client-deletion-request)
    + [2.3.15 UC MEMBER\_17: View Connectors](#2315-uc-member_17-view-connectors)
    + [2.3.16 UC MEMBER\_18: View the Details of a Connector](#2316-uc-member_18-view-the-details-of-a-connector)
    + [2.3.17 UC MEMBER\_19: View the Clients of a Connector](#2317-uc-member_19-view-the-clients-of-a-connector)
    + [2.3.18 UC MEMBER\_20: View the Authentication Certificates of a Connector](#2318-uc-member_20-view-the-authentication-certificates-of-a-connector)
    + [2.3.19 UC MEMBER\_21: View the Management Requests of a Connector](#2319-uc-member_21-view-the-management-requests-of-a-connector)
    + [2.3.20 UC MEMBER\_22: Edit the Address of a Connector](#2320-uc-member_22-edit-the-address-of-a-connector)
    + [2.3.21 UC MEMBER\_23: Create an Authentication Certificate Registration Request](#2321-uc-member_23-create-an-authentication-certificate-registration-request)
    + [2.3.22 UC MEMBER\_24: Create an Authentication Certificate Deletion Request](#2322-uc-member_24-create-an-authentication-certificate-deletion-request)
    + [2.3.23 UC MEMBER\_25: Delete a Connector](#2323-uc-member_25-delete-a-connector)
    + [2.3.24 UC MEMBER\_26: Delete a Participant](#2324-uc-member_26-delete-a-participant)
    + [2.3.25 UC MEMBER\_27: Serve a Management Service Request](#2325-uc-member_27-serve-a-management-service-request)
    + [2.3.26 UC MEMBER\_28: Handle an Authentication Certificate Registration Request](#2326-uc-member_28-handle-an-authentication-certificate-registration-request)
    + [2.3.27 UC MEMBER\_29: Handle an Authentication Certificate Deletion Request](#2327-uc-member_29-handle-an-authentication-certificate-deletion-request)
    + [2.3.28 UC MEMBER\_30: Handle a Connector Client Registration Request](#2328-uc-member_30-handle-a-connector-client-registration-request)
    + [2.3.29 UC MEMBER\_31: Handle a Connector Client Deletion Request](#2329-uc-member_31-handle-a-connector-client-deletion-request)
    + [2.3.30 UC MEMBER\_32: View the Configuration for Management Services](#2330-uc-member_32-view-the-configuration-for-management-services)
    + [2.3.31 UC MEMBER\_33: Change the Management Service Provider](#2331-uc-member_33-change-the-management-service-provider)
    + [2.3.32 UC MEMBER\_57: Register the Management Service Provider as a Connector Client](#2332-uc-member_57-register-the-management-service-provider-as-a-connector-client)
    + [2.3.33 UC MEMBER\_34: View Management Requests](#2333-uc-member_34-view-management-requests)
    + [2.3.34 UC MEMBER\_35: View the Details of a Management Request](#2334-uc-member_35-view-the-details-of-a-management-request)
    + [2.3.35 UC MEMBER\_36: Approve an Authentication Certificate Registration Request](#2335-uc-member_36-approve-an-authentication-certificate-registration-request)
    + [2.3.36 UC MEMBER\_37: Approve a Connector Client Registration Request](#2336-uc-member_37-approve-a-connector-client-registration-request)
    + [2.3.37 UC MEMBER\_38: Decline a Registration Request](#2337-uc-member_38-decline-a-registration-request)
    + [2.3.38 UC MEMBER\_39: Revoke a Registration Request](#2338-uc-member_39-revoke-a-registration-request)
    + [2.3.39 UC MEMBER\_40: View Participant Classes](#2339-uc-member_40-view-participant-classes)
    + [2.3.40 UC MEMBER\_41: Add a Participant Class](#2340-uc-member_41-add-a-participant-class)
    + [2.3.41 UC MEMBER\_42: Edit the Description of a Participant Class](#2341-uc-member_42-edit-the-description-of-a-participant-class)
    + [2.3.42 UC MEMBER\_43: Delete a Participant Class](#2342-uc-member_43-delete-a-participant-class)
    + [2.3.43 UC MEMBER\_58: Edit the DID of a Participant on a Connector](#2343-uc-member_58-edit-the-did-of-a-participant-on-a-connector)
  * [2.4 Connector Use Cases](#24-connector-use-cases)
    + [2.4.1 UC MEMBER\_44: View Connector Clients](#241-uc-member_44-view-connector-clients)
    + [2.4.2 UC MEMBER\_45: View the Details of a Connector Client](#2425-uc-member_45-view-the-details-of-a-connector-client)
    + [2.4.3 UC MEMBER\_46: View the Internal Server Settings of a Connector Client](#2435-uc-member_46-view-the-internal-server-settings-of-a-connector-client)
    + [2.4.4 UC MEMBER\_47: Add a Client to the Connector](#244-uc-member_47-add-a-client-to-the-connector)
    + [2.4.5 UC MEMBER\_48: Register a Connector Client](#245-uc-member_48-register-a-connector-client)
    + [2.4.6 UC MEMBER\_49: Change a Connector Client's Internal Server Connection Type](#246-uc-member_49-change-a-connector-clients-internal-server-connection-type)
    + [2.4.7 UC MEMBER\_50: Add a Connector Client's Internal TLS Certificate](#247-uc-member_50-add-a-connector-clients-internal-tls-certificate)
    + [2.4.8 UC MEMBER\_51: Delete a Connector Client's Internal TLS Certificate](#248-uc-member_51-delete-a-connector-clients-internal-tls-certificate)
    + [2.4.9 UC MEMBER\_52: Unregister a Connector Client](#249-uc-member_52-unregister-a-connector-client)
    + [2.4.10 UC MEMBER\_53: Delete a Connector Client](#2410-uc-member_53-delete-a-connector-client)
  * [2.5 Common Use Cases](#25-common-use-cases)
    + [2.5.1 UC MEMBER\_54: Parse User Input](#251-uc-member_54-parse-user-input)
    + [2.5.2 UC MEMBER\_55: View Certificate Details](#252-uc-member_55-view-certificate-details)

<!-- tocstop -->

## License

This document is licensed under the Creative Commons Attribution-ShareAlike 3.0 Unported License. To view a copy of this license, visit http://creativecommons.org/licenses/by-sa/3.0/

## 1 Introduction


### 1.1 Purpose

The purpose of this document is to describe:

-   the management of Participants and Connectors in the Registry and

-   the management of Connector clients in the Connector.

This document does not include

-   use cases for service and access right management – these use cases are described in the document “X-Road: Use Case Model for Service Management” \[[UC-SERVICE](#Ref_UC-SERVICE)\];

-   use cases for security token, key and certificate management in the Connector – these use cases are described in the document “X-Road: Use Case Model for Connector Management” \[[UC-SS](#Ref_UC-SS)\].

The use cases include verifications that take place, and the main error conditions that may be encountered during the described process. The general system errors that may be encountered in most of the use cases (e.g., database connection errors or out of memory errors) are not described in this document.

The use cases assume that the X-Road software components involved in the use cases are installed and initialised (see \[[IG-CS](#Ref_IG-CS)\] and \[[IG-SS](#Ref_IG-SS)\]).

The use cases including a human actor (the *level* of the use case is *user task*) assume that the actor is logged in to the system and has the access rights required to carry out the use case.


### 1.2 Terms and Abbreviations

See X-Road terms and abbreviations documentation \[[TA-TERMS](#Ref_TERMS)\].

### 1.3 References

1.  <a id="Ref_IG-CS" class="anchor"></a>\[IG-CS\] X-Road 7. Central Server Installation Guide. Document ID: [IG-CS](../Manuals/ig-cs_x-road_6_central_server_installation_guide.md).

2.  <a id="Ref_IG-SS" class="anchor"></a>\[IG-SS\] X-Road 7. Security Server Installation Guide. Document ID: [IG-SS](../Manuals/ig-ss_x-road_v6_security_server_installation_guide.md).

3.  <a id="Ref_PR-MSERV" class="anchor"></a>\[PR-MSERV\] X-Road: Protocol for Management Services. Document ID: [PR-MSERV](../Protocols/pr-mserv_x-road_protocol_for_management_services.md).

4.  <a id="Ref_SPEC-AL" class="anchor"></a>\[SPEC-AL\] X-Road: Audit Log Events. Document ID: SPEC-AL.

5.  <a id="Ref_UC-GCONF" class="anchor"></a>\[UC-GCONF\] X-Road: Use Case Model for Global Configuration Distribution. Document ID: [UC-GCONF](uc-gconf_x-road_use_case_model_for_global_configuration_distribution_1.4_Y-883-8.md).

6.  <a id="Ref_UC-MESS" class="anchor"></a>\[UC-MESS\] X-Road: Use Case Model for Participant Communication. Document ID: [UC-MESS](uc-mess_x-road_member_communication_use_case_model.md).

7.  <a id="Ref_UC-SERVICE" class="anchor"></a>\[UC-SERVICE\] X-Road: Use Case Model for Service Management. Document ID: [UC-SERVICE](uc-service_x-road_use_case_model_for_service_management_1.6_Y-883-3.md).

8.  <a id="Ref_UC-SS" class="anchor"></a>\[UC-SS\] X-Road: Use Case Model for Connector Management. Document ID: [UC-SS](uc-ss_x-road_use_case_model_for_security_server_management_1.4_Y-883-4.md).

9.  <a id="Ref_UG-SS" class="anchor"></a>\[UG-SS\] X-Road: Connector User Guide. Document ID: [UG-SS](../Manuals/ug-ss_x-road_6_security_server_user_guide.md).

10. <a id="Ref_X509" class="anchor"></a>\[X509\] Internet X.509 Public Key Infrastructure Certificate and Certificate Revocation List (CRL) Profile, Internet Engineering Task Force, 2008.

11. <a id="Ref_TERMS" class="anchor"></a>\[TA-TERMS\] X-Road Terms and Abbreviations. Document ID: [TA-TERMS](../terms_x-road_docs.md).

## 2 Use Case Model


### 2.1 Summary Use Cases

The use cases in this section summarise the minimal set of actions that need to be performed to achieve the following goals:

-   set up and register a Connector;

-   register a subsystem of the Connector owner as a client of the Connector;

-   register a subsystem of another organisation as a client of the Connector.

The use cases do not describe the organisational aspects of these processes.


#### 2.1.1 UC MEMBER\_01: Configure and Register a Connector

**System**: X-Road system

**Level**: Summary

**Component:** Registry, Connector

**Actors**:

-   Registry administrator – the administrator of the Registry of the local Dataspace.

-   Connector administrator – the administrator of the Connector owned by the Participant who wishes to register it's subsystem as a Connector client.

**Brief Description**: Connector administrator installs, initialises and configures a Connector and obtains the signing certificate of the Connector owner and the authentication certificate of the Connector. Connector administrator initiates the registration of the Connector. Registry administrator completes the registration of the Connector.

**Preconditions**: The use case assumes that the organisation that owns the Connector is registered as a Participant (see [2.3.7](#237-uc-member_10-add-a-participant)).

**Postconditions**: The Connector is ready for registering clients and for exchanging X-Road messages.

**Trigger**: A Participant wishes to set up a Connector.

**Main Success Scenario**:

1.  Connector administrator installs and initialises a Connector following the instructions given in the document “X-Road 7. Security Server Installation Guide” \[[IG-SS](#Ref_IG-SS)\].

2.  Connector administrator adds one or more timestamping services for the Connector: UC SS\_07 \[[UC-SS](#Ref_UC-SS)\].

3.  Connector administrator configures the tokens, keys and certificates:

    -   connects the security tokens used for holding signing keys to the Connector and initialises the tokens;

    -   creates a signing key for the Connector owner and an authentication key for the Connector: UC SS\_28 \[[UC-SS](#Ref_UC-SS)\];

    -   creates the certificate signing requests for the created signing key and authentication key: UC SS\_29 \[[UC-SS](#Ref_UC-SS)\];

    -   forwards the certificate signing requests to an approved certification service provider and receives the corresponding certificates;

    -   imports the signing certificate and the authentication certificate: UC SS\_30 \[[UC-SS](#Ref_UC-SS)\].

4.  Connector administrator initiates the registration of the Connector:

    -   sends an authentication certificate registration request from the Connector: UC SS\_34 \[[UC-SS](#Ref_UC-SS)\] (the request is served by the Registry: [2.3.25](#2325-uc-member_27-serve-a-management-service-request)) and

    -   sends an authentication certificate registration request to the Dataspace Governance Authority via out-of-band means.

5.  Registry administrator completes the registration of the Connector:

    -   adds the Connector as an owned server to the Participant: [2.3.9](#239-uc-member_12-add-an-owned-connector-to-a-participant) and

    -   approves the registration requests: [2.3.35](#2335-uc-member_36-approve-an-authentication-certificate-registration-request).

    -   The Registry generates and distributes global configuration that contains the created registration relations between the Connector owner and the Connector, and between the Connector and the authentication certificate: UC GCONF\_18 \[[UC-GCONF](#Ref_UC-GCONF)\].

6.  Connector administrator waits for the Connector to update configuration: UC GCONF\_23 \[[UC-GCONF](#Ref_UC-GCONF)\] and verifies that the state of the Connector owner and the authentication certificate is *registered*: [2.4.1](#241-uc-member_44-view-connector-clients) and UC SS\_19 \[[UC-SS](#Ref_UC-SS)\].

7.  Connector administrator activates the authentication certificate: UC SS\_32 \[[UC-SS](#Ref_UC-SS)\].

**Extensions**: -

**Related information**: -


#### 2.1.2 UC MEMBER\_02: Configure and Register a Subsystem of the Connector Owner as a Connector Client

**System**: X-Road system

**Level**: Summary

**Component:** Registry, Connector

**Actors**:

-   Registry administrator – the administrator of the Registry of the local Dataspace.

-   Connector administrator – the administrator of the Connector owned by the Participant who wishes to register it's subsystem as a Connector client.

**Brief Description**: Connector administrator adds the subsystem as a Connector client and initiates the registration of the subsystem. Registry administrator completes the registration of the subsystem as the client of the Connector. Connector administrator configures the subsystem for using and/or providing services.

**Preconditions**: The use case assumes that the Connector is configured and registered: [2.1.1](#211-uc-member_01-configure-and-register-a-connector).

**Postconditions**: A subsystem of the Connector owner is registered as the Connector client and ready to use and/or provide X-Road services.

**Trigger**: The Connector owner wishes to use the Connector to use or provide X-Road services.

**Main Success Scenario**:

1.  Connector administrator adds a subsystem of the Connector owner as a client of the Connector: [2.4.4](#244-uc-member_47-add-a-client-to-the-connector).

2.  Connector administrator initiates the registration of the subsystem:

    -   sends a Connector client request from the Connector: [2.4.5](#245-uc-member_48-register-a-connector-client) (the request is served by the Registry: [2.3.25](#2325-uc-member_27-serve-a-management-service-request)) and

    -   sends a Connector client request to the Dataspace Governance Authority via out-of-band means.

3.  Registry administrator completes the registration of the subsystem:

    -   creates a Connector client registration request: [2.3.13](#2313-uc-member_15-create-a-connector-client-registration-request) and

    -   approves the registration requests: [2.3.36](#2336-uc-member_37-approve-a-connector-client-registration-request).

    -   The Registry generates and distributes global configuration that contains the created registration relation between the Connector and the subsystem: UC GCONF\_18 \[[UC-GCONF](#Ref_UC-GCONF)\].

4.  Connector administrator waits for the Connector to update configuration: UC GCONF\_23 \[[UC-GCONF](#Ref_UC-GCONF)\] and verifies that the state of the subsystem is *registered*: [2.4.1](#241-uc-member_44-view-connector-clients).

5.  In case the subsystem is used in the service client role, Connector administrator configures the settings for internal server communication: [2.4.6](#246-uc-member_49-change-a-connector-clients-internal-server-connection-type), and adds internal TLS certificates to the subsystem if HTTPS connection is used: [2.4.7](#247-uc-member_50-add-a-connector-clients-internal-tls-certificate).

6.  In case the subsystem is used in the service provider role, Connector administrator:

    -   adds internal TLS certificates to the subsystem if HTTPS connection is used to communicate with the internal servers: [2.4.7](#247-uc-member_50-add-a-connector-clients-internal-tls-certificate) and

    -   configures the services and access rights: \[[UC-SERVICE](#Ref_UC-SERVICE)\].

**Extensions**: -

**Related information**: -


#### 2.1.3 UC MEMBER\_03: Interface an Organisation with the X-Road System

**System**: X-Road system

**Level**: Summary

**Component:** Registry, Connector

**Actors**:

-   Registry administrator – the administrator of the Registry of the local Dataspace.

-   Connector administrator – the administrator of the Connector that the organisation wants to use for using or providing X-Road services.

-   Organisation – an organisation that wishes to start providing services on the X-Road or to use services provided by Participants.

**Brief Description**: Connector administrator adds the organisation's subsystem as a Connector client and configures the signing keys and certificates of the organisation. Connector administrator initiates the registration of the organisation's subsystem. The registration is completed by Registry administrator. Connector administrator configures the subsystem for using and/or providing services.

**Preconditions**: The use case assumes that the organisation uses Connector hosting services provided by another organisation and that the used Connector is registered in the Registry.

**Postconditions**: A subsystem of the organisation is registered as the Connector client and ready to use and/or provide X-Road services.

**Trigger**: An organisation wishes to start providing services on the X-Road or to use services provided by Participants.

**Main Success Scenario**:

1.  Registry administrator registers the organisation as a Participant: [2.3.7](#237-uc-member_10-add-a-participant).

2.  Connector administrator adds the organisation's subsystem as a client of the Connector: [2.4.4](#244-uc-member_47-add-a-client-to-the-connector).

3.  Connector administrator configures the tokens, keys and certificates for the organisation's subsystem:

    -   connects the security tokens used for holding signing keys of the organisation to the Connector and initialises the tokens;

    -   creates a signing key for the organisation: UC SS\_28 \[[UC-SS](#Ref_UC-SS)\];

    -   creates the certificate signing requests for the created signing key: UC SS\_29 \[[UC-SS](#Ref_UC-SS)\];

    -   forwards the certificate signing request to the organisation. The organisation forwards the certificate signing request to an approved certification service provider, receives the corresponding signing certificate and forwards the certificate to Connector administrator.

    -   Connector administrator imports the signing certificate to the Connector: UC SS\_30 \[[UC-SS](#Ref_UC-SS)\].

4.  Connector administrator initiates the registration of the organisation's subsystem:

    -   sends a Connector client request from the Connector: [2.4.5](#245-uc-member_48-register-a-connector-client) (the request is served by the Registry: [2.3.25](#2325-uc-member_27-serve-a-management-service-request)) and

    -   sends a Connector client request to the Dataspace Governance Authority via out-of-band means.

5.  Registry administrator completes the registration of the organisation's subsystem:

    -   creates a Connector client registration request: [2.3.13](#2313-uc-member_15-create-a-connector-client-registration-request) and

    -   approves the registration requests: [2.3.36](#2336-uc-member_37-approve-a-connector-client-registration-request).

    -   The Registry generates and distributes global configuration that contains the created registration relation between the Connector and the subsystem: UC GCONF\_18 \[[UC-GCONF](#Ref_UC-GCONF)\].

6.  Connector administrator waits for the Connector to update configuration: UC GCONF\_23 \[[UC-GCONF](#Ref_UC-GCONF)\] and verifies that the state of the organisation's subsystem is *registered*: [2.4.1](#241-uc-member_44-view-connector-clients).

7.  In case the organisation's subsystem is used in the service client role, Connector administrator configures the settings for internal server communication: [2.4.6](#246-uc-member_49-change-a-connector-clients-internal-server-connection-type), and adds internal TLS certificates to the subsystem if HTTPS connection is used: [2.4.7](#247-uc-member_50-add-a-connector-clients-internal-tls-certificate).

8.  In case the organisation's subsystem is used in the service provider role, Connector administrator

    -   adds internal TLS certificates to the subsystem if HTTPS connection is used to communicate with the internal servers: [2.4.7](#247-uc-member_50-add-a-connector-clients-internal-tls-certificate) and

    -   configures the services and access rights: \[[UC-SERVICE](#Ref_UC-SERVICE)\].

**Extensions**: -

**Related information**: -


### 2.2 Actors

The use case model for Participant management includes the following actors.

-   **Connector administrator** – a person responsible for managing the Connector.

-   **Registry administrator** – a person responsible for managing the Registry.

-   **Connector** – a Connector that sends management service requests to the Registry. The authentication certificate deletion requests, and Connector client registration and deletion requests are forwarded to the Registry by the Management Connector. The authentication certificate registration request is sent directly to the Registry by the Connector that the certificate is to be registered for.

-   **Management Connector** – a Connector that has the management services' provider for this Dataspace registered as a Connector client.

Relationships between the actors, systems and use cases are described in [Figure 1](#Ref_Use_case_diagram_for_member_management).


<a id="Ref_Use_case_diagram_for_member_management" class="anchor"></a>
![](img/uc-member_use_case_diagram_for_participant_management.svg)

Figure 1. Use case diagram for Participant management


### 2.3 Registry Use Cases


#### 2.3.1 UC MEMBER\_04: View Participants

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator views the list of Participants.

**Preconditions**: -

**Postconditions**: The list of Participants has been displayed to Registry administrator.

**Trigger**: -

**Main Success Scenario**:

1.  Registry administrator selects to view the list of Participants.

2.  System displays the number of Participants and the following information for each Participant:

    -   the name of the Participant;

    -   the Participant Class of the Participant;

    -   the Participant Code of the Participant.

    The following user action options are displayed:

    -   add a Participant: [2.3.7](#237-uc-member_10-add-a-participant);

    -   view the details of a Participant: [2.3.2](#232-uc-member_05-view-the-details-of-a-participant).

**Extensions**: -

**Related information**: -


#### 2.3.2 UC MEMBER\_05: View the Details of a Participant

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator views the details of a Participant.

**Preconditions**: -

**Postconditions**: The details of a Participant have been displayed to Registry administrator

**Trigger**: -

**Main Success Scenario**:

1.  Registry administrator selects to view the details of a Participant.

2.  System displays the following information:

    -   the name of the Participant;

    -   the Participant Class of the Participant;

    -   the Participant Code of the Participant.

    The following user action options are displayed:

    -   edit the name of the Participant: [2.3.8](#238-uc-member_11-edit-the-name-of-a-participant);

    -   view the Connectors owned by the Participant: [2.3.3](#233-uc-member_06-view-the-connectors-owned-by-a-participant);

    -   view the global group membership of the Participant: see UC SERVICE\_36 \[[UC-SERVICE](#Ref_UC-SERVICE)\];

    -   view the subsystems of the Participant: [2.3.4](#234-uc-member_07-view-the-subsystems-of-a-participant);

    -   view the Connectors where the Participant or the Participant's subsystems are registered as Connector clients: [2.3.5](#235-uc-member_08-view-the-connectors-used-by-a-participant);

    -   view the management requests associated with the Participant: [2.3.6](#236-uc-member_09-view-the-management-requests-associated-with-a-participant);

    -   delete the Participant: [2.3.24](#2324-uc-member_26-delete-a-participant).

**Extensions**: -

**Related information**: -


#### 2.3.3 UC MEMBER\_06: View the Connectors Owned by a Participant

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator views the list of Connectors owned by the Participant.

**Preconditions**: -

**Postconditions**: The list of Connectors that are owned by the Participant has been displayed to Registry administrator.

**Trigger**: -

**Main Success Scenario**:

1.  Registry administrator selects to view the Connectors owned by a Participant.

2.  System displays the list of Connectors. For each server, the Connector Code and the DID of the Participant on that server are displayed. If the Participant has no DID on the server, a dash is displayed instead. If the host of the DID does not match the address of the Connector, a warning is displayed with the DID. The following user action options are displayed:

    -   create an authentication certificate registration request for adding an owned Connector for the Participant: [2.3.9](#239-uc-member_12-add-an-owned-connector-to-a-participant);

    -   view the details of a Connector owned by the Participant: [2.3.16](#2316-uc-member_18-view-the-details-of-a-connector);

    -   edit the DID of the Participant on a Connector: [2.3.43](#2343-uc-member_58-edit-the-did-of-a-participant-on-a-connector).

**Extensions**: -

**Related information**: -


#### 2.3.4 UC MEMBER\_07: View the Subsystems of a Participant

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator views the list of a Participant's subsystems.

**Preconditions**: -

**Postconditions**: The list of Participant's subsystems has been displayed to Registry administrator.

**Trigger**: -

**Main Success Scenario**:

1.  Registry administrator selects to view the subsystems of a Participant.

2.  System displays the list of subsystems of the Participant. The following information is displayed for each subsystem:

    -   the code of the subsystem;

    -   the code of the Connector where the subsystem is registered as the Connector client.

    The following user action options are displayed:

    -   add a subsystem to the Participant [2.3.11](#2311-uc-member_56-add-a-subsystem-to-a-participant);

    -   delete a subsystem that is not registered as a client to any Connectors: [2.3.12](#2312-uc-member_14-delete-a-participants-subsystem).

**Extensions**: -

**Related information**: -


#### 2.3.5 UC MEMBER\_08: View the Connectors Used by a Participant

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator views the list of Connectors where the Participant's subsystems are registered as Connector clients.

**Preconditions**: -

**Postconditions**: The list of Connectors used by the subsystems of the Participant have been displayed to Registry administrator.

**Trigger**: -

**Main Success Scenario**:

1.  Registry administrator selects to view the Connectors used by a Participant.

2.  The system displays the list of Connectors that have the Participant's subsystems registered as Connector clients. The following information is displayed for each Connector:

    -   the code of the Connector;

    -   the DID of the Participant on the Connector, or a dash if the Participant has no DID on the server; a warning is displayed with the DID if its host does not match the address of the Connector;

    -   the code of the subsystem that is the client of the Connector;

    -   the name of the owner of the Connector.

    The following user action options are displayed:

    -   view the details of the Connector that has a subsystem of the Participant registered as a Connector client: [2.3.16](#2316-uc-member_18-view-the-details-of-a-connector);

    -   view the details of the owner of the Connector that has the a subsystem of the Participant registered as a Connector client: [2.3.2](#232-uc-member_05-view-the-details-of-a-participant);

    -   create a Connector client registration request for registering a subsystem of the Participant as a client to a Connector: [2.3.13](#2313-uc-member_15-create-a-connector-client-registration-request);

    -   create a Connector client deletion request to delete the registration of a Participant's subsystem as a client of a Connector: [2.3.14](#2314-uc-member_16-create-a-connector-client-deletion-request);

    -   edit the DID of the Participant on the Connector: [2.3.43](#2343-uc-member_58-edit-the-did-of-a-participant-on-a-connector).

**Extensions**: -

**Related information**: -


#### 2.3.6 UC MEMBER\_09: View the Management Requests Associated with a Participant

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator views the list of management requests that are associated with a Participant.

**Preconditions**: -

**Postconditions**: The management requests associated with the Participant have been displayed to Registry administrator.

**Trigger**: -

**Main Success Scenario**:

1.  Registry administrator selects to view management requests associated with the Participant.

2.  System displays the list of management requests that concern the Participant's Connectors or subsystems. The following information is displayed for each management request:

    -   the identifier of the request;

    -   the type of the request;

    -   the date and time of when the request was saved in the system configuration;

    -   the status of the request.

    The following user action options are displayed:

    -   view the details of a request associated with the Participant: [2.3.34](#2334-uc-member_35-view-the-details-of-a-management-request).

**Extensions**: -

**Related information**:

-   The protocol for management services is described the document “X-Road: Protocol for Management Services” \[[PR-MSERV](#Ref_PR-MSERV)\].


#### 2.3.7 UC MEMBER\_10: Add a Participant

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief description**: Registry administrator registers an organisation as a Participant.

**Preconditions**:

-   The organisation has concluded the agreement required by the Dataspace Governance Authority to become a Participant.

-   At least one Participant Class is described in the system configuration.

**Postcondition**: An audit log record for the event is created.

**Trigger:** An organisation has been approved for joining the X-Road by the Dataspace Governance Authority.

**Main success scenario**:

1.  Registry administrator selects to add a Participant.

2.  Registry administrator inserts the following information:

    -   the name of the organisation;

    -   the Participant Class of the organisation and

    -   the Participant Code of the organisation.

3.  System parses the user input: [2.5.1](#251-uc-member_54-parse-user-input).

4.  System verifies that an organisation with the inserted Participant Class and Participant Code combination is not already a Participant.

5.  System saves the added Participant information to system configuration.

6.  System displays the message: “Successfully added Participant with Participant Class 'X' and Participant Code 'Y'.”, where “X” is the inserted Participant Class and “Y” the inserted Participant Code.

7.  System logs the event “Add member” to the audit log.

**Extensions:**

3a. The parsing of the user input terminated with an error message.

- 3a.1. System displays the error message: “Failed to add Participant: X”, where X is the termination message of the parsing process.

- 3a.2. System logs the event “Add member failed” to the audit log.

- 3a.3. Registry administrator selects to reinsert the Participant information. Use case continues from step 3.

    - 3a.3a. Registry administrator selects to terminate the use case.

4a. A Participant with the inserted Participant Class and Participant Code combination already exists.

- 4a.1. System displays the error message “Failed to add Participant: Participant with class X and code Y already exists”, where “X” is the Participant Class and “Y” is the Participant Code that was inserted.

- 4a.2. System logs the event “Add member failed” to the audit log.

- 4a.3 Registry administrator selects to reinsert the Participant information. Use case continues from step 3.

    - 4a.3a. Registry administrator selects to terminate the use case.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].


#### 2.3.8 UC MEMBER\_11: Edit the Name of a Participant

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief description**: Registry administrator edits the name of a Participant.

**Precondition**: -

**Postcondition**: An audit log record for the event is created.

**Trigger**: The name of a Participant needs to be changed.

**Main success scenario**:

1.  Registry administrator selects to edit the name of a Participant.

2.  Registry administrator inserts the name.

3.  System parses the user input: [2.5.1](#251-uc-member_54-parse-user-input).

4.  System saves the changes.

5.  System logs the event “Edit member name” to the audit log.

**Extensions**:

3a. The parsing of the user input terminated with an error message.

- 3a.1. System displays the error message: “Failed to edit Participant: X”, where X is the termination message of the parsing process.

- 3a.2. System logs the event “Edit member name failed” to the audit log.

- 3a.3. Registry administrator selects to reinsert the Participant information. Use case continues from step 3.

    - 3a.3a. Registry administrator selects to terminate the use case.

**Related information:**

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].


#### 2.3.9 UC MEMBER\_12: Add an Owned Connector to a Participant

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator creates an authentication certificate registration request.

**Preconditions**: Registry administrator is in possession of the information (authentication certificate and Connector Code) needed to register the Connector for the Participant.

**Postconditions**: -

**Trigger**: The owner of the Connector has forwarded a request for registering a Connector to the Dataspace Governance Authority. The request must include the authentication certificate and the code of the Connector.

**Main Success Scenario**:

1.  Registry administrator selects to add an owned Connector to a Participant.

2.  System displays the authentication certificate registration request, prefilling the known values.

3.  Registry administrator inserts the Connector Code.

4.  Registry administrator uploads the authentication certificate file from the local file system.

5.  Registry administrator submits the request.

6.  System verifies that the uploaded file is in PEM or DER format and is an authentication certificate (certificate is an authentication certificate, if it has *ExtendedKeyUsage* extension which contains *ClientAuthentication* or if it has *keyUsage* extension which has *digitalSignature*, *keyEncipherment* or *dataEncipherment* bit set); and displays the message “Certificate imported successfully”.

7.  System parses the user input: [2.5.1](#251-uc-member_54-parse-user-input).

8.  System verifies that no other authentication certificate registration request have been created in the Registry for this authentication certificate. The previously created requests that are in the *revoked* or *declined* state are not included in this verification.

9.  System verifies that a Connector with the entered code is not already registered as an owned server for the Participant.

10. System saves the authentication certification registration request and sets the status of the request: [2.3.10](#2310-uc-member_13-set-registration-request-status).

11. System displays the message “Request of adding authentication certificate to new Connector 'X' added successfully”, where “X” is the X-Road identifier of the Connector.

12. System logs the event “Add security server” to the audit log.

**Extensions**:

5a. Registry administrator decides not to submit the request and terminates the use case.

6a. The uploaded file is not in PEM or DER format.

  - 6a.1. System displays the error message: “Failed to import authentication certificate: Incorrect file format. Only PEM and DER files allowed.”.

  - 6a.2. Registry administrator selects to re-upload the authentication certificate. Use case continues from step 5.

    - 6a.2a. Registry administrator selects to terminate the use case.

6b. The uploaded certificate is not an authentication certificate.

  - 6b.1. System displays the error message: “Failed to import authentication certificate: This certificate cannot be used for authentication.”.

  - 6b.2. Registry administrator selects to re-upload the authentication certificate. Use case continues from step 5.

    - 6b.2a. Registry administrator selects to terminate the use case.

7a. The parsing of the user input terminated with an error message.

  - 7a.1. System displays the error message “Failed to add new owned server request: X”, where “X” is the termination message of the parsing process.

  - 7a.2. System logs the event “Add security server failed” to the audit log.

  - 7a.3 Registry administrator selects to reinsert the server code. Use case continues from step 5.

    - 7a.3a. Registry administrator selects to terminate the use case.

8a. The authentication certificate is already registered or submitted for registration with another authentication certificate registration request.

  - 8a.1. System displays the error message “Failed to add new owned server request: Certificate is already submitted for registration with request 'X'”, where “X” is the identifier of the registration request that contains the certificate.

  - 8a.2. System logs the event “Add security server failed” to the audit log.

  - 8a.3 Registry administrator selects to re-upload the authentication certificate. Use case continues from step 5.

    - 8a.3a. Registry administrator selects to terminate the use case.

9a. A Connector with the submitted code is already registered as an owned server for the Participant

  - 9a.1. System displays the error message “Failed to add new owned server request: Server with owner class 'X', owner code 'Y' and server code 'Z' already exists.”, where “X” is the Participant Class and “Y” the Participant Code of the Participant the Connector is being added to and “Z” is the inserted server code.

  - 9a.2. System logs the event “Add security server failed” to the audit log.

  - 9a.3 Registry administrator selects to reinsert the server code. Use case continues from step 5.

    - 9a.3a. Registry administrator selects to terminate the use case.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].

-   The protocol for management services is described the document “X-Road: Protocol for Management Services” \[[PR-MSERV](#Ref_PR-MSERV)\].


#### 2.3.10 UC MEMBER\_13: Set Registration Request Status

**System**: Registry

**Level**: Subfunction

**Component:** Registry

**Actor**: -

**Brief Description**: System looks for complementary request of the saved request. If one is found, the status of the requests is set to *submitted for approval*. If not, the status of the saved request is set to *waiting*.

**Preconditions**: -

**Postconditions**: The status of the saved request is set.

**Triggers**:

-   Step 10 of [2.3.9](#239-uc-member_12-add-an-owned-connector-to-a-participant).

-   Step 6 of [2.3.13](#2313-uc-member_15-create-a-connector-client-registration-request).

-   Step 6 of [2.3.21](#2321-uc-member_23-create-an-authentication-certificate-registration-request).

-   Step 11 of [2.3.26](#2326-uc-member_28-handle-an-authentication-certificate-registration-request).

-   Step 6 of [2.3.28](#2328-uc-member_30-handle-a-connector-client-registration-request).

**Main Success Scenario**:

1.  System verifies that a complementary request for the saved request exists in the system.

2.  System sets the state of the saved request and the complementary request to *submitted for approval*.

3.  System adds the complementary request identifier to both of the registration requests.

**Extensions**:

1a. A complementary request for the saved request does not exist in the system.

  - 1a.1. System sets the status of the saved request to *waiting*.

  - 1a.2. Use case terminates.

**Related information**: -


#### 2.3.11 UC MEMBER\_56: Add a Subsystem to a Participant

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief description**: Registry administrator adds a subsystem to a Participant.

**Preconditions**: -

**Postcondition**: An audit log record for the event is created.

**Trigger:** -

**Main success scenario**:

1.  Registry administrator selects to add a subsystem to a Participant.

2.  Registry administrator inserts the code of the subsystem.

3.  System parses the user input: [2.5.1](#251-uc-member_54-parse-user-input).

4.  System verifies that a subsystem with the inserted code is not already saved for this Participant in the system configuration.

5.  System saves the added subsystem to system configuration.

6.  System logs the event “Add subsystem” to the audit log.

**Extensions:**

3a. The parsing of the user input terminated with an error message.

  - 3a.1. System displays the termination message of the parsing process.

  - 3a.2. System logs the event “Add subsystem failed” to the audit log.

  - 3a.3. Registry administrator selects to reinsert the subsystem code. Use case continues from step 3.

    - 3a.3a. Registry administrator selects to terminate the use case.

4a. The Participant already has a subsystem with the inserted code.

  - 4a.1. System displays the error message “Failed to add subsystem: Subsystem 'X' already exists”, where “X” is the inserted subsystem code.

  - 4a.2. System logs the event “Add subsystem failed” to the audit log.

  - 4a.3 Registry administrator selects to reinsert the Participant information. Use case continues from step 3.

    - 4a.3a. Registry administrator selects to terminate the use case.

**Related information:**

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].


#### 2.3.12 UC MEMBER\_14: Delete a Participant's Subsystem

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief description**: Registry administrator deletes a subsystem of a Participant.

**Precondition**: The subsystem is not registered as a Connector client.

**Postcondition**: -

**Trigger**: -

**Main success scenario**:

1.  Registry administrator selects to delete a subsystem of a Participant.

2.  System prompts for confirmation.

3.  Registry administrator confirms.

4.  System verifies that the subsystem is a member of one or more global groups and deletes the respective group membership records from the system configuration.

5.  System deletes the subsystem from the system configuration.

6.  System logs the event “Delete subsystem” to the audit log.

**Extensions:**

3a. Registry administrator selects not to delete the subsystem and terminates the use case.

4a. The subsystem is not a member of any global groups.

  - 4a.1. Use case continues from step 5.

**Related information:**

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].


#### 2.3.13 UC MEMBER\_15: Create a Connector Client Registration Request

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator creates a Connector client registration request for registering a Participant's subsystem as a client of a Connector.

**Preconditions**: Registry administrator is in possession of the information (the X-Road identifier of the client to be registered and the X-Road identifier of the Connector) needed to register a Participant's subsystem as a client of a Connector.

**Postconditions**: -

**Trigger**: The Participant has forwarded a request for registering as a Connector client to the Dataspace Governance Authority.

**Main Success Scenario**:

1.  Registry administrator selects to create a Connector client registration request for a Participant's subsystem.

2.  System displays the Connector client registration request, prefilling the known values.

3.  Registry administrator inserts the information needed to create the registration request – the X-Road identifiers of the client and the Connector (unless prefilled by the system) and submits the request.

4.  System parses the user input: [2.5.1](#251-uc-member_54-parse-user-input).

5.  System verifies that the client is not already registered as a client of the Connector.

6.  System verifies that no other Connector client registration request containing the submitted information have been created in the Registry. The previously created requests that are in the *revoked* or *declined* state are not included in this verification.

7.  System saves the Connector client registration request and sets the status of the request: [2.3.10](#2310-uc-member_13-set-registration-request-status).

8.  System verifies that the subsystem inserted to the registration request as the client does not already exists for the Participant and saves the subsystem information to the system configuration.

9.  System displays the message “Request of adding client 'X' to Connector 'Y' added successfully”, where “X” is the X-Road identifier of the Connector.

10. System logs the event “Register member as security server client” to the audit log.

**Extensions**:

3a. Registry administrator selects not to submit the request and terminates the use case.

4a. The parsing of the user input terminated with an error message.

  - 4a.1. System displays the error message “Failed to add new server client request: X”, where “X” is the termination message of the parsing process.

  - 4a.2. System logs the event “Register member as security server client failed” to the audit log.

  - 4a.3 Registry administrator selects to reinsert the information. Use case continues from step 4.

    - 4a.3a. Registry administrator selects to terminate the use case.

5a. The inserted client is already registered as a client of the Connector.

  -  5a.1. System displays the error message: Failed to add new server client request: 'X' has already been registered as a client to Connector 'Y'”, where “X” is the X-Road identifier of the client and “Y” is the X-Road identifier of the Connector.

  - 5a.2. System logs the event “Register member as security server client failed” to the audit log.

  - 5a.3. Registry administrator selects to reinsert the information needed to create the registration request. Use case continues from step 4.

    - 5a.3a. Registry administrator selects to terminate the use case.

6a. A request for registering the client to the Connector has already been created.

  - 6a.1. System displays the error message: “Failed to add new server client request: A request for registering 'X', as a client to Connector 'Y' has already been submitted (Z, request ID: 'ZZ')'”, where

    -   “X” is the X-Road identifier of the client,

    -   “Y” is the X-Road identifier of the Connector,

    -   “Z” is the date and time of when the existing request was saved to the system configuration and

    -   “ZZ” is the identifier of the existing request.

  - 6a.2. System logs the event “Register member as security server client failed” to the audit log.

  - 6a.3. Registry administrator selects to reinsert the information needed to create the registration request. Use case continues from step 4.

    - 6a.3a. Registry administrator selects to terminate the use case.

8a. A subsystem code was not inserted or a subsystem with the inserted code already exists for this Participant.

- 8a.1. The use case continues from step 8.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].

-   The protocol for management services is described the document “X-Road: Protocol for Management Services” \[[PR-MSERV](#Ref_PR-MSERV)\].


#### 2.3.14 UC MEMBER\_16: Create a Connector Client Deletion Request

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator creates a Connector client deletion request to delete the registration of a client of a Connector.

**Preconditions**: Registry administrator is in possession of the information (the X-Road identifier of the client to be deleted and the X-Road identifier of the Connector) needed to delete the registration of a Participant's subsystem as a client of a Connector.

**Postconditions**: -

**Trigger**: The Participant has forwarded a request for deleting the registration to the Dataspace Governance Authority.

**Main Success Scenario**:

1.  Registry administrator selects to create a Connector client deletion request for a subsystem of a Participant.

2.  System displays a prefilled Connector client deletion request.

3.  Registry administrator submits the request.

4.  System saves the request and deletes the registration relation between the client and the Connector.

5.  System displays the message: “Request of deleting client 'X' from Connector 'Y' added successfully”, where “X” is the X-Road identifier of the subsystem and “Y” is the X-Road identifier of the Connector.

6.  System logs the event “Unregister member as security server client” to the audit log.

**Extensions**:

3a. Registry administrator selects to terminate the use case.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].

-   The protocol for management services is described the document “X-Road: Protocol for Management Services” \[[PR-MSERV](#Ref_PR-MSERV)\].


#### 2.3.15 UC MEMBER\_17: View Connectors

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator views the information about Connectors that are registered in the Registry.

**Preconditions**: -

**Postconditions**: The information about registered Connectors has been displayed to Registry administrator.

**Trigger**: -

**Main Success Scenario**:

1.  Registry administrator selects to view Connectors.

2.  System displays the list of Connectors registered in the Registry. The following information is displayed for each Connector:

    -   the Connector Code;

    -   the name, Participant Class and Participant Code of the Connector owner.

    The following user action options are displayed:

    -   view the details of a Connector: [2.3.16](#2316-uc-member_18-view-the-details-of-a-connector).

**Extensions**: -

**Related information**: -


#### 2.3.16 UC MEMBER\_18: View the Details of a Connector

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator views the detailed information about a Connector that is registered in the Registry.

**Preconditions**: -

**Postconditions**: The information about a registered Connector has been displayed to Registry administrator.

**Trigger**: -

**Main Success Scenario**:

1.  Registry administrator selects to view the details of a Connector.

2.  System displays the detailed information about a Connector registered in the Registry. The following information is displayed:

    -   the name, Participant Class and Participant Code of the Connector owner;

    -   the Connector Code;

    -   the date and time of when the Connector was registered (the registration request was approved);

    -   the address of the Connector.

    The following user action options are displayed:

    -   view the clients of the Connector: [2.3.17](#2317-uc-member_19-view-the-clients-of-a-connector);

    -   view the authentication certificates of the Connector: [2.3.18](#2318-uc-member_20-view-the-authentication-certificates-of-a-connector);

    -   view the management requests associated with the Connector: [2.3.19](#2319-uc-member_21-view-the-management-requests-of-a-connector);

    -   edit the address of the Connector: [2.3.20](#2320-uc-member_22-edit-the-address-of-a-connector);

    -   delete the Connector: [2.3.23](#2323-uc-member_25-delete-a-connector).

**Extensions**: -

**Related information**: -


#### 2.3.17 UC MEMBER\_19: View the Clients of a Connector

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator views the list of clients registered to a Connector, excluding the Connector owner.

**Preconditions**: -

**Postconditions**: The list of clients registered to the Connector has been displayed to Registry administrator.

**Trigger**: -

**Main Success Scenario**:

1.  Registry administrator selects to view the clients of a Connector.

2.  System displays the list of clients registered to the Connector, excluding the Connector owner. The following information is displayed for each client:

    -   the name of the client;

    -   the Participant Class of the client;

    -   the Participant Code of the client;

    -   the subsystem code of the client.

    The following user action options are displayed:

    -   view the details of a client registered to the Connector: [2.3.2](#232-uc-member_05-view-the-details-of-a-participant);

    -   add a client to the Connector: [2.3.13](#2313-uc-member_15-create-a-connector-client-registration-request);

    -   remove a client from the Connector: [2.3.14](#2314-uc-member_16-create-a-connector-client-deletion-request).

**Extensions**: -

**Related information**: -


#### 2.3.18 UC MEMBER\_20: View the Authentication Certificates of a Connector

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator views the list of authentication certificates registered for a Connector.

**Preconditions**: -

**Postconditions**: The list of authentication certificates registered for the Connector has been displayed to Registry administrator.

**Trigger**: -

**Main Success Scenario**:

1.  Registry administrator selects to view the authentication certificates of a Connector.

2.  System displays the list of authentication certificates registered for the Connector. The following information is displayed for each certificate:

    -   the Common Name (CN) of the CA that issued the certificate;

    -   the serial number of the certificate;

    -   the Distinguished Name (DN) of the subject of the certificate;

    -   the expiry date of the certificate.

    The following user action options are displayed:

    -   view the details of an authentication certificate registered for the Connector: [2.5.2](#252-uc-member_55-view-certificate-details);

    -   add an authentication certificate for the Connector: [2.3.21](#2321-uc-member_23-create-an-authentication-certificate-registration-request);

    -   remove a registered authentication certificate of this Connector: [2.3.22](#2322-uc-member_24-create-an-authentication-certificate-deletion-request).

**Extensions**: -

**Related information**: -


#### 2.3.19 UC MEMBER\_21: View the Management Requests of a Connector

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator views the list of management request associated with the Connector.

**Preconditions**: -

**Postconditions**: The list of management request associated with the Connector has been displayed to Registry administrator.

**Trigger**: -

**Main Success Scenario**:

1.  Registry administrator selects to view the management request of a Connector.

2.  System displays the list of management request associated with the Connector. The following information is displayed for each request:

    -   the identifier of the request;

    -   the type of the request;

    -   the date and time of when the request was saved to the system configuration;

    -   the status of the request.

    The following user action options are displayed:

    -   view the details of a management request associated with the Connector: [2.3.34](#2334-uc-member_35-view-the-details-of-a-management-request).

**Extensions**: -

**Related information**: -


#### 2.3.20 UC MEMBER\_22: Edit the Address of a Connector

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator changes the address of a Connector.

**Preconditions**: -

**Postconditions**: An audit log record for the event is created.

**Trigger**: -

**Main Success Scenario**:

1.  Registry administrator selects to edit the address of a Connector.

2.  Registry administrator inserts the new address.

3.  System parses the user input: [2.5.1](#251-uc-member_54-parse-user-input).

4.  System verifies that the inserted address is a valid DNS name or IP address.

5.  System saves the inserted value.

6.  System logs the event “Edit security server” to the audit log.

**Extensions**:

3a. The parsing of the user input terminated with an error message.

  - 3a.1. System displays the termination message of the parsing process.

  - 3a.2. System logs the event “Edit security server failed” to the audit log.

  - 3a.3. Registry administrator selects to reinsert the address. Use case continues from step 3.

    - 3a.3a. Registry administrator selects to terminate the use case.

4a. The inserted address is not a valid DNS name or IP address.

  - 4a.1. System displays the error message “Registry address must be DNS name or IP address”.

  - 4a.2. System logs the event “Edit security server failed” to the audit log.

  - 4a.3. Registry administrator selects to reinsert the address. Use case continues from step 3.

    - 4a.3a. Registry administrator selects to terminate the use case.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].


#### 2.3.21 UC MEMBER\_23: Create an Authentication Certificate Registration Request

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator creates an authentication certificate registration request.

**Preconditions**: Registry administrator is in possession of the information (the authentication certificate and the X-Road identifier of the Connector) needed to create the request.

**Postconditions**: -

**Trigger**: The owner of the Connector has forwarded a request for registering an authentication certificate for a Connector to the Dataspace Governance Authority.

**Main Success Scenario**:

1.  Registry administrator selects to create an authentication certificate registration request.

2.  System displays the authentication certificate registration request, prefilling the known values.

3.  Registry administrator uploads the authentication certificate file from the local file system and submits the request.

4.  System verifies that the uploaded file is in PEM or DER format and displays the message “Certificate imported successfully”.

5.  System verifies that no other authentication certificate registration request have been created in the Registry for this authentication certificate. The previously created requests that are in the *revoked* or *declined* state are not included in this verification.

6.  System saves the authentication certification registration request and sets the status of the request: [2.3.10](#2310-uc-member_13-set-registration-request-status).

7.  System displays the message “Request of adding authentication certificate to existing Connector 'X' added successfully”, where “X” is the X-Road identifier of the Connector.

8.  System logs the event “Add authentication certificate for security server” to the audit log.

**Extensions**:

3a. Registry administrator decides not to create the request and terminates the use case.

4a. The uploaded file is not in PEM or DER format.

  - 4a.1. System displays the error message: “Failed to import authentication certificate: Incorrect file format. Only PEM and DER files allowed.”.

  - 4a.2. Registry administrator selects to re-upload the authentication certificate. Use case continues from step 4.

    - 4a.2a. Registry administrator selects to terminate the use case.

5a. The authentication certificate is already registered or submitted for registration with another authentication certificate registration request.

  - 5a.1. System displays the error message “Failed to add authentication certificate adding request: Certificate is already submitted for registration with request 'X'”, where “X” is the identifier of the registration request that contains the certificate.

  - 5a.2. System logs the event “Add authentication certificate for security server failed” to the audit log.

  - 5a.3 Registry administrator selects to re-upload the authentication certificate. Use case continues from step 4.

    - 5a.3a. Registry administrator selects to terminate the use case.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].

-   The protocol for management services is described the document “X-Road: Protocol for Management Services” \[[PR-MSERV](#Ref_PR-MSERV)\].


#### 2.3.22 UC MEMBER\_24: Create an Authentication Certificate Deletion Request

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator creates an authentication certificate deletion request.

**Preconditions**: Registry administrator is in possession of the information (the serial number of the authentication certificate and the X-Road identifier of the Connector) needed to create the request.

**Postconditions**: -

**Trigger**: The owner of the Connector has forwarded a request for deleting an authentication certificate of a Connector to the Dataspace Governance Authority.

**Main Success Scenario**:

1.  Registry administrator selects to create an authentication certificate deletion request.

2.  System displays the prefilled authentication certificate registration request.

3.  Registry administrator submits the request.

4.  System saves the request and deletes the authentication certificate.

5.  System displays the message: “Request of deleting authentication certificate from Connector 'X' added successfully”, where “X” is the X-Road identifier of the Connector.

6.  System logs the event “Delete authentication certificate of security server” to the audit log.

**Extensions**:

3a. Registry administrator decides not to create the request and terminates the use case.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].

-   The protocol for management services is described the document “X-Road: Protocol for Management Services” \[[PR-MSERV](#Ref_PR-MSERV)\].


#### 2.3.23 UC MEMBER\_25: Delete a Connector

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator deletes a Connector. System generates deletion requests for the clients and authentication certificates registered for the deleted server.

**Preconditions**: Registry administrator is in possession of the information (X-Road identifier of the Connector) needed to delete the server.

**Postconditions**: -

**Triggers**:

-   The owner of the Connector has forwarded a request for deleting the Connector to the Dataspace Governance Authority.

-   Step 4a.1 of [2.3.24](#2324-uc-member_26-delete-a-participant).

**Main Success Scenario**:

1.  Registry administrator selects to delete a Connector.

2.  System prompts for confirmation.

3.  Registry administrator confirms.

4.  System verifies that the Connector has no registered clients (except for the owner).

5.  System verifies that the Connector has no registered authentication certificates.

6.  System deletes the Connector from the system configuration.

7.  System logs the event “Delete security server” to the audit log.

**Extensions**:

3a. Registry administrator decides not to delete the Connector and terminates the use case.

4a. The Connector has registered clients (other than the owner). For each registered client:

  - 4a.1. system creates and saves a Connector client deletion request with the comment “'X' deletion”, where “X” is the X-Road identifier of the Connector to be deleted;

  - 4a.2. system deletes the registration relation between the client and the Connector.

  - 4a.3. Use case continues from step 5.

5a. The Connector has registered authentication certificates. For each registered certificate:

  - 5a.1. system creates and saves an authentication certificate deletion request with the comment “'X' deletion”, where “X” is the X-Road identifier of the Connector to be deleted;

  - 5a.2. system deletes the authentication certificate.

  - 5a.3. Use case continues from step 6.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].

-   The protocol for management services is described the document “X-Road: Protocol for Management Services” \[[PR-MSERV](#Ref_PR-MSERV)\].


#### 2.3.24 UC MEMBER\_26: Delete a Participant

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator deletes a Participant.

**Preconditions**: The agreement between the organisation registered as a Participant and the Dataspace Governance Authority has been terminated.

**Postconditions**: -

**Trigger**: The agreement between the organisation registered as a Participant and the Dataspace Governance Authority is terminated.

**Main Success Scenario**:

1.  Registry administrator selects to delete a Participant.

2.  System prompts for confirmation.

3.  Registry administrator confirms.

4.  System verifies that the Participant has no owned Connectors.

5.  System verifies that the Participant's subsystems are not clients of any Connectors.

6.  System verifies that the Participant or the Participant's subsystems do not belong to any global groups.

7.  System deletes the Participant and the Participant's subsystems (if any exist) from the system configuration.

8.  System logs the event “Delete member” to the audit log.

**Extensions**:

3a. Registry administrator decides not to delete the Connector and terminates the use case.

4a. The Participant has owned Connectors. For each owned Connector:

  - 4a.1. system deletes the Connector: steps 4-6 of [2.3.23](#2323-uc-member_25-delete-a-connector);

  - 4a.2. use case continues from step 5.

5a. The Participant's subsystems are clients of Connectors. For each Connector client registration relation:

  - 5a.1. system creates and saves a Connector client deletion request with the comment “'X' deletion”, where “X” is the X-Road identifier of the Participant that is being deleted;

  - 5a.2. system deletes the registration relation between the client and the Connector;

  - 5a.3. use case continues from step 6.

6a. The Participant or Participant's subsystems belong to global groups.

  - 6a.1. System removes the Participant or Participant's subsystems from global groups.

  - 6a.2. Use case continues from step 7.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].

-   The protocol for management services is described the document “X-Road: Protocol for Management Services” \[[PR-MSERV](#Ref_PR-MSERV)\].


#### 2.3.25 UC MEMBER\_27: Serve a Management Service Request

**System**: Registry

**Level**: System task

**Component:** Registry, Connector

**Actor**: Connector

**Brief Description**: System receives and handles a management request form a Connector and responds.

**Preconditions**: -

**Postconditions**: The system has responded to the management service request with the identifier of the management request or with an error message.

**Trigger**: Management service request.

**Main Success Scenario**:

1.  System receives a management service request from a Connector.

2.  System handles the management request depending of the type of the request:

    -   authentication certificate registration request: [2.3.26](#2326-uc-member_28-handle-an-authentication-certificate-registration-request);

    -   authentication certificate deletion request: [2.3.27](#2327-uc-member_29-handle-an-authentication-certificate-deletion-request);

    -   Connector client registration request: [2.3.28](#2328-uc-member_30-handle-a-connector-client-registration-request);

    -   Connector client deletion request: [2.3.29](#2329-uc-member_31-handle-a-connector-client-deletion-request).

3.  System verifies that the handling process did not terminate with an exception message and creates a response message containing the SOAP message from the management request and the identifier of the saved management request.

4.  System sends the response message to the Connector.

**Extensions**:

3a. The handling of the management request terminated with an error message.

  - 3a.1. System creates a response message containing the termination message of the request handling process.

  - 3a.2. Use case continues from step 4.

**Related information**:

-   The protocol for management services is described the document “X-Road: Protocol for Management Services” \[[PR-MSERV](#Ref_PR-MSERV)\].


#### 2.3.26 UC MEMBER\_28: Handle an Authentication Certificate Registration Request

**System**: Registry

**Level**: Subfunction

**Component:** Registry

**Actor**: -

**Brief Description**: System parses the request and verifies the contents of the request. System saves the request and sets the status of the request.

**Preconditions**: -

**Postconditions**: System has processed the request and either saved the request or created an exception message.

**Trigger**: Step 2 of [2.3.25](#2325-uc-member_27-serve-a-management-service-request).

**Main Success Scenario**:

1.  System parses the authentication certificate registration request message and verifies that all required parts are included in the message.

2.  System verifies the SOAP message contained in the request: see UC MESS\_04 \[[UC-MESS](#Ref_UC-MESS)\].

3.  System verifies the signature that was created using the private key part of the authentication key the authentication certificate was issued for.

4.  System verifies the signature of the Connector owner.

5.  System builds the certificate chain from the Connector owner's certificate to a trusted certification authority (CA) certificate and verifies the certificate chain: see UC MESS\_07 \[[UC-MESS](#Ref_UC-MESS)\].

6.  System builds the certificate chain from the authentication certificate to a trusted certification authority (CA) certificate and verifies the certificate chain: see UC MESS\_07 \[[UC-MESS](#Ref_UC-MESS)\].

7.  System verifies that the request was sent by a Connector of this Dataspace.

8.  System verifies that the Connector owner identifier read from the Connector Identifier matches the service client identifier from the SOAP message header.

9.  System verifies that the certificate submitted for registration is not already registered for the Connector.

10. System verifies that no other authentication certificate registration request have been received for the authentication certificate contained in the request. The previously created requests that are in the *revoked* or *declined* state are not included in this verification.

11. System saves the authentication certificate registration request and sets the status of the request: [2.3.10](#2310-uc-member_13-set-registration-request-status).

**Extensions**:

1a. The parsing process terminated with an error.

  - 1a.1. Use case terminates with the exception message containing the error message from the parsing process.

1b. The SOAP message is missing from the request.

  - 1b.1. Use case terminates with the exception message “Request contains no SOAP message”.

1c. The signature algorithm identifier for the authentication certificate signature is missing.

  - 1c.1. Use case terminates with the exception message “Auth signature algorithm id is missing”.

1d. The signature algorithm identifier for the Connector owner's signature is missing.

  - 1d.1. Use case terminates with the exception message “Owner signature algorithm id is missing”.

1e. The authentication certificate signature is missing.

  - 1e.1. Use case terminates with the exception message “Auth signature is missing”.

1f. The Connector owner's signature is missing.

  - 1f.1. Use case terminates with the exception message “Owner signature is missing”.

1g. The authentication certificate is missing.

  - 1g.1. Use case terminates with the exception message “Auth certificate is missing”.

1h. The Connector owner's certificate is missing.

  - 1h.1. Use case terminates with the exception message “Owner certificate is missing”.

1i. The OCSP response for the owner's certificate is missing.

  - 1i.1. Use case terminates with the exception message “Owner certificate OCSP is missing”.

2a. The process of verifying the SOAP message terminated with an exception message.

  - 1a.1. Use case terminates with the exception message from the SOAP verification process.

3a. The authentication certificate signature verification failed.

  - 3a.1. Use case terminates with the exception message “Auth signature verification failed”.

4a. The Connector owner's signature verification failed.

  - 4a.1. Use case terminates with the exception message “Owner signature verification failed”.

5a. The building or verifying the Connector owner's certificate chain failed.

  - 5a.1. Use case terminates with the exception message “Owner certificate is invalid: X”, where “X” is the error message from validation process.

6a. The building or verifying the authentication certificate chain failed.

  - 6a.1. Use case terminates with the exception message “Authentication certificate is invalid: X”, where “X” is the error message from validation process.

7a. The Dataspace Identifier found in the Connector Identifier in the management request do not match the Dataspace Identifier of this Dataspace.

  - 7a.1. Use case terminates with the exception message “Invalid management service address. Contact central server administrator”.

8a. The Connector owner identifier and the service client identifier do not match.

  - 8a.1. Use case terminates with the exception message “The security server owner identifier in the request (X) and the service client identifier (Y) in the SOAP header do not match”, where “X” is the X-Road identifier read from the *server* element of the SOAP body and “Y” is the X-Road identifier read from the *client* element of the SOAP header.

9a. The submitted certificate is already registered for the Connector.

  - 9a.1. Use case terminates with the exception message “Certificate is already registered, request id 'X'”, where X is the identifier of the previous authentication certificate registration request submitted to register the certificate.

10a. A request containing the authentication certificate has already been received.

  - 10a.1. Use case terminates with the exception message “Certificate is already submitted for registration with request 'X'”, where “X” is the identifier of the registration request that contains the certificate.

**Related information**:

-   The protocol for management services is described the document “X-Road: Protocol for Management Services” \[[PR-MSERV](#Ref_PR-MSERV)\].


#### 2.3.27 UC MEMBER\_29: Handle an Authentication Certificate Deletion Request

**System**: Registry

**Level**: Subfunction

**Component:** Registry

**Actor**: -

**Brief Description**: System parses the request and verifies the contents of the request. System revokes the registration request or deletes the relation requested by the deletion request.

**Preconditions**: -

**Postconditions**: System has processed the request and either saved the request and executed the action requested by the request or created an exception message.

**Trigger**: Step 2 of [2.3.25](#2325-uc-member_27-serve-a-management-service-request).

**Main Success Scenario**:

1.  System parses the authentication certificate deletion request.

2.  System verifies that the request was sent by a Connector of this Dataspace.

3.  System verifies that the Connector owner identifier read from the Connector Identifier matches the service client identifier from the SOAP message header.

4.  System saves the deletion request.

5.  System verifies that the certificate contained in the request has been previously submitted for registration with an authentication registration request sent from the Connector and the status of the registration request is *waiting*.

6.  System sets the registration request status to *revoked* and adds the identifier of the deletion request to the registration request.

7.  System verifies that the certificate contained in the request is registered for the Connector and deletes the certificate.

**Extensions**:

1a. The parsing process terminated with an error.

  - 1a.1. Use case terminates with the exception message containing the error message from the parsing process.

2a. The Dataspace Identifier found in the Connector Identifier in the management request do not match the Dataspace Identifier of this Dataspace.

  - 2a.1. Use case terminates with the exception message “Invalid management service address. Contact central server administrator”.

3a. The Connector owner identifier and the service client identifier do not match.

  - 3a.1. Use case terminates with the exception message “The security server owner identifier in the request (X) and the service client identifier (Y) in the SOAP header do not match”, where “X” is the X-Road identifier read from the *server* element of the SOAP body and “Y” is the X-Road identifier read from the *client* element of the SOAP header.

5a. System does not find any registered certificates, or registration requests in *waiting* status that contain the certificate, for this Connector.

  - 5a.1. Use case continues from step 7.

7a. The authentication certificate contained in the request is not registered for the Connector.

  - 7a.1. Use case terminates.

**Related information**:

-   The protocol for management services is described the document “X-Road: Protocol for Management Services” \[[PR-MSERV](#Ref_PR-MSERV)\].


#### 2.3.28 UC MEMBER\_30: Handle a Connector Client Registration Request

**System**: Registry

**Level**: Subfunction

**Component:** Registry

**Actor**: -

**Brief Description**: System parses the request and verifies the contents of the request. System saves the request and sets the status of the request.

**Preconditions**: -

**Postconditions**: System has processed the request and either saved the request or created an exception message.

**Trigger**: Step 2 of [2.3.25](#2325-uc-member_27-serve-a-management-service-request).

**Main Success Scenario**:

1.  System parses the Connector client registration request.

2.  System verifies that the request was sent by a Connector of this Dataspace to register a subsystem of a Participant of this Dataspace.

3.  System verifies that the Connector owner identifier read from the Connector Identifier matches the service client identifier from the SOAP message header.

4.  System verifies that the client is not already registered as a client of the Connector.

5.  System verifies that a duplicate of the request does not exist in the system configuration. The previously received requests that are in the *revoked* or *declined* state are not included in this verification.

6.  System saves the request and sets the status of the request: [2.3.10](#2310-uc-member_13-set-registration-request-status).

**Extensions**:

1a. The parsing process terminated with an error.

  - 1a.1. Use case terminates with the exception message containing the error message from the parsing process.

2a. The Dataspace Identifiers found in the Connector Identifier or Connector client identifier in the management request do not match the Dataspace Identifier of this Dataspace.

  - 2a.1. Use case terminates with the exception message “Invalid management service address. Contact central server administrator”.

3a. The Connector owner identifier and the service client identifier do not match.

  - 3a.1. Use case terminates with the exception message “The security server owner identifier in the request (X) and the service client identifier (Y) in the SOAP header do not match”, where “X” is the X-Road identifier read from the *server* element of the SOAP body and “Y” is the X-Road identifier read from the *client* element of the SOAP header.

4a. The registration relation requested by the registration request already exists.

  - 4a.1. Use case terminates with the exception message “'X' has already been registered as a client to security server 'Y'”, where “X” is the X-Road identifier of the client and “Y” is the X-Road identifier of the Connector.

5a. A duplicate request is found.

  - 5a.1. Use case terminates with the exception message “Failed to add new server client request: A request for registering 'X', as a client to security server 'Y' has already been submitted (Z, request ID: 'ZZ')'”, where

    -   “X” is the X-Road identifier of the client,

    -   “Y” is the X-Road identifier of the Connector,

    -   “Z” is the date and time of when the existing request was saved to the system configuration and

    -   “ZZ” is the identifier of the existing request.

**Related information**:

-   The protocol for management services is described the document “X-Road: Protocol for Management Services” \[[PR-MSERV](#Ref_PR-MSERV)\].


#### 2.3.29 UC MEMBER\_31: Handle a Connector Client Deletion Request

**System**: Registry

**Level**: Subfunction

**Component:** Registry

**Actor**: -

**Brief Description**: System parses the request and verifies the contents of the request. System revokes the registration request or deletes the relation requested by the deletion request.

**Preconditions**: -

**Postconditions**: System has processed the request and either saved the request and executed the action requested by the request or created an exception message.

**Trigger**: Step 2 of [2.3.25](#2325-uc-member_27-serve-a-management-service-request).

**Main Success Scenario**:

1.  System parses the Connector client deletion request.

2.  System verifies that the request was sent by a Connector of this Dataspace to unregister a subsystem of a Participant of this Dataspace.

3.  System verifies that the Connector owner identifier read from the Connector Identifier matches the service client identifier from the SOAP message header.

4.  System verifies that the Connector specified in the request exists.

5.  System saves the deletion request.

6.  System verifies that the Connector client contained in the request has been previously submitted for registration with a registration request sent from the Connector and the status of the registration request is *waiting*.

7.  System sets the registration request status to *revoked* and adds the identifier of the deletion request to the registration request.

8.  System verifies that the Connector client contained in the request is registered for the Connector and deletes the registration relation between the Connector and the client.

**Extensions**:

1a. The parsing process terminated with an error.

  - 1a.1. Use case terminates with the exception message containing the error message from the parsing process.

2a. The Dataspace Identifiers found in the Connector Identifier or Connector client identifier in the management request do not match the Dataspace Identifier of this Dataspace.

  - 2a.1. Use case terminates with the exception message “Invalid management service address. Contact central server administrator”.

3a. The Connector owner identifier and the service client identifier do not match.

  - 3a.1. Use case terminates with the exception message “The security server owner identifier in the request (X) and the service client identifier (Y) in the SOAP header do not match”, where “X” is the X-Road identifier read from the *server* element of the SOAP body and “Y” is the X-Road identifier read from the *client* element of the SOAP header.

4a. The Connector with the identifier specified in the request is or registered in the Registry.

  - 4a.1. Use case terminates with the exception message “Server not found: X” where X is the X-Road identifier of the Connector specified in the request.

6a. System does not find any registration requests in *waiting* status for this Connector that contain the Connector client.

  - 6a.1. Use case continues from step 8.

8a. The Connector client contained in the request is not registered for the Connector.

  - 8a.1. Use case terminates.

**Related information**:

-   The protocol for management services is described the document “X-Road: Protocol for Management Services” \[[PR-MSERV](#Ref_PR-MSERV)\].


#### 2.3.30 UC MEMBER\_32: View the Configuration for Management Services

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator view the configuration for management services.

**Preconditions**: -

**Postconditions**: The configuration for management services has been displayed to Registry administrator.

**Trigger**: Registry administrator needs to configure management services in the Management Connector.

**Main Success Scenario**:

1.  Registry administrator selects to view the configuration for management services.

2.  System displays the following information:

    -   the X-Road identifier of the management services provider;

    -   the name of the management services provider;

    -   the X-Road identifiers of the Connectors where the management service provider is registered as a Connector client;

    -   the URL of the WSDL file describing the management services;

    -   the address of the management services (i.e., the address where the service requests received by the Management Connector should be forwarded);

    -   the code of the global group that needs to have access rights to management services. This group is managed by the Registry software and comprises of the owners (Participants) of registered Connectors.

    The following user action options are displayed:

    -   change the provider of the management services: [2.3.31](#2331-uc-member_33-change-the-management-service-provider);

    -   register the management service provider as a Connector client: [2.3.32](#2332-uc-member_57-register-the-management-service-provider-as-a-connector-client).

**Extensions**: -

**Related information**: -


#### 2.3.31 UC MEMBER\_33: Change the Management Service Provider

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator changes the management service provider.

**Preconditions**: The new management service provider (Participant's subsystem) must exist in the system configuration.

**Postconditions**:

-   The management service provider has been changed.

-   An audit log record for the event is created.

**Trigger**: The management service provider needs to be changed.

**Main Success Scenario**:

1.  Registry administrator selects to change the management service provider.

2.  Registry administrator selects the management service provider from the list of Participants' subsystems.

3.  System saves the changes.

4.  System logs the event “Edit provider of management services” to the audit log.

**Extensions**: -

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].


#### 2.3.32 UC MEMBER\_57: Register the Management Service Provider as a Connector Client

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator creates a registration request for registering the management service provider as a Connector client. System saves the registration relation.

**Preconditions**:

-   The management service provider is not registered as a client of any Connectors.

-   The Connector where the management service provider will be registered exists in the system configuration.

**Postconditions**: -

**Trigger**: The management service provider needs to be registered as a client of the Management Connector to set up (bootstrap) the management services on the initial configuration of a Dataspace.

**Main Success Scenario**:

1.  Registry administrator selects to register the management service provider as a Connector client.

2.  System displays a Connector client registration request, prefilling the client's values with the management service provider's information.

3.  Registry administrator selects the Connector where the management service provider will be registered from the list of Connectors registered in the Registry and submits the request.

4.  System saves the Connector client registration request and sets the status of the request to *approved*.

5.  System saves the registration relation between the management service provider and the Connector to system configuration.

6.  System displays the message: “Management service provider 'X' registered as Connector 'Y' client”, where “X” is the X-Road identifier of the management service provider and “Y” is the X-Road identifier of the Connector.

7.  System logs the event “Register management service provider as security server client” to the audit log.

**Extensions**:

3a. Registry administrator selects not to submit the request and terminates the use case.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].


#### 2.3.33 UC MEMBER\_34: View Management Requests

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator views the list of management requests.

**Preconditions**: -

**Postconditions**: The list of management requests saved in the system configuration has been displayed to Registry administrator.

**Trigger**: -

**Main Success Scenario**:

1.  Registry administrator selects to view management requests.

2.  System displays the list of management requests. The following information is displayed for each request.

    -   The identifier of the request.

    -   The date and time of when the management request was saved to the system configuration.

    -   The type of the request:

        -   *certificate registration* for authentication certificate registration requests;

        -   *certificate deletion* for authentication certificate deletion requests;

        -   *client registration* for Connector client registration requests;

        -   *client deletion* for Connector client deletion requests.

    -   The source of the request

        -   *Connector* for the requests that have been submitted to the Registry through a Connector; and

        -   *Dataspace Operator* for the requests that have been created in the Registry.

    -   The name of the owner of the server that is the subject of the request.

    -   The X-Road identifier of the server that is the subject of the request.

    -   The status of the request (for registration requests).

    The following user action options are displayed:

    -   view the details of a management request: [2.3.34](#2334-uc-member_35-view-the-details-of-a-management-request).

**Extensions**: -

**Related information**:

-   The protocol for management services is described the document “X-Road: Protocol for Management Services” \[[PR-MSERV](#Ref_PR-MSERV)\].


#### 2.3.34 UC MEMBER\_35: View the Details of a Management Request

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator view the details of a management request.

**Preconditions**: -

**Postconditions**: The details of the management request have been displayed to Registry administrator.

**Trigger**: -

**Main Success Scenario**:

1.  Registry administrator selects to view the details of a management request.

2.  System displays the following information.

    -   Information about the request:

        -   the identifier of the request;

        -   the date and time of saving the request in the Registry;

        -   the source of the request. The request can be either submitted through a Connector (SECURITY\_SERVER) or created in the Registry (CENTER);

        -   the identifier of the request that caused the status change of the request from *waiting* to *submitted for approval* or from *waiting* to *revoked*;

        -   a comment about the source event for the generation of the request. For example, when a Connector is deleted from the Registry, deletion requests are automatically generated for all the clients and authentication certificates of this Connector. In the “Comments” field of the generated request, a comment with the server identifier is added in such case.

    -   Information about the Connector associated with the request:

        -   the name, Participant Class and Participant Code of the Connector owner;

        -   the code of the Connector;

        -   the address of the Connector. This field is filled only for authentication certificate registration requests submitted through a Connector, and only if the Connector's administration deemed it necessary to provide an address upon request submission.

    -   Information about the request object – that is, client or authentication certificate being registered or deleted.

    For an authentication certificate:

    -   the name of the certification authority who issued the certificate;

    -   the serial number of the certificate;

    -   the attributes of the certificate's subject field;

    -   the expiration date of the certificate.

    For a Connector client:

    -   the name of the client (the name of the Participant responsible for the subsystem submitted for registration or unregistration with this request);

    -   the Participant Class, Participant Code and subsystem code of the client.

    The following user action options are displayed:

    -   approve a pair of complementary registration requests: [2.3.35](#2335-uc-member_36-approve-an-authentication-certificate-registration-request);

    -   decline a pair of complementary registration requests: [2.3.37](#2337-uc-member_38-decline-a-registration-request);

    -   revoke a registration request created in the Registry: [2.3.38](#2338-uc-member_39-revoke-a-registration-request).

**Extensions**: -

**Related information**: -


#### 2.3.35 UC MEMBER\_36: Approve an Authentication Certificate Registration Request

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator approves an authentication certificate registration request. System sets the statuses of the complementary requests to *approved*. System registers the Connector as an owned server of the X-Road client that sent the request, if the Connector was not previously registered. System saves the authentication certificate and the registration relation between the certificate and the Connector.

**Preconditions**: The status of the complementary pair of registration requests is *submitted for approval*.

**Postconditions**: -

**Trigger**: -

**Main Success Scenario**:

1.  Registry administrator selects to approve an authentication certificate registration request.

2.  System prompts for confirmation.

3.  Registry administrator confirms.

4.  System verifies that a Connector with the identifier specified in the registration request is registered as an owned server of the Participant that sent the registration request.

5.  System saves the authentication certificate and the registration relation between the certificate and the Connector.

6.  System sets the state of the complementary requests to *approved*.

7.  System logs the event “Approve registration request” to the audit log.

**Extensions**:

3a. Registry administrator decides not to approve the request and terminates the use case.

4a. The Connector is not registered as an owned server of the Participant that sent the registration request.

  - 4a.1. System saves the Connector information found in the registration request to the system configuration as an owned Connector of the Participant.

  - 4a.2. Use case continues from step 5.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].

-   The protocol for management services is described the document “X-Road: Protocol for Management Services” \[[PR-MSERV](#Ref_PR-MSERV)\].


#### 2.3.36 UC MEMBER\_37: Approve a Connector Client Registration Request

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator approves a Connector client registration request. System sets the statuses of the complementary requests to *approved*, and saves the registration relation between the Connector client and the Connector.

**Preconditions**: The status of the complementary pair of registration requests is *submitted for approval*.

**Postconditions**: -

**Trigger**: -

**Main Success Scenario**:

1.  Registry administrator selects to approve a Connector client registration request.

2.  System prompts for confirmation.

3.  Registry administrator confirms.

4.  System saves the registration relation between the Connector client and the Connector.

5.  System sets the state of the complementary requests to *approved*.

6.  System logs the event “Approve registration request” to the audit log.

**Extensions**:

3a. Registry administrator decides not to approve the request and terminates the use case.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].

-   The protocol for management services is described the document “X-Road: Protocol for Management Services” \[[PR-MSERV](#Ref_PR-MSERV)\].


#### 2.3.37 UC MEMBER\_38: Decline a Registration Request

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator declines a pair of complementary registration requests.

**Preconditions**: The state of the pair of complementary registration requests is *submitted for approval*.

**Postconditions**: -

**Trigger**:

**Main Success Scenario**:

1.  Registry administrator selects to decline a registration request.

2.  System prompts for confirmation.

3.  Registry administrator confirms.

4.  System sets the state of the request and the complementary request to *declined*.

5.  System displays the message “Successfully declined request with id 'X'”, where “X” is the identifier of the declined request.

6.  System logs the event “Decline registration request” to the audit log.

**Extensions**:

3a. Registry administrator decides not to decline the request and terminates the use case.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].

-   The protocol for management services is described the document “X-Road: Protocol for Management Services” \[[PR-MSERV](#Ref_PR-MSERV)\].


#### 2.3.38 UC MEMBER\_39: Revoke a Registration Request

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator revokes a registration request that has been created in the Registry. System creates a deletion request for the relation requested by the registration request.

**Preconditions**: The status of the registration request is *waiting*.

**Postconditions**: -

**Trigger**: An erroneously created registration request is discovered.

**Main Success Scenario**:

1.  Registry administrator selects to revoke a registration request.

2.  System prompts for confirmation.

3.  Registry administrator confirms.

4.  System creates and saves a deletion request for the relation requested by the registration request.

5.  System sets the state of the registration request to *revoked* and adds the identifier of the created deletion request to the registration request as the revoking request identifier.

6.  System displays the message “Successfully revoked X registration request with id 'Y'”, where “X” is either “client” or “authentication”, depending on the request type; and “Y” is the identifier of the declined request.

7.  System logs the event “Revoke authentication certificate registration request” or “Revoke client registration request”, depending on the type of the revoked request to the audit log.

**Extensions**:

3a. Registry administrator decides not to revoke the request and terminates the use case.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].

-   The protocol for management services is described the document “X-Road: Protocol for Management Services” \[[PR-MSERV](#Ref_PR-MSERV)\].


#### 2.3.39 UC MEMBER\_40: View Participant Classes

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator views the list of Participant Classes described in the Registry.

**Preconditions**: -

**Postconditions**: The list of Participant Classes has been displayed to Registry administrator.

**Trigger**: -

**Main Success Scenario**:

1.  Registry administrator selects to view Participant Classes.

2.  System displays the list of Participant Classes described in the system. The following information is displayed for each Participant Class:

    -   the code of the Participant Class;

    -   the description of the Participant Class.

    The following user action options are displayed:

    -   add a Participant Class: [2.3.40](#2340-uc-member_41-add-a-participant-class);

    -   edit the description of a Participant Class: [2.3.41](#2341-uc-member_42-edit-the-description-of-a-participant-class);

    -   delete a Participant Class: [2.3.42](#2342-uc-member_43-delete-a-participant-class).

**Extensions**: -

**Related information**: -


#### 2.3.40 UC MEMBER\_41: Add a Participant Class

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator adds a Participant Class.

**Preconditions**: -

**Postconditions**: An audit log record for the event is created.

**Trigger**: A Participant Class needs to be described for this Dataspace.

**Main Success Scenario**:

1.  Registry administrator selects to add a Participant Class.

2.  Registry administrator inserts the code and description for the Participant Class.

3.  System parses the user input: [2.5.1](#251-uc-member_54-parse-user-input);

4.  System converts the inserted Participant Class code to uppercase and verifies that no other Participant Class with the inserted code and/or description exists in the system configuration.

5.  System saves the Participant Class information.

6.  System logs the event “Add member class” to the audit log.

**Extensions**:

3a. The parsing of the user input terminated with an error.

  - 3a.1. System displays the termination message of the parsing process.

  - 3a.2. System logs the event “Add member class failed” to the audit log.

  - 3a.3. Registry administrator selects to reinsert Participant Class information. Use case continues from step 3.

    - 3a.3a. Registry administrator selects to terminate the use case.

4a. A Participant Class with the inserted code already exists in the system configuration.

  - 4a.1. System displays the error message: “Participant Class with the same code already exists”.

  - 4a.2. System logs the event “Add member class failed” to the audit log.

  - 4a.3. Registry administrator selects to reinsert Participant Class information. Use case continues from step 3.

    - 4a.3a. Registry administrator selects to terminate the use case.

4b. A Participant Class with the inserted description already exists in the system configuration.

  - 4b.1. System displays the error message: “description 'X' has already been taken”, where “X” is the description of the group.

  - 4b.2. System logs the event “Add member class failed” to the audit log.

  - 4b.3. Registry administrator selects to reinsert Participant Class information. Use case continues from step 3.

    - 4b.3a. Registry administrator selects to terminate the use case.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].


#### 2.3.41 UC MEMBER\_42: Edit the Description of a Participant Class

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator changes the description of a Participant Class.

**Preconditions**: -

**Postconditions**: An audit log record for the event is created.

**Trigger**: -

**Main Success Scenario**:

1.  Registry administrator selects to edit the description of a Participant Class.

2.  Registry administrator inserts the description.

3.  System parses the user input: [2.5.1](#251-uc-member_54-parse-user-input).

4.  System verifies that no other Participant Class with the inserted description exist in the system configuration.

5.  System saves the Participant Class description.

6.  System logs the event “Edit member class description” to the audit log.

**Extensions**:

3a. The parsing of the user input terminated with an error.

  - 3a.1. System displays the termination message of the parsing process.

  - 3a.2. System logs the event “Edit member class description failed” to the audit log.

  - 3a.3. Registry administrator selects to reinsert the description. Use case continues from step 3.

    - 3a.3a. Registry administrator selects to terminate the use case.

4a. A Participant Class with the inserted description already exists in the system configuration.

  - 4a.1. System displays the error message: “description 'X' has already been taken”, where “X” is the description of the group.

  - 4a.2. System logs the event “Edit member class description failed” to the audit log.

  - 4a.3. Registry administrator selects to reinsert the description. Use case continues from step 3.

    - 4a.3a. Registry administrator selects to terminate the use case.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].


#### 2.3.42 UC MEMBER\_43: Delete a Participant Class

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator deletes a Participant Class that is not used by any of the Participants.

**Preconditions**: -

**Postconditions**: An audit log record for the event is created.

**Trigger**: A Participant Class that no longer has any Participants or was erroneously added needs to be deleted.

**Main Success Scenario**:

1.  Registry administrator selects to delete a Participant Class.

2.  System verifies that no Participants belong to the Participant Class.

3.  System deletes the Participant Class from the system configuration.

4.  System logs the event “Delete member class” to the audit log.

**Extensions**:

2a. One or more Participants belong to the Participant Class.

  - 2a.1. System displays the error message: “Cannot delete Participant Class Z: found Participants belonging to the class. Only classes with no registered Participants can be deleted.”, where “Z” is the code of the Participant Class.

  - 2a.2. System logs the event “Delete member class failed” to the audit log.

  - 2a.3. Use case terminates.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].


#### 2.3.43 UC MEMBER\_58: Edit the DID of a Participant on a Connector

**System**: Registry

**Level**: User task

**Component:** Registry

**Actor**: Registry administrator

**Brief Description**: Registry administrator replaces the DID that global configuration announces for a Participant on a Connector, and optionally checks first whether the new DID resolves.

**Preconditions**: The Participant has a DID on the Connector.

**Postconditions**: The new DID of the Participant on the Connector is part of the next global configuration. An audit log record for the event is created.

**Trigger**: The DID of the Participant on the Connector is wrong or no longer matches the address of the Connector.

**Main Success Scenario**:

1.  Registry administrator selects to edit the DID of a Participant on a Connector from the list of servers owned by the Participant ([2.3.3](#233-uc-member_06-view-the-connectors-owned-by-a-participant)) or used by the Participant ([2.3.5](#235-uc-member_08-view-the-connectors-used-by-a-participant)).

2.  System displays the current DID of the Participant.

3.  Registry administrator inserts the new DID.

4.  System verifies that the new DID is valid for the Participant and the Connector: it is a did:web DID of version v1 in its canonical form, its host matches the address of the Connector, it is not the DID of another Participant, and no other Connector uses it.

5.  System replaces the stored DID of the Participant on the Connector with the new DID.

6.  System logs the event “Edit member DID” to the audit log.

7.  System displays a message that the DID was updated and a reminder to inform the operator of the Connector about the change, for example by email. The Connector keeps its own values until its operator re-identifies it.

8.  System reloads the lists of owned and used servers of the Participant.

**Extensions**:

3a. Registry administrator selects to check the new DID before saving it.

  - 3a.1. System applies the verification of step 4. If the verification fails, the system displays the reason for the refusal, as in extension 4a, and does not resolve the DID.

  - 3a.2. System asks the Issuer Service to resolve the DID.

  - 3a.3. System displays the result: the DID resolves; the DID does not resolve, with the reason (malformed DID, no DID document found, DID document belongs to another DID, or DID document could not be fetched); or the check could not be made because the Issuer Service is unreachable.

  - 3a.4. System logs the event “Check member DID” to the audit log. The event includes the result of the check.

  - 3a.5. Use case continues from step 3. The result of the check does not prevent saving the DID.

4a. The system refuses the new DID.

  - 4a.1. System keeps the stored DID unchanged and displays an error message that names the reason. The reason is one of the following:

    - the DID is not a did:web DID of version v1;

    - the DID is too long;

    - the host of the DID or the address of the Connector contains non-ASCII characters;

    - the DID cannot be decoded;

    - the DID is not in its canonical form;

    - the host of the DID does not match the address of the Connector;

    - the DID is the DID of another Participant;

    - the Connector does not serve the Participant;

    - the address of the Connector cannot be read as a host;

    - the DID is already used by another Connector, including when another Registry administrator saved it at the same time; or

    - the Participant has no stored DID on the Connector, so there is nothing to replace.

  - 4a.2. System logs the event “Edit member DID failed” to the audit log.

  - 4a.3. Registry administrator selects to reinsert the DID. Use case continues from step 3.

    - 4a.3a. Registry administrator selects to terminate the use case.

4b. The new DID is the same as the stored DID and passes the verification of step 4.

  - 4b.1. System changes nothing. Use case continues from step 6.

  - 4b.2. If the stored DID is stale, its host differs from the address of the Connector. The verification of step 4 then fails. The same applies if the address of the Connector cannot be read as a host. The system refuses the DID as in extension 4a and logs the event “Edit member DID failed”.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].

-   A DID is shown with a warning when its host no longer matches the address of the Connector, for example after an address change. The other Connectors then still use the old DID to reach the Participant.


### 2.4 Connector Use Cases


#### 2.4.1 UC MEMBER\_44: View Connector Clients

**System**: Connector

**Level**: User task

**Component:** Connector

**Actor**: Connector administrator

**Brief Description**: Connector administrator views the clients of the Connector.

**Preconditions**: -

**Postconditions**: The list of clients of the Connector and their structure Connector owner, Participants and their Subsystems has been displayed to Connector administrator.

**Trigger**: -

**Main Success Scenario**:

1.  Connector administrator selects to view the Connector clients.

2.  System displays the list structure of the clients: the Connector owner, Participants and related Subsystems. The following information is displayed for each client in the view.

    -   The name of the client. A clear structured list defines with the help of icons the hierarchy of the clients. The Name of the client opens a view of the details of the desired client. Note: Connector administrators can not view details of the Participants not owned by the Connector.
    
    -   The X-Road identifier of the Connector owner and all Subsystems ("Participant or Subsystem":"Dataspace":"Participant Class":"Connector Code":"Client name")
    
    -   The status of the Connector owner and all Subsystems 
    
    -   The option to add a Subsystem (in case a client is a Participant)

    The following user action options are displayed:
    
    -   Search for a Client

    -   Add a client: [2.4.4](#244-uc-member_47-add-a-client-to-the-connector);
    
    -   Add a subsystem (in case a Participant is already available in the Connector)

    -   View the details of a client (via Client's name)

**Extensions**: -

**Related information**:

-   The Connector client state machine model is described in the document “Connector User Guide” \[[UG-SS](#Ref_UG-SS)\].


#### 2.4.2 UC MEMBER\_45: View the Details of the Connector owner

**System**: Connector

**Level**: User task

**Component:** Connector

**Actor**: Connector administrator

**Brief Description**: Connector administrator views the details of the Connector owner.

**Preconditions**: -

**Postconditions**: The details of the Connector owner have been displayed to Connector administrator.

**Trigger**: -

**Main Success Scenario**:

1.  Connector administrator selects to view the details of the Connector owner.

2.  System displays the following information.

    -   The name of the Connector owner.

    -   The Participant Class, Participant Code.

    -   The list of signing certificates saved in the system configuration for the Connector client. The following information is displayed for each certificate:

        -   the name of the CA that issued the certificate;

        -   the serial number of the certificate;

        -   the status of the certificate (either *in use* or *disabled*);

        -   the expiry date of the certificate.

**Extensions**: -

**Related information**: -


#### 2.4.25 UC MEMBER\_45: View the Details of a Connector client

**System**: Connector

**Level**: User task

**Component:** Connector

**Actor**: Connector administrator

**Brief Description**: Connector administrator views the details of a Connector client.

**Preconditions**: -

**Postconditions**: The details of the Connector client have been displayed to Connector administrator.

**Trigger**: -

**Main Success Scenario**:

1.  Connector administrator selects to view the details the Connector client.

2.  System displays the following information.

    -   The name of the Connector client.

    -   The Participant Class, Participant Code and subsystem code of the Connector client.

    Depending on the status of the client, the following user action options are displayed:

    -   start the registration process for the Connector client by sending a Connector client registration request to the Registry: [2.4.5](#245-uc-member_48-register-a-connector-client);

    -   unregister the client from the Connector by sending a Connector client deletion request to the Registry: [2.4.9](#249-uc-member_52-unregister-a-connector-client);

    -   delete the Connector client: [2.4.10](#2410-uc-member_53-delete-a-connector-client);

**Extensions**: -

**Related information**: -


#### 2.4.3 UC MEMBER\_46: View the Internal Server Settings of the Connector owner or the Connector client

**System**: Connector

**Level**: User task

**Component:** Connector

**Actor**: Connector administrator

**Brief Description**: Connector administrator view the settings for the internal servers of the Connector owner.

**Preconditions**: -

**Postconditions**: The settings for the internal servers of the Connector owner or the Connector client have been displayed to Connector administrator.

**Trigger**: -

**Main Success Scenario**:

1.  Connector administrator selects to view the settings for the internal servers of the Connector owner or the Connector client.

2.  System displays the following information:

    -   the connection type for the internal servers that act as service clients (for Connector owner the connection type is set to HTTPS by default);

    -   the list of internal TLS certificates saved for the Connector owner or the Connector client. The SHA-1 hash value of the certificate is displayed for each certificate.
    
    -   the Connector certificate

    The following user action options are displayed:

    -   change the connection type for the Connector owner or Connector client's internal servers that act as service clients: [2.4.6](#246-uc-member_49-change-a-connector-clients-internal-server-connection-type);

    -   view the details of an internal TLS certificate: [2.5.2](#252-uc-member_55-view-certificate-details);

    -   add an internal TLS certificate: [2.4.7](#247-uc-member_50-add-a-connector-clients-internal-tls-certificate);

    -   delete an internal TLS certificate: [2.4.8](#248-uc-member_51-delete-a-connector-clients-internal-tls-certificate);
    
    -   export the Connector certificate

**Extensions**: -

**Related information**: -


#### 2.4.35 UC MEMBER\_46: View the Internal Server Settings of a Connector Client

**System**: Connector

**Level**: User task

**Component:** Connector

**Actor**: Connector administrator

**Brief Description**: Connector administrator view the settings for the internal servers of a Connector owner or a Connector client.

**Preconditions**: -

**Postconditions**: The settings for the internal servers of a Connector owner or a Connector client have been displayed to Connector administrator.

**Trigger**: -

**Main Success Scenario**:

1.  Connector administrator selects to view the settings for the internal servers of a Connector owner or a Connector client.

2.  System displays the following information:

    -   the connection type for the a Connector owner or Connector client's internal servers that act as service clients (for Connector owner the connection type is set to HTTPS by default);

    -   the list of internal TLS certificates saved for the owner or the client. The SHA-1 hash value of the certificate is displayed for each certificate.

    The following user action options are displayed:

    -   change the connection type for the Connector owner or Connector client's internal servers that act as service clients: [2.4.6](#246-uc-member_49-change-a-connector-clients-internal-server-connection-type);

    -   view the details of an internal TLS certificate: [2.5.2](#252-uc-member_55-view-certificate-details);

    -   add an internal TLS certificate: [2.4.7](#247-uc-member_50-add-a-connector-clients-internal-tls-certificate);

    -   delete an internal TLS certificate: [2.4.8](#248-uc-member_51-delete-a-connector-clients-internal-tls-certificate);

**Extensions**: -

**Related information**: -


#### 2.4.4 UC MEMBER\_47: Add a Client to the Connector

**System**: Connector

**Level**: User task

**Component**: Connector

**Actor**: Connector administrator

**Brief description**: Connector administrator adds a client to the Connector.

**Precondition**: The desired client does not exist in the Connector

**Postcondition**: -

**Trigger**: -

**Main success scenario**:

Connector administrator selects to add a Connector client.

1. Connector administrator inserts the parameters of the client (manually or from the Global list).

- System parses the user input: [2.5.1](#251-uc-member_54-parse-user-input);

- System verifies that a client with the inserted identifier does not already exist in the system configuration.

- System verifies that a Participant with the inserted identifier exists by looking the Participant up from the global configuration.

2. If there are two or more security tokens on the Connector, the Connector administrator selects selects the one on which the client is added

3. Connector administrator selects to generate a key

- Connector administrator inserts the label value (not required, may be left blank)

4. Connector administrator selects to generate a certificate signing request for a key

- system prefills the intended usage of the certificate (signing)

- system prefills the Connector client the certificate will be issued for

- Connector administrator selects the certification service from the list of approved certification services that will issue the certificate and

- Connector administrator selects the format of the certificate signing request (PEM or DER)

- System uses the certificate profile info class described for the selected CA to display the subject distinguished name fields of the CSR, prefilling the values available for the system

- User inserts the values of the subject distinguished name that were not prefilled by the system

- System parses the user input: [2.5.1](#251-uc-member_54-parse-user-input)

- System verifies, that information of the token holding the key the CSR was generated for has not been previously saved to the system configuration and saves the token information.

- System verifies, that the key the CSR was generated for has not been previously saved to the system configuration and saves the key information, assigning the key usage according to the certificate usage selected for the generated CSR.

5. Connector administrator can:

- abort the operation: the system terminates client, key and certificate generation

- continue the operation: the operation continues to step 6

6. System creates a new key, generates the certificate signing request and prompts the request file for downloading.

- Connector administrator saves the CSR file to the local file system

7.  System saves the client to the system configuration and sets the status of the client to *saved*

8. System generates a key with the inserted label on the token

9. System shows the CSR next to related key and sets the status of the certificate to *requested*

10. System logs the event “Generate key” to the audit log.

11. System logs the event “Add client” to the audit log.

**Extensions**:

1a. The parsing of the user input terminated with an error.

  - 1a.1. System displays the termination message of the parsing process.

  - 1a.2. System logs the event “Add client failed” to the audit log.

  - 1a.3. Connector administrator selects to reinsert the client identifier. Use case continues from step 1.

    - 1a.3a. Connector administrator selects to terminate the use case.
    
1b. Connector administrator selected to add new subsystem to an existing Participant. _Member details are prefilled and are not editable_

  - 1b.1. Connector administrator inputs the subsystem code OR

  - 1b.2. Connector administrator selects the subsystem code by searching form existing subsystems    

2a. A client with the inserted identifier already exists in the system configuration.

  - 2a.1. System displays the error message: “Client already exists”.

  - 2a.2. System logs the event “Add client failed” to the audit log.

  - 2a.3. Connector administrator selects to reinsert the client identifier. Use case continues from step 1.

    - 2a.3a. Connector administrator selects to terminate the use case.

3a. A Participant with the inserted identifier does not exist.

  - 3a.1. System prompts the message “The person/organisation 'X' is not registered as Participant” (where “X” is the entered identifier) and asks for confirmation for continuing.

  - 3a.2. Connector administrator selects not to continue and reinserts the client identifier. Use case continues from step 1.

    - 3a.2a. Connector administrator selects not to continue and terminates the use case.
    
4a. Connector administrator cancels the new client addition. Use case terminates client, key and certificate generation.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].

-   The Connector client state machine model is described in the document “Connector User Guide” \[[UG-SS](#Ref_UG-SS)\].

-   Details on generating a key: see UC SS\_28 \[[UC-SS](#Ref_UC-SS)\].

-   Details on generating a CSR: see UC SS\_29 \[[UC-SS](#Ref_UC-SS)\].


#### 2.4.5 UC MEMBER\_48: Register a Connector Client

**System**: Connector

**Level**: User task

**Component:** Connector, Registry

**Actors**:

-   Connector administrator

-   Management Connector

**Brief Description**: Connector administrator initiates the process of registering a Connector client. System sends a Connector client registration request to the Registry.

**Preconditions**:

-   The state of the Connector client is *saved*.

-   The Connector client is not the owner of the Connector.

-   The Participant that owns the subsystem to be registered as a Connector client has a signing key and certificate.

**Postconditions**: An audit log record for the event is created.

**Trigger**: -

**Main Success Scenario**:

1.  Connector administrator selects to initiate the registration of a Connector client.

2.  System verifies that the selected subsystem exists in the global configuration.

3.  System creates an X-Road SOAP request containing the Connector client registration request.

4.  System sends the request to the Management Connector: see UC MESS\_02 \[[UC-MESS](#Ref_UC-MESS)\], where this system acts as both the Client Information System and the System; the owner of this Connector acts as the service client; and the Registry acts as the Provider Information System.

5.  System receives the response from the Management Connector and verifies that the response was not an error message.

6.  System sets the state of the client to *registration in progress*.

7.  System logs the event “Register client” to the audit log.

**Extensions**:

2a. The subsystem does not exist in the global configuration.

  - 2a.1. System prompts the message “New subsystem 'X' will be submitted for registration for Participant 'Y'.” (where “X” is the subsystem code and “Y” the Participant Identifier part of the client identifier) and asks for confirmation for continuing.

  - 2a.2. Connector administrator selects to continue. Use case continues from step 3.

    - 2a.2a. Connector administrator selects not to continue and terminates the use case.

3-5a. The creating or sending of the registration request failed, or the response was an error message.

  - 3-5a.1. System displays the error message: “Failed to send registration request: X”, where “X” is the description of the encountered error.

  - 3-5a.2. System logs the event “Register client failed” to the audit log.

  - 3-5a.3. Use case terminates.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].

-   The Connector client state machine model is described in the document “Connector User Guide” \[[UG-SS](#Ref_UG-SS)\].

-   The protocol for sending management requests is described the document “X-Road: Protocol for Management Services” \[[PR-MSERV](#Ref_PR-MSERV)\].


#### 2.4.6 UC MEMBER\_49: Change a Connector Client's Internal Server Connection Type

**System**: Connector

**Level**: User task

**Component:** Connector

**Actor**: Connector administrator

**Brief Description**: Connector administrator changes the connection type for a Connector owner or a Connector client's internal servers that act as service clients.

**Preconditions**: -

**Postconditions**:

-   An audit log record is created for the event.

-   System accepts connections from the Connector owner or client's internal servers that are of the type the Connector administrator selected.

**Trigger**: -

**Main Success Scenario**:

1.  Connector administrator selects to change the internal server connection type for a Connector owner or a Connector client. By default the connection type for Connector owner is set to HTTPS.

2.  Connector administrator selects the connection type (HTTP, HTTPS, HTTPS NO AUTH).

3.  System saves the connection type.

4.  System logs the event “Set connection type for servers in service consumer role” to the audit log.

**Extensions**: -

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].


#### 2.4.7 UC MEMBER\_50: Add a Connector Client's Internal TLS Certificate

**System**: Connector

**Level**: User task

**Component:** Connector

**Actor**: Connector administrator

**Brief Description**: Connector administrator uploads an internal TLS certificate for a Connector owner or a Connector client.

**Preconditions**: -

**Postconditions**: An audit log record is created for the event.

**Trigger**: -

**Main Success Scenario**:

1.  Connector administrator selects to add an internal TLS certificate for a Connector owner or a Connector client.

2.  Connector administrator selects and uploads a certificate file from the local file system.

3.  System verifies that the uploaded file is in PEM or DER format.

4.  System verifies that this certificate is not already saved in the system configuration for this Connector client.

5.  System saves the certificate and displays the message: “Certificate imported successfully”.

6.  System logs the event “Add internal TLS certificate” to the audit log.

**Extensions**:

3a. The uploaded file is not in PEM or DER format.

  - 3a.1. System displays the error message: “Incorrect file format. Only PEM and DER files allowed.”.

  - 3a.2. System logs the event “Add internal TLS certificate failed” to the audit log.

  - 3a.3. Connector administrator selects to re-upload the certificate. Use case continues from step 3.

    - 3a.3a. Connector administrator selects to terminate the use case.

4a. The uploaded certificate has already been saved for the Connector client.

  - 4a.1. System displays the error message: “Certificate already exists”.

  - 4a.2. System logs the event “Add internal TLS certificate failed” to the audit log.

  - 4a.3. Connector administrator selects to re-upload the certificate. Use case continues from step 3.

    - 4a.3a. Connector administrator selects to terminate the use case.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].


#### 2.4.8 UC MEMBER\_51: Delete a Connector Client's Internal TLS Certificate

**System**: Connector

**Level**: User task

**Component:** Connector

**Actor**: Connector administrator

**Brief Description**: Connector administrator deletes a Connector owner or a Connector client's internal TLS certificate.

**Preconditions**: -

**Postconditions**: -

**Trigger**: -

**Main Success Scenario**:

1.  Connector administrator selects to delete an internal TLS certificate of a Connector owner or a Connector client.

2.  System prompts for confirmation.

3.  Connector administrator confirms.

4.  System deletes the certificate from system configuration.

5.  System logs the event “Delete internal TLS certificate” to the audit log.

**Extensions**:

3a. Connector administrator decides not to delete the certificate and terminates the use case.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].


#### 2.4.9 UC MEMBER\_52: Unregister a Connector Client

**System**: Connector

**Level**: User task

**Component:** Connector, Registry

**Actors**:

-   Connector administrator

-   Management Connector

**Brief Description**: Connector administrator initiates the process of unregistering a Connector client. System sends a Connector client deletion request to the Registry.

**Preconditions**:

-   The state of the Connector client is *registered* or *registration in progress*.

-   The Connector client is not the owner of the Connector.

**Postconditions**: -

**Trigger**: -

**Main Success Scenario**:

1.  Connector administrator selects to unregister a Connector client.

2.  System prompts for confirmation.

3.  Connector administrator confirms.

4.  System creates an X-Road SOAP request containing the Connector client deletion request.

5.  System sends the request to the Management Connector: see UC MESS\_02 \[[UC-MESS](#Ref_UC-MESS)\], where this system acts as both the Client Information System and the System; the owner of this Connector acts as the service client; and the Registry acts as the Provider Information System.

6.  System verifies that the response was not an error message.

7.  System sets the state of the client to *deletion in progress*.

8.  System logs the event “Unregister client” to the audit log.

**Extensions**:

3a. Connector administrator decides not to unregister the client and terminates the use case.

4-6a. The creating or sending of the deletion request failed, or the response was an error message.

  - 4-6a.1. System displays the error message: “Failed to send deletion request: X”, where “X” is the description of the encountered error.

  - 4-6a.2. System logs the event “Unregister client failed” to the audit log.

  - 4-6a.3. Use case terminates.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].

-   The Connector client state machine model is described in the document “Connector User Guide” \[[UG-SS](#Ref_UG-SS)\].

-   The protocol for sending management requests is described the document “X-Road: Protocol for Management Services” \[[PR-MSERV](#Ref_PR-MSERV)\].


#### 2.4.10 UC MEMBER\_53: Delete a Connector Client

**System**: Connector

**Level**: User task

**Component**: Connector

**Actor**: Connector administrator

**Brief description**: Connector administrator deletes the information about a Connector client.

**Preconditions**:

-   The state of the Connector client is *saved*, *global error* or *deletion in progress*.

-   The Connector client is not the owner of the Connector.

**Postcondition**: -

**Trigger**: -

**Main success scenario**:

1.  Connector administrator selects to delete a Connector client.

2.  System prompts for confirmation.

3.  Connector administrator confirms.

4.  System verifies that the signing certificates associated with the client have no other users and asks for confirmation to delete the client's signing certificates.

5.  Connector administrator confirms by clicking DELETE button.

6.  System deletes the signing certificates associated with the client from the system configuration.

7.  System deletes the information about the client from the system configuration.

8.  System logs the event “Delete client” to the audit log.

**Extensions**:

3a. Connector administrator selects not to delete the client and terminates the use case.

4a. The signing certificates associated with the client have other users. Use case continues form step 7.

5a. Connector administrator selects not to delete the signing certificates associated with the client. Use case continues form step 7.

**Related information**:

-   The audit log is located at `/var/log/xroad/audit.log`. The data set of audit log records is described in the document “X-Road: Audit Log Events” \[[SPEC-AL](#Ref_SPEC-AL)\].

-   The Connector client state machine model is described in the document “Connector User Guide” \[[UG-SS](#Ref_UG-SS)\].


### 2.5 Common Use Cases


#### 2.5.1 UC MEMBER\_54: Parse User Input

**System**: Connector, Registry

**Level**: Subfunction

**Component:** Connector, Registry

**Actors**: -

**Brief Description**: System removes the leading and trailing whitespaces from the user input and verifies that the required fields are not empty.

**Preconditions**: -

**Postconditions**: -

**Triggers**:

-   Step 3 of [2.3.7](#237-uc-member_10-add-a-participant).

-   Step 3 of [2.3.8](#238-uc-member_11-edit-the-name-of-a-participant).

-   Step 7 of [2.3.9](#239-uc-member_12-add-an-owned-connector-to-a-participant).

-   Step 3 of [2.3.11](#2311-uc-member_56-add-a-subsystem-to-a-participant).

-   Step 4 of [2.3.13](#2313-uc-member_15-create-a-connector-client-registration-request).

-   Step 3 of [2.3.20](#2320-uc-member_22-edit-the-address-of-a-connector).

-   Step 3 of [2.3.40](#2340-uc-member_41-add-a-participant-class).

-   Step 3 of [2.3.41](#2341-uc-member_42-edit-the-description-of-a-participant-class).

-   Step 3 of [2.4.4](#244-uc-member_47-add-a-client-to-the-connector).

**Main Success Scenario**:

1.  System removes leading and trailing whitespaces.

2.  System verifies that the mandatory fields are filled.

3.  System verifies that the user input does not exceed 255 characters.

**Extensions**:

2a. One or more mandatory fields are not filled.

  - 2a.1. Use case terminates with the error message “Missing parameter: 'X'”, where “X” is the name of the missing parameter.

3a. The user input exceeds 255 symbols.

  - 3a.1. Use case terminates with the error message “Parameter X input exceeds 255 characters”, where “X” is the name of the parameter that had more than 255 characters inserted.

**Related information**: -


#### 2.5.2 UC MEMBER\_55: View Certificate Details

**System**: Registry or Connector

**Level**: User task

**Component:** Registry, Connector

**Actor**: Registry/Connector administrator

**Brief Description**: Registry/Connector administrator views the contents of a certificate.

**Preconditions**: -

**Postconditions**: The contents of the certificate have been displayed to Registry/Connector administrator.

**Triggers**: -

**Main Success Scenario**:

1.  Registry/Connector administrator selects to view a certificate.

2.  System displays the following information:

    -   the contents of the certificate;

    -   the SHA-1 hash value of the certificate.

**Extensions**: -

**Related information**:

-   See \[[X509](#Ref_X509)\] for detailed information on the contents of the certificate.

