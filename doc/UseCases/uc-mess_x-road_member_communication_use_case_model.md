# X-Road: Use Case Model for Participant Communication

**Analysis**

Version: 1.14  
23.12.2026
<!-- 38 pages -->
Doc. ID: UC-MESS

---


## Version history

| Date       | Version | Description                                                                                                                                                                                                                                                              | Author             |
|------------|---------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|--------------------|
| 02.06.2015 | 0.1     | Initial                                                                                                                                                                                                                                                                  | Riin Saarmäe       |
| 17.08.2015 | 0.2     | Sequence diagram added ([Annex A](#annex-a-sequence-diagram-for-messaging)). Component element added to use cases. Terms and Abbreviations section updated.                                                                                                              | Riin Saarmäe       |
| 31.08.2015 | 0.3     | Added comments and editorial changes                                                                                                                                                                                                                                     | Margus Freudenthal |
| 14.09.2015 | 0.4     | Minor corrections                                                                                                                                                                                                                                                        | Riin Saarmäe       |
| 20.09.2015 | 1.0     | Editorial changes made                                                                                                                                                                                                                                                   | Imbi Nõgisto       |
| 23.09.2015 | 1.1     | Use case [MESS\_09](#310-uc-mess_09-log-message-and-signature-to-message-log) (3.10) and sequence diagram ([Annex A](#annex-a-sequence-diagram-for-messaging)) updated                                                                                                   | Riin Saarmäe       |
| 08.11.2015 | 1.2     | Renamed *Scope* element to *System*. *Native* (X-Road instance) renamed to *local*. Minor corrections done.                                                                                                                                                              | Riin Saarmäe       |
| 26.11.2015 | 1.3     | Use cases [MESS\_02](#33-uc-mess_02-process-x-road-soap-request), [MESS\_03](#34-uc-mess_03-process-x-road-request-message), [MESS\_14](#315-uc-mess_14-get-ocsp-responses) and [MESS\_15](#316-uc-mess_15-get-and-verify-ocsp-response) updated.                        | Riin Saarmäe       |
| 05.02.2016 | 1.4     | XTE-225 - use case [MESS\_04](#35-uc-mess_04-verify-soap-message) updated.                                                                                                                                                                                               | Meril Vaht         |
| 14.12.2016 | 1.5     | Operational monitoring functionality added                                                                                                                                                                                                                               | Meril Vaht         |
| 22.02.2017 | 1.6     | Converted to Github flavoured Markdown, added license text, adjusted tables and identification for better output in PDF, re-numbered and re-bulleted [MESS\_16](#317-uc-mess_16-store-operational-monitoring-data-and-forward-the-data-to-operational-monitoring-daemon) | Toomas Mölder      |
| 06.03.2018 | 1.7     | Moved terms to term doc, added term doc reference and link, added internal MD-doc links                                                                                                                                                                                  | Tatu Repo          |
| 19.01.2023 | 1.8     | Updates regarding the *ocspFreshnessSeconds* parameter                                                                                                                                                                                                                   | Justas Samuolis    |
| 17.04.2023 | 1.9     | Remove central services support                                                                                                                                                                                                                                          | Justas Samuolis    |
| 01.06.2023 | 1.10    | Update references                                                                                                                                                                                                                                                        | Petteri Kivimäki   |
| 07.01.2025 | 1.11    | Update references                                                                                                                                                                                                                                                        | Petteri Kivimäki   |
| 19.10.2026 | 1.12    | Operational monitoring store and query over gRPC                                                                                                                                                                                                                         | Eneli Reimets      |
| 14.12.2026 | 1.13    | Updated terminology: Connector, Registry, Registry Proxy, Participant and Dataspace                                                                                                                                                                                      | Egidijus Milierius |
| 23.12.2026 | 1.14    | Updated the references to the X-Road 8: System Parameters User Guide                                                                                                                                                                                                     | Eneli Reimets      |

## Table of Contents

<!-- toc -->

- [License](#license)
- [1 Introduction](#1-introduction)
  * [1.1 Purpose](#11-purpose)
  * [1.2 Terms and Abbreviations](#12-terms-and-abbreviations)
  * [1.3 References](#13-references)
- [2 Overview](#2-overview)
- [3 Use Case Model](#3-use-case-model)
  * [3.1 Actors](#31-actors)
  * [3.2 UC MESS\_01: X-Road Service Call](#32-uc-mess_01-x-road-service-call)
  * [3.3 UC MESS\_02: Process X-Road SOAP Request](#33-uc-mess_02-process-x-road-soap-request)
  * [3.4 UC MESS\_03: Process X-Road Request Message](#34-uc-mess_03-process-x-road-request-message)
  * [3.5 UC MESS\_04: Verify SOAP Message](#35-uc-mess_04-verify-soap-message)
  * [3.6 UC MESS\_05: Initiate a Secure Connection](#36-uc-mess_05-initiate-a-secure-connection)
  * [3.7 UC MESS\_06: Establish the Secure Connection](#37-uc-mess_06-establish-the-secure-connection)
  * [3.8 UC MESS\_07: Verify Authentication Certificate](#38-uc-mess_07-verify-authentication-certificate)
  * [3.9 UC MESS\_08: Create Signature](#39-uc-mess_08-create-signature)
  * [3.10 UC MESS\_09: Log Message and Signature to Message Log](#310-uc-mess_09-log-message-and-signature-to-message-log)
  * [3.11 UC MESS\_10: Timestamp Message Log Records](#311-uc-mess_10-timestamp-message-log-records)
  * [3.12 UC MESS\_11: Verify Signature](#312-uc-mess_11-verify-signature)
  * [3.13 UC MESS\_12: Verify Certificate Chain](#313-uc-mess_12-verify-certificate-chain)
  * [3.14 UC MESS\_13: Validate an OCSP Response](#314-uc-mess_13-validate-an-ocsp-response)
  * [3.15 UC MESS\_14: Get OCSP Responses](#315-uc-mess_14-get-ocsp-responses)
  * [3.16 UC MESS\_15: Get and Verify OCSP Response](#316-uc-mess_15-get-and-verify-ocsp-response)
  * [3.17 UC MESS\_16: Store Operational Monitoring Data and Forward the Data to Operational Monitoring Daemon](#317-uc-mess_16-store-operational-monitoring-data-and-forward-the-data-to-operational-monitoring-daemon)
- [Annex A Sequence Diagram for Messaging](#annex-a-sequence-diagram-for-messaging)

<!-- tocstop -->

## License

This document is licensed under the Creative Commons Attribution-ShareAlike 3.0 Unported License. To view a copy of this license, visit http://creativecommons.org/licenses/by-sa/3.0/

## 1 Introduction


### 1.1 Purpose

The purpose of this document is to describe the events and verifications that take place in the Connectors during the communication between an X-Road service client and an X‑Road service provider.


### 1.2 Terms and Abbreviations

See X-Road terms and abbreviations documentation \[[TA-TERMS](#Ref_TERMS)\].

### 1.3 References

1.  <a id="Ref_BATCH" class="anchor"></a>\[BATCH\] Freudenthal, M. Using Batch Hashing for Signing and Time-Stamping. Cybernetica Research Reports, T-4-20, 2013. <https://cyber.ee/research/reports/>

2.  <a id="Ref_HPDS" class="anchor"></a>\[HPDS\] Freudenthal, M. Profile for High-Perfomance Digital Signature. T-4-23, 2015. <https://cyber.ee/research/reports/>

3.  <a id="Ref_PR-MESS" class="anchor"></a>\[PR-MESS\] X-Road: Message Protocol v4.0. Document ID: [PR-MESS](../Protocols/pr-mess_x-road_message_protocol.md).

4.  <a id="Ref_PR-MESSTRANSP" class="anchor"></a>\[PR-MESSTRANSP\] X-Road: Message Transport Protocol. Document ID: [PR-MESSTRANSP](../Protocols/pr-messtransp_x-road_message_transport_protocol.md).

5.  <a id="Ref_UC-GCONF" class="anchor"></a>\[UC-GCONF\] X-Road: Use Case Model for Global Configuration Distribution. Document ID: [UC-GCONF](uc-gconf_x-road_use_case_model_for_global_configuration_distribution_1.4_Y-883-8.md).

6.  <a id="Ref_UG-SYSPAR-8" class="anchor"></a>\[UG-SYSPAR-8\] X-Road 8: System Parameters. Document ID: [UG-SYSPAR-8](../Manuals/ug-syspar_x-road_v8_system_parameters.md).

7.  <a id="Ref_XAdES" class="anchor"></a>\[XAdES\] XML Advanced Electronic Signatures (XadES). ETSI TS 101 903 V1.3.2.

8.  <a id="Ref_UC-SS" class="anchor"></a>\[UC-SS\] X-Road: Use Case Model for Connector Management. Document ID: [UC-SS](uc-ss_x-road_use_case_model_for_security_server_management_1.4_Y-883-4.md).

9.  <a id="Ref_UC-OPMON" class="anchor"></a>\[UC-OPMON\] X-Road Operational Monitoring Daemon: Use Case Model. Document ID: [UC-OPMON](../OperationalMonitoring/UseCases/uc-opmon_x-road_use_case_model_for_operational_monitoring_daemon_Y-1095-2.md).

10. <a id="Ref_TERMS" class="anchor"></a>\[TA-TERMS\] X-Road Terms and Abbreviations. Document ID: [TA-TERMS](../terms_x-road_docs.md).

## 2 Overview

X-Road services are used by Participants communicating directly with each other via Connectors, using synchronous request-response messaging pattern.

Connectors periodically download global configuration from the Registry (see \[[UC-GCONF](#Ref_UC-GCONF)\]). The global configuration is used to check validity of various data items, such as certificates, OCSP responses and timestamps. In addition, the global configuration is used to verify that communicating parties are registered on the X-Road.

Connectors ensure the integrity and confidentiality of the exchanged messages by signing the messages with the Participant's signing key and using mutually authenticated Transport Layer Security (TLS) channel for transport. The long-term evidential value of the signed messages is ensured by logging the exchanged messages and periodically timestamping the message logs.

The Connectors interact with trust services to acquire certificate validity information and to timestamp signed messages. The trust service calls are asynchronous with respect to the message exchange.

Connectors store operational monitoring data in operational monitoring buffer and forward the data to operational monitoring daemon (see \[[UC-OPMON](#Ref_UC-OPMON)\]).

The communication process between an X-Road service client and an X-Road service provider is described in detail as use cases in [Chapter 3](#3-use-case-model).

The general steps of the communication process, excluding actions that are asynchronous to the message exchange process, are depicted as a sequence diagram in [Annex A](#annex-a-sequence-diagram-for-messaging).


## 3 Use Case Model


### 3.1 Actors

The Participant communication use case model includes the following actors.

-   **Client Information System** (service client's Information System) – a subsystem of a Participant acting as a service client in an X-Road service call event.

-   **Client Connector** (service client's Connector) – Connector where the service client's Information System is registered as a client of this Connector.

-   **Provider Information System** (service provider's Information System) – a subsystem of a Participant acting as a service provider in an X-Road service call event.

-   **Provider Connector** (service provider's Connector) – Connector where the service provider's Information System is registered as a client of this Connector.

-   **TSS** (timestamping server) – a timestamping service approved by the X-Road and configured to be used by the Client Connector and Provider Connector.

-   **OCSP responder** – OCSP service providing OCSP responses for the approved certification service that issued the certificates used by the Client Connector and Provider Connector.

Relationships between actors, systems and use cases are described in [Figure 1](#Ref_Communication_use_case_diagram).


<a id="Ref_Communication_use_case_diagram" class="anchor"></a>
![](img/uc-mess_use_case_diagram_for_participant_communication.svg)

Figure 1. Communication use case diagram


### 3.2 UC MESS\_01: X-Road Service Call

**System**: X-Road

**Level**: Summary

**Component**: Connector

**Actors**:

-   Client Information System

-   Client Connector

-   Provider Connector

-   Provider Information System

**Brief Description**: A service client initiates a service call and receives a response. Both the request and the response are processed by the service client's and the service provider's Connectors.

**Preconditions**:

-   Service provider and service client are affiliated to the X-Road.

-   Service provider and service client have entered into a service usage contract.

-   Service provider and service client have interfaced their Information Systems as subsystems to the X-Road system.

-   Service client's Connector is running and able to receive messages.

**Postcondition**: Service client's Information System has received either a service response or a SOAP Fault message.

**Trigger**: Service client's Information System initiates an X-Road service call.

**Main Success Scenario**:

1.  Client Information System forms and sends an X-Road SOAP request to the Client Connector.

2.  Client Connector processes the X-Road SOAP request and forwards the request as X-Road request message to the Provider Connector: [3.3](#33-uc-mess_02-process-x-road-soap-request) (steps 1-14).

3.  Provider Connector processes the X-Road request message and forwards the request as X-Road SOAP request to the Provider Information System: [3.4](#34-uc-mess_03-process-x-road-request-message) (steps 1-14).

4.  Provider Information System processes the received request, forms an X-Road SOAP response and sends the response to Provider Connector.

5.  Provider Connector processes the X-Road SOAP response and forwards the response as X-Road response message to the Client Connector: [3.4](#34-uc-mess_03-process-x-road-request-message) (steps 15-20).

6.  Client Connector processes the X-Road response message and forwards the response as X-Road SOAP response to the Client Information System: [3.3](#33-uc-mess_02-process-x-road-soap-request) (steps 15-22).

7.  Client Information System receives and processes the response.

**Extensions**:

2-6a. Processing or forwarding the message results in an error. Client Information System receives a SOAP Fault message. The use case terminates.

**Related information**:

-   X-Road SOAP messages must conform to the profile described in document “X-Road: Message Protocol” \[[PR-MESS](#Ref_PR-MESS)\].

-   Messaging between Connectors conforms to the protocol described in document “X-Road: Message Transport Protocol” \[[PR-MESSTRANSP](#Ref_PR-MESSTRANSP)\].


### 3.3 UC MESS\_02: Process X-Road SOAP Request

**System**: Service client's Connector

**Level**: System

**Component**: Connector

**Actors**:

-   Client Information System

-   Provider Connector

**Brief Description**: The system receives a request message from Client Information System; verifies that the system configuration allows X-Road message exchange and that the request message composition conforms to the X-Road message protocol; sets up a secure connection session with the Provider Connector; signs the request message; logs the request message and the signature; sends the request message and signature to Provider Connector and awaits for the response. After receiving the response from Provider Connector, system validates the response composition and signature; logs the response message and signature and sends the response to the Client Information System. In case a verification or a validation fails or when the system encounters an error condition, the system sends an error (SOAP Fault) message to the Client Information System.

**Preconditions**:

-   Service client's Connector is running and able to receive messages.

**Postconditions**: -

**Trigger**: Client Information System sends a request to the system.

**Main Success Scenario**:

1.  System receives the request and verifies that the request was sent using POST method.

2.  System verifies that the system configuration contains valid global configuration.

3.  System verifies that the system configuration contains an authentication certificate that can be used for exchanging messages with another Connector (the certificate must be active and valid).

4.  System verifies that the request contains a SOAP message and verifies the SOAP message: [3.5](#35-uc-mess_04-verify-soap-message).

5.  System verifies that SOAP request header contains X-Road service identifier.

6.  System verifies that the Client Information System is in *Registered* state in the system configuration.

7.  System verifies that the communication type for the Client Information System in the system configuration is set to “HTTPS” and that the Client Information System has made the connection for sending the request using HTTPS protocol.

8.  System verifies that the Client Information System provided a TLS certificate that matches a certificate saved for the Client Information System in the system configuration.

9.  System looks up Provider Connector addresses from the global configuration.

10. System prepares the authentication information that will be sent to the Provider Connector while setting up a secure connection.

11. System verifies that no cached communication sessions with the found addresses exist and initiates a secure connection with the fastest responder: [3.6](#36-uc-mess_05-initiate-a-secure-connection).

12. System signs the request message: [3.9](#39-uc-mess_08-create-signature).

13. System logs the request message and signature to the message log: [3.10](#310-uc-mess_09-log-message-and-signature-to-message-log).

14. System sends the signed request and OCSP responses needed to verify the authentication certificate to the Provider Connector and waits for the response.

15. System receives a response from the Provider Connector and parses the response to verify that the message parts are well-formed.

16. System verifies that the response is not a SOAP Fault message.

17. System verifies that the response contains a SOAP message and a signature.

18. System verifies the signature: [3.12](#312-uc-mess_11-verify-signature).

19. System verifies that the SOAP response headers are consistent with the SOAP request headers.

20. System verifies that the request message hash is included in the response and that the hash matches the request message.

21. System logs the response message and signature to the message log: [3.10](#310-uc-mess_09-log-message-and-signature-to-message-log).

22. System stores operational monitoring data in operational monitoring buffer: [3.17](#317-uc-mess_16-store-operational-monitoring-data-and-forward-the-data-to-operational-monitoring-daemon).

23. System sends the response message to the Client Information System.

**Extensions**:

1a. Request was sent using a method other than POST.

  - 1a.1. System sends a SOAP Fault message with fault string “Must use POST request method instead of X” (where “X” is the used method) to the Client Information System. The use case terminates.

2a. The global configuration is expired.

  - 2a.1. System sends a SOAP Fault message with fault string “Global configuration is expired” to the Client Information System. The use case terminates.

3a. Connector does not have usable authentication certificates.

  - 3a.1. System sends a SOAP Fault message with fault string “Security server has no valid authentication certificate” to the Client Information System. The use case terminates.

4a. Request does not contain a SOAP message.

  - 4a.1. System sends a SOAP Fault message with fault string “Request does not contain SOAP message” to the Client Information System. The use case terminates.

4b. The validation process terminates with an exception message.

  - 4b.1. System sends a SOAP Fault message with fault string containing the exception message to the Client Information System. The use case terminates.

6a. Client Information System is not in *Registered* state.

  - 6a.1. System sends a SOAP Fault message with fault string “Client 'X' not found” (where “X” is the X-Road identifier of Client Information System) to the Client Information System. The use case terminates.

7a. Client Information System connection type in the system configuration is “HTTP” and Client Information System has made an HTTP connection.

  - 7a.1. The use case continues from step 9.

7b. Client Information System connection type in the system configuration is “HTTP”, but Client Information System has made an HTTPS connection.

  - 7b.1. The use case continues from step 9.

7c. Client Information System connection type in the system configuration is “HTTPS NO AUTH”, but Client Information System has made an HTTP connection.

  - 7c.1. System sends a SOAP Fault message with fault string “Client (X) specifies HTTPS NO AUTH but client made plaintext connection” (where “X” is the X-Road identifier of Client Information System) to the Client Information System. The use case terminates.

7d. Client Information System connection type in the system configuration is “HTTPS”, but Client Information System has made an HTTP connection.

  - 7d.1. System sends a SOAP Fault message with fault string “Client (X) specifies HTTPS but did not supply TLS certificate” (where “X” is the X-Road identifier of Client Information System) to the Client Information System. The use case terminates.

8a. No TLS certificates for the Client Information System are found in the system configuration.

  - 8a.1. System sends a SOAP Fault message with fault string “Client (X) has no IS certificates” (where “X” is the X-Road identifier of Client Information System) to the Client Information System. The use case terminates.

8b. No matching TLS certificates for the Client Information System are found in the system configuration.

  - 8b.1. System sends a SOAP Fault message with fault string “Client (X) TLS certificate does not match any IS certificates” (where “X” is the X-Road identifier of Client Information System) to the Client Information System. The use case terminates.

9a. No Provider Connector addresses for the requested service are found.

  - 9a.1. System sends a SOAP Fault message with fault string “Could not find addresses for service provider “X”” (where “X” is the service provider's X-Road identifier) to the Client Information System. The use case terminates.

10a. System cannot find an authentication key that can be used for establishing a secure connection.

  - 10a.1. System sends a SOAP Fault message with fault string “Could not find active authentication key for security server 'X'” (where “X” is the Connector identifier) to the Client Information System. The use case terminates.

11a. System finds a cached session with one of the found Connectors.

  - 11a.1. System reuses the cached session information to set up a connection: [3.6](#36-uc-mess_05-initiate-a-secure-connection) from step 3.

    - 11a.1a. The process of initiating a secure connection using the cached session information terminates with an exception message.

      - 11a.1a.1. System sends a SOAP Fault message with fault string containing the exception message to the Client Information System. The use case terminates.

  - 11a.2. The use case continues from step 12.

11b. The process of initiating a secure connection terminates with an exception message.

  - 11b.1. System sends a SOAP Fault message with fault string containing the exception message to the Client Information System. The use case terminates.

11c. System could not initiate contact with any of the found Provider Connector addresses.

  - 11c.1. System sends a SOAP Fault message with fault string “Could not connect to any target host (X)” (where X is the list of Provider Connector addresses). The use case terminates.

12a. The signature creation process terminates with an exception message.

  - 12a.1. System sends a SOAP Fault message with fault string containing the exception message to the Client Information System. The use case terminates.

13a. The logging process terminates with an exception message.

  - 13a.1. System sends a SOAP Fault message with fault string containing the exception message to the Client Information System. The use case terminates.

15a. System does not receive a response within the timeout period set by the Connector system parameter *proxy.client-timeout*.

  - 15a.1. System sends a SOAP Fault message containing the fault detail to the Client Information System. The use case terminates.

15b. The parsing of the response message resulted in an error.

  - 15b.1. System sends a SOAP Fault message with fault string containing the encountered error details to the Client Information System. The use case terminates.

16a. The response is a Fault message.

  - 16a.1. System sends a SOAP Fault message with fault string containing the received fault message content to the Client Information System. The use case terminates.

17a. Response does not contain a SOAP message.

  - 17a.1. System sends a SOAP Fault message with fault string “Response does not have SOAP message” to the Client Information System. The use case terminates.

17b. Response does not contain a signature.

  - 17b.1. System sends a SOAP Fault message with fault string “Response does not have signature” to the Client Information System. The use case terminates.

18a. Signature verification process terminates with an exception message.

  - 18a.1. System sends a SOAP Fault message with fault string containing the exception message to the Client Information System. The use case terminates.

19a. Response headers are not consistent with the request headers.

  - 19a.1. System sends a SOAP Fault message with string “Response from server proxy is not consistent with request” to the Client Information System. The use case terminates.

20a. Request message hash contained in the response does not match request message.

  - 20a.1. System sends a SOAP Fault message with fault string “Request message hash does not match request message” to the Client Information System. The use case terminates.

20b. Response does not contain the request message hash.

  - 20b.1. System sends a SOAP Fault message with fault string “Response from server proxy is missing request message hash” to the Client Information System. The use case terminates.

21a. The logging process terminates with an exception message.

  - 21a.1. System sends a SOAP Fault message with fault string containing the exception message to the Client Information System. The use case terminates.

22a. The size of the operational monitoring buffer defined with a system parameter is 0.

  - 22a.1. The operational monitoring data is not stored in operational monitoring buffer and will not be sent to the operational monitoring daemon.

**Related information**:

-   All the fault strings are logged to `/var/log/xroad/proxy.log`.

-   The system parameters are described in document “X-Road 8: System Parameters” \[[UG-SYSPAR-8](#Ref_UG-SYSPAR-8)\]


### 3.4 UC MESS\_03: Process X-Road Request Message

**System**: Service provider's Connector

**Level**: System

**Component**: Connector

**Actors**:

-   Client Connector

-   Provider Information System

**Brief Description**:

The system receives a communication request from Client Connector; verifies that the system configuration allows X-Road message exchange; establishes a secure connection session with the Client Connector; receives the X-Road service request; verifies the signature of the request; logs the request message and signature to the message log; forwards the request message to the Provider Information System or to operational monitoring daemon (if the request is either operational monitoring data request or Connector health data request) and waits for the response. Upon receiving the response from the Provider Information System, system verifies that the response message composition conforms to the X-Road message protocol; signs the response message; logs the response message and signature to the message log and forwards the message and the signature to the Client Connector. In case a verification or a validation fails or when the system encounters an error condition, the system sends a SOAP Fault message to the Client Connector.

**Preconditions**:

-   Service provider's Connector is running and able to receive messages.

**Postcondition**: -

**Trigger**: The service client's Connector sends an X-Road service request to the service provider's Connector.

**Main Success Scenario**:

1.  System receives the request and verifies that the request was sent using POST method.

2.  System verifies that the system configuration contains valid global configuration.

3.  System verifies that the Provider Information System is in *Registered* state in the system configuration.

4.  System finds the signing information for the service provider. (The system does not accept the request if signing the respective response is not possible.)

5.  System establishes the secure connection initiated by Client Connector: [3.7](#37-uc-mess_06-establish-the-secure-connection).

6.  System parses the request to verify that the message parts are well-formed.

7.  System verifies that the request does not contain a SOAP Fault message.

8.  System verifies that the request contains a SOAP message and a signature.

9.  System verifies that the requested service is configured in the system, allowed for the requesting Information System and enabled.

10. System verifies the signature: [3.12](#312-uc-mess_11-verify-signature).

11. System logs the request message and signature to the message log: [3.10](#310-uc-mess_09-log-message-and-signature-to-message-log).

12. System looks up the address of the Provider Information System form the system configuration.

13. System verifies that the Provider Information System should be connected using HTTP protocol. System initiates a connection with the Provider Information System.

14. System sends the request and waits for the response.

15. System receives a response from the Provider Information System or operational monitoring daemon and verifies the SOAP message: [3.5](#35-uc-mess_04-verify-soap-message).

16. System verifies that the response is not a SOAP Fault message.

17. System adds the request message hash to the response message header.

18. System signs the response message: [3.9](#39-uc-mess_08-create-signature).

19. System logs the response message and signature to the message log: [3.10](#310-uc-mess_09-log-message-and-signature-to-message-log).

20. System stores operational monitoring data in operational monitoring buffer: [3.17](#317-uc-mess_16-store-operational-monitoring-data-and-forward-the-data-to-operational-monitoring-daemon).

21. System sends the response message to the Client Connector.

**Extensions**:

1a. Request was sent using a method other than POST.

  - 1a1. System sends a SOAP Fault message with fault string “Must use POST request method instead of X” (where “X” is the used method) to the Client Connector. The use case terminates.

2a. The global configuration is expired.

  - 2a.1. System sends a SOAP Fault message with fault string “Global configuration is expired” to the Client Connector. The use case terminates.

3a. Client Information System is not in *Registered* state.

  - 3a1. System sends a SOAP Fault message with fault string “Client 'X' not found” (where “X” is the service provider's Information System X-Road identifier) to the Client Connector. The use case terminates.

4a. System could not find signing information for the Participant.

  - 4a.1. System sends a SOAP Fault message with fault string “Failed to get signing info for member 'X': Y” (where “X” is the Participant's identifier and “Y” is the description of the encountered error) to the Client Connector. The use case terminates.

5a. The establishment of the secure channel terminates with an exception message.

  - 5a.1. System sends a SOAP Fault message with fault string containing the exception message to the Client Connector. The use case terminates.

6a. The parsing of the request message resulted in an error.

  - 6a.1. System sends a SOAP Fault message with fault string containing the encountered error details to the Client Connector. The use case terminates.

7a. The request contains a fault message.

  - 7a.1. System discards the received message. The use case terminates.

8a. Request does not contain a SOAP message.

  - 8a.1. System sends a SOAP Fault message with fault string “Request does not have SOAP message” to the Client Connector. The use case terminates.

8b. Request does not contain a signature.

  - 8b.1. System sends a SOAP Fault message with fault string “Request does not have signature” to the Client Connector. The use case terminates.

9a. The requested service is not found in the system configuration.

  - 9a1. System sends a SOAP Fault message with fault string “Unknown service: X” (where “X” is the X-Road identifier of the requested service) to the Client Connector. The use case terminates.

9b. The requesting Information System does not have access rights for the requested service.

  - 9b1. System sends a SOAP Fault message with fault string “Request is not allowed: X” (where “X” is the X-Road identifier of the requested service) to the Client Connector. The use case terminates.

9c. The requested service is disabled.

  - 9c1. System sends a SOAP Fault message with fault string “Service X is disabled: Y” (where “X” is the X-Road identifier of the requested service and “Y” is a notification message entered by the person who disabled the service) to the Client Connector. The use case terminates.

10a. Signature verification process terminates with an exception message.

  - 10a.1. System sends a SOAP Fault message with fault string containing the exception message to the Client Connector. The use case terminates.

11a. The logging process terminates with an exception message.

  - 11a.1. System sends a SOAP Fault message with fault string containing the exception message to the Client Connector. The use case terminates.

12a. System cannot find the Provider Information System address from the system configuration.

  - 12a.1. System sends a SOAP Fault message with fault string “Service address not specified for 'X'” (where “X” is the X-Road identifier of the requested service) to the Client Connector. The use case terminates.

12b. The service provider Information System's address found in the system configuration is malformed.

  - 12b1. System sends a SOAP Fault message with fault string “Malformed service address 'X': Y” (where “X” is the X-Road identifier of the requested service and Y is an exception message) to the Client Connector. The use case terminates.

12c. The request is either operational monitoring data request or Connector health data request. System looks up the address of the operational monitoring daemon form operational monitoring daemon configuration file.

  - 12c.1. Use case continues from step 13.

    - 12c.1a. The service operational monitoring daemon address found in the configuration file is malformed.

      - 12c.1a.1. System sends a SOAP Fault message with fault string to the Client Connector. The use case terminates.

13a. System fails to initiate a connection with the Provider Information System.

  - 13a.1. System sends a SOAP Fault message with fault string containing the error details to the Client Connector. The use case terminates.

13b. Provider Information System should be connected using HTTPS and the Provider Information System certificate should not be verified.

  - 13b.1. System finds the Provider Information System TLS certificate from the connection but does not verify the certificate. Use case continues from step 14.

    - 13b.1a. System fails to find the TLS certificate.

      - 13b.1a.1. System sends a SOAP Fault message with fault string “Could not get peer certificates” to the Client Connector. The use case terminates.

13c. Provider Information System should be connected using HTTPS and the Provider Information System certificate should be verified.

  - 13c.1. System finds the Provider Information System TLS certificate from the connection.

    - 13c.1a. System fails to find the TLS certificate.

      - 13c.1a.1. System sends a SOAP Fault message with fault string “Could not get peer certificates” to the Client Connector. The use case terminates.

  - 13c.2. System verifies that the TLS certificate sent by the Provider Information System matches one of the TLS certificates configured for the Provider Information System in the system configuration. Use case continues from step 14.

    - 13c.2a. System does not find any TLS certificates for the Provider Information System from the system configuration.

      - 13c.2a.1. System sends a SOAP Fault message with fault string “Client 'X' has no IS certificates” (where “X” is the identifier of the Provider Information System) to the Client Connector. The use case terminates.

    - 13c.2b. None of the TLS certificates configured for the Provider Information System match the certificate the Provider Information System presented for TLS authentication.

      - 13c.2b.1. System sends a SOAP Fault message with fault string “Server certificate is not trusted” to the Client Connector. The use case terminates.

13d. The request is either operational monitoring data request or Connector health data request. System connects to the operational monitoring daemon over gRPC.

  - 13d.1. Use case continues from step 14.

    - 13d.1a. System cannot establish a connection with the operational monitoring daemon before the gRPC deadline expires, for example because the operational monitoring daemon is stopped.

      - 13d.1a.1. System sends a SOAP Fault message with fault code `server.serverproxy.service_failed.network_error` to the Client Connector. The use case terminates.

13e. The request is either operational monitoring data request or Connector health data request. The gRPC connection to the operational monitoring daemon is secured with TLS.

  - 13e.1. System uses the shared internal gRPC identity of the Connector for the connection, and the operational monitoring daemon uses the same shared internal gRPC identity. Use case continues from step 14.

    - 13e.1a. The TLS connection cannot be established before the gRPC deadline expires.

      - 13e.1a.1. System sends a SOAP Fault message with fault code `server.serverproxy.service_failed.network_error` to the Client Connector. The use case terminates.

14a. System does not receive a response within the timeout period configured for the service in the system configuration.

  - 14a.1. System sends a SOAP Fault message containing the fault details to the Client Connector. The use case terminates.

14b. The request is either operational monitoring data request or Connector health data request. The response of the operational monitoring daemon is larger than the message size limit of the gRPC channel.

  - 14b.1. System sends a SOAP Fault message with fault code `server.serverproxy.service_failed.operational_data_response_too_large` to the Client Connector. The use case terminates.

15a. The validation process terminates with an exception message.

  - 15a.1. System sends a SOAP Fault message with fault string containing the exception message to the Client Connector. The use case terminates.

16a. The response is a SOAP Fault message.

  - 16a1. System sends a SOAP Fault message with fault string containing the received Fault message content to the Client Connector. The use case terminates.

18a. The signature creation process terminates with an exception message.

  - 18a.1. System sends a SOAP Fault message with fault string containing the exception message to the Client Connector. The use case terminates.

19a. The logging process terminates with an exception message.

  - 19a.1. System sends a SOAP Fault message with fault string containing the exception message to the Client Connector. The use case terminates.

20a. The size of the operational monitoring buffer defined with a system parameter is 0.

  - 20a.1. The operational monitoring data is not stored in operational monitoring buffer and will not be sent to the operational monitoring daemon.

**Related information**:

-   All fault strings are logged to `/var/log/xroad/proxy.log`.

-   The system parameters are described in document “X-Road 8: System Parameters” \[[UG-SYSPAR-8](#Ref_UG-SYSPAR-8)\].


### 3.5 UC MESS\_04: Verify SOAP Message

**System**: Connector

**Level**: Subfunction

**Component**: Connector

**Actors**: -

**Brief Description**: The system verifies that the SOAP message received from an Information System (Client Information System or Provider Information System) conforms to the X-Road message protocol \[[PR-MESS](#Ref_PR-MESS)\].

**Preconditions**: -

**Postconditions**: -

**Triggers**:

-   Step 4 of [3.3](#33-uc-mess_02-process-x-road-soap-request).

-   Step 14 of [3.4](#34-uc-mess_03-process-x-road-request-message).

**Main Success Scenario**:

1.  System verifies that the base content type of the message is either *text/xml* or *multipart/related*.

2.  System verifies that the SOAP message is well-formed.

**Extensions**:

1a. System fails to get the base content type from the message.

  - 1a.1. System creates an exception message: “Could not get content type from request”. The use case terminates.

1b. Base content type of the message is neither *text/xml* nor *multipart/related*.

  - 1b.1. System creates an exception message: “Invalid content type: X” (where “X” is the base content type). The use case terminates.

2a. The SOAP body element is missing from the message.

  - 2a.1. System creates an exception message: “Malformed SOAP message: body missing”. The use case terminates.

2b. The validation of the SOAP envelope against the SOAP envelope schema (<http://schemas.xmlsoap.org/soap/envelope/>) fails.

  - 2b.1. System creates an exception message containing the validation fault message. The use case terminates.

2c. The message is not a SOAP Fault and the SOAP header element is missing from the message.

  - 2c.1. System creates an exception message: “Malformed SOAP message: header missing”. The use case terminates.

2d. The message is not a SOAP Fault and the *service* header is empty.

  - 2d.1. System creates an exception message: “Message header must contain service id“. The use case terminates.

2e. The message is not a SOAP Fault and the SOAP header contains duplicate fields.

  - 2e.1. System creates an exception message: “SOAP header contains duplicate field 'X'” (where “X” is the duplicated header element name). The use case terminates.

2f. The message contains attachments and system fails to get the content type of an attachment part.

  - 2f.1. System creates an exception message: “Could not get content type for part“. The use case terminates.

2g. The *objectType* of the service client is MEMBER but the SOAP header contains the element *subsystemCode*.

  - 2g.1. System creates an exception message: “Redundant subsystem code”. The use case terminates.

2h. The *objectType* of the service client is SUBSYSTEM but the SOAP header does not contain the element *subsystemCode*.

  - 2h.1. System creates an exception message: “Missing required subsystem code”. The use case terminates.

**Related information**: -


### 3.6 UC MESS\_05: Initiate a Secure Connection

**System**: Service client's Connector

**Level**: Subfunction

**Component**: Connector

**Actor**: Provider Connector

**Brief Description**: The system initiates a secure connection with the Provider Connector and validates the authentication information of the Provider Connector.

**Preconditions**: -

**Postconditions**: -

**Trigger**: Step 11 of [3.3](#33-uc-mess_02-process-x-road-soap-request).

**Main Success Scenario**:

1.  System initiates a TLS handshake with the Provider Connector.

2.  System exchanges session authentication information with the Provider Connector.

3.  System gets the service provider identifier and authentication certificate from the session authentication information.

4.  System verifies that the authentication certificate was issued by an approved certification service provider and builds the certificate chain from the authentication certificate to a trusted certification authority (CA) certificate.

5.  System finds that one or more of the OCSP responses needed to verify the certificate chain are not cached in the system (from a previous session). System uses the authentication certificate and the registered link between the authentication certificate and the Provider Connector to find the address of the Provider Connector from the global configuration. System sends a request for missing OCSP responses to the Provider Connector.

6.  System receives and caches the OCSP responses.

7.  System verifies the authentication certificate: [3.8](#38-uc-mess_07-verify-authentication-certificate).

8.  System caches the session information.

**Extensions**:

3a. System cannot find usable certificates from the session authentication information.

  - 3a.1. System creates an exception message: “Service provider did not send correct authentication certificate“. The use case terminates.

3b. System cannot find certificates from the session authentication information.

  - 3b.1. System creates an exception message: “Could not get peer certificates from context“. The use case terminates.

4a. The authentication certificate issuer is not listed as an approved certification service in the global configuration.

  - 4a.1. System creates an exception message: “Certificate is not issued by approved certification service provider“. The use case terminates.

5a. System cannot find a link between the Provider Connector and the authentication certificate received from the Provider Connector from the global configuration (the authentication certificate is not registered in the X-Road Registry as a certificate used by the Provider Connector).

  - 5a.1. System creates an exception message: “Unable to find provider address for authentication certificate X (service provider: Y)” (where “X” is the serial number of the authentication certificate the Provider Connector sent and “Y” is the service provider's identifier). The use case terminates.

6a. System did not receive all the OCSP responses needed to verify the certificate chain.

  - 6a.1. System creates an exception message: “Could not get all OCSP responses from server (expected X, but got Y)” (where “X” is the number of certificates in the certificate chain and “Y” is the number of OCSP responses received from the Provider Connector). The use case terminates.

7a. The authentication certificate verification process terminates with an exception message.

  - 7a.1. The use case terminates with the exception message.

**Related information**: -


### 3.7 UC MESS\_06: Establish the Secure Connection

**System**: Service provider's Connector

**Level**: Subfunction

**Component**: Connector

**Actor**: Client Connector

**Brief Description**: The system finishes setting up the secure connection initiated by the Client Connector by validating the authentication information received from the Client Connector.

**Preconditions**: Client Connector has initiated the secure connection and the system has received validation information from the Client Connector.

**Postconditions**: -

**Trigger**: Step 5 of [3.4](#34-uc-mess_03-process-x-road-request-message).

**Main Success Scenario**:

1.  System verifies that the request message received from the Client Connector contains OCSP responses.

2.  System verifies that the authentication certificate of the Client Connector was issued by an approved certification service provider.

3.  System verifies the authentication certificate of the Client Connector: [3.8](#38-uc-mess_07-verify-authentication-certificate).

**Extensions**:

1a. System cannot find the OCSP response needed to verify the authentication certificate.

  - 1a.1. System creates an exception message: “Cannot verify TLS certificate, corresponding OCSP response is missing“. The use case terminates.

2a. The authentication certificate issuer is not listed as an approved certification service in the global configuration.

  - 2a.1. System creates an exception message: “Certificate is not issued by approved certification service provider“. The use case terminates.

3a. The verification process terminates with an exception message.

  - 3a.1. The use case terminates with the exception message.

**Related information**: -


### 3.8 UC MESS\_07: Verify Authentication Certificate

**System**: Connector

**Level**: Subfunction

**Component**: Connector

**Actors**: -

**Brief Description**: The system validates the authentication certificate and verifies that the peer Connector is entitled to use the authentication certificate it presented and that it is entitled to send messages on behalf of the service client (in case the Provider Connector performs the verification) or the service provider (in case the Client Connector performs the verification).

**Preconditions**: -

**Postconditions**: The validity of the authentication certificate is either verified or refuted.

**Triggers**:

-   Step 7 of [3.6](#36-uc-mess_05-initiate-a-secure-connection).

-   Step 3 of [3.7](#37-uc-mess_06-establish-the-secure-connection).

**Main Success Scenario**:

1.  System verifies that the certificate is an authentication certificate (The certificate is an authentication certificate, if it has *ExtendedKeyUsage* extension which contains *ClientAuthentication* or if it has *keyUsage* extension which has *digitalSignature*, *keyEncipherment* or *dataEncipherment* bit set).

2.  System builds the certificate chain from the authentication certificate to a trusted certification authority (CA) certificate.

3.  System verifies the certificate chain: [3.13](#313-uc-mess_12-verify-certificate-chain).

4.  System verifies (using global configuration) that the authentication certificate is registered for the Connector who provided the authentication certificate and the Connector is entitled to send messages on behalf of the service client/service provider (the service provider/service client is registered as a client of the Connector).

**Extensions**:

1a. The certificate is not an authentication certificate.

  - 1a.1. System creates an exception message: “Peer certificate is not an authentication certificate“. The use case terminates.

2a. System does not find enough certificates to build a certificate chain.

  - 2a.1. System creates an exception message: “Chain must have at least user's certificate and root certificate authority“. The use case terminates.

2b. System encounters an error while building the certificate path from the signing certificate to the trusted root certificate.

  - 2b.1. System creates an exception message containing the details of the encountered error. The use case terminates.

3a. The certificate chain validation process terminates with an exception message.

  - 3a.1. The use case terminates with the exception message.

4a. Connector is not entitled to send messages on behalf of the service client/service provider.

  - 4a.1. System creates an exception message: “Client 'X' is not registered at security server Y” (where “X” is the identifier of the service client or service provider and “Y” is the identifier of the Connector who provided the authentication certificate). The use case terminates.

4b. The presented authentication certificate is not registered in the Registry.

  - 4b.1. System creates an exception message: “Authentication certificate X is not associated with any security server” (where “X” is the subject name of the authentication certificate). The use case terminates.

**Related information**: -


### 3.9 UC MESS\_08: Create Signature

**System**: Connector

**Level**: Subfunction

**Component**: Connector

**Actors**: -

**Brief Description**: The system signs the message using the signature key and certificate of the service client (in case the Client Connector creates the signature) or the service provider (in case the Provider Connector creates the signature).

**Preconditions**: -

**Postconditions**: -

**Triggers**:

-   Step 12 of [3.3](#33-uc-mess_02-process-x-road-soap-request).

-   Step 18 of [3.4](#34-uc-mess_03-process-x-road-request-message).

**Main Success Scenario**:

1.  System finds signing information (key, certificate, OCSP responses) for the Participant that sent the message to be signed.

2.  System creates the signature. Please see documents “Profile for High-Perfomance Digital Signature” \[[HPDS](#Ref_HPDS)\] and “Using Batch Hashing for Signing and Time-Stamping” \[[BATCH](#Ref_BATCH)\] for detailed description of X-Road signatures.

**Extensions**:

1a. System could not find signing info for the Participant.

  - 1a.1. System creates an exception message: “Failed to get signing info for member 'X': Y” (where “X” is the Participant's identifier and “Y” is the description of the encountered error). The use case terminates.

1b. System could not find any usable (active, valid) signing certificates for the Participant.

  - 1b.1. System creates an exception message: “Failed to get signing info for member 'X': Member 'X' has no suitable certificates” (where “X” is the Participant's identifier). The use case terminates.

2a. System could not build the certificate chain for the signing certificate.

  - 2a.1. System creates an exception message: “Got empty certificate chain for certificate X” (where X is the certificate serial number). The use case terminates

2b. System did not find an OCSP response for one or more certificates in the certificate chain.

  - 2b.1. System creates an exception message: “Could not get OCSP responses for certificates (X)” (where “X” is the list of certificates). The use case terminates.

**Related information**: -


### 3.10 UC MESS\_09: Log Message and Signature to Message Log

**System**: Connector

**Level**: Subfunction

**Component**: Connector

**Actors**: -

**Brief Description**: The system verifies that logging is allowed (if the time of last successful timestamping is older than specified by the security policy, then no more messages are accepted by the message log) and creates a log record containing the message and the signature. If the system is configured for synchronous timestamping, then the logging process includes timestamping of the created log record.

**Preconditions**: -

**Postconditions**: -

**Triggers**:

-   Steps 13 and 21 of [3.3](#33-uc-mess_02-process-x-road-soap-request).

-   Steps 11 and 19 of [3.4](#34-uc-mess_03-process-x-road-request-message).

**Main Success Scenario**:

1.  System verifies that at least one timestamping service exists in the system configuration.

2.  System verifies that timestamping has not been failing for longer than the period set by the Connector system parameter *acceptable-timestamp-failure-period*.

3.  System creates a log record consisting of the SOAP message (attachments are not logged) and the signature and saves the record to message log.

4.  System verifies that the log record should be timestamped synchronously to the messaging process (Connector system parameter *timestamp-immediately* value is set to *true*).

5.  System timestamps the message log record: [3.11](#311-uc-mess_10-timestamp-message-log-records) from step 2.

**Extensions**:

1a. No timestamping services are found in the system configuration.

  - 1a.1. System creates an exception message: “Cannot time-stamp messages: no time-stamping services configured“. The use case terminates.

2a. Timestamping has been failing for longer than the allowed period.

  - 2a.1. System creates an exception message: “Cannot time-stamp messages“. The use case terminates.

3a. Creating or saving the log record encounters an error.

  - 3a.1. System creates an exception message containing the details of the encountered error. The use case terminates.

4a. The Connector system parameter *timestamp-immediately* value is set to *false*.

  - 4a.1. System timestamps the log record asynchronously, at the next time timestamping is triggered by the timer defined by Registry system parameter *timeStampingIntervalSeconds*. The use case terminates.

5a. Timestamping terminates with an exception message.

  - 5a.1. The use case terminates with the exception message.

**Related information**: -


### 3.11 UC MESS\_10: Timestamp Message Log Records

**System**: Connector

**Level**: Subfunction

**Component**: Connector

**Actor**: TSS

**Brief Description**: The system finds log records that need to be timestamped, creates a timestamping request and sends it to the TSS. Upon receiving the response from the TSS, the system validates the response and logs it to the message log.

**Preconditions**: -

**Postconditions**: -

**Triggers**:

-   Step 5 of [3.10](#310-uc-mess_09-log-message-and-signature-to-message-log) if the Connector system parameter *timestamp-immediately* value is set to *true.*

-   Timer defined by Registry system parameter *timeStampingIntervalSeconds* if the Connector system parameter *timestamp-immediately* value is set to *false.*

**Main Success Scenario**:

1.  System verifies that message log records that need to be timestamped exist.

2.  System verifies that the system configuration contains valid global configuration.

3.  System looks up timestamping service addresses from the system configuration.

4.  System creates timestamping request, sends the request to the first timestamping service found in the system configuration and receives the response.

5.  System reads the response and verifies that the timestamp was granted (status of the response is either *granted* or *grantedWithMods*).

6.  System verifies that the response corresponds with the request.

7.  System verifies that the timestamp is signed by an approved timestamping authority.

8.  System creates a timestamp record that contains the timestamp and saves the timestamp record to database. System associates the timestamped message records with the timestamp record.

**Extensions**:

1a. No log records that need timestamping are found.

  - 1a.1. The use case terminates.

2a. Global configuration is expired.

  - 2a.1. System creates an exception message: “Global configuration is expired”. The use case terminates.

3a. No timestamping services are found in the system configuration.

  - 3a.1. System creates an exception message: “Cannot time-stamp, no TSP URLs configured“. The use case terminates.

4a. System failed to get a response from the timestamping service.

  - 4a.1. System sends the timestamping request to the next timestamping service found in the system configuration.

    - 4a.1a. System fails to get a response. The use case continues from step 4a.1.

    - 4a.1b. System has tried and failed to get a response from all the timestamping services listed in the system configuration.

      - 4a.1b.1. System creates an exception message: “Failed to get time stamp from any time-stamping providers“. The use case terminates.

5a. System failed to read the response.

  - 5a.1. System creates an exception message: “Could not read time-stamp response“. The use case terminates.

5b. Timestamp was not granted.

  - 5b.1. System creates an exception message containing the response status information. The use case terminates.

6a. The verification resulted in an error (the response does not correspond to the request).

  - 6a.1. System creates an exception message containing the details of the encountered error. The use case terminates.

7a. System does not find the certificate of the timestamp signer from the list of approved timestamping services.

  - 7a.1. System creates an exception message: “Could not find TSP certificate for timestamp“. The use case terminates.

7b. System fails to get timestamp signer information.

  - 7b.1. System creates an exception message: “Could not get signer information for X” (where “X” is the serial number of the certificate used to sign the timestamp.). The use case terminates.

7c. Verification of the signature fails.

  - 7c.1. System creates an exception message: “Failed to verify timestamp“. The use case terminates.

8a. Creating or saving the log record fails or associating the log records with the timestamp record fails.

  - 8a.1. System creates an exception message containing the error information. The use case terminates.

**Related information**:

-   Information about timestamping in X-Road system can be found in documents “Profile for High-Perfomance Digital Signature” \[[HPDS](#Ref_HPDS)\] and “Using Batch Hashing for Signing and Time-Stamping” \[[BATCH](#Ref_BATCH)\].


### 3.12 UC MESS\_11: Verify Signature

**System**: Connector

**Level**: Subfunction

**Component**: Connector

**Actors**: -

**Brief Description**: System verifies that the signature is valid.

**Preconditions**: -

**Postconditions**: -

**Triggers**:

-   Step 18 of [3.3](#33-uc-mess_02-process-x-road-soap-request).

-   Step 10 of [3.4](#34-uc-mess_03-process-x-road-request-message).

**Main Success Scenario**:

1.  System validates the signature against the XAdES schema \[UC-OPMON](#Ref_UC-OPMON)\]).

2.  System verifies that the signature is a batch signature and verifies the hash chain (hash chain verification steps are described in document “Using Batch Hashing for Signing and Time-Stamping” \[[BATCH](#Ref_BATCH)\]).

3.  System verifies that the signature contains a signing certificate (*keyUsage* extension of the certificate has *nonRepudiation* bit set).

4.  System verifies that the signing certificate was issued by an approved certification service.

5.  System verifies that the signing certificate was issued to the Participant who (or whose subsystem) sent the message the signature was attached to.

6.  System verifies the signature value.

7.  System verifies the certificate chain using the signing certificate, OCSP responses and any extra certificates: [3.13](#313-uc-mess_12-verify-certificate-chain).

**Extensions**:

1a. Validation against the schema fails.

  - 1a.1. System creates an exception message containing the validation errors. The use case terminates.

2a. The signature is not a batch signature.

  - 2a.1. The use case continues form step 3.

2b. Hash chain verification fails.

  - 2b.1. System creates an exception message containing the encountered verification error. The use case terminates.

3a. System did not find a signing certificate in the signature.

  - 3a.1. System creates an exception message: “Signature does not contain signing certificate“. The use case terminates.

3b. The signing certificate does not qualify as a signing certificate.

  - 3b.1. System creates an exception message: “Certificate X is not a signing certificate” (where “X” is the subject name of the certificate). The use case terminates.

4a. System did not find the issuer of the certificate from the list of approved certification services in the global configuration.

  - 4a.1. System creates an exception message: “Certificate is not issued by approved certification service provider“. The use case terminates.

5a. System fails to read the identifier of the subject of the certificate from the signing certificate.

  - 5a.1. System creates an exception message containing the encountered error. The use case terminates.

5b. The subject common name does not match the identifier of the sender of the message.

  - 5b.1. System creates an exception message: “Name in certificate (X) does not match name in message (Y)” (where “X” is the common name of the person the certificate was issued to and “Y” is the identifier of the Participant who sent the message). The use case terminates.

6a. Verification of the signature value failed.

  - 6a.1. System creates an exception message: “Signature is not valid“. The use case terminates.

7a. The certificate chain validation process terminates with an exception message.

  - 7a.1. The use case terminates with the exception message.

**Related information**: -


### 3.13 UC MESS\_12: Verify Certificate Chain

**System**: Connector

**Level**: Subfunction

**Component**: Connector

**Actors**: -

**Brief Description**: System verifies the certificate chain.

**Preconditions**: -

**Postconditions**: -

**Triggers**:

-   Step 3 of [3.8](#38-uc-mess_07-verify-authentication-certificate).

-   Step 8 of [3.12](#312-uc-mess_11-verify-signature).

**Main Success Scenario**:

1.  System builds the certificate chain from the signature or authentication certificate (depending on the trigger of this use case) to a trusted certification authority (CA) certificate.

2.  System validates the certificate chain.

3.  System finds and validates the OCSP responses for each certificate in the certificate chain: [3.14](#314-uc-mess_13-validate-an-ocsp-response).

**Extensions**:

2a. Validation of the certificate chain failed.

  - 2a.1. System creates an exception message containing the details of the validation error. The use case terminates.

3a. System cannot find an OCSP response for a certificate in the certificate chain.

  - 3a.1. System creates an exception message: “Unable to find OCSP response for certificate X” (where “X” is the subject name of the certificate). The use case terminates.

3b. An OCSP response validation process terminates with an exception message.

  - 3b.1. The use case terminates with the exception message.

**Related information**: -


### 3.14 UC MESS\_13: Validate an OCSP Response

**System**: Connector

**Level**: Subfunction

**Component**: Connector

**Actors**: -

**Brief Description**: System verifies that the OCSP response is valid and the OCSP response status is *good*.

**Preconditions**: -

**Postconditions**: -

**Trigger**: Step 3 of [3.13](#313-uc-mess_12-verify-certificate-chain).

**Main Success Scenario**:

1.  System verifies that the certificate identified in a response received from the OCSP responder corresponds to the one identified in the corresponding request.

2.  System verifies that the signature on the OSCP response is valid.

3.  System verifies that the signer is currently authorised to sign the OCSP responses for the Certification Authority that has issued the certificate the OCSP response was given to.

4.  System verifies that the OCSP response is not older than allowed by the global configuration. The validity period of OCSP responses is defined by the Registry system parameter *ocspFreshnessSeconds*.

5.  System verifies (when available) that the time at or before which newer information will be available about the status of the certificate is greater than the current time.

6.  System verifies the OCSP response status value is *good*.

**Extensions**:

1a. The certificate in the OCSP response does not match the one in the request.

  - 1a.1. System creates an exception message: “OCSP response does not apply to certificate (sn = X)” (where “X” is the serial number of the certificate). The use case terminates.

2a. System cannot find the OCSP responder certificate needed to validate the signature.

  - 2a.1. System creates an exception message: “Could not find OCSP certificate for responder ID“. The use case terminates.

2b. The validation of the signature fails.

  - 2b.1. System creates an exception message: “Signature on OCSP response is not valid“. The use case terminates.

3a. The OCSP responder is not authorised to sign OCSP responses for the Certification Authority that has issued the certificate.

  - 3a.1. System creates an exception message: “OCSP responder is not authorized for given CA“. The use case terminates.

4a. The OCSP status is too old.

  - 4a.1. System creates an exception message: “OCSP response is too old (thisUpdate: X)“, where “X” is a date representing the beginning time of validity of this response. The use case terminates.

5a. Newer information about the status of the certificate should be available.

  - 5a.1. System creates an exception message: “OCSP response is too old: newer information is available“. The use case terminates.

6a. The status of the OCSP response is not *good*.

  - 6a.1. System creates an exception message: “OCSP response indicates certificate status is X”, where “X” is the status (possible values: *unknown*, *revoked (date: &lt;revocation time&gt;)*, *invalid*) of the OCSP response. The use case terminates.

**Related information**: -


### 3.15 UC MESS\_14: Get OCSP Responses

**System**: Connector

**Level**: Subfunction

**Component**: Connector

**Actors**: -

**Brief Description**: System gets and caches OCSP responses for usable certificates using OCSP responders defined in the global configuration.

**Preconditions**: -

**Postconditions**: -

**Trigger**: Timer. The system calculates the timer interval by dividing the Registry system parameter *ocspFreshnessSeconds* value by 10.

The value of *ocspFreshnessSeconds* determines the validity period of the cached OCSP responses. To buffer against temporary OCSP responder service malfunctions or system failures, the refresh interval of the responses is set to 10 times less than the validity period.

**Main Success Scenario**:

1.  System verifies that the system configuration contains valid global configuration.

2.  System finds certificates from the system configuration that are in *Registered* state and not disabled or expired.

3.  System gets an OCSP response for each found certificate: [3.16](#316-uc-mess_15-get-and-verify-ocsp-response).

4.  System caches the received OCSP responses.

**Extensions**:

1a. Global configuration is expired.

  - 1a.1. System creates an exception message: “Global configuration is expired”. The use case terminates.

2a. System cannot find any certificates that are not disabled or expired.

  - 2a.1. The use case terminates.

**Related information**: -


### 3.16 UC MESS\_15: Get and Verify OCSP Response

**System**: Connector

**Level**: Subfunction

**Component**: Connector

**Actor**: OCSP responder

**Brief Description**: System finds OCSP responders for a certificate, makes an OCSP request and validates the received response.

**Preconditions**: -

**Postconditions**: -

**Triggers**:

-   Step 3 of [3.15](#315-uc-mess_14-get-ocsp-responses).

-   Certificate import (see \[[UC-SS](#Ref_UC-SS)\]).

**Main Success Scenario**:

1.  System finds OCSP responder addresses from the global configuration.

2.  System gets an OCSP response from one of the found OCSP responders.

3.  System verifies the OCSP response:

    1.  System verifies that the certificate identified in a response received from the OCSP responder corresponds to the one in the corresponding request.

    2.  System verifies that the signature on the OSCP response is valid.

    3.  System verifies that the signer is currently authorised to sign the OCSP responses for the Certification Authority that has issued the certificate the OCSP response was given to.

    4.  System verifies that the OCSP response is not older than allowed by the global configuration. The validity period of OCSP responses is defined by the Registry system parameter *ocspFreshnessSeconds.*

    5.  System verifies (when available) that the time at or before which newer information will be available about the status of the certificate is greater than the current time.

**Extensions**:

1a. System cannot find any OCSP responders for a certificate.

  - 1a.1. System logs an error message: “No OCSP responder URIs available”. The use case terminates.

2a. System cannot get a response from an OCSP responder.

  - 2a.1. System logs an error message: “Unable to fetch response from responder at X” (where X is the OCSP responder address).

2b. System cannot get an OCSP response from any of the responders.

  - 2b.1. System logs an error message: “Unable to get valid OCSP response from any responders“. The use case terminates.

3a. Validation of the OCSP response fails.

  - 3a.1. System logs a warning message: “Received OCSP response that failed verification“. The use case terminates.

**Related information**: -


### 3.17 UC MESS\_16: Store Operational Monitoring Data and Forward the Data to Operational Monitoring Daemon

**System**: Connector

**Level**: Subfunction

**Component**: Connector

**Actors**: -

**Brief Description**: Connector stores operational monitoring data in operational monitoring buffer. One operational monitoring data record is created for each request during the message exchange. Connector forwards operational data stored in operational monitoring buffer to operational monitoring daemon. Successfully forwarded records are removed from the operational monitoring buffer.

**Preconditions**: -

**Postconditions**: -

**Triggers**:

-   Step 22 of [3.3](#33-uc-mess_02-process-x-road-soap-request).

-   Step 20 of [3.4](#34-uc-mess_03-process-x-road-request-message).

-   The time interval for periodical sending of operational monitoring data has passed.

**Main Success Scenario**:

1.  System stores the following data in the operational monitoring buffer (the fields not marked as mandatory are optional):

    -   the internal IP of the Connector (mandatory);

    -   type of the Connector (either *Client* or *Producer*, mandatory);

    -   request in timestamp (In the client's Connector: the Unix timestamp in milliseconds when the request was received by the client's Connector. In the service provider's Connector: the Unix timestamp in milliseconds when the request was received by the service provider's Connector. Mandatory.);

    -   request out timestamp (In the client's Connector: the Unix timestamp in milliseconds when the request was sent out from the client's Connector to the client's Information System. In the service provider's Connector: the Unix timestamp in milliseconds when the request was sent out from the service provider's Connector. If the request is either a metadata request or a proxy monitoring data request the value of the parameter is equal to ‘request in timestamp’);

    -   response in timestamp (In the client's Connector: the Unix timestamp in milliseconds when the response was received by the client's Connector. In the service provider's Connector: the Unix timestamp in milliseconds when the response was received by the service provider's Connector. If the request is either a metadata request or a proxy monitoring data request the value of the parameter is equal to ‘response out timestamp’);

    -   response out timestamp (In the client's Connector: the Unix timestamp in milliseconds when the response was sent out from the client's Connector to the client's Information System. In the service provider's Connector: the Unix timestamp in milliseconds when the response was sent out from the service provider's Connector. Mandatory.);

    -   the Dataspace Identifier of the Dataspace used by the client;

    -   the Participant Class of the Participant (client);

    -   the Participant Code of the Participant (client);

    -   the subsystem code of the Participant (client);

    -   the Dataspace Identifier of the Dataspace used by the service provider;

    -   the Participant Class of the Participant (service provider);

    -   the Participant Code of the Participant (service provider);

    -   the subsystem code of the Participant (service provider);

    -   the code of the service;

    -   the version number of the service;

    -   the class of the represented party;

    -   the code of the represented party;

    -   the unique identifier of the message;

    -   the personal code of the client that initiated the request;

    -   the client's internal identifier of the message;

    -   the version of the X-Road message protocol;

    -   the external address of client's Connector (IP or host name) defined in global configuration;

    -   the external address of service provider's Connector (IP or host name) defined in global configuration;

    -   the size of the request (bytes);

    -   the size of the MIME-container of the request (bytes);

    -   the number of attachments of the request;

    -   the size of the response (bytes);

    -   the size of the MIME-container of the response (bytes);

    -   the number of attachments of the response;

    -   the indication of successful/unsuccessful request mediation (boolean; mandatory);

    -   SOAP fault code;

    -   SOAP fault reason.

2.  System verifies how many records there are in operational monitoring buffer and composes a message.

3.  System connects to the operational monitoring daemon over gRPC.

4.  System forwards the operational data record(s) to the operational monitoring daemon. The number of records included in one message and the maximum size of a message are defined by system parameters.

5.  System receives an acknowledgement from operational monitoring daemon.

6.  System removes successfully forwarded record(s) from operational monitoring buffer.

7.  System verifies that there are no more records in operational monitoring buffer.

**Extensions**:

1a. The size limit of the operational monitoring buffer has been exceeded.

  - 1a.1. System removes the oldest record from the operational monitoring buffer and logs a warning message: “Operational monitoring buffer overflow, removing the eldest record ‘X’”, where “X” is the index of the record in operational monitoring buffer.

  - 1a.2. Use case continues from step 1.

1b. The time interval for periodical sending of operational monitoring data (defined by a system parameter) has passed.

  - 1b.1. Use case continues from step 2.

2a. System verifies that the process of sending operational data to operational monitoring daemon is not finished.

  - 2a.1. Use case terminates.

2b. System verifies that there are no operational monitoring records in operational monitoring buffer.

  - 2b.1. Use case terminates.

3a. System cannot establish a connection with the operational monitoring daemon before the gRPC deadline expires.

  - 3a.1. System logs an error message. The use case terminates.

3b. The gRPC connection to the operational monitoring daemon is secured with TLS.

  - 3b.1. System uses the shared internal gRPC identity of the Connector for the connection, and the operational monitoring daemon uses the same shared internal gRPC identity. Use case continues from step 4.

    - 3b.1a. The TLS connection cannot be established before the gRPC deadline expires.

      - 3b.1a.1. System logs an error message. The use case terminates.

5a. Storing operational monitoring data in operational monitoring daemon failed.

  - 5a.1. Use case terminates.

6a. System verifies that there are more records in operational monitoring buffer.

  - 6a.1. Use case continues from step 3.

**Related information**: The functionality of operational monitoring daemon is described in \[[UC-OPMON](#Ref_UC-OPMON)\].


## Annex A Sequence Diagram for Messaging

![](img/uc-mess_sequence_diagram_for_participant_communication.svg)

