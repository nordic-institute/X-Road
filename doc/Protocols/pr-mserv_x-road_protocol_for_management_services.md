# X-Road: Protocol for Management Services <!-- omit in toc -->

**Technical Specification**

Version: 1.21  
Doc. ID: PR-MSERV

| Date       | Version | Description                                                                  | Author               |
|------------|---------|------------------------------------------------------------------------------|----------------------|
| 19.08.2015 | 0.1     | Initial version                                                              | Martin Lind          |
| 28.08.2015 | 0.2     | Added comments and made editorial changes                                    | Margus Freudenthal   |
| 03.09.2015 | 0.3     | Re-structuring and accuracy improvements                                     | Martin Lind          |
| 13.09.2015 | 0.4     | Made editorial changes                                                       | Margus Freudenthal   |
| 16.09.2015 | 0.5     | Correct example message for authentication certificate registration request  | Martin Lind          |
| 17.09.2015 | 0.6     | Improvements for example messages and referential improvements               | Martin Lind          |
| 17.09.2015 | 0.7     | Improvements for Schema fragments                                            | Martin Lind          |
| 18.09.2015 | 0.8     | Updating Schema in the WSDL                                                  | Martin Lind          |
| 21.09.2015 | 1.0     | Editorial changes made                                                       | Imbi Nõgisto         |
| 21.09.2015 | 1.1     | Document renamed                                                             | Imbi Nõgisto         |
| 01.10.2015 | 1.2     | Field *requestId* added and redundant elements removed                       | Martin Lind          |
| 05.10.2015 | 1.3     | Updated example messages                                                     | Martin Lind          |
| 06.10.2015 | 1.4     | Correct header fields for WSDL                                               | Martin Lind          |
| 17.10.2015 | 1.6     | Editorial changes related to *requestId* field                               | Margus Freudenthal   |
| 28.10.2015 | 1.7     | Complete X-Road identifiers schema added                                     | Siim Annuk           |
| 30.10.2015 | 1.8     | Header field *userId* removed from management services WSDL                  | Kristo Heero         |
| 11.12.2015 | 1.9     | Corrected documentation about registering only subsystems                    | Siim Annuk           |
| 07.06.2017 | 1.10    | Additional signature algorithms supported                                    | Kristo Heero         |
| 06.03.2018 | 1.11    | Added terms section, term doc reference and link, fixed references           | Tatu Repo            |
| 06.02.2019 | 1.12    | Update *clientReg* message description                                       | Petteri Kivimäki     |
| 03.06.2019 | 1.13    | Add ownerChange management service                                           | Ilkka Seppälä        |
| 29.06.2019 | 1.14    | Rename *newOwner* element to *client* in ownerChange management service      | Petteri Kivimäki     |
| 10.05.2023 | 1.15    | Security Categories removed.                                                 | Justas Samuolis      |
| 20.11.2023 | 1.16    | Add *addressChange* management service                                       | Justas Samuolis      |
| 11.12.2023 | 1.17    | *clientDisable* and *clientEnable* services                                  | Madis Loitmaa        |
| 07.03.2025 | 1.18    | Add *clientRename* management service and update *clientReg* service         | Ovidijus Narkevičius |
| 29.04.2025 | 1.19    | Add *maintenanceModeEnable* and *maintenanceModeDisable* management services | Ovidijus Narkevičius |
| 29.04.2025 | 1.20    | Update Introduction section                                                  | Mohamed Elbeltagy    |
| 01.12.2026 | 1.21    | Add *systemDidReg* and *memberDidReg* management services                    | Justas Samuolis      |

## Table of Contents <!-- omit in toc -->

- [License](#license)
- [1 Introduction](#1-introduction)
  - [1.1 Terms and abbreviations](#11-terms-and-abbreviations)
  - [1.2 References](#12-references)
- [2 Format of the Messages](#2-format-of-the-messages)
  - [2.1 *clientReg* - Security Server Client Registration](#21-clientreg---security-server-client-registration)
  - [2.2 *clientDeletion* - Security Server Client Deletion](#22-clientdeletion---security-server-client-deletion)
  - [2.3 *authCertReg* - Security Server Authentication Certificate Registration](#23-authcertreg---security-server-authentication-certificate-registration)
  - [2.4 *authCertDeletion* - Security Server Authentication Certificate Deletion](#24-authcertdeletion---security-server-authentication-certificate-deletion)
  - [2.5 *ownerChange* - Security Server Owner Change](#25-ownerchange---security-server-owner-change)
  - [2.6 *addressChange* - Security Server address change](#26-addresschange---security-server-address-change)
  - [2.7 *clientDisable* - Disable Security Server Client Subsystem Temporarily](#27-clientdisable---disable-security-server-client-subsystem-temporarily)
  - [2.8 *clientEnable* - Enable Security Server Client Subsystem](#28-clientenable---enable-security-server-client-subsystem)
  - [2.9 *clientRename* - Rename Security Server Client Subsystem](#29-clientrename---rename-security-server-client-subsystem)
  - [2.10 *maintenanceModeEnable* - Enable Maintenance Mode for the Security Server](#210-maintenancemodeenable---enable-maintenance-mode-for-the-security-server)
  - [2.11 *maintenanceModeDisable* - Disable Maintenance Mode for the Security Server](#211-maintenancemodedisable---disable-maintenance-mode-for-the-security-server)
  - [2.12 *systemDidReg* - Security Server SYSTEM DID and DSP Base URL Registration](#212-systemdidreg---security-server-system-did-and-dsp-base-url-registration)
  - [2.13 *memberDidReg* - Security Server Member DID Registration](#213-memberdidreg---security-server-member-did-registration)
  - [2.14 Size Limits of Management Requests](#214-size-limits-of-management-requests)
- [Annex A. Example messages](#annex-a-example-messages)
  - [A.1 clientReg](#a1-clientreg)
  - [A.2 clientDeletion](#a2-clientdeletion)
  - [A.3 authCertReg](#a3-authcertreg)
  - [A.4 authCertDeletion](#a4-authcertdeletion)
  - [A.5 ownerChange](#a5-ownerchange)
  - [A.6 addressChange](#a6-addresschange)
  - [A.7 clientDisable](#a7-clientdisable)
  - [A.8 clientEnable](#a8-clientenable)
  - [A.9 clientRename](#a9-clientrename)
  - [A.10 maintenanceModeEnable](#a10-maintenancemodeenable)
  - [A.11 maintenanceModeDisable](#a11-maintenancemodedisable)
  - [A.12 systemDidReg](#a12-systemdidreg)
  - [A.13 memberDidReg](#a13-memberdidreg)
- [Annex B WSDL File for Management Services](#annex-b-wsdl-file-for-management-services)

## License

This work is licensed under the Creative Commons Attribution-ShareAlike 3.0 Unported License. To view a copy of this license, visit http://creativecommons.org/licenses/by-sa/3.0/.

## 1 Introduction

Management services are services provided by the X-Road governing organization to manage Security Servers and Security Server clients. They are called by Security Servers to register in Central Server the configuration changes made by the Security Server administrator. The management services are the following:

* *clientReg* – registering an X-Road subsystem as a client of the Security Server;

* *clientDeletion* – removing a client from the Security Server;

* *authCertReg* – adding an authentication certificate to the Security Server;

* *authCertDeletion* – removing an authentication certificate from the Security Server.
  
* *ownerChange* - changing the owner member of the Security Server.
  
* *addressChange* - changing Security Server's address.

* *clientDisable* - disabling Security Server's client subsystem temporarily.

* *clientEnable* - enabling disabled Security Server's client subsystem.

* *clientRename* - renaming Security Server's client subsystem.

* *maintenanceModeEnable* - enabling Security Server's maintenance mode.

* *maintenanceModeDisable* - disabling Security Server's maintenance mode.

* *systemDidReg* - registering the SYSTEM DID and the DSP base URL of the Security Server.

* *memberDidReg* - registering the DIDs of the members that the Security Server serves.


The management services are implemented as standard X-Road services (see \[[PR-MESS](#Ref_PR-MESS)\] for detailed description of the protocol) that are offered by the X-Road governing authority. The exceptions are the *authCertReg* and *systemDidReg* services that, for technical reasons, are implemented as HTTPS POST (see below for details).

This protocol builds on existing transport and message encoding mechanisms. Therefore, this specification does not cover the technical details and error conditions related to making HTTPS requests together with processing MIME-encoded messages. These concerns are discussed in detail in their respective standards.

Section 2 as well as [Annex B](#annex-b-wsdl-file-for-management-services), of this specification contain normative information. All the other sections are informative in nature. All the references are normative.

This specification does not include option for partially implementing the protocol – the conformant implementation must implement the entire specification.

The key words "MUST", "MUST NOT", "REQUIRED", "SHALL", "SHALL NOT", "SHOULD", "SHOULD NOT", "RECOMMENDED", "MAY", and "OPTIONAL" in this document (in uppercase, as shown) are to be interpreted as described in \[[REQUIREMENT](#Ref_REQ)\].

### 1.1 Terms and abbreviations

See X-Road terms and abbreviations documentation \[[TA-TERMS](#Ref_TERMS)\].

### 1.2 References

- <a name="Ref_REQ"></a>[REQUIREMENT] Key words for use in RFCs to Indicate Requirement Levels. Request for Comments 2119, Internet Engineering Task Force, March 1997.
- <a name="Ref_DM-CS"></a>[DM-CS] X-Road: Central Server Data Model. Document ID: [DM-CS](../DataModels/dm-cs_x-road_central_server_configuration_data_model.md)
- <a name="Ref_PR-MESS"></a>[PR-MESS] X-Road: Message Protocol v4.0. Document ID: [PR-MESS](../Protocols/pr-mess_x-road_message_protocol.md)
- <a name="Ref_WSDL"></a>[WSDL] Web Services Description Language (WSDL) 1.1. World Wide Web Consortium. 15 March 2001.
- <a name="Ref_DER"></a>[DER] DER encoding. ITU-T X.690. July 2002.
- <a name="Ref_TERMS" class="anchor"></a>\[TA-TERMS\] X-Road Terms and Abbreviations. Document ID: [TA-TERMS](../terms_x-road_docs.md).

## 2 Format of the Messages

This section describes the input and output parameters of the management services. The low-level technical details of the services are specified using the WSDL \[[WSDL](#Ref_WSDL)\] syntax. See [Annex  B](#annex-b-wsdl-file-for-management-services) for management services WSDL file.

### 2.1 *clientReg* - Security Server Client Registration

The client registration service is invoked by the Security Server when a new client is added to the server.

The body of the client registration message (request or response) contains the following fields:

* **client** – identifier of the subsystem to be added to the Security Server;

* **subsystemName** – optional new name of the subsystem if client is subsystem;

* **server** – identifier of the Security Server where the client is added;

* **requestId** – for responses only, unique identifier of the request that is stored in the Central Server database \[[DM-CS](#Ref_DM-CS)\].

The XML Schema fragment of the client registration request body is shown below. For clarity, documentation in the schema fragment is omitted.

```xml
<xsd:complexType name="ClientRequestType">
    <xsd:sequence>
        <xsd:element name="server" type="id:XRoadSecurityServerIdentifierType"/>
        <xsd:element name="client" type="id:XRoadClientIdentifierType"/>
        <xsd:element name="subsystemName" type="string" minOccurs="0" />
        <element name="requestId" type="tns:RequestIdType" minOccurs="0"/>
    </xsd:sequence>
</xsd:complexType>
```

The request is sent using HTTP POST method. The content type of the request MUST be *multipart/related* and the request must contain the following MIME parts.

1. X-Road SOAP request message. The message MUST contain the regular X-Road headers and the two data fields (*server*, *client*). The content type of this part MUST be *text/xml*.

2. Signature of the member that owns the subsystem to be registered as a Security Server client. The MIME part must contain signature of the SOAP request message, created with the private key corresponding to a **signing certificate** of the subsystem's owner. The content type of this part must be *application/octet-stream*. Additionally, the part MUST include header field *signature-algorithm-ID* that identifies the signature algorithm. Currently supported signature algorithms are *SHA256withRSA*, *SHA384withRSA*, *SHA512withRSA*, *SHA256withRSAandMGF1*, *SHA384withRSAandMGF1*, and *SHA512withRSAandMGF1*.

3. Signing certificate of the subsystem's owner that was used to create the second MIME part. The content type of this part MUST be *application/octet-stream*.

4. OCSP response certifying that the signing certificate was valid at the time of creation of the request. The content type of this part MUST be *application/octet-stream*.

The response echoes back the subsystemName, the client and the server fields of the request and adds the field *requestId*.

An example of the client registration request and response is given in [Annex A.1](#a1-clientreg).

### 2.2 *clientDeletion* - Security Server Client Deletion

The *clientDeletion* service is invoked by the Security Server when a client is unregistered.

The body of the client deletion message (request or response) contains following fields:

* **client** – identifier of the subsystem to be removed from the Security Server;

* **server** – identifier of the Security Server where the client is removed;

* **requestId** – for responses only, unique identifier of the request that is stored in the Central Server database \[[DM-CS](#Ref_DM-CS)\].

The XML Schema fragment of the client deletion request body shown below.

```xml
<xsd:complexType name="ClientRequestType">
    <xsd:sequence>
        <xsd:element name="server" type="id:XRoadSecurityServerIdentifierType"/>
        <xsd:element name="client" type="id:XRoadClientIdentifierType"/>
        <element name="requestId" type="tns:RequestIdType" minOccurs="0"/>
    </xsd:sequence>
</xsd:complexType>
```

The response echoes back the client and the server fields of the request and adds the field *requestId*.

An example of the client deletion request and response is given in [Annex A.2](#a2-clientdeletion).

### 2.3 *authCertReg* - Security Server Authentication Certificate Registration

The *authCertReg* service is invoked by the Security Server when a new authentication certificate is added to the server.

The body of the authentication certificate registration message (request or response) contains the following fields:

* **server** – identifier of the Security Server where the authentication certificate is added;

* **address** – DNS address of the Security Server;

* **authCert** – contents (in DER encoding \[[DER](#Ref_DER)\]) of the authentication certificate that will be added to the Security Server;

* **requestId** – for responses only, unique identifier of the request that is stored in the Central Server database \[[DM-CS](#Ref_DM-CS)\].

The XML Schema fragment of the authentication certificate registration request body is shown below. For clarity, documentation in the schema fragment is omitted.

```xml
<xsd:complexType name="AuthCertRegRequestType">
    <xsd:sequence>
        <xsd:element name="server" type="id:XRoadSecurityServerIdentifierType"/>
        <xsd:element name="address" type="string" minOccurs="0"/>
        <xsd:element name="authCert" type="base64Binary"/>
        <element name="requestId" type="tns:RequestIdType" minOccurs="0"/>
    </xsd:sequence>
</xsd:complexType>
```

Unlike the other requests, the authentication certificate registration request cannot be sent as a regular X-Road request. This is caused by a bootstrapping problem – sending an X‑Road message requires that the authentication certificate of the Security Server is registered at the Central Server. However, the certificate is registered only as a result of invoking this service. Therefore, another mechanism is needed.

The authentication certificate registration request is sent to the Central Server directly via HTTPS. When making the HTTPS connection the client MUST verify that the server uses the TLS certificate that is given in the global configuration.

If the Central Server encounters an error, it responds with a SOAP fault message.

The request is sent using HTTP POST method. The content type of the request MUST be *multipart/related* and the request must contain the following MIME parts.

1. X-Road SOAP request message. The message MUST contain the regular X-Road headers and the three data fields (*server*, *address*, *authCert*). The content type of this part MUST be *text/xml*.

2. Proof of possession of the authentication key. The MIME part must contain signature of the SOAP request message (the body of the first MIME part). The signature MUST be given using the private key corresponding to the **authentication certificate** that is being registered (*authCert* field of the SOAP message). The content type of this part must be *application/octet-stream*. Additionally, the part MUST include header field *signature-algorithm-ID* that identifies the signature algorithm. Currently supported signature algorithms are *SHA256withRSA*, *SHA384withRSA*, and *SHA512withRSA*.

3. Signature of the Security Server's owner. The MIME part must contain signature of the SOAP request message, created with the private key corresponding to a **signing certificate** of the Security Server's owner. The content type of this part must be *application/octet-stream*. Additionally, the part MUST include header field *signature-algorithm-ID* that identifies the signature algorithm. Currently supported signature algorithms are *SHA256withRSA*, *SHA384withRSA*, *SHA512withRSA*, *SHA256withRSAandMGF1*, *SHA384withRSAandMGF1*, and *SHA512withRSAandMGF1*.

4. Authentication certificate that is being registered (*authCert* field of the SOAP message). The content type of this part MUST be *application/octet-stream*.

5. Signing certificate of the Security Server's owner that was used to create the third MIME part. The content type of this part MUST be *application/octet-stream*.

6. OCSP response certifying that the signing certificate was valid at the time of creation of the request. The content type of this part MUST be *application/octet-stream*.

The Central Server sends responds with X-Road response message (content type MUST be *text/xml*). The response echoes back the three fields of the SOAP request and adds the field *requestId*.

An example of the authentication certificate registration request and response is given in [Annex A.3](#a3-authcertreg).

### 2.4 *authCertDeletion* - Security Server Authentication Certificate Deletion

The *authCertDeletion* service is invoked by the Security Server when an authentication certificate is deleted from the server. The body of the authentication certificate deletion message (request or response) contains the following fields:

* **server** – identifier of the Security Server where the authentication certificate is removed;

* **authCert** – contents (in DER encoding) of the authentication certificate that is removed from the Security Server;

* **requestId** – for responses only, unique identifier of the request that is stored in the Central Server database \[[DM-CS](#Ref_DM-CS)\].

The XML Schema fragment of the authentication certificate deletion request body is shown below.

```xml
<xsd:complexType name="AuthCertDeletionRequestType">
    <xsd:sequence>
        <xsd:element name="server" type="id:XRoadSecurityServerIdentifierType"/>
        <xsd:element name="authCert" type="base64Binary"/>
        <element name="requestId" type="tns:RequestIdType" minOccurs="0"/>
    </xsd:sequence>
</xsd:complexType>
```

The response echoes back the client and the server fields of the request and adds the field *requestId*.

An example of the authentication certificate deletion request and response is given in [Annex A.4](#a4-authcertdeletion).

### 2.5 *ownerChange* - Security Server Owner Change

The owner change service is invoked by the Security Server when the owner member of the Security Server is changed.

The body of the owner change message (request or response) contains the following fields:

* **server** – identifier of the Security Server where the owner is changed;

* **client** – identifier of the new owner member of the Security Server;

* **requestId** – for responses only, unique identifier of the request that is stored in the Central Server database \[[DM-CS](#Ref_DM-CS)\].

The XML Schema fragment of the client registration request body is shown below. For clarity, documentation in the schema fragment is omitted.

```xml
<xsd:complexType name="ClientRequestType">
    <xsd:sequence>
        <xsd:element name="server" type="id:XRoadSecurityServerIdentifierType"/>
        <xsd:element name="client" type="id:XRoadClientIdentifierType"/>
        <element name="requestId" type="tns:RequestIdType" minOccurs="0"/>
    </xsd:sequence>
</xsd:complexType>
```

The request is sent using HTTP POST method. The content type of the request MUST be *multipart/related* and the request must contain the following MIME parts.

1. X-Road SOAP request message. The message MUST contain the regular X-Road headers and the two data fields (*server*, *client*). The content type of this part MUST be *text/xml*.

2. Signature of the new owner member of the Security Server. The MIME part must contain signature of the SOAP request message, created with the private key corresponding to a **signing certificate** of the new owner member. The content type of this part must be *application/octet-stream*. Additionally, the part MUST include header field *signature-algorithm-ID* that identifies the signature algorithm. Currently supported signature algorithms are *SHA256withRSA*, *SHA384withRSA*, *SHA512withRSA*, *SHA256withRSAandMGF1*, *SHA384withRSAandMGF1*, and *SHA512withRSAandMGF1*.

3. Signing certificate of the new owner member that was used to create the second MIME part. The content type of this part MUST be *application/octet-stream*.

4. OCSP response certifying that the new owner member's signing certificate was valid at the time of creation of the request. The content type of this part MUST be *application/octet-stream*.

The response echoes back the server and the client fields of the request and adds the field *requestId*.

An example of the owner change request and response is given in [Annex A.5](#a5-ownerchange).

### 2.6 *addressChange* - Security Server address change

The service is used to change the Security Server address from Security Server.

The body of the address change message (request or response) contains the following fields:

* **server** – identifier of the Security Server where the owner is changed;
* **address** – new Security Server DNS address;
* **requestId** – for responses only, unique identifier of the request that is stored in the Central Server database \[[DM-CS](#Ref_DM-CS)\].

The XML Schema fragment of the address change request body is shown below. For clarity, documentation in the schema fragment is omitted.

```xml
<xsd:complexType name="AddressChangeRequestType">
    <xsd:sequence>
        <xsd:element name="server" type="id:XRoadSecurityServerIdentifierType" />
        <xsd:element name="address" type="string" />
        <xsd:element name="requestId" type="tns:RequestIdType" minOccurs="0" />
    </xsd:sequence>
</xsd:complexType>
```

The request is sent using HTTP POST method. The content type of the request MUST be *multipart/related* and the request must contain the following MIME parts.

1. X-Road SOAP request message. The message MUST contain the regular X-Road headers and the two data fields (*server*, *client*). The content type of this part MUST be *text/xml*.
 
2. Signature of owner member of the Security Server. The MIME part must contain signature of the SOAP request message, created with the private key corresponding to a **signing certificate** of the owner member. The content type of this part must be *application/octet-stream*. Additionally, the part MUST include header field *signature-algorithm-ID* that identifies the signature algorithm. Currently supported signature algorithms are *SHA256withRSA*, *SHA384withRSA*, *SHA512withRSA*, *SHA256withRSAandMGF1*, *SHA384withRSAandMGF1*, and *SHA512withRSAandMGF1*.
 
3. Signing certificate of the owner member that was used to create the second MIME part. The content type of this part MUST be *application/octet-stream*.
 
4. OCSP response certifying that the owner member's signing certificate was valid at the time of creation of the request. The content type of this part MUST be *application/octet-stream*.

The response echoes back the server and the client fields of the request and adds the field *requestId*.

The *addressChange* request does not change. An address change also affects the DIDs and the DSP base URL that the Security Server has published with the *systemDidReg* and *memberDidReg* requests (see sections [2.12](#212-systemdidreg---security-server-system-did-and-dsp-base-url-registration) and [2.13](#213-memberdidreg---security-server-member-did-registration)). The Security Server handles this in the following way.

1. The Security Server waits until the global configuration carries the new address.

2. The Security Server re-identifies. It retires each binding that has a host other than the new address, and it creates and binds new DIDs for the new address. The re-identification sends no request.

3. After the new DIDs are bound, the publication of the Security Server sends the *systemDidReg* request and the *memberDidReg* requests again with the new values.

The Security Server starts the re-identification by itself only on the primary node or on a standalone node, and only while the address change request has not expired. Otherwise the Security Server administrator starts it. The steps of the Security Server, the refusals and the expiry are described in section [27.4](../Manuals/ug-ss_x-road_6_security_server_user_guide.md#274-re-identification) of the Security Server User Guide.

The Central Server compares each sent value with the value that it has stored. The SYSTEM DID and the DSP base URL are one pair and are compared and replaced together. Each member DID is compared alone. The Central Server applies the following rules.

* If the sent value is equal to the stored value, the Central Server accepts the request and changes nothing.

* If the stored value is stale, the Central Server replaces it with the sent value. A stored value is stale when its host differs from the registered address of the Security Server. The SYSTEM values are stale when the host of the stored SYSTEM DID or of the stored DSP base URL differs from the registered address.

* If the stored value is not stale and differs from the sent value, the Central Server does not replace it. It refuses the sent value as a fixable conflict with the reason *VALUE_DIFFERS*.

Before the comparison, the Central Server validates the sent value. For example, it refuses a DID whose host is not the registered address, with the reason *HOST_DIFFERS*. When the registered address cannot be read as a host, the validation refuses every sent value, so the stale rule is not applied. The reasons are listed in sections 2.12 and 2.13. Only an administrator of the Central Server can replace a stored value that is not stale.

An example of the address change request and response is given in [Annex A.6](#a6-addresschange)).

### 2.7 *clientDisable* - Disable Security Server Client Subsystem Temporarily

The *clientDisable* service is used to disable Security Server client subsystem temporarily.

The body of the client disabling message (request or response) contains following fields:

* **client** – identifier of the subsystem to be disabled;
* **server** – identifier of the Security Server where the client is disabled;
* **requestId** – for responses only, unique identifier of the request that is stored in the Central Server database \[[DM-CS](#Ref_DM-CS)\].

The XML Schema fragment of the client disable request body shown below.

```xml
<xsd:complexType name="ClientRequestType">
    <xsd:sequence>
        <xsd:element name="server" type="id:XRoadSecurityServerIdentifierType"/>
        <xsd:element name="client" type="id:XRoadClientIdentifierType"/>
        <element name="requestId" type="tns:RequestIdType" minOccurs="0"/>
    </xsd:sequence>
</xsd:complexType>
```

The request is sent using HTTP POST method. The content type of the request MUST be *multipart/related* and the request must contain the following MIME parts.

1. X-Road SOAP request message. The message MUST contain the regular X-Road headers and the two data fields (*server*, *client*). The content type of this part MUST be *text/xml*.
 
2. Signature of the member that owns the subsystem to be disabled. The MIME part must contain signature of the SOAP request message, created with the private key corresponding to a **signing certificate** of the owner member. The content type of this part must be *application/octet-stream*. Additionally, the part MUST include header field *signature-algorithm-ID* that identifies the signature algorithm. Currently supported signature algorithms are *SHA256withRSA*, *SHA384withRSA*, *SHA512withRSA*, *SHA256withRSAandMGF1*, *SHA384withRSAandMGF1*, and *SHA512withRSAandMGF1*.
 
3. Signing certificate of the subsystem's owner member that was used to create the second MIME part. The content type of this part MUST be *application/octet-stream*.
 
4. OCSP response certifying that the subsystem's owner member's signing certificate was valid at the time of creation of the request. The content type of this part MUST be *application/octet-stream*.

The response echoes back the client and the server fields of the request and adds the field *requestId*.

An example of the client disabling request and response is given in [Annex A.7](#a7-clientdisable).


### 2.8 *clientEnable* - Enable Security Server Client Subsystem

The *clientEnable* service is used to enable disabled Security Server client subsystem.

The body of the client enabling message (request or response) contains following fields:

* **client** – identifier of the subsystem to be enabled;
* **server** – identifier of the Security Server where the client is enabled;
* **requestId** – for responses only, unique identifier of the request that is stored in the Central Server database \[[DM-CS](#Ref_DM-CS)\].

The XML Schema fragment of the client enable request body shown below.

```xml
<xsd:complexType name="ClientRequestType">
    <xsd:sequence>
        <xsd:element name="server" type="id:XRoadSecurityServerIdentifierType"/>
        <xsd:element name="client" type="id:XRoadClientIdentifierType"/>
        <element name="requestId" type="tns:RequestIdType" minOccurs="0"/>
    </xsd:sequence>
</xsd:complexType>
```

The request is sent using HTTP POST method. The content type of the request MUST be *multipart/related* and the request must contain the following MIME parts.

1. X-Road SOAP request message. The message MUST contain the regular X-Road headers and the two data fields (*server*, *client*). The content type of this part MUST be *text/xml*.
 
2. Signature of the member that owns the subsystem to be enabled. The MIME part must contain signature of the SOAP request message, created with the private key corresponding to a **signing certificate** of the owner member. The content type of this part must be *application/octet-stream*. Additionally, the part MUST include header field *signature-algorithm-ID* that identifies the signature algorithm. Currently supported signature algorithms are *SHA256withRSA*, *SHA384withRSA*, *SHA512withRSA*, *SHA256withRSAandMGF1*, *SHA384withRSAandMGF1*, and *SHA512withRSAandMGF1*.
 
3. Signing certificate of the subsystem's owner member that was used to create the second MIME part. The content type of this part MUST be *application/octet-stream*.
 
4. OCSP response certifying that the subsystem's owner member's signing certificate was valid at the time of creation of the request. The content type of this part MUST be *application/octet-stream*.

The response echoes back the client and the server fields of the request and adds the field *requestId*.

An example of the client enabling request and response is given in [Annex A.8](#a8-clientenable).

### 2.9 *clientRename* - Rename Security Server Client Subsystem

The *clientRename* service is used to rename subsystem registered as Security Server client.

The body of the client rename message (request or response) contains following fields:

* **client** – identifier of the subsystem to be renamed;
* **subsystemName** – new name for the subsystem;
* **server** – identifier of the Security Server where the client is registered;
* **requestId** – for responses only, unique identifier of the request that is stored in the Central Server database \[[DM-CS](#Ref_DM-CS)\].

The XML Schema fragment of the client rename request body shown below.

```xml
<xsd:complexType name="ClientRequestType">
    <xsd:sequence>
        <xsd:element name="server" type="id:XRoadSecurityServerIdentifierType"/>
        <xsd:element name="client" type="id:XRoadClientIdentifierType"/>
        <xsd:element name="subsystemName" type="string" />
        <element name="requestId" type="tns:RequestIdType" minOccurs="0"/>
    </xsd:sequence>
</xsd:complexType>
```

The request is sent using HTTP POST method. The content type of the request MUST be *multipart/related* and the request must contain the following MIME parts.

1. X-Road SOAP request message. The message MUST contain the regular X-Road headers and the two data fields (*server*, *client*). The content type of this part MUST be *text/xml*.

2. Signature of the member that owns the subsystem to be renamed. The MIME part must contain signature of the SOAP request message, created with the private key corresponding to a **signing certificate** of the owner member. The content type of this part must be *application/octet-stream*. Additionally, the part MUST include header field *signature-algorithm-ID* that identifies the signature algorithm. Currently supported signature algorithms are *SHA256withRSA*, *SHA384withRSA*, *SHA512withRSA*, *SHA256withRSAandMGF1*, *SHA384withRSAandMGF1*, and *SHA512withRSAandMGF1*.

3. Signing certificate of the subsystem's owner member that was used to create the second MIME part. The content type of this part MUST be *application/octet-stream*.

4. OCSP response certifying that the subsystem's owner member's signing certificate was valid at the time of creation of the request. The content type of this part MUST be *application/octet-stream*.

The response echoes back the subsystemName, the client and the server fields of the request and adds the field *requestId*.

An example of the client rename request and response is given in [Annex A.9](#a9-clientrename).

### 2.10 *maintenanceModeEnable* - Enable Maintenance Mode for the Security Server

The *maintenanceModeEnable* service is used to enable maintenance mode for the Security Server. When the maintenance mode is enabled, the Security Server does not receive requests from other Security Servers.

The body of the maintenance mode enable message (request or response) contains following fields:

* **message** – optional message explaining reason or end time for maintenance mode or etc. This message will be displayed to the client when the client tries to access the Security Server during maintenance mode.
* **server** – identifier of the Security Server where the client is registered;
* **requestId** – for responses only, unique identifier of the request that is stored in the Central Server database \[[DM-CS](#Ref_DM-CS)\].

The XML Schema fragment of the client rename request body shown below.

```xml
<xsd:complexType name="MaintenanceModeEnableRequestType">
    <xsd:sequence>
        <xsd:element name="server" type="id:XRoadSecurityServerIdentifierType"/>
        <xsd:element name="client" type="id:XRoadClientIdentifierType"/>
        <xsd:element name="message" type="string" minOccurs="0"/>
        <element name="requestId" type="tns:RequestIdType" minOccurs="0"/>
    </xsd:sequence>
</xsd:complexType>
```

The request is sent using HTTP POST method. The content type of the request MUST be *multipart/related* and the request must contain the following MIME parts.

1. X-Road SOAP request message. The message MUST contain the regular X-Road headers and the two data fields (*server*, *client*). The content type of this part MUST be *text/xml*.

2. Signature of owner member of the Security Server. The MIME part must contain signature of the SOAP request message, created with the private key corresponding to a **signing certificate** of the owner member. The content type of this part must be *application/octet-stream*. Additionally, the part MUST include header field *signature-algorithm-ID* that identifies the signature algorithm. Currently supported signature algorithms are *SHA256withRSA*, *SHA384withRSA*, *SHA512withRSA*, *SHA256withRSAandMGF1*, *SHA384withRSAandMGF1*, and *SHA512withRSAandMGF1*.

3. Signing certificate of the owner member that was used to create the second MIME part. The content type of this part MUST be application/octet-stream.

4. OCSP response certifying that the owner member's signing certificate was valid at the time of creation of the request. The content type of this part MUST be application/octet-stream.

The response echoes back the message, the client and the server fields of the request and adds the field *requestId*.

An example of the maintenance mode enable request and response is given in [Annex A.10](#a10-maintenanceModeEnable).

### 2.11 *maintenanceModeDisable* - Disable Maintenance Mode for the Security Server

The *maintenanceModeDisable* service is used to disable maintenance mode for the Security Server. When the maintenance mode is disabled, the Security Server receives requests from other Security Servers.

The body of the maintenance enable message (request or response) contains following fields:

* **server** – identifier of the Security Server where the client is registered;
* **requestId** – for responses only, unique identifier of the request that is stored in the Central Server database \[[DM-CS](#Ref_DM-CS)\].

The XML Schema fragment of the client rename request body shown below.

```xml
<xsd:complexType name="MaintenanceModeDisableRequestType">
    <xsd:sequence>
        <xsd:element name="server" type="id:XRoadSecurityServerIdentifierType"/>
        <xsd:element name="client" type="id:XRoadClientIdentifierType"/>
        <element name="requestId" type="tns:RequestIdType" minOccurs="0"/>
    </xsd:sequence>
</xsd:complexType>
```

The request is sent using HTTP POST method. The content type of the request MUST be *multipart/related* and the request must contain the following MIME parts.

1. X-Road SOAP request message. The message MUST contain the regular X-Road headers and the two data fields (*server*, *client*). The content type of this part MUST be *text/xml*.

2. Signature of owner member of the Security Server. The MIME part must contain signature of the SOAP request message, created with the private key corresponding to a **signing certificate** of the owner member. The content type of this part must be *application/octet-stream*. Additionally, the part MUST include header field *signature-algorithm-ID* that identifies the signature algorithm. Currently supported signature algorithms are *SHA256withRSA*, *SHA384withRSA*, *SHA512withRSA*, *SHA256withRSAandMGF1*, *SHA384withRSAandMGF1*, and *SHA512withRSAandMGF1*.

3. Signing certificate of the owner member that was used to create the second MIME part. The content type of this part MUST be application/octet-stream.

4. OCSP response certifying that the owner member's signing certificate was valid at the time of creation of the request. The content type of this part MUST be application/octet-stream.

The response echoes back the client and the server fields of the request and adds the field *requestId*.

An example of the maintenance mode disable request and response is given in [Annex A.11](#a11-maintenanceModeDisable).

### 2.12 *systemDidReg* - Security Server SYSTEM DID and DSP Base URL Registration

The *systemDidReg* service is invoked by the Security Server to register its SYSTEM DID and its DSP base URL at the Central Server. The two values are stored together as one pair.

The body of the SYSTEM DID registration message (request or response) contains the following fields:

* **server** – identifier of the Security Server that the values belong to;

* **systemDid** – SYSTEM DID of the Security Server;

* **dspBaseUrl** – DSP base URL of the Security Server;

* **requestId** – for responses only, unique identifier of the request that is stored in the Central Server database \[[DM-CS](#Ref_DM-CS)\].

The XML Schema fragment of the SYSTEM DID registration request body is shown below. For clarity, documentation in the schema fragment is omitted. The WSDL in [Annex B](#annex-b-wsdl-file-for-management-services) has no operation for this service, as it has none for *authCertReg*.

```xml
<xsd:complexType name="SystemDidRegRequestType">
    <xsd:sequence>
        <xsd:element name="server" type="id:XRoadSecurityServerIdentifierType"/>
        <xsd:element name="systemDid" type="string"/>
        <xsd:element name="dspBaseUrl" type="string"/>
        <xsd:element name="requestId" type="tns:RequestIdType" minOccurs="0"/>
    </xsd:sequence>
</xsd:complexType>
```

Like the *authCertReg* request, the SYSTEM DID registration request is not sent as a regular X-Road request and is not negotiated over the data space protocol (DSP). The Security Server sends it directly to the registration service of the Central Server with HTTPS POST. When making the HTTPS connection the client MUST verify that the server uses the TLS certificate that is given in the global configuration.

The request is sent using HTTP POST method. The content type of the request MUST be *multipart/related* and the request MUST contain the same six MIME parts as the *authCertReg* request (see section [2.3](#23-authcertreg---security-server-authentication-certificate-registration)), with the following differences.

1. The SOAP request message MUST contain the three data fields (*server*, *systemDid*, *dspBaseUrl*).

2. The authentication key signs the SOAP request message, and the authentication certificate in the fourth MIME part MUST be an authentication certificate that is registered to the Security Server named in the *server* field.

3. The Security Server's owner signs the SOAP request message in the third MIME part, as in the *authCertReg* request. The client in the SOAP header MUST be the owner of the Security Server.

If the request is accepted, the Central Server responds with an X-Road response message (content type MUST be *text/xml*). The response echoes back the three fields of the SOAP request and adds the field *requestId*.

If the Central Server refuses the request, it responds with a SOAP fault message. When the Central Server refuses the values, the *faultcode* is one of the following codes and the *faultstring* is the reason of the refusal. The HTTP status of a SOAP fault is 500.

| Fault code                    | Meaning                                                                     |
| ----------------------------- | --------------------------------------------------------------------------- |
| *system_did_final_conflict*   | A final conflict. See the final reasons below.                              |
| *system_did_fixable_conflict* | A fixable conflict. See the fixable reasons below.                          |
| *system_did_not_resolved*     | The Central Server could not resolve the SYSTEM DID. See the reasons below. |

The Central Server validates the values and then compares them with the values that it has stored (see section [2.6](#26-addresschange---security-server-address-change) for the replacement rules). An equal resend is accepted. If the SYSTEM DID is new for the Security Server, the Central Server also resolves it. The reasons are grouped as follows.

*Final conflict.* The value itself is not valid, or the request does not belong to the server. The same value is refused again.

| Reason                         | Meaning                                                                       |
| ------------------------------ | ----------------------------------------------------------------------------- |
| *WRONG_SCHEME*                 | The DID is not a *did:web* DID of scheme version *v1*.                        |
| *DID_TOO_LONG*                 | The DID is longer than 4000 characters.                                       |
| *NOT_CANONICAL*                | The authority in the DID is not in its canonical form.                        |
| *NON_ASCII_HOST*               | The host in the DID, or the registered address, is not ASCII. This is a fixable conflict when the registered address of the Security Server is not ASCII. |
| *UNDECODABLE_DID*              | The DID has the shape of a *v1* DID but cannot be decoded.                    |
| *FOREIGN_SYSTEM_DID*           | The SYSTEM DID is not the own *v1:system* DID of the Security Server.         |
| *DSP_BASE_URL_NOT_HTTPS*       | The DSP base URL does not use *https*.                                        |
| *DSP_BASE_URL_MALFORMED*       | The DSP base URL is not a URL, or has an invalid port, user information, a query or a fragment. |
| *DSP_BASE_URL_NOT_CANONICAL*   | The authority in the DSP base URL is not in its canonical form.               |
| *DSP_BASE_URL_NON_ASCII_HOST*  | The host in the DSP base URL is not ASCII.                                    |
| *CERTIFICATE_OF_ANOTHER_SERVER* | The authentication certificate belongs to a Security Server other than the one in the *server* field. |

*Fixable conflict.* The Central Server state decides the answer. The same value can be accepted after the state changes, for example after an address change.

| Reason                         | Meaning                                                                       |
| ------------------------------ | ----------------------------------------------------------------------------- |
| *HOST_DIFFERS*                 | The host in the DID is not the registered address of the Security Server.     |
| *DSP_BASE_URL_HOST_DIFFERS*    | The host in the DSP base URL is not the registered address.                   |
| *UNPARSEABLE_REGISTERED_ADDRESS* | The registered address cannot be read as a host.                            |
| *VALUE_DIFFERS*                | The stored pair is not stale and differs from the sent pair.                  |
| *DID_HELD_BY_ANOTHER_SERVER*   | The DID is stored for another Security Server.                                |
| *OWNER_CHANGED*                | The Security Server named in the request does not exist under this owner, and the certificate belongs to a Security Server that has the same instance and server code under another owner. |

*Not resolved.* The reason is one of the following.

| Reason                  | Meaning                                                              |
| ----------------------- | -------------------------------------------------------------------- |
| *MALFORMED_DID*         | The DID cannot be resolved because it is malformed.                  |
| *NO_DOCUMENT*           | No DID document was found for the DID.                               |
| *ID_MISMATCH*           | The DID document has an identifier other than the DID.               |
| *FETCH_FAILURE*         | The DID document could not be fetched.                               |
| *RESOLVER_UNAVAILABLE*  | The Central Server could not get an answer from the DID resolver.    |

An example of the SYSTEM DID registration request, response and SOAP fault is given in [Annex A.12](#a12-systemdidreg).

### 2.13 *memberDidReg* - Security Server Member DID Registration

The *memberDidReg* service is invoked by the Security Server to register the DIDs of the members that it serves. The Security Server may send several requests, each within the entry cap (see section [2.14](#214-size-limits-of-management-requests)). It sends at most the provisioning batch size of the Security Server per request. The default batch size is 100 entries.

The body of the member DID registration message (request or response) contains the following fields:

* **server** – identifier of the Security Server that serves the members;

* **entry** – one or more entries. Each entry contains the following fields:
  * **member** – identifier of a member that the Security Server serves;
  * **did** – DID of that member;

* **requestId** – for responses only, unique identifier of the request that is stored in the Central Server database \[[DM-CS](#Ref_DM-CS)\];

* **result** – for responses only, the result of one entry. Each result contains the following fields:
  * **member** – identifier of the member of the entry;
  * **status** – status of the entry;
  * **reason** – optional, the reason when the status is not *STORED*.

The XML Schema fragment of the member DID registration request and response body is shown below. For clarity, documentation in the schema fragment is omitted. The type of the response extends the type of the request. The WSDL in [Annex B](#annex-b-wsdl-file-for-management-services) contains the operation of this service.

```xml
<xsd:complexType name="MemberDidRegRequestType">
    <xsd:sequence>
        <xsd:element name="server" type="id:XRoadSecurityServerIdentifierType"/>
        <xsd:element name="entry" type="tns:MemberDidRegEntryType" maxOccurs="unbounded"/>
        <xsd:element name="requestId" type="tns:RequestIdType" minOccurs="0"/>
    </xsd:sequence>
</xsd:complexType>

<xsd:complexType name="MemberDidRegEntryType">
    <xsd:sequence>
        <xsd:element name="member" type="id:XRoadClientIdentifierType"/>
        <xsd:element name="did" type="string"/>
    </xsd:sequence>
</xsd:complexType>

<xsd:complexType name="MemberDidRegResponseType">
    <xsd:complexContent>
        <xsd:extension base="tns:MemberDidRegRequestType">
            <xsd:sequence>
                <xsd:element name="result" type="tns:MemberDidRegResultType" minOccurs="0" maxOccurs="unbounded"/>
            </xsd:sequence>
        </xsd:extension>
    </xsd:complexContent>
</xsd:complexType>

<xsd:complexType name="MemberDidRegResultType">
    <xsd:sequence>
        <xsd:element name="member" type="id:XRoadClientIdentifierType"/>
        <xsd:element name="status" type="string"/>
        <xsd:element name="reason" type="string" minOccurs="0"/>
    </xsd:sequence>
</xsd:complexType>
```

The request is a regular X-Road message, signed by the owner of the Security Server. Like the other management requests except *authCertReg* and *systemDidReg*, it goes through the Security Server's own proxy to the management Security Server. The call is negotiated over the data space protocol (DSP) when the management Security Server has published its SYSTEM DID in the global configuration. Otherwise it is an unnegotiated X-Road call. The request is sent using HTTP POST method. The content type of the request MUST be *multipart/related* and the request MUST contain the following MIME parts.

1. X-Road SOAP request message. The message MUST contain the regular X-Road headers and the data fields (*server* and one or more *entry*). The content type of this part MUST be *text/xml*.

2. Signature of the owner member of the Security Server. The MIME part must contain signature of the SOAP request message, created with the private key corresponding to a **signing certificate** of the owner member. The content type of this part must be *application/octet-stream*. Additionally, the part MUST include header field *signature-algorithm-ID* that identifies the signature algorithm. Currently supported signature algorithms are *SHA256withRSA*, *SHA384withRSA*, *SHA512withRSA*, *SHA256withRSAandMGF1*, *SHA384withRSAandMGF1*, and *SHA512withRSAandMGF1*.

3. Signing certificate of the owner member that was used to create the second MIME part. The content type of this part MUST be *application/octet-stream*.

4. OCSP response certifying that the owner member's signing certificate was valid at the time of creation of the request. The content type of this part MUST be *application/octet-stream*.

The client in the SOAP header and the subject of the signing certificate MUST be the owner of the Security Server.

The Central Server answers each entry separately. The response echoes back the server and the entries of the request and adds the field *requestId* and one *result* for each entry. The results are in the same order as the entries in the request. The response is a normal response message, also when some or all of the entries are refused.

The status of a result is one of the following.

| Status              | Meaning                                                                                  |
| ------------------- | ---------------------------------------------------------------------------------------- |
| *STORED*            | The Central Server stored the DID, or it already had the same DID. There is no reason.   |
| *FINAL_CONFLICT*    | The DID is refused and the same DID is refused again. The result has a reason.           |
| *FIXABLE_CONFLICT*  | The DID is refused because of the Central Server state. The result has a reason.         |
| *NOT_RESOLVED*      | The Central Server could not resolve the DID. The result has a reason.                   |

The reasons are the reasons that section [2.12](#212-systemdidreg---security-server-system-did-and-dsp-base-url-registration) lists, with the following differences. The reasons that are only for the SYSTEM values (*FOREIGN_SYSTEM_DID*, *CERTIFICATE_OF_ANOTHER_SERVER* and the reasons that start with *DSP_BASE_URL_*) do not occur in a member result. The reasons *DID_OF_OTHER_MEMBER*, *CONFLICTING_DUPLICATE*, *MEMBER_NOT_SERVED* and *SYSTEM_VALUES_NOT_STORED* occur only in a member result.

| Status              | Reason                        | Meaning                                                                          |
| ------------------- | ----------------------------- | -------------------------------------------------------------------------------- |
| *FINAL_CONFLICT*    | *DID_OF_OTHER_MEMBER*         | The DID decodes to a participant other than the member of the entry: another member or a SYSTEM participant. |
| *FINAL_CONFLICT*    | *CONFLICTING_DUPLICATE*       | The request names the same member with more than one different DID. All entries of that member get this result. |
| *FIXABLE_CONFLICT*  | *MEMBER_NOT_SERVED*           | The member is neither the owner nor a client of the Security Server.             |
| *FIXABLE_CONFLICT*  | *SYSTEM_VALUES_NOT_STORED*    | The Central Server has not yet stored the SYSTEM DID and the DSP base URL of the Security Server. Send the *systemDidReg* request first. |

The other reasons keep the status and the meaning that they have in section 2.12. The reason *OWNER_CHANGED* is given to every entry when the Security Server does not exist under the owner that sent the request. The reasons *WRONG_SCHEME*, *DID_TOO_LONG*, *NOT_CANONICAL*, *NON_ASCII_HOST* and *UNDECODABLE_DID* are final conflicts, with the same exception for *NON_ASCII_HOST*. The reasons *HOST_DIFFERS*, *UNPARSEABLE_REGISTERED_ADDRESS*, *VALUE_DIFFERS* and *DID_HELD_BY_ANOTHER_SERVER* are fixable conflicts. A *NOT_RESOLVED* result has one of the not resolved reasons of section 2.12. The replacement rules for a stored member DID are in section [2.6](#26-addresschange---security-server-address-change).

A problem with the whole request is a SOAP fault, not a result. For example, a request with no entries is refused with the fault *invalid_request*. A request that is too large is refused with the fault *request_too_large* (see section [2.14](#214-size-limits-of-management-requests)).

An example of the member DID registration request and response is given in [Annex A.13](#a13-memberdidreg).

### 2.14 Size Limits of Management Requests

The Central Server limits the size of a management request in two ways. Both refusals use the SOAP fault code *request_too_large*.

* **Number of entries.** A *memberDidReg* request MUST NOT have more entries than the entry cap. The default cap is 100 entries. The Central Server administrator sets it with the Central Server system parameter *management-requests.member-did-reg-max-entries* in the *[admin-service]* section (full key *xroad.admin-service.management-requests.member-did-reg-max-entries*). The allowed values are from 1 to 1000. When a request has more entries, the *faultstring* is the number of the cap, for example *100*.

* **Size of the request.** The request body, with all its MIME parts, MUST NOT be larger than 100,000 bytes. This limit is fixed and applies to every management request, including the *authCertReg* and *systemDidReg* requests. A larger body is refused with the *faultstring* *Request size limit 100000 exceeded*. A high entry cap does not raise this limit, so a request with many entries can reach it before it reaches the cap.

A SOAP fault is sent with HTTP status 500. The fault contains the fault code, the fault string and, in the element *detail*, a trace identifier of the failed request.


## Annex A. Example messages

### A.1 clientReg

Request message

```xml
--jetty113950090iemuz6a3
Content-Type: text/xml; charset=UTF-8
<?xml version="1.0" encoding="UTF-8"?>
<SOAP-ENV:Envelope
        xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
        xmlns:id="http://x-road.eu/xsd/identifiers"
        xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header>
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
            <id:serviceCode>clientReg</id:serviceCode>
        </xroad:service>
        <xroad:id>8770348d-c5f1-4f23-989e-7dd91fb59eff</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:clientReg>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>GOV</id:memberClass>
                <id:memberCode>TS1OWNER</id:memberCode>
                <id:serverCode>TS1</id:serverCode>
            </xroad:server>
            <xroad:client id:objectType="SUBSYSTEM">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>COM</id:memberClass>
                <id:memberCode>client</id:memberCode>
                <id:subsystemCode>subsystem</id:subsystemCode>
            </xroad:client>
            <xroad:subsystemName>subsystem name</xroad:subsystemName>
        </xroad:clientReg>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
--jetty113950090iemuz6a3
Content-Type: application/octet-stream
signature-algorithm-id: SHA512withRSA
 
[SUBSYSTEM OWNER SIGNATURE BYTES]
--jetty113950090iemuz6a3
Content-Type: application/octet-stream
 
[SUBSYSTEM OWNER CERTIFICATE BYTES]
--jetty113950090iemuz6a3
Content-Type: application/octet-stream
 
[SUBSYSTEM OWNER CERTIFICATE OCSP RESPONSE BYTES]
--jetty113950090iemuz6a3--
```

Response message

```xml
<?xml version="1.0" encoding="UTF-8"?>
<SOAP-ENV:Envelope
        xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
        xmlns:id="http://x-road.eu/xsd/identifiers"
        xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header>
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
            <id:serviceCode>clientReg</id:serviceCode>
        </xroad:service>
        <xroad:id>8770348d-c5f1-4f23-989e-7dd91fb59eff</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
        <xroad:requestHash
                algorithmId="http://www.w3.org/2001/04/xmlenc#sha512">
            LGxmFNQhkhehCsbrrBgX4w64N0Z+knazghehKDYwJzSmVwf8tyVCYHyD8Vp5eSNNMtm0
            XDBzMOkqQ3uSDfNrLw==
        </xroad:requestHash>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:clientRegResponse>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>GOV</id:memberClass>
                <id:memberCode>TS1OWNER</id:memberCode>
                <id:serverCode>TS1</id:serverCode>
            </xroad:server>
            <xroad:client id:objectType="SUBSYSTEM">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>COM</id:memberClass>
                <id:memberCode>client</id:memberCode>
                <id:subsystemCode>subsystem</id:subsystemCode>
            </xroad:client>
            <xroad:subsystemName>subsystem name</xroad:subsystemName>
            <xroad:requestId>394</xroad:requestId>
        </xroad:clientRegResponse>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
```

### A.2 clientDeletion

Request message

```xml
<?xml version="1.0" encoding="UTF-8"?>
<SOAP-ENV:Envelope
        xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
        xmlns:id="http://x-road.eu/xsd/identifiers"
        xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header>
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
            <id:serviceCode>clientDeletion</id:serviceCode>
        </xroad:service>
        <xroad:id>0e0d804a-b4e2-4f56-b5a0-2c32e4288f7d</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:clientDeletion>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>GOV</id:memberClass>
                <id:memberCode>TS1OWNER</id:memberCode>
                <id:serverCode>TS1</id:serverCode>
            </xroad:server>
            <xroad:client id:objectType="SUBSYSTEM">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>COM</id:memberClass>
                <id:memberCode>client</id:memberCode>
                <id:subsystemCode>subsystem</id:subsystemCode>
            </xroad:client>
        </xroad:clientDeletion>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
```

Response message

```xml
<?xml version="1.0" encoding="UTF-8"?>
<SOAP-ENV:Envelope
        xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
        xmlns:id="http://x-road.eu/xsd/identifiers"
        xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header>
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
            <id:serviceCode>clientDeletion</id:serviceCode>
        </xroad:service>
        <xroad:id>0e0d804a-b4e2-4f56-b5a0-2c32e4288f7d</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
        <xroad:requestHash algorithmId="http://www.w3.org/2001/04/xmlenc#sha512">
            KHe7PMAcYgNzcS7/4KImaYZxpLry0l+1zkFgzKXVkmzkYXg9IjBgX7CP6wDXwYT0qVON
            6NiF74LvlSwpPupO5A==
        </xroad:requestHash>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:clientDeletionResponse>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>GOV</id:memberClass>
                <id:memberCode>TS1OWNER</id:memberCode>
                <id:serverCode>TS1</id:serverCode>
            </xroad:server>
            <xroad:client id:objectType="SUBSYSTEM">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>COM</id:memberClass>
                <id:memberCode>client</id:memberCode>
                <id:subsystemCode>subsystem</id:subsystemCode>
            </xroad:client>
	     <xroad:requestId>395</xroad:requestId>
        </xroad:clientDeletionResponse>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
```

### A.3 authCertReg

Request message

```xml
--jetty113950090iemuz6a3
Content-Type: text/xml; charset=UTF-8

<?xml version="1.0" encoding="UTF-8"?>
<SOAP-ENV:Envelope
        xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
        xmlns:id="http://x-road.eu/xsd/identifiers"
        xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header>
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
            <id:serviceCode>authCertReg</id:serviceCode>
        </xroad:service>
        <xroad:id>9a82c2d1-27d6-4053-85a7-f37327c6dba7</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:authCertReg>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>GOV</id:memberClass>
                <id:memberCode>TS1OWNER</id:memberCode>
                <id:serverCode>TS1</id:serverCode>
            </xroad:server>
            <xroad:address>192.168.74.202</xroad:address>
            <xroad:authCert>
                MIIDtzCCAp+gAwIBAgIIaAPFaI/REfAwDQYJKoZIhvcNAQEFBQAwNzERMA8GA1UE
                AwwIQWRtaW5DQTExFTATBgNVBAoMDEVKQkNBIFNhbXBsZTELMAkGA1UEBhMCU0Uw
                HhcNMTUxMDA1MTEyNzQzWhcNMTcxMDA0MTEyNzQzWjAuMQswCQYDVQQGEwJFRTEM
                MAoGA1UECgwDR09WMREwDwYDVQQDDAhUUzFPV05FUjCCASIwDQYJKoZIhvcNAQEB
                BQADggEPADCCAQoCggEBAIkX6/b/yUNSIvZatpFDqUDJ4l+igH+z8/kyLlu92VL6
                H7hkCL6ggn7qsHOTGaxOupXQBKx/EDMOt+cpbhQlQCSoU2LmXYklv9FEGXTUBt5U
                VlT1mZXQkfPVT2ozWQeGEOe7RLApaldgfFgg6AklsuOTe0FgJTfqXrnjVy84MRht
                56nw0V6SnujGMVxQJR1IJC13I5wRbVbkyOxX52vqJ7Kh/2GWtNj2AgY9VbZA6/8S
                3fMVHWQUbVtFV/2LyjQ0OrwPm0VXsrqRnlh0tln3AtgNOiPgmg72aWNPwlPx7+rE
                02t+0O+KieC3IZppY2044tC699ui5/nOZPrlIqC1XcCAwEAAaOBzzCBzDBNBggrB
                gEFBQcBAQRBMD8wPQYIKwYBBQUHMAGGMWh0dHA6Ly9sb2NhbGhvc3Q6ODA4MC9la
                mJjYS9wdWJsaWN3ZWIvc3RhdHVzL29jc3AwHQYDVR0OBBYEFCB7AE2wTs7iLMMxG
                tilpSg8bShnMAwGA1UdEwEB/wQCMAAwHwYDVR0jBBgwFoAUdy2JLgO2/fjSZTkxN
                SLQRhro0gkwDgYDVR0PAQH/BAQDAgO4MB0GA1UdJQQWMBQGCCsGAQUFBwMBBggrB
                gEFBQcDAjANBgkqhkiG9w0BAQUFAAOCAQEATCbKukYbOV5R4I/ivhEXIJAA8azeJ
                NONWg0+74v9hdInDSDuXreJkkpJNz0pZaaDnbsWFF+LGcB8UDTc6jOGOaH1b2iSh
                qzq/jL+Le9iSi8V26aWmKJipt5fsU5E/OJAA0KMnNjhtq5FDdP7gCD7+pPVq2FwE
                Wf9nsNtAq8uETc5f9PNGxE6PrDl2Gy2K3m4T/0kvQIiMFsk1z054/9rW/w+dQSSs
                xHhYHOPzwbSEsoeSw3UEqeKdaYUspFs+eGD4b3dexwEe5M0oZAwL/+/56eTcOhne
                nP9A+8jF1vlXnP/m+tThaftcMZa/NTvpceLx36TDUIwB222ddkyN2Offw==
            </xroad:authCert>
        </xroad:authCertReg>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
--jetty113950090iemuz6a3
Content-Type: application/octet-stream
signature-algorithm-id: SHA512withRSA

[AUTHENTICATION CERTIFICATE SIGNATURE BYTES]
--jetty113950090iemuz6a3
Content-Type: application/octet-stream
signature-algorithm-id: SHA512withRSA

[SECURITY SERVER OWNER SIGNATURE BYTES]
--jetty113950090iemuz6a3
Content-Type: application/octet-stream

[AUTHENTICATION CERTIFICATE BYTES]
--jetty113950090iemuz6a3
Content-Type: application/octet-stream

[SECURITY SERVER OWNER CERTIFICATE BYTES]
--jetty113950090iemuz6a3
Content-Type: application/octet-stream

[SECURITY SERVER OWNER CERTIFICATE OCSP RESPONSE BYTES]
--jetty113950090iemuz6a3--
```

Response message

```xml
<?xml version="1.0" encoding="UTF-8"?>
<SOAP-ENV:Envelope
        xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
        xmlns:id="http://x-road.eu/xsd/identifiers"
        xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header>
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
            <id:serviceCode>authCertReg</id:serviceCode>
        </xroad:service>
        <xroad:id>9a82c2d1-27d6-4053-85a7-f37327c6dba7</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:authCertRegResponse>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>GOV</id:memberClass>
                <id:memberCode>TS1OWNER</id:memberCode>
                <id:serverCode>TS1</id:serverCode>
            </xroad:server>
            <xroad:address>192.168.74.202</xroad:address>
            <xroad:authCert>
                MIIDtzCCAp+gAwIBAgIIaAPFaI/REfAwDQYJKoZIhvcNAQEFBQAwNzERMA8GA1UE
                AwwIQWRtaW5DQTExFTATBgNVBAoMDEVKQkNBIFNhbXBsZTELMAkGA1UEBhMCU0Uw
                HhcNMTUxMDA1MTEyNzQzWhcNMTcxMDA0MTEyNzQzWjAuMQswCQYDVQQGEwJFRTEM
                MAoGA1UECgwDR09WMREwDwYDVQQDDAhUUzFPV05FUjCCASIwDQYJKoZIhvcNAQEB
                BQADggEPADCCAQoCggEBAIkX6/b/yUNSIvZatpFDqUDJ4l+igH+z8/kyLlu92VL6
                H7hkCL6ggn7qsHOTGaxOupXQBKx/EDMOtcpbhQlQCSoU2LmXYklv9FEGXTUBt5UV
                lT1mZXQkfPVT2ozWQeGEOe7RLApaldgfFgg6AklsuOTe0FgJTfqXrnjVy84MRht5
                6nw0V6SnujGMVxQJR1IJC13I5wRbVbkyOxX52vqJ7Kh/2GWtNj2AgY9VbZA6/8ES
                3fMVHWQUbVtFV/2LyjQ0OrwPm0VXsrqRnlh0tln3AtgNOiPgmg72aWNPwlPx7+rE
                02t+0O+KieC3IZppY2044tC699ui5nOZPrlIqC1XcCAwEAAaOBzzCBzDBNBggrBg
                EFBQcBAQRBMD8wPQYIKwYBBQUHMAGGMWh0dHA6Ly9sb2NhbGhvc3Q6ODA4MC9lam
                JjYS9wdWJsaWN3ZWIvc3RhdHVzL29jc3AwHQYDVR0OBBYEFCB7AE2wTs7iLMMxGt
                ilpSg8bShnMAwGA1UdEwEB/wQCMAAwHwYDVR0jBBgwFoAUdy2JLgO2/fjSZTkxNS
                LQRhro0gkwDgYDVR0PAQH/BAQDAgO4MB0GA1UdJQQWMBQGCCsGAQUFBwMBBggrBg
                EFBQcDAjANBgkqhkiG9w0BAQUFAAOCAQEATCbKukYbOV5R4I/ivhEXIJAA8azeJN
                ONWg0+74v9hdInDSDuXreJkkpJNz0pZaaDnbsWFF+LGcB8UDTc6jOGOaH1b2iShq
                zq/jL+Le9iSi8V26aWmKJipt5fsU5E/OJAA0KMnNjhtq5FDdP7gCD7+pPVq2FwEW
                f9nsNtAq8uETc5f9PNGxE6PrDl2Gy2K3m4T/0kvQIiMFsk1z054/9rW/w+dQSSsx
                HhYHOPzwbSEsoeSw3UEqeKdaYUspFs+eGD4b3dexwEe5M0oZAwL/+/56eTcOhnen
                P9A+8jF1vlXnP/m+tThaftcMZa/NTvpceLx36TDUIwB222ddkyN2Offw==
            </xroad:authCert>
            <xroad:requestId>392</xroad:requestId>
        </xroad:authCertRegResponse>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
```

### A.4 authCertDeletion

Request message

```xml
<?xml version="1.0" encoding="UTF-8"?>
<SOAP-ENV:Envelope
        xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
        xmlns:id="http://x-road.eu/xsd/identifiers"
        xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header>
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
            <id:serviceCode>authCertDeletion</id:serviceCode>
        </xroad:service>
        <xroad:id>2c3094ae-3e19-46f7-b26d-e7ecb35dfc63</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:authCertDeletion>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>GOV</id:memberClass>
                <id:memberCode>TS1OWNER</id:memberCode>
                <id:serverCode>TS1</id:serverCode>
            </xroad:server>
            <xroad:authCert>
                MIIDtzCCAp+gAwIBAgIIaAPFaI/REfAwDQYJKoZIhvcNAQEFBQAwNzERMA8GA1UE
                AwwIQWRtaW5DQTExFTATBgNVBAoMDEVKQkNBIFNhbXBsZTELMAkGA1UEBhMCU0Uw
                HhcNMTUxMDA1MTEyNzQzWhcNMTcxMDA0MTEyNzQzWjAuMQswCQYDVQQGEwJFRTEM
                MAoGA1UECgwDR09WMREwDwYDVQQDDAhUUzFPV05FUjCCASIwDQYJKoZIhvcNAQEB
                BQADggEPADCCAQoCggEBAIkX6/b/yUNSIvZatpFDqUDJ4l+igH+z8/kyLlu92VL6
                H7hkCL6ggn7qsHOTGaxOupXQBKx/EDMOt+cpbhQlQCSoU2LmXYklv9FEGXTUBt5U
                VlT1mZXQkfPVT2ozWQeGEOe7RLApaldgfFgg6AklsuOTe0FgJTfqXrnjVy84MRht
                56nw0V6SnujGMVxQJR1IJC13I5wRbVbkyOxX52vqJ7Kh/2GWtNj2AgY9VbZA6/8E
                S3fMVHWQUbVtFV/2LyjQ0OrwPm0VXsrqRnlh0tln3AtgNOiPgmg72aWNPwlPx7+r
                E02t+0O+KieC3IZppY2044tC699ui5/nOZPrlIqC1XcCAwEAAaOBzzCBzDBNBggr
                BgEFBQcBAQRBMD8wPQYIKwYBBQUHMAGGMWh0dHA6Ly9sb2NhbGhvc3Q6ODA4MC9l
                amJjYS9wdWJsaWN3ZWIvc3RhdHVzL29jc3AwHQYDVR0OBBYEFCB7AE2wTs7iLMMx
                GtilpSg8bShnMAwGA1UdEwEB/wQCMAAwHwYDVR0jBBgwFoAUdy2JLgO2/fjSZTkx
                NSLQRhro0gkwDgYDVR0PAQH/BAQDAgO4MB0GA1UdJQQWMBQGCCsGAQUFBwMBBggr
                BgEFBQcDAjANBgkqhkiG9w0BAQUFAAOCAQEATCbKukYbOV5R4I/ivhEXIJAA8aze
                JNONWg0+74v9hdInDSDuXreJkkpJNz0pZaaDnbsWFF+LGcB8UDTc6jOGOaH1b2iS
                hqzq/jL+Le9iSi8V26aWmKJipt5fsU5E/OJAA0KMnNjhtq5FDdP7gCD7+pPVq2Fw
                EWf9nsNtAq8uETc5f9PNGxE6PrDl2Gy2K3m4T/0kvQIiMFsk1z054/9rW/w+dQSS
                sxHhYHOPzwbSEsoeSw3UEqeKdaYUspFs+eGD4b3dexwEe5M0oZAwL/+/56eTcOhn
                enP9A+8jF1vlXnP/m+tThaftcMZa/NTvpceLx36TDUIwB222ddkyN2Offw==
            </xroad:authCert>
        </xroad:authCertDeletion>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
```

Response message

```xml
<?xml version="1.0" encoding="UTF-8"?>
<SOAP-ENV:Envelope
        xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
        xmlns:id="http://x-road.eu/xsd/identifiers"
        xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header>
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
            <id:serviceCode>authCertDeletion</id:serviceCode>
        </xroad:service>
        <xroad:id>2c3094ae-3e19-46f7-b26d-e7ecb35dfc63</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
        <xroad:requestHash
                algorithmId="http://www.w3.org/2001/04/xmlenc#sha512">
            Zvs1uF2GW3zdma1r9K9keOGhNPOjCr3TEZNpxfpRCtsqqy3ljiLorMZ3e5iNZtX6Ek60
            xtV12Gue8Mme1ryZmQ==
        </xroad:requestHash>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:authCertDeletionResponse>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>GOV</id:memberClass>
                <id:memberCode>TS1OWNER</id:memberCode>
                <id:serverCode>TS1</id:serverCode>
            </xroad:server>
            <xroad:authCert>
                MIIDtzCCAp+gAwIBAgIIaAPFaI/REfAwDQYJKoZIhvcNAQEFBQAwNzERMA8GA1UE
                AwwIQWRtaW5DQTExFTATBgNVBAoMDEVKQkNBIFNhbXBsZTELMAkGA1UEBhMCU0Uw
                HhcNMTUxMDA1MTEyNzQzWhcNMTcxMDA0MTEyNzQzWjAuMQswCQYDVQQGEwJFRTEM
                MAoGA1UECgwDR09WMREwDwYDVQQDDAhUUzFPV05FUjCCASIwDQYJKoZIhvcNAQEB
                BQADggEPADCCAQoCggEBAIkX6/b/yUNSIvZatpFDqUDJ4l+igH+z8/kyLlu92VL6
                H7hkCL6ggn7qsHOTGaxOupXQBKx/EDMOt+cpbhQlQCSoU2LmXYklv9FEGXTUBt5U
                VlT1mZXQkfPVT2ozWQeGEOe7RLApaldgfFgg6AklsuOTe0FgJTfqXrnjVy84MRht
                56nw0V6SnujGMVxQJR1IJC13I5wRbVbkyOxX52vqJ7Kh/2GWtNj2AgY9VbZA6/8E
                S3fMVHWQUbVtFV/2LyjQ0OrwPm0VXsrqRnlh0tln3AtgNOiPgmg72aWNPwlPx7+r
                E02t+0O+KieC3IZppY2044tC699ui5/nOZPrlIqC1XcCAwEAAaOBzzCBzDBNBggr
                BgEFBQcBAQRBMD8wPQYIKwYBBQUHMAGGMWh0dHA6Ly9sb2NhbGhvc3Q6ODA4MC9l
                amJjYS9wdWJsaWN3ZWIvc3RhdHVzL29jc3AwHQYDVR0OBBYEFCB7AE2wTs7iLMMx
                GtilpSg8bShnMAwGA1UdEwEB/wQCMAAwHwYDVR0jBBgwFoAUdy2JLgO2/fjSZTkx
                NSLQRhro0gkwDgYDVR0PAQH/BAQDAgO4MB0GA1UdJQQWMBQGCCsGAQUFBwMBBggr
                BgEFBQcDAjANBgkqhkiG9w0BAQUFAAOCAQEATCbKukYbOV5R4I/ivhEXIJAA8aze
                JNONWg0+74v9hdInDSDuXreJkkpJNz0pZaaDnbsWFF+LGcB8UDTc6jOGOaH1b2iS
                hqzq/jL+Le9iSi8V26aWmKJipt5fsU5E/OJAA0KMnNjhtq5FDdP7gCD7+pPVq2Fw
                EWf9nsNtAq8uETc5f9PNGxE6PrDl2Gy2K3m4T/0kvQIiMFsk1z054/9rW/w+dQSS
                sxHhYHOPzwbSEsoeSw3UEqeKdaYUspFs+eGD4b3dexwEe5M0oZAwL/+/56eTcOhn
                enP9A+8jF1vlXnP/m+tThaftcMZa/NTvpceLx36TDUIwB222ddkyN2Offw==
            </xroad:authCert>
            <xroad:requestId>392</xroad:requestId>
        </xroad:authCertDeletionResponse>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
```

### A.5 ownerChange

Request message

```xml
--jetty113950090iemuz6a3
Content-Type: text/xml; charset=UTF-8
<?xml version="1.0" encoding="UTF-8"?>
<SOAP-ENV:Envelope
        xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
        xmlns:id="http://x-road.eu/xsd/identifiers"
        xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header>
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
            <id:serviceCode>ownerChange</id:serviceCode>
        </xroad:service>
        <xroad:id>40c1a424-729d-4d52-bd77-ac6f70d1dac0</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:ownerChange>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>GOV</id:memberClass>
                <id:memberCode>TS1OWNER</id:memberCode>
                <id:serverCode>TS1</id:serverCode>
            </xroad:server>
            <xroad:client id:objectType="MEMBER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>COM</id:memberClass>
                <id:memberCode>MACK</id:memberCode>
            </xroad:client>
        </xroad:ownerChange>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
--jetty113950090iemuz6a3
Content-Type: application/octet-stream
signature-algorithm-id: SHA512withRSA
 
[NEW OWNER SIGNATURE BYTES]
--jetty113950090iemuz6a3
Content-Type: application/octet-stream
 
[NEW OWNER CERTIFICATE BYTES]
--jetty113950090iemuz6a3
Content-Type: application/octet-stream
 
[NEW OWNER CERTIFICATE OCSP RESPONSE BYTES]
--jetty113950090iemuz6a3--
```

Response message

```xml
<?xml version="1.0" encoding="UTF-8"?>
<SOAP-ENV:Envelope
        xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
        xmlns:id="http://x-road.eu/xsd/identifiers"
        xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header>
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
            <id:serviceCode>ownerChange</id:serviceCode>
        </xroad:service>
        <xroad:id>40c1a424-729d-4d52-bd77-ac6f70d1dac0</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
        <xroad:requestHash
                algorithmId="http://www.w3.org/2001/04/xmlenc#sha512">
            LGxmFNQhkhehCsbrrBgX4w64N0Z+knazghehKDYwJzSmVwf8tyVCYHyD8Vp5eSNNMtm0
            XDBzMOkqQ3uSDfNrLw==
        </xroad:requestHash>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:ownerChangeResponse>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>GOV</id:memberClass>
                <id:memberCode>TS1OWNER</id:memberCode>
                <id:serverCode>TS1</id:serverCode>
            </xroad:server>
            <xroad:client id:objectType="MEMBER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>COM</id:memberClass>
                <id:memberCode>MACK</id:memberCode>
            </xroad:client>
            <xroad:requestId>691</xroad:requestId>
        </xroad:ownerChangeResponse>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
```

### A.6 addressChange

Request message

```xml
--jetty832974847lp2nei0x
Content-Type: text/xml; charset=UTF-8
        
<?xml version="1.0" encoding="utf-8" ?>
<SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
                   xmlns:id="http://x-road.eu/xsd/identifiers" xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header xmlns:ns4="http://x-road.eu/xsd/representation.xsd">
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
            <id:serviceCode>addressChange</id:serviceCode>
        </xroad:service>
        <xroad:id>7f47514b-a6eb-40ce-afea-34e81d7b38a3</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:addressChange>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>GOV</id:memberClass>
                <id:memberCode>TS1OWNER</id:memberCode>
                <id:serverCode>TS1</id:serverCode>
            </xroad:server>
            <xroad:address>security-server.address</xroad:address>
        </xroad:addressChange>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
--jetty832974847lp2nei0x
Content-Type: application/octet-stream
signature-algorithm-id: SHA512withRSA

[OWNER SIGNATURE BYTES]
--jetty832974847lp2nei0x
Content-Type: application/octet-stream

[OWNER CERTIFICATE BYTES]
--jetty832974847lp2nei0x
Content-Type: application/octet-stream

[OWNER CERTIFICATE OCSP RESPONSE BYTES]
--jetty832974847lp2nei0x--
```

Response message

```xml
<?xml version="1.0" encoding="utf-8" ?>
<SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
                   xmlns:id="http://x-road.eu/xsd/identifiers" xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header xmlns:ns4="http://x-road.eu/xsd/representation.xsd">
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
            <id:serviceCode>addressChange</id:serviceCode>
        </xroad:service>
        <xroad:id>7f47514b-a6eb-40ce-afea-34e81d7b38a3</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:addressChangeResponse>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>GOV</id:memberClass>
                <id:memberCode>TS1OWNER</id:memberCode>
                <id:serverCode>TS1</id:serverCode>
            </xroad:server>
            <xroad:address>security-server.address</xroad:address>
            <xroad:requestId>1133</xroad:requestId>
        </xroad:addressChangeResponse>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
```

### A.7 clientDisable

Request message

```xml
--jetty1580127502lpv3owhr
Content-Type: text/xml; charset=UTF-8

<?xml version="1.0" encoding="utf-8"?>
<SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
    xmlns:id="http://x-road.eu/xsd/identifiers" xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header xmlns:ns4="http://x-road.eu/xsd/representation.xsd">
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>CLASS</id:memberClass>
            <id:memberCode>MEMBER</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>BUSINESS</id:memberClass>
            <id:memberCode>servicemember2</id:memberCode>
            <id:serviceCode>clientDisable</id:serviceCode>
        </xroad:service>
        <xroad:id>4df02e1f-fc9b-4ae4-b61b-0dc1f7d28d1c</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:clientDisable>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>CLASS</id:memberClass>
                <id:memberCode>MEMBER</id:memberCode>
                <id:serverCode>SS1</id:serverCode>
            </xroad:server>
            <xroad:client id:objectType="SUBSYSTEM">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>CLASS</id:memberClass>
                <id:memberCode>MEMBER</id:memberCode>
                <id:subsystemCode>SUBSYSTEM</id:subsystemCode>
            </xroad:client>
        </xroad:clientDisable>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
--jetty1580127502lpv3owhr
Content-Type: application/octet-stream
signature-algorithm-id: SHA512withRSA

[OWNER SIGNATURE BYTES]
--jetty1580127502lpv3owhr
Content-Type: application/octet-stream

[OWNER CERTIFICATE BYTES]
--jetty1580127502lpv3owhr
Content-Type: application/octet-stream

[OWNER CERTIFICATE OCSP RESPONSE BYTES]
--jetty1580127502lpv3owhr--
```
Response message

```xml
<?xml version="1.0" encoding="utf-8"?>
<SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
    xmlns:id="http://x-road.eu/xsd/identifiers" xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header xmlns:ns4="http://x-road.eu/xsd/representation.xsd">
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>CLASS</id:memberClass>
            <id:memberCode>MEMBER</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>BUSINESS</id:memberClass>
            <id:memberCode>servicemember2</id:memberCode>
            <id:serviceCode>clientDisable</id:serviceCode>
        </xroad:service>
        <xroad:id>4df02e1f-fc9b-4ae4-b61b-0dc1f7d28d1c</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:clientDisableResponse>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>CLASS</id:memberClass>
                <id:memberCode>MEMBER</id:memberCode>
                <id:serverCode>SS1</id:serverCode>
            </xroad:server>
            <xroad:client id:objectType="MEMBER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>CLASS</id:memberClass>
                <id:memberCode>MEMBER</id:memberCode>
            </xroad:client>
            <xroad:requestId>1122</xroad:requestId>
        </xroad:clientDisableResponse>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
```

### A.8 clientEnable

Request message

```xml
--jetty2041213627lpv3ox3x
Content-Type: text/xml; charset=UTF-8

<?xml version="1.0" encoding="utf-8"?>
<SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
    xmlns:id="http://x-road.eu/xsd/identifiers" xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header xmlns:ns4="http://x-road.eu/xsd/representation.xsd">
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>CLASS</id:memberClass>
            <id:memberCode>MEMBER</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>BUSINESS</id:memberClass>
            <id:memberCode>servicemember2</id:memberCode>
            <id:serviceCode>clientEnable</id:serviceCode>
        </xroad:service>
        <xroad:id>0655793f-9adb-4e57-a0ec-6ea5bf69ce8a</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:clientEnable>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>CLASS</id:memberClass>
                <id:memberCode>MEMBER</id:memberCode>
                <id:serverCode>SS1</id:serverCode>
            </xroad:server>
            <xroad:client id:objectType="SUBSYSTEM">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>CLASS</id:memberClass>
                <id:memberCode>MEMBER</id:memberCode>
                <id:subsystemCode>SUBSYSTEM</id:subsystemCode>
            </xroad:client>
        </xroad:clientEnable>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
--jetty2041213627lpv3ox3x
Content-Type: application/octet-stream
signature-algorithm-id: SHA512withRSA

[OWNER SIGNATURE BYTES]
--jetty2041213627lpv3ox3x
Content-Type: application/octet-stream

[OWNER CERTIFICATE BYTES]
--jetty2041213627lpv3ox3x
Content-Type: application/octet-stream

[OWNER CERTIFICATE OCSP RESPONSE BYTES]
--jetty2041213627lpv3ox3x--

```

Response message

```xml
<?xml version="1.0" encoding="utf-8"?>
<SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
    xmlns:id="http://x-road.eu/xsd/identifiers" xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header xmlns:ns4="http://x-road.eu/xsd/representation.xsd">
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>CLASS</id:memberClass>
            <id:memberCode>MEMBER</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>BUSINESS</id:memberClass>
            <id:memberCode>servicemember2</id:memberCode>
            <id:serviceCode>clientEnable</id:serviceCode>
        </xroad:service>
        <xroad:id>0655793f-9adb-4e57-a0ec-6ea5bf69ce8a</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:clientEnableResponse>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>CLASS</id:memberClass>
                <id:memberCode>MEMBER</id:memberCode>
                <id:serverCode>SS1</id:serverCode>
            </xroad:server>
            <xroad:client id:objectType="MEMBER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>CLASS</id:memberClass>
                <id:memberCode>MEMBER</id:memberCode>
            </xroad:client>
            <xroad:requestId>1122</xroad:requestId>
        </xroad:clientEnableResponse>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
```

### A.9 clientRename

Request message

```xml
--jetty2041213627lpv3ox3x
Content-Type: text/xml; charset=UTF-8

<?xml version="1.0" encoding="utf-8"?>
<SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
    xmlns:id="http://x-road.eu/xsd/identifiers" xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header xmlns:ns4="http://x-road.eu/xsd/representation.xsd">
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>CLASS</id:memberClass>
            <id:memberCode>MEMBER</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>BUSINESS</id:memberClass>
            <id:memberCode>servicemember2</id:memberCode>
            <id:serviceCode>clientRename</id:serviceCode>
        </xroad:service>
        <xroad:id>0655793f-9adb-4e57-a0ec-6ea5bf69ce8a</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:clientRename>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>CLASS</id:memberClass>
                <id:memberCode>MEMBER</id:memberCode>
                <id:serverCode>SS1</id:serverCode>
            </xroad:server>
            <xroad:client id:objectType="SUBSYSTEM">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>CLASS</id:memberClass>
                <id:memberCode>MEMBER</id:memberCode>
                <id:subsystemCode>SUBSYSTEM</id:subsystemCode>
            </xroad:client>
            <xroad:subsystemName>SUBSYSTEM Name</xroad:subsystemName>
        </xroad:clientRename>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
--jetty2041213627lpv3ox3x
Content-Type: application/octet-stream
signature-algorithm-id: SHA512withRSA

[OWNER SIGNATURE BYTES]
--jetty2041213627lpv3ox3x
Content-Type: application/octet-stream

[OWNER CERTIFICATE BYTES]
--jetty2041213627lpv3ox3x
Content-Type: application/octet-stream

[OWNER CERTIFICATE OCSP RESPONSE BYTES]
--jetty2041213627lpv3ox3x--

```

Response message

```xml
<?xml version="1.0" encoding="utf-8"?>
<SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
    xmlns:id="http://x-road.eu/xsd/identifiers" xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header xmlns:ns4="http://x-road.eu/xsd/representation.xsd">
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>CLASS</id:memberClass>
            <id:memberCode>MEMBER</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>BUSINESS</id:memberClass>
            <id:memberCode>servicemember2</id:memberCode>
            <id:serviceCode>clientRename</id:serviceCode>
        </xroad:service>
        <xroad:id>0655793f-9adb-4e57-a0ec-6ea5bf69ce8a</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:clientRenameResponse>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>CLASS</id:memberClass>
                <id:memberCode>MEMBER</id:memberCode>
                <id:serverCode>SS1</id:serverCode>
            </xroad:server>
            <xroad:client id:objectType="SUBSYSTEM">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>CLASS</id:memberClass>
                <id:memberCode>MEMBER</id:memberCode>
                <id:subsystemCode>SUBSYSTEM</id:subsystemCode>
            </xroad:client>
            <xroad:subsystemName>SUBSYSTEM Name</xroad:subsystemName>
            <xroad:requestId>1122</xroad:requestId>
        </xroad:clientRenameResponse>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
```

### A.10 maintenanceModeEnable

Request message

```xml
--jetty832974847lp2nei0x
Content-Type: text/xml; charset=UTF-8
        
<?xml version="1.0" encoding="utf-8" ?>
<SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
                   xmlns:id="http://x-road.eu/xsd/identifiers" xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header xmlns:ns4="http://x-road.eu/xsd/representation.xsd">
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
            <id:serviceCode>maintenanceModeEnable</id:serviceCode>
        </xroad:service>
        <xroad:id>7f47514b-a6eb-40ce-afea-34e81d7b38a3</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:maintenanceModeEnable>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>GOV</id:memberClass>
                <id:memberCode>TS1OWNER</id:memberCode>
                <id:serverCode>TS1</id:serverCode>
            </xroad:server>
            <xroad:message>Will end at 2016-01-01T00:00:00.000+02:00</xroad:message>
        </xroad:maintenanceModeEnable>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
--jetty832974847lp2nei0x
Content-Type: application/octet-stream
signature-algorithm-id: SHA512withRSA

[OWNER SIGNATURE BYTES]
--jetty832974847lp2nei0x
Content-Type: application/octet-stream

[OWNER CERTIFICATE BYTES]
--jetty832974847lp2nei0x
Content-Type: application/octet-stream

[OWNER CERTIFICATE OCSP RESPONSE BYTES]
--jetty832974847lp2nei0x--
```

Response message

```xml
<?xml version="1.0" encoding="utf-8" ?>
<SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
                   xmlns:id="http://x-road.eu/xsd/identifiers" xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header xmlns:ns4="http://x-road.eu/xsd/representation.xsd">
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
            <id:serviceCode>maintenanceModeEnable</id:serviceCode>
        </xroad:service>
        <xroad:id>7f47514b-a6eb-40ce-afea-34e81d7b38a3</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:maintenanceModeEnableResponse>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>GOV</id:memberClass>
                <id:memberCode>TS1OWNER</id:memberCode>
                <id:serverCode>TS1</id:serverCode>
            </xroad:server>
            <xroad:message>Will end at 2016-01-01T00:00:00.000+02:00</xroad:message>
            <xroad:requestId>1133</xroad:requestId>
        </xroad:maintenanceModeEnableResponse>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
```

### A.11 maintenanceModeDisable

Request message

```xml
--jetty832974847lp2nei0x
Content-Type: text/xml; charset=UTF-8
        
<?xml version="1.0" encoding="utf-8" ?>
<SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
                   xmlns:id="http://x-road.eu/xsd/identifiers" xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header xmlns:ns4="http://x-road.eu/xsd/representation.xsd">
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
            <id:serviceCode>maintenanceModeDisable</id:serviceCode>
        </xroad:service>
        <xroad:id>7f47514b-a6eb-40ce-afea-34e81d7b38a3</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:maintenanceModeDisable>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>GOV</id:memberClass>
                <id:memberCode>TS1OWNER</id:memberCode>
                <id:serverCode>TS1</id:serverCode>
            </xroad:server>
        </xroad:maintenanceModeDisable>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
--jetty832974847lp2nei0x
Content-Type: application/octet-stream
signature-algorithm-id: SHA512withRSA

[OWNER SIGNATURE BYTES]
--jetty832974847lp2nei0x
Content-Type: application/octet-stream

[OWNER CERTIFICATE BYTES]
--jetty832974847lp2nei0x
Content-Type: application/octet-stream

[OWNER CERTIFICATE OCSP RESPONSE BYTES]
--jetty832974847lp2nei0x--
```

Response message

```xml
<?xml version="1.0" encoding="utf-8" ?>
<SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
                   xmlns:id="http://x-road.eu/xsd/identifiers" xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header xmlns:ns4="http://x-road.eu/xsd/representation.xsd">
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>EE</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>TS1OWNER</id:memberCode>
            <id:serviceCode>maintenanceModeDisable</id:serviceCode>
        </xroad:service>
        <xroad:id>7f47514b-a6eb-40ce-afea-34e81d7b38a3</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:maintenanceModeDisableResponse>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>EE</id:xRoadInstance>
                <id:memberClass>GOV</id:memberClass>
                <id:memberCode>TS1OWNER</id:memberCode>
                <id:serverCode>TS1</id:serverCode>
            </xroad:server>
            <xroad:requestId>1133</xroad:requestId>
        </xroad:maintenanceModeDisableResponse>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
```

### A.12 systemDidReg

Request message

```xml
--jetty832974847lp2nei0x
Content-Type: text/xml; charset=UTF-8

<?xml version="1.0" encoding="utf-8" ?>
<SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
                   xmlns:id="http://x-road.eu/xsd/identifiers" xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header xmlns:ns4="http://x-road.eu/xsd/representation.xsd">
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>DEV</id:xRoadInstance>
            <id:memberClass>COM</id:memberClass>
            <id:memberCode>222</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>DEV</id:xRoadInstance>
            <id:memberClass>COM</id:memberClass>
            <id:memberCode>222</id:memberCode>
            <id:serviceCode>systemDidReg</id:serviceCode>
        </xroad:service>
        <xroad:id>7f47514b-a6eb-40ce-afea-34e81d7b38a3</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:systemDidReg>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>DEV</id:xRoadInstance>
                <id:memberClass>COM</id:memberClass>
                <id:memberCode>222</id:memberCode>
                <id:serverCode>SS1</id:serverCode>
            </xroad:server>
            <xroad:systemDid>did:web:ss1.example.org:v1:system</xroad:systemDid>
            <xroad:dspBaseUrl>https://ss1.example.org:8183/api/dsp</xroad:dspBaseUrl>
        </xroad:systemDidReg>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
--jetty832974847lp2nei0x
Content-Type: application/octet-stream
signature-algorithm-id: SHA512withRSA

[AUTHENTICATION KEY SIGNATURE BYTES]
--jetty832974847lp2nei0x
Content-Type: application/octet-stream
signature-algorithm-id: SHA512withRSA

[SECURITY SERVER OWNER SIGNATURE BYTES]
--jetty832974847lp2nei0x
Content-Type: application/octet-stream

[AUTHENTICATION CERTIFICATE BYTES]
--jetty832974847lp2nei0x
Content-Type: application/octet-stream

[OWNER CERTIFICATE BYTES]
--jetty832974847lp2nei0x
Content-Type: application/octet-stream

[OWNER CERTIFICATE OCSP RESPONSE BYTES]
--jetty832974847lp2nei0x--
```

Response message

```xml
<?xml version="1.0" encoding="utf-8" ?>
<SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
                   xmlns:id="http://x-road.eu/xsd/identifiers" xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header xmlns:ns4="http://x-road.eu/xsd/representation.xsd">
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>DEV</id:xRoadInstance>
            <id:memberClass>COM</id:memberClass>
            <id:memberCode>222</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>DEV</id:xRoadInstance>
            <id:memberClass>COM</id:memberClass>
            <id:memberCode>222</id:memberCode>
            <id:serviceCode>systemDidReg</id:serviceCode>
        </xroad:service>
        <xroad:id>7f47514b-a6eb-40ce-afea-34e81d7b38a3</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:systemDidRegResponse>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>DEV</id:xRoadInstance>
                <id:memberClass>COM</id:memberClass>
                <id:memberCode>222</id:memberCode>
                <id:serverCode>SS1</id:serverCode>
            </xroad:server>
            <xroad:systemDid>did:web:ss1.example.org:v1:system</xroad:systemDid>
            <xroad:dspBaseUrl>https://ss1.example.org:8183/api/dsp</xroad:dspBaseUrl>
            <xroad:requestId>1133</xroad:requestId>
        </xroad:systemDidRegResponse>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
```

SOAP fault message, when the stored values are not stale and differ from the sent values

```xml
<?xml version="1.0" encoding="UTF-8"?>
<SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/">
    <SOAP-ENV:Body>
        <SOAP-ENV:Fault>
            <faultcode>system_did_fixable_conflict</faultcode>
            <faultstring>VALUE_DIFFERS</faultstring>
            <faultactor></faultactor>
            <detail>
                <faultDetail xmlns="">4f2c9a7e1b3d5a60</faultDetail>
            </detail>
        </SOAP-ENV:Fault>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
```

### A.13 memberDidReg

Request message

```xml
--jetty832974847lp2nei0x
Content-Type: text/xml; charset=UTF-8

<?xml version="1.0" encoding="utf-8" ?>
<SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
                   xmlns:id="http://x-road.eu/xsd/identifiers" xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header xmlns:ns4="http://x-road.eu/xsd/representation.xsd">
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>DEV</id:xRoadInstance>
            <id:memberClass>COM</id:memberClass>
            <id:memberCode>222</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>DEV</id:xRoadInstance>
            <id:memberClass>COM</id:memberClass>
            <id:memberCode>222</id:memberCode>
            <id:serviceCode>memberDidReg</id:serviceCode>
        </xroad:service>
        <xroad:id>7f47514b-a6eb-40ce-afea-34e81d7b38a3</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:memberDidReg>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>DEV</id:xRoadInstance>
                <id:memberClass>COM</id:memberClass>
                <id:memberCode>222</id:memberCode>
                <id:serverCode>SS1</id:serverCode>
            </xroad:server>
            <xroad:entry>
                <xroad:member id:objectType="MEMBER">
                    <id:xRoadInstance>DEV</id:xRoadInstance>
                    <id:memberClass>COM</id:memberClass>
                    <id:memberCode>222</id:memberCode>
                </xroad:member>
                <xroad:did>did:web:ss1.example.org:v1:DEV:COM:222</xroad:did>
            </xroad:entry>
        </xroad:memberDidReg>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
--jetty832974847lp2nei0x
Content-Type: application/octet-stream
signature-algorithm-id: SHA512withRSA

[OWNER SIGNATURE BYTES]
--jetty832974847lp2nei0x
Content-Type: application/octet-stream

[OWNER CERTIFICATE BYTES]
--jetty832974847lp2nei0x
Content-Type: application/octet-stream

[OWNER CERTIFICATE OCSP RESPONSE BYTES]
--jetty832974847lp2nei0x--
```

Response message

```xml
<?xml version="1.0" encoding="utf-8" ?>
<SOAP-ENV:Envelope xmlns:SOAP-ENV="http://schemas.xmlsoap.org/soap/envelope/"
                   xmlns:id="http://x-road.eu/xsd/identifiers" xmlns:xroad="http://x-road.eu/xsd/xroad.xsd">
    <SOAP-ENV:Header xmlns:ns4="http://x-road.eu/xsd/representation.xsd">
        <xroad:client id:objectType="MEMBER">
            <id:xRoadInstance>DEV</id:xRoadInstance>
            <id:memberClass>COM</id:memberClass>
            <id:memberCode>222</id:memberCode>
        </xroad:client>
        <xroad:service id:objectType="SERVICE">
            <id:xRoadInstance>DEV</id:xRoadInstance>
            <id:memberClass>COM</id:memberClass>
            <id:memberCode>222</id:memberCode>
            <id:serviceCode>memberDidReg</id:serviceCode>
        </xroad:service>
        <xroad:id>7f47514b-a6eb-40ce-afea-34e81d7b38a3</xroad:id>
        <xroad:protocolVersion>4.0</xroad:protocolVersion>
    </SOAP-ENV:Header>
    <SOAP-ENV:Body>
        <xroad:memberDidRegResponse>
            <xroad:server id:objectType="SERVER">
                <id:xRoadInstance>DEV</id:xRoadInstance>
                <id:memberClass>COM</id:memberClass>
                <id:memberCode>222</id:memberCode>
                <id:serverCode>SS1</id:serverCode>
            </xroad:server>
            <xroad:entry>
                <xroad:member id:objectType="MEMBER">
                    <id:xRoadInstance>DEV</id:xRoadInstance>
                    <id:memberClass>COM</id:memberClass>
                    <id:memberCode>222</id:memberCode>
                </xroad:member>
                <xroad:did>did:web:ss1.example.org:v1:DEV:COM:222</xroad:did>
            </xroad:entry>
            <xroad:requestId>1134</xroad:requestId>
            <xroad:result>
                <xroad:member id:objectType="MEMBER">
                    <id:xRoadInstance>DEV</id:xRoadInstance>
                    <id:memberClass>COM</id:memberClass>
                    <id:memberCode>222</id:memberCode>
                </xroad:member>
                <xroad:status>STORED</xroad:status>
            </xroad:result>
        </xroad:memberDidRegResponse>
    </SOAP-ENV:Body>
</SOAP-ENV:Envelope>
```

## Annex B WSDL File for Management Services

The WSDL has no operation for the *authCertReg* and *systemDidReg* services. They are sent as HTTPS POST requests to the registration service of the Central Server (see sections [2.3](#23-authcertreg---security-server-authentication-certificate-registration) and [2.12](#212-systemdidreg---security-server-system-did-and-dsp-base-url-registration)). The schema of the *systemDidReg* request is shown in section 2.12.

```xml
<?xml version="1.0" encoding="UTF-8" standalone="no"?>
<wsdl:definitions xmlns:soap="http://schemas.xmlsoap.org/wsdl/soap/" xmlns:tns="http://x-road.eu/centralservice/" xmlns:wsdl="http://schemas.xmlsoap.org/wsdl/"
                  xmlns:xroad="http://x-road.eu/xsd/xroad.xsd" xmlns:xsd="http://www.w3.org/2001/XMLSchema" name="centralservice"
                  targetNamespace="http://x-road.eu/centralservice/">
  <wsdl:types>
    <!-- Schema for identifiers (reduced) -->
    <xsd:schema xmlns="http://x-road.eu/xsd/identifiers" elementFormDefault="qualified" targetNamespace="http://x-road.eu/xsd/identifiers">
      <xsd:complexType name="XRoadIdentifierType">
        <xsd:annotation>
          <xsd:documentation>Globally unique identifier in the
            X-Road system. Identifier consists of object type
            specifier and list of hierarchical codes
            (starting with code that identifiers the X-Road
            instance).
          </xsd:documentation>
        </xsd:annotation>
        <xsd:sequence>
          <xsd:element minOccurs="0" ref="xRoadInstance"/>
          <xsd:element minOccurs="0" ref="memberClass"/>
          <xsd:element minOccurs="0" ref="memberCode"/>
          <xsd:element minOccurs="0" ref="subsystemCode"/>
          <xsd:element minOccurs="0" ref="serverCode"/>
          <xsd:element minOccurs="0" ref="serviceCode"/>
          <xsd:element minOccurs="0" ref="serviceVersion"/>
        </xsd:sequence>
        <xsd:attribute ref="objectType" use="required"/>
      </xsd:complexType>
      <xsd:simpleType name="XRoadObjectType">
        <xsd:annotation>
          <xsd:documentation>Enumeration for X-Road identifier
            types that can be used in requests.
          </xsd:documentation>
        </xsd:annotation>
        <xsd:restriction base="xsd:string">
          <xsd:enumeration value="MEMBER"/>
          <xsd:enumeration value="SUBSYSTEM"/>
          <xsd:enumeration value="SERVER"/>
          <xsd:enumeration value="SERVICE"/>
        </xsd:restriction>
      </xsd:simpleType>
      <xsd:element name="xRoadInstance" type="xsd:string">
        <xsd:annotation>
          <xsd:documentation>Identifies the X-Road instance.
            This field is applicable to all identifier
            types.
          </xsd:documentation>
        </xsd:annotation>
      </xsd:element>
      <xsd:element name="memberClass" type="xsd:string">
        <xsd:annotation>
          <xsd:documentation>Type of the member (company,
            government institution, private person, etc.)
          </xsd:documentation>
        </xsd:annotation>
      </xsd:element>
      <xsd:element name="memberCode" type="xsd:string">
        <xsd:annotation>
          <xsd:documentation>Code that uniquely identifies a
            member of given member type.
          </xsd:documentation>
        </xsd:annotation>
      </xsd:element>
      <xsd:element name="subsystemCode" type="xsd:string">
        <xsd:annotation>
          <xsd:documentation>Code that uniquely identifies a
            subsystem of given X-Road member.
          </xsd:documentation>
        </xsd:annotation>
      </xsd:element>
      <xsd:element name="serviceCode" type="xsd:string">
        <xsd:annotation>
          <xsd:documentation>Code that uniquely identifies a
            service offered by given X-Road member or
            subsystem.
          </xsd:documentation>
        </xsd:annotation>
      </xsd:element>
      <xsd:element name="serviceVersion" type="xsd:string">
        <xsd:annotation>
          <xsd:documentation>Version of the service.
          </xsd:documentation>
        </xsd:annotation>
      </xsd:element>
      <xsd:element name="serverCode" type="xsd:string">
        <xsd:annotation>
          <xsd:documentation>Code that uniquely identifies
            Security Server offered by a given X-Road member
            or subsystem.
          </xsd:documentation>
        </xsd:annotation>
      </xsd:element>
      <xsd:attribute name="objectType" type="XRoadObjectType"/>
      <xsd:complexType name="XRoadClientIdentifierType">
        <xsd:complexContent>
          <xsd:restriction base="XRoadIdentifierType">
            <xsd:sequence>
              <xsd:element ref="xRoadInstance"/>
              <xsd:element ref="memberClass"/>
              <xsd:element ref="memberCode"/>
              <xsd:element minOccurs="0" ref="subsystemCode"/>
            </xsd:sequence>
          </xsd:restriction>
        </xsd:complexContent>
      </xsd:complexType>
      <xsd:complexType name="XRoadServiceIdentifierType">
        <xsd:complexContent>
          <xsd:restriction base="XRoadIdentifierType">
            <xsd:sequence>
              <xsd:element ref="xRoadInstance"/>
              <xsd:element ref="memberClass"/>
              <xsd:element ref="memberCode"/>
              <xsd:element minOccurs="0" ref="subsystemCode"/>
              <xsd:element ref="serviceCode"/>
              <xsd:element minOccurs="0" ref="serviceVersion"/>
            </xsd:sequence>
          </xsd:restriction>
        </xsd:complexContent>
      </xsd:complexType>
      <xsd:complexType name="XRoadSecurityServerIdentifierType">
        <xsd:complexContent>
          <xsd:restriction base="XRoadIdentifierType">
            <xsd:sequence>
              <xsd:element ref="xRoadInstance"/>
              <xsd:element ref="memberClass"/>
              <xsd:element ref="memberCode"/>
              <xsd:element ref="serverCode"/>
            </xsd:sequence>
          </xsd:restriction>
        </xsd:complexContent>
      </xsd:complexType>
    </xsd:schema>
    <!-- Schema for requests (reduced) -->
    <xsd:schema xmlns="http://www.w3.org/2001/XMLSchema" xmlns:tns="http://x-road.eu/xsd/xroad.xsd" xmlns:id="http://x-road.eu/xsd/identifiers"
                targetNamespace="http://x-road.eu/xsd/xroad.xsd" elementFormDefault="qualified">
      <xsd:import namespace="http://x-road.eu/xsd/identifiers" id="id"/>
      <xsd:element name="clientReg" type="tns:ClientRegRequestType"/>
      <xsd:element name="clientRegResponse" type="tns:ClientRegRequestType"/>
      <xsd:element name="clientDeletion" type="tns:ClientRequestType"/>
      <xsd:element name="clientDeletionResponse" type="tns:ClientRequestType"/>
      <xsd:element name="clientDisable" type="tns:ClientRequestType"/>
      <xsd:element name="clientDisableResponse" type="tns:ClientRequestType"/>
      <xsd:element name="clientEnable" type="tns:ClientRequestType"/>
      <xsd:element name="clientEnableResponse" type="tns:ClientRequestType"/>
      <xsd:element name="clientRename" type="tns:ClientRenameRequestType"/>
      <xsd:element name="clientRenameResponse" type="tns:ClientRenameRequestType"/>
      <xsd:element name="authCertReg" type="tns:AuthCertRegRequestType"/>
      <xsd:element name="authCertRegResponse" type="tns:AuthCertRegRequestType"/>
      <xsd:element name="authCertDeletion" type="tns:AuthCertDeletionRequestType"/>
      <xsd:element name="authCertDeletionResponse" type="tns:AuthCertDeletionRequestType"/>
      <xsd:element name="ownerChange" type="tns:ClientRequestType"/>
      <xsd:element name="ownerChangeResponse" type="tns:ClientRequestType"/>
      <xsd:element name="addressChange" type="tns:AddressChangeRequestType"/>
      <xsd:element name="addressChangeResponse" type="tns:AddressChangeRequestType"/>
      <xsd:element name="maintenanceModeEnable" type="tns:MaintenanceModeEnableRequestType"/>
      <xsd:element name="maintenanceModeEnableResponse" type="tns:MaintenanceModeEnableRequestType"/>
      <xsd:element name="maintenanceModeDisable" type="tns:MaintenanceModeDisableRequestType"/>
      <xsd:element name="maintenanceModeDisableResponse" type="tns:MaintenanceModeDisableRequestType"/>
      <xsd:element name="memberDidReg" type="tns:MemberDidRegRequestType"/>
      <xsd:element name="memberDidRegResponse" type="tns:MemberDidRegResponseType"/>
      <!-- Header fields -->
      <xsd:element name="client" type="id:XRoadClientIdentifierType"/>
      <xsd:element name="service" type="id:XRoadServiceIdentifierType"/>
      <xsd:element name="id" type="xsd:string"/>
      <xsd:element name="protocolVersion" type="xsd:string"/>
      <xsd:element name="requestHash" type="xsd:string"/>
      <xsd:complexType name="AuthCertRegRequestType">
        <xsd:sequence>
          <xsd:element name="server" type="id:XRoadSecurityServerIdentifierType">
            <xsd:annotation>
              <xsd:documentation>Identity of the Security Server the
                authentication certificate will be associated with.
              </xsd:documentation>
            </xsd:annotation>
          </xsd:element>
          <xsd:element name="address" type="string" minOccurs="0">
            <xsd:annotation>
              <xsd:documentation>Address of the Security Server the
                authentication certificate will be associated with.
              </xsd:documentation>
            </xsd:annotation>
          </xsd:element>
          <xsd:element name="authCert" type="base64Binary">
            <xsd:annotation>
              <xsd:documentation>
                Contents (in DER encoding) of
                the authentication certificate that will
                be added to the list of certificates
                authenticating the Security Server.
              </xsd:documentation>
            </xsd:annotation>
          </xsd:element>
          <xsd:element name="requestId" type="tns:RequestIdType" minOccurs="0"/>
        </xsd:sequence>
      </xsd:complexType>
      <xsd:complexType name="AuthCertDeletionRequestType">
        <xsd:sequence>
          <xsd:element name="server" type="id:XRoadSecurityServerIdentifierType">
            <xsd:annotation>
              <xsd:documentation>Identity of the Security Server the
                authentication certificate will be deleted from.
              </xsd:documentation>
            </xsd:annotation>
          </xsd:element>
          <xsd:element name="authCert" type="base64Binary">
            <xsd:annotation>
              <xsd:documentation>Contents (in DER encoding) of
                the authentication certificate that will
                be deleted from the list of certificates
                authenticating the Security Server.
              </xsd:documentation>
            </xsd:annotation>
          </xsd:element>
          <xsd:element name="requestId" type="tns:RequestIdType" minOccurs="0"/>
        </xsd:sequence>
      </xsd:complexType>
      <xsd:complexType name="ClientRequestType">
        <xsd:sequence>
          <xsd:element name="server" type="id:XRoadSecurityServerIdentifierType">
            <xsd:annotation>
              <xsd:documentation>Identifier of the security
                server where the client is added to or removed
                from (depending on the request type).
              </xsd:documentation>
            </xsd:annotation>
          </xsd:element>
          <xsd:element name="client" type="id:XRoadClientIdentifierType">
            <xsd:annotation>
              <xsd:documentation>Identifier of the client
                associated with the Security Server. When the
                request is for registering client, the client is
                added to the Security Server. When the request
                is for deleting client, the client is removed
                from the clients' list of the Security Server.
              </xsd:documentation>
            </xsd:annotation>
          </xsd:element>
          <xsd:element name="requestId" type="tns:RequestIdType" minOccurs="0"/>
        </xsd:sequence>
      </xsd:complexType>
      <xsd:complexType name="ClientRegRequestType">
        <xsd:sequence>
          <xsd:element name="server" type="id:XRoadSecurityServerIdentifierType">
            <xsd:annotation>
              <xsd:documentation>Identifier of the security
                server where the client is added to or removed
                from (depending on the request type).
              </xsd:documentation>
            </xsd:annotation>
          </xsd:element>
          <xsd:element name="client" type="id:XRoadClientIdentifierType">
            <xsd:annotation>
              <xsd:documentation>Identifier of the client
                associated with the Security Server. When the
                request is for registering client, the client is
                added to the Security Server. When the request
                is for deleting client, the client is removed
                from the clients' list of the Security Server.
              </xsd:documentation>
            </xsd:annotation>
          </xsd:element>
          <xsd:element name="subsystemName" type="string" minOccurs="0">
            <xsd:annotation>
              <xsd:documentation>Optional new name for client subsystem.</xsd:documentation>
            </xsd:annotation>
          </xsd:element>
          <xsd:element name="requestId" type="tns:RequestIdType" minOccurs="0"/>
        </xsd:sequence>
      </xsd:complexType>
      <xsd:complexType name="ClientRenameRequestType">
        <xsd:sequence>
          <xsd:element name="server" type="id:XRoadSecurityServerIdentifierType">
            <xsd:annotation>
              <xsd:documentation>Identifier of the security
                server where the client is added to or removed
                from (depending on the request type).
              </xsd:documentation>
            </xsd:annotation>
          </xsd:element>
          <xsd:element name="client" type="id:XRoadClientIdentifierType">
            <xsd:annotation>
              <xsd:documentation>Identifier of the client
                associated with the Security Server. When the
                request is for registering client, the client is
                added to the Security Server. When the request
                is for deleting client, the client is removed
                from the clients' list of the Security Server.
              </xsd:documentation>
            </xsd:annotation>
          </xsd:element>
          <xsd:element name="subsystemName" type="string">
            <xsd:annotation>
              <xsd:documentation>New name of client subsystem.</xsd:documentation>
            </xsd:annotation>
          </xsd:element>
          <xsd:element name="requestId" type="tns:RequestIdType" minOccurs="0"/>
        </xsd:sequence>
      </xsd:complexType>
      <xsd:complexType name="AddressChangeRequestType">
        <xsd:sequence>
          <xsd:element name="server" type="id:XRoadSecurityServerIdentifierType">
            <xsd:annotation>
              <xsd:documentation>Identifier of the security server for which the address will be changed.</xsd:documentation>
            </xsd:annotation>
          </xsd:element>
          <xsd:element name="address" type="string">
            <xsd:annotation>
              <xsd:documentation>New address of the Security Server</xsd:documentation>
            </xsd:annotation>
          </xsd:element>
          <xsd:element name="requestId" type="tns:RequestIdType" minOccurs="0"/>
        </xsd:sequence>
      </xsd:complexType>
      <xsd:complexType name="MaintenanceModeEnableRequestType">
        <xsd:sequence>
          <xsd:element name="server" type="id:XRoadSecurityServerIdentifierType">
            <xsd:annotation>
              <xsd:documentation>Identifier of the security server which will be put into maintenance mode.</xsd:documentation>
            </xsd:annotation>
          </xsd:element>
          <xsd:element name="message" type="string" minOccurs="0">
            <xsd:annotation>
              <xsd:documentation>Optional message for maintenance mode</xsd:documentation>
            </xsd:annotation>
          </xsd:element>
          <xsd:element name="requestId" type="tns:RequestIdType" minOccurs="0"/>
        </xsd:sequence>
      </xsd:complexType>
      <xsd:complexType name="MaintenanceModeDisableRequestType">
        <xsd:sequence>
          <xsd:element name="server" type="id:XRoadSecurityServerIdentifierType">
            <xsd:annotation>
              <xsd:documentation>Identifier of the security server which will be taken out of maintenance mode.</xsd:documentation>
            </xsd:annotation>
          </xsd:element>
          <xsd:element name="requestId" type="tns:RequestIdType" minOccurs="0"/>
        </xsd:sequence>
      </xsd:complexType>
      <xsd:complexType name="MemberDidRegRequestType">
        <xsd:sequence>
          <xsd:element name="server" type="id:XRoadSecurityServerIdentifierType">
            <xsd:annotation>
              <xsd:documentation>Identifier of the security server the member DIDs belong to.</xsd:documentation>
            </xsd:annotation>
          </xsd:element>
          <xsd:element name="entry" type="tns:MemberDidRegEntryType" maxOccurs="unbounded">
            <xsd:annotation>
              <xsd:documentation>A member served by the security server and the DID minted for it.</xsd:documentation>
            </xsd:annotation>
          </xsd:element>
          <xsd:element name="requestId" type="tns:RequestIdType" minOccurs="0"/>
        </xsd:sequence>
      </xsd:complexType>
      <xsd:complexType name="MemberDidRegEntryType">
        <xsd:sequence>
          <xsd:element name="member" type="id:XRoadClientIdentifierType">
            <xsd:annotation>
              <xsd:documentation>Identifier of the member.</xsd:documentation>
            </xsd:annotation>
          </xsd:element>
          <xsd:element name="did" type="string">
            <xsd:annotation>
              <xsd:documentation>Dataspace identifier (DID) of the member.</xsd:documentation>
            </xsd:annotation>
          </xsd:element>
        </xsd:sequence>
      </xsd:complexType>
      <xsd:complexType name="MemberDidRegResponseType">
        <xsd:complexContent>
          <xsd:extension base="tns:MemberDidRegRequestType">
            <xsd:sequence>
              <xsd:element name="result" type="tns:MemberDidRegResultType" minOccurs="0" maxOccurs="unbounded">
                <xsd:annotation>
                  <xsd:documentation>Outcome of one entry, in request order.</xsd:documentation>
                </xsd:annotation>
              </xsd:element>
            </xsd:sequence>
          </xsd:extension>
        </xsd:complexContent>
      </xsd:complexType>
      <xsd:complexType name="MemberDidRegResultType">
        <xsd:sequence>
          <xsd:element name="member" type="id:XRoadClientIdentifierType"/>
          <xsd:element name="status" type="string"/>
          <xsd:element name="reason" type="string" minOccurs="0"/>
        </xsd:sequence>
      </xsd:complexType>
      <xsd:simpleType name="RequestIdType">
        <xsd:annotation>
          <xsd:documentation>For responses only, unique identifier
            of the request that is stored in the Central Server database.
          </xsd:documentation>
        </xsd:annotation>
        <xsd:restriction base="integer"/>
      </xsd:simpleType>
    </xsd:schema>
  </wsdl:types>
  <wsdl:message name="requestheader">
    <wsdl:part name="client" element="xroad:client"/>
    <wsdl:part name="service" element="xroad:service"/>
    <wsdl:part name="id" element="xroad:id"/>
    <wsdl:part name="protocolVersion" element="xroad:protocolVersion"/>
    <wsdl:part name="requestHash" element="xroad:requestHash"/>
  </wsdl:message>
  <wsdl:message name="clientReg">
    <wsdl:part element="xroad:clientReg" name="parameters"/>
  </wsdl:message>
  <wsdl:message name="clientRegResponse">
    <wsdl:part element="xroad:clientRegResponse" name="parameters"/>
  </wsdl:message>
  <wsdl:message name="clientDeletion">
    <wsdl:part element="xroad:clientDeletion" name="parameters"/>
  </wsdl:message>
  <wsdl:message name="clientDeletionResponse">
    <wsdl:part element="xroad:clientDeletionResponse" name="parameters"/>
  </wsdl:message>
  <wsdl:message name="clientDisable">
    <wsdl:part element="xroad:clientDisable" name="parameters"/>
  </wsdl:message>
  <wsdl:message name="clientDisableResponse">
    <wsdl:part element="xroad:clientDisableResponse" name="parameters"/>
  </wsdl:message>
  <wsdl:message name="clientEnable">
    <wsdl:part element="xroad:clientEnable" name="parameters"/>
  </wsdl:message>
  <wsdl:message name="clientEnableResponse">
    <wsdl:part element="xroad:clientEnableResponse" name="parameters"/>
  </wsdl:message>
  <wsdl:message name="clientRename">
    <wsdl:part element="xroad:clientRename" name="parameters"/>
  </wsdl:message>
  <wsdl:message name="clientRenameResponse">
    <wsdl:part element="xroad:clientRenameResponse" name="parameters"/>
  </wsdl:message>
  <wsdl:message name="authCertReg">
    <wsdl:part element="xroad:authCertReg" name="parameters"/>
  </wsdl:message>
  <wsdl:message name="authCertRegResponse">
    <wsdl:part element="xroad:authCertRegResponse" name="parameters"/>
  </wsdl:message>
  <wsdl:message name="authCertDeletion">
    <wsdl:part element="xroad:authCertDeletion" name="parameters"/>
  </wsdl:message>
  <wsdl:message name="authCertDeletionResponse">
    <wsdl:part element="xroad:authCertDeletionResponse" name="parameters"/>
  </wsdl:message>
  <wsdl:message name="ownerChange">
    <wsdl:part element="xroad:ownerChange" name="parameters"/>
  </wsdl:message>
  <wsdl:message name="ownerChangeResponse">
    <wsdl:part element="xroad:ownerChangeResponse" name="parameters"/>
  </wsdl:message>
  <wsdl:message name="addressChange">
    <wsdl:part element="xroad:addressChange" name="parameters"/>
  </wsdl:message>
  <wsdl:message name="addressChangeResponse">
    <wsdl:part element="xroad:addressChangeResponse" name="parameters"/>
  </wsdl:message>
  <wsdl:message name="maintenanceModeEnable">
    <wsdl:part element="xroad:maintenanceModeEnable" name="parameters"/>
  </wsdl:message>
  <wsdl:message name="maintenanceModeEnableResponse">
    <wsdl:part element="xroad:maintenanceModeEnableResponse" name="parameters"/>
  </wsdl:message>
  <wsdl:message name="maintenanceModeDisable">
    <wsdl:part element="xroad:maintenanceModeDisable" name="parameters"/>
  </wsdl:message>
  <wsdl:message name="maintenanceModeDisableResponse">
    <wsdl:part element="xroad:maintenanceModeDisableResponse" name="parameters"/>
  </wsdl:message>
  <wsdl:message name="memberDidReg">
    <wsdl:part element="xroad:memberDidReg" name="parameters"/>
  </wsdl:message>
  <wsdl:message name="memberDidRegResponse">
    <wsdl:part element="xroad:memberDidRegResponse" name="parameters"/>
  </wsdl:message>
  <wsdl:portType name="centralservice">
    <wsdl:operation name="clientReg">
      <wsdl:input message="tns:clientReg"/>
      <wsdl:output message="tns:clientRegResponse"/>
    </wsdl:operation>
    <wsdl:operation name="clientDeletion">
      <wsdl:input message="tns:clientDeletion"/>
      <wsdl:output message="tns:clientDeletionResponse"/>
    </wsdl:operation>
    <wsdl:operation name="clientDisable">
      <wsdl:input message="tns:clientDisable"/>
      <wsdl:output message="tns:clientDisableResponse"/>
    </wsdl:operation>
    <wsdl:operation name="clientEnable">
      <wsdl:input message="tns:clientEnable"/>
      <wsdl:output message="tns:clientEnableResponse"/>
    </wsdl:operation>
    <wsdl:operation name="clientRename">
      <wsdl:input message="tns:clientRename"/>
      <wsdl:output message="tns:clientRenameResponse"/>
    </wsdl:operation>
    <wsdl:operation name="authCertDeletion">
      <wsdl:input message="tns:authCertDeletion"/>
      <wsdl:output message="tns:authCertDeletionResponse"/>
    </wsdl:operation>
    <wsdl:operation name="ownerChange">
      <wsdl:input message="tns:ownerChange"/>
      <wsdl:output message="tns:ownerChangeResponse"/>
    </wsdl:operation>
    <wsdl:operation name="addressChange">
      <wsdl:input message="tns:addressChange"/>
      <wsdl:output message="tns:addressChangeResponse"/>
    </wsdl:operation>
    <wsdl:operation name="maintenanceModeEnable">
      <wsdl:input message="tns:maintenanceModeEnable"/>
      <wsdl:output message="tns:maintenanceModeEnableResponse"/>
    </wsdl:operation>
    <wsdl:operation name="maintenanceModeDisable">
      <wsdl:input message="tns:maintenanceModeDisable"/>
      <wsdl:output message="tns:maintenanceModeDisableResponse"/>
    </wsdl:operation>
    <wsdl:operation name="memberDidReg">
      <wsdl:input message="tns:memberDidReg"/>
      <wsdl:output message="tns:memberDidRegResponse"/>
    </wsdl:operation>
  </wsdl:portType>
  <wsdl:binding name="centralserviceSOAP" type="tns:centralservice">
    <soap:binding style="document" transport="http://schemas.xmlsoap.org/soap/http"/>
    <wsdl:operation name="clientReg">
      <soap:operation soapAction=""/>
      <wsdl:input>
        <soap:body use="literal"/>
        <soap:header message="tns:requestheader" part="client" use="literal"/>
        <soap:header message="tns:requestheader" part="service" use="literal"/>
        <soap:header message="tns:requestheader" part="id" use="literal"/>
        <soap:header message="tns:requestheader" part="protocolVersion" use="literal"/>
      </wsdl:input>
      <wsdl:output>
        <soap:body use="literal"/>
        <soap:header message="tns:requestheader" part="client" use="literal"/>
        <soap:header message="tns:requestheader" part="service" use="literal"/>
        <soap:header message="tns:requestheader" part="id" use="literal"/>
        <soap:header message="tns:requestheader" part="protocolVersion" use="literal"/>
        <soap:header message="tns:requestheader" part="requestHash" use="literal"/>
      </wsdl:output>
    </wsdl:operation>
    <wsdl:operation name="clientDeletion">
      <soap:operation soapAction=""/>
      <wsdl:input>
        <soap:body use="literal"/>
        <soap:header message="tns:requestheader" part="client" use="literal"/>
        <soap:header message="tns:requestheader" part="service" use="literal"/>
        <soap:header message="tns:requestheader" part="id" use="literal"/>
        <soap:header message="tns:requestheader" part="protocolVersion" use="literal"/>
      </wsdl:input>
      <wsdl:output>
        <soap:body use="literal"/>
        <soap:header message="tns:requestheader" part="client" use="literal"/>
        <soap:header message="tns:requestheader" part="service" use="literal"/>
        <soap:header message="tns:requestheader" part="id" use="literal"/>
        <soap:header message="tns:requestheader" part="protocolVersion" use="literal"/>
        <soap:header message="tns:requestheader" part="requestHash" use="literal"/>
      </wsdl:output>
    </wsdl:operation>
    <wsdl:operation name="clientDisable">
      <soap:operation soapAction=""/>
      <wsdl:input>
        <soap:body use="literal"/>
        <soap:header message="tns:requestheader" part="client" use="literal"/>
        <soap:header message="tns:requestheader" part="service" use="literal"/>
        <soap:header message="tns:requestheader" part="id" use="literal"/>
        <soap:header message="tns:requestheader" part="protocolVersion" use="literal"/>
      </wsdl:input>
      <wsdl:output>
        <soap:body use="literal"/>
        <soap:header message="tns:requestheader" part="client" use="literal"/>
        <soap:header message="tns:requestheader" part="service" use="literal"/>
        <soap:header message="tns:requestheader" part="id" use="literal"/>
        <soap:header message="tns:requestheader" part="protocolVersion" use="literal"/>
        <soap:header message="tns:requestheader" part="requestHash" use="literal"/>
      </wsdl:output>
    </wsdl:operation>
    <wsdl:operation name="clientEnable">
      <soap:operation soapAction=""/>
      <wsdl:input>
        <soap:body use="literal"/>
        <soap:header message="tns:requestheader" part="client" use="literal"/>
        <soap:header message="tns:requestheader" part="service" use="literal"/>
        <soap:header message="tns:requestheader" part="id" use="literal"/>
        <soap:header message="tns:requestheader" part="protocolVersion" use="literal"/>
      </wsdl:input>
      <wsdl:output>
        <soap:body use="literal"/>
        <soap:header message="tns:requestheader" part="client" use="literal"/>
        <soap:header message="tns:requestheader" part="service" use="literal"/>
        <soap:header message="tns:requestheader" part="id" use="literal"/>
        <soap:header message="tns:requestheader" part="protocolVersion" use="literal"/>
        <soap:header message="tns:requestheader" part="requestHash" use="literal"/>
      </wsdl:output>
    </wsdl:operation>
    <wsdl:operation name="clientRename">
      <soap:operation soapAction=""/>
      <wsdl:input>
        <soap:body use="literal"/>
        <soap:header message="tns:requestheader" part="client" use="literal"/>
        <soap:header message="tns:requestheader" part="service" use="literal"/>
        <soap:header message="tns:requestheader" part="id" use="literal"/>
        <soap:header message="tns:requestheader" part="protocolVersion" use="literal"/>
      </wsdl:input>
      <wsdl:output>
        <soap:body use="literal"/>
        <soap:header message="tns:requestheader" part="client" use="literal"/>
        <soap:header message="tns:requestheader" part="service" use="literal"/>
        <soap:header message="tns:requestheader" part="id" use="literal"/>
        <soap:header message="tns:requestheader" part="protocolVersion" use="literal"/>
        <soap:header message="tns:requestheader" part="requestHash" use="literal"/>
      </wsdl:output>
    </wsdl:operation>
    <wsdl:operation name="authCertDeletion">
      <soap:operation soapAction=""/>
      <wsdl:input>
        <soap:body use="literal"/>
        <soap:header message="tns:requestheader" part="client" use="literal"/>
        <soap:header message="tns:requestheader" part="service" use="literal"/>
        <soap:header message="tns:requestheader" part="id" use="literal"/>
        <soap:header message="tns:requestheader" part="protocolVersion" use="literal"/>
      </wsdl:input>
      <wsdl:output>
        <soap:body use="literal"/>
        <soap:header message="tns:requestheader" part="client" use="literal"/>
        <soap:header message="tns:requestheader" part="service" use="literal"/>
        <soap:header message="tns:requestheader" part="id" use="literal"/>
        <soap:header message="tns:requestheader" part="protocolVersion" use="literal"/>
        <soap:header message="tns:requestheader" part="requestHash" use="literal"/>
      </wsdl:output>
    </wsdl:operation>
    <wsdl:operation name="ownerChange">
      <soap:operation soapAction=""/>
      <wsdl:input>
        <soap:body use="literal"/>
        <soap:header message="tns:requestheader" part="client" use="literal"/>
        <soap:header message="tns:requestheader" part="service" use="literal"/>
        <soap:header message="tns:requestheader" part="id" use="literal"/>
        <soap:header message="tns:requestheader" part="protocolVersion" use="literal"/>
      </wsdl:input>
      <wsdl:output>
        <soap:body use="literal"/>
        <soap:header message="tns:requestheader" part="client" use="literal"/>
        <soap:header message="tns:requestheader" part="service" use="literal"/>
        <soap:header message="tns:requestheader" part="id" use="literal"/>
        <soap:header message="tns:requestheader" part="protocolVersion" use="literal"/>
        <soap:header message="tns:requestheader" part="requestHash" use="literal"/>
      </wsdl:output>
    </wsdl:operation>
    <wsdl:operation name="addressChange">
      <soap:operation soapAction=""/>
      <wsdl:input>
        <soap:body use="literal"/>
        <soap:header message="tns:requestheader" part="client" use="literal"/>
        <soap:header message="tns:requestheader" part="service" use="literal"/>
        <soap:header message="tns:requestheader" part="id" use="literal"/>
        <soap:header message="tns:requestheader" part="protocolVersion" use="literal"/>
      </wsdl:input>
      <wsdl:output>
        <soap:body use="literal"/>
        <soap:header message="tns:requestheader" part="client" use="literal"/>
        <soap:header message="tns:requestheader" part="service" use="literal"/>
        <soap:header message="tns:requestheader" part="id" use="literal"/>
        <soap:header message="tns:requestheader" part="protocolVersion" use="literal"/>
        <soap:header message="tns:requestheader" part="requestHash" use="literal"/>
      </wsdl:output>
    </wsdl:operation>
    <wsdl:operation name="maintenanceModeEnable">
      <soap:operation soapAction=""/>
      <wsdl:input>
        <soap:body use="literal"/>
        <soap:header message="tns:requestheader" part="client" use="literal"/>
        <soap:header message="tns:requestheader" part="service" use="literal"/>
        <soap:header message="tns:requestheader" part="id" use="literal"/>
        <soap:header message="tns:requestheader" part="protocolVersion" use="literal"/>
      </wsdl:input>
      <wsdl:output>
        <soap:body use="literal"/>
        <soap:header message="tns:requestheader" part="client" use="literal"/>
        <soap:header message="tns:requestheader" part="service" use="literal"/>
        <soap:header message="tns:requestheader" part="id" use="literal"/>
        <soap:header message="tns:requestheader" part="protocolVersion" use="literal"/>
        <soap:header message="tns:requestheader" part="requestHash" use="literal"/>
      </wsdl:output>
    </wsdl:operation>
    <wsdl:operation name="maintenanceModeDisable">
      <soap:operation soapAction=""/>
      <wsdl:input>
        <soap:body use="literal"/>
        <soap:header message="tns:requestheader" part="client" use="literal"/>
        <soap:header message="tns:requestheader" part="service" use="literal"/>
        <soap:header message="tns:requestheader" part="id" use="literal"/>
        <soap:header message="tns:requestheader" part="protocolVersion" use="literal"/>
      </wsdl:input>
      <wsdl:output>
        <soap:body use="literal"/>
        <soap:header message="tns:requestheader" part="client" use="literal"/>
        <soap:header message="tns:requestheader" part="service" use="literal"/>
        <soap:header message="tns:requestheader" part="id" use="literal"/>
        <soap:header message="tns:requestheader" part="protocolVersion" use="literal"/>
        <soap:header message="tns:requestheader" part="requestHash" use="literal"/>
      </wsdl:output>
    </wsdl:operation>
    <wsdl:operation name="memberDidReg">
      <soap:operation soapAction=""/>
      <wsdl:input>
        <soap:body use="literal"/>
        <soap:header message="tns:requestheader" part="client" use="literal"/>
        <soap:header message="tns:requestheader" part="service" use="literal"/>
        <soap:header message="tns:requestheader" part="id" use="literal"/>
        <soap:header message="tns:requestheader" part="protocolVersion" use="literal"/>
      </wsdl:input>
      <wsdl:output>
        <soap:body use="literal"/>
        <soap:header message="tns:requestheader" part="client" use="literal"/>
        <soap:header message="tns:requestheader" part="service" use="literal"/>
        <soap:header message="tns:requestheader" part="id" use="literal"/>
        <soap:header message="tns:requestheader" part="protocolVersion" use="literal"/>
        <soap:header message="tns:requestheader" part="requestHash" use="literal"/>
      </wsdl:output>
    </wsdl:operation>
  </wsdl:binding>
  <wsdl:service name="centralservice">
    <wsdl:port binding="tns:centralserviceSOAP" name="centralserviceSOAP">
      <soap:address location="http://INSERT_MANAGEMENT_SERVICE_ADDRESS_HERE"/>
    </wsdl:port>
  </wsdl:service>
</wsdl:definitions>
```
