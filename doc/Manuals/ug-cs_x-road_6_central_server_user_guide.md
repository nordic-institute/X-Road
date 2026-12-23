# X-Road: Registry User Guide <!-- omit in toc -->

Version: 2.70  
Doc. ID: UG-CS

## Version history <!-- omit in toc -->

| Date       | Version | Description                                                                                                                                                                                                                                                                                                                                                                                                                             | Author               |
|------------|---------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|----------------------|
| 28.08.2014 | 0.1     | Initial version                                                                                                                                                                                                                                                                                                                                                                                                                         |                      |
| 28.09.2014 | 0.2     | Translation to English                                                                                                                                                                                                                                                                                                                                                                                                                  |                      |
| 09.10.2014 | 0.3     | Minor updates and corrections. Security Categories removed.                                                                                                                                                                                                                                                                                                                                                                             |                      |
| 09.10.2014 | 0.4     | Add service CA OCSP responder changed to Add top CA OCSP responder                                                                                                                                                                                                                                                                                                                                                                      |                      |
| 14.10.2014 | 0.5     | Title page, header, footer modified                                                                                                                                                                                                                                                                                                                                                                                                     |                      |
| 28.11.2014 | 0.6     | Logback information added (Chapter 17). Introduction added (Chapter 1). Security Officer user role added (Section 2.1). System Settings added (Chapter 4). Configuration Management added (Chapter 5). Database Management Chapter deleted.                                                                                                                                                                                             |                      |
| 1.12.2014  | 1.0     | Minor corrections                                                                                                                                                                                                                                                                                                                                                                                                                       |                      |
| 23.01.2015 | 1.1     | License information. Certification services management and time stamping services management chapters updated (Chapters 11 and 12).                                                                                                                                                                                                                                                                                                     |                      |
| 30.04.2015 | 1.2     | “sdsb” changed to “xroad”                                                                                                                                                                                                                                                                                                                                                                                                               |                      |
| 30.06.2015 | 1.3     | Minor corrections done                                                                                                                                                                                                                                                                                                                                                                                                                  |                      |
| 3.07.2015  | 1.4     | Audit Log chapter added (Chapter 14)                                                                                                                                                                                                                                                                                                                                                                                                    |                      |
| 31.08.2015 | 1.5     | Information about high availability added (Chapter 3)                                                                                                                                                                                                                                                                                                                                                                                   |                      |
| 15.09.2015 | 1.6     | Reference to the audit log events added                                                                                                                                                                                                                                                                                                                                                                                                 |                      |
| 17.09.2015 | 1.7     | Corrections related to high availability added                                                                                                                                                                                                                                                                                                                                                                                          |                      |
| 18.09.2015 | 1.8     | Minor corrections done                                                                                                                                                                                                                                                                                                                                                                                                                  |                      |
| 21.09.2015 | 1.9     | References fixed                                                                                                                                                                                                                                                                                                                                                                                                                        |                      |
| 22.10.2015 | 1.10    | Corrections in Chapter 17                                                                                                                                                                                                                                                                                                                                                                                                               |                      |
| 04.11.2015 | 1.11    | Updates related to backup and restore (Chapter 13)                                                                                                                                                                                                                                                                                                                                                                                      |                      |
| 30.11.2015 | 2.0     | Management service provider configuration updated (Section 4.2); management requests system updated (Chapter 6); key label added to configuration signing key generation (Section 5.4.1); section about adding a subsystem to an X-Road member added (Section 7.3); only subsystems can be registered as Security Server clients or be members of global groups; certification service settings updated (11.1). Editorial changes made. |                      |
| 17.12.2015 | 2.1     | Added user instructions for monitoring.                                                                                                                                                                                                                                                                                                                                                                                                 |                      |
| 14.4.2016  | 2.2     | Added chapter for additional configuration options.                                                                                                                                                                                                                                                                                                                                                                                     |                      |
| 5.9.2016   | 2.3     | Added instructions for configuring OCSP fetch interval.                                                                                                                                                                                                                                                                                                                                                                                 |                      |
| 20.01.2017 | 2.4     | Added license text and version history                                                                                                                                                                                                                                                                                                                                                                                                  | Sami Kallio          |
| 05.03.2018 | 2.5     | Added terms and abbreviations reference and document links                                                                                                                                                                                                                                                                                                                                                                              | Tatu Repo            |
| 18.08.2018 | 2.6     | Corrected `ocspFetchInterval` default value (Chapter 16.2)                                                                                                                                                                                                                                                                                                                                                                              | Petteri Kivimäki     |
| 15.11.2018 | 2.7     | Minor corrections for Ubuntu 18                                                                                                                                                                                                                                                                                                                                                                                                         | Jarkko Hyöty         |
| 23.01.2019 | 2.8     | Information about automatic approval of auth cert registration requests added. Updates in Chapters 6-8.                                                                                                                                                                                                                                                                                                                                 | Petteri Kivimäki     |
| 06.02.2019 | 2.9     | Information about automatic approval of Security Server client registration requests added. Updates in Chapters 6-8.                                                                                                                                                                                                                                                                                                                    | Petteri Kivimäki     |
| 02.07.2019 | 2.10    | Security Server owner change added (Chapter 7.10)                                                                                                                                                                                                                                                                                                                                                                                       | Petteri Kivimäki     |
| 14.08.2019 | 2.11    | Added automatic backups                                                                                                                                                                                                                                                                                                                                                                                                                 | Ilkka Seppälä        |
| 11.09.2019 | 2.12    | Remove Ubuntu 14.04 support                                                                                                                                                                                                                                                                                                                                                                                                             | Jarkko Hyöty         |
| 26.11.2019 | 2.13    | Update Chapter 3 with remote database support possiblity                                                                                                                                                                                                                                                                                                                                                                                | Ilkka Seppälä        |
| 03.12.2019 | 2.14    | Remove HA setup dependency on BDR                                                                                                                                                                                                                                                                                                                                                                                                       | Jarkko Hyöty         |
| 13.03.2020 | 2.15    | Add instructions for migrating to remote database                                                                                                                                                                                                                                                                                                                                                                                       | Ilkka Seppälä        |
| 30.03.2020 | 2.16    | Added description of pre-restore backups                                                                                                                                                                                                                                                                                                                                                                                                | Ilkka Seppälä        |
| 04.08.2021 | 2.17    | Add more details about restoring configuration from the command line                                                                                                                                                                                                                                                                                                                                                                    | Ilkka Seppälä        |
| 11.08.2021 | 2.18    | Update chapter 3.2 about checking the cluster status.                                                                                                                                                                                                                                                                                                                                                                                   | Ilkka Seppälä        |
| 25.08.2021 | 2.19    | Update X-Road references from version 6 to 7                                                                                                                                                                                                                                                                                                                                                                                            | Caro Hautamäki       |
| 23.09.2022 | 2.20    | Added new Registration Web Service                                                                                                                                                                                                                                                                                                                                                                                                      | Eneli Reimets        |
| 26.09.2022 | 2.21    | Remove Ubuntu 18.04 support                                                                                                                                                                                                                                                                                                                                                                                                             | Andres Rosenthal     |
| 17.04.2023 | 2.22    | Remove central services support                                                                                                                                                                                                                                                                                                                                                                                                         | Justas Samuolis      |
| 19.04.2023 | 2.23    | Removed unused properties from db.properties                                                                                                                                                                                                                                                                                                                                                                                            | Mikk-Erik Bachmannn  |
| 19.05.2023 | 2.24    | New Central Server updates                                                                                                                                                                                                                                                                                                                                                                                                              | Eneli Reimets        |
| 01.06.2023 | 2.25    | Update references                                                                                                                                                                                                                                                                                                                                                                                                                       | Petteri Kivimäki     |
| 31.05.2023 | 2.26    | Added 3.3 API key considerations in High-Availability setup  paragraph                                                                                                                                                                                                                                                                                                                                                                  | Ričardas Bučiūnas    |
| 05.06.2023 | 2.27    | Update HA cluster status endpoint path                                                                                                                                                                                                                                                                                                                                                                                                  | Andres Rosenthal     |
| 02.06.2023 | 2.28    | Added security hardening paragraph                                                                                                                                                                                                                                                                                                                                                                                                      | Ričardas Bučiūnas    |
| 09.06.2023 | 2.29    | Added REST API paragraph                                                                                                                                                                                                                                                                                                                                                                                                                | Vytautas Paliliūnas  |
| 19.06.2023 | 2.30    | Remove table schema_migrations                                                                                                                                                                                                                                                                                                                                                                                                          | Eneli Reimets        |
| 28.06.2023 | 2.31    | Update database properties to match new Spring datasource style                                                                                                                                                                                                                                                                                                                                                                         | Raido Kaju           |
| 10.07.2023 | 2.32    | Update system services                                                                                                                                                                                                                                                                                                                                                                                                                  | Petteri Kivimäki     |
| 11.07.2023 | 2.33    | Minor updates                                                                                                                                                                                                                                                                                                                                                                                                                           | Petteri Kivimäki     |
| 20.11.2023 | 2.34    | Security server address change management request                                                                                                                                                                                                                                                                                                                                                                                       | Justas Samuolis      |
| 09.12.2023 | 2.35    | Minor updates                                                                                                                                                                                                                                                                                                                                                                                                                           | Petteri Kivimäki     |
| 09.12.2023 | 2.36    | Management service TLS certificate                                                                                                                                                                                                                                                                                                                                                                                                      | Eneli Reimets        |
| 12.12.2023 | 2.37    | Add a reference to LDAP configuration in Security Server guide                                                                                                                                                                                                                                                                                                                                                                          | Ričardas Bučiūnas    |
| 12.12.2023 | 2.38    | Client subsystem disabling and enabling management requests                                                                                                                                                                                                                                                                                                                                                                             | Madis Loitmaa        |
| 15.12.2023 | 2.39    | Publishing global configuration over HTTPS                                                                                                                                                                                                                                                                                                                                                                                              | Eneli Reimets        |
| 20.12.2023 | 2.40    | Automatic configuration signing key rotation                                                                                                                                                                                                                                                                                                                                                                                            | Andres Rosenthal     |
| 19.01.2024 | 2.41    | Minor updates                                                                                                                                                                                                                                                                                                                                                                                                                           | Eneli Reimets        |
| 26.03.2024 | 2.42    | Passing additional parameters to psql                                                                                                                                                                                                                                                                                                                                                                                                   | Ovidijus Narkevicius |
| 08.04.2024 | 2.43    | Taking configuration download url from shared parameters                                                                                                                                                                                                                                                                                                                                                                                | Eneli Reimets        |
| 09.06.2024 | 2.44    | Added ACME information for Approved CAs                                                                                                                                                                                                                                                                                                                                                                                                 | Mikk-Erik Bachmann   |
| 01.08.2024 | 2.45    | Minor updates                                                                                                                                                                                                                                                                                                                                                                                                                           | Petteri Kivimäki     |
| 08.01.2025 | 2.46    | Minor updates                                                                                                                                                                                                                                                                                                                                                                                                                           | Raido Kaju           |
| 15.01.2025 | 2.47    | Minor updates                                                                                                                                                                                                                                                                                                                                                                                                                           | Petteri Kivimäki     |
| 09.03.2025 | 2.48    | Naming/Renaming subsystems                                                                                                                                                                                                                                                                                                                                                                                                              | Ovidijus Narkevicius |
| 21.03.2025 | 2.49    | Syntax and styling                                                                                                                                                                                                                                                                                                                                                                                                                      | Pauline Dimmek       |
| 09.09.2025 | 2.50    | Add information about trust services                                                                                                                                                                                                                                                                                                                                                                                                    | Petteri Kivimäki     |
| 20.10.2025 | 2.51    | Add information about paid and free tsp and ocsp responders                                                                                                                                                                                                                                                                                                                                                                             | Mikk-Erik Bachmann   |
| 05.11.2025 | 2.52    | Add information about the approved CAs default CSR format                                                                                                                                                                                                                                                                                                                                                                               | Mikk-Erik Bachmann   |
| 20.10.2026 | 2.53    | Added Issuer Service host configuration paragraph                                                                                                                                                                                                                                                                                                                                                                                       | Ovidijus Narkevicius |
| 06.11.2026 | 2.54    | Added the member DID column, the stale DID warning and the member DID edit and check (Section 7.2.1)                                                                                                                                                                                                                                                                                                                                    | Justas Samuolis      |
| 11.11.2026 | 2.55    | Added a note that xroad-center must be restarted before re-creating the management service key after a change of the certificate names                                                                                                                                                                                                                                                                                                  | Ričardas Bučiūnas    |
| 12.11.2026 | 2.56    | Added Issuer Service issuance settings and statuslist capacity paragraph                                                                                                                                                                                                                                                                                                                                                                | Ričardas Bučiūnas    |
| 12.11.2026 | 2.57    | Replaced the Issuer Service host section's automatic-binding note with the operator-started initialization step                                                                                                                                                                                                                                                                                                                         | Ovidijus Narkevicius |
| 17.11.2026 | 2.58    | Documented the Issuer Service tab, its rows, the set-up order and both alerts; kept the REST API as an alternative                                                                                                                                                                                                                                                                                                                      | Ovidijus Narkevicius |
| 20.11.2026 | 2.59    | Added the Trusted Issuers section: the list, removal, the last-entry warning and the restore behaviour                                                                                                                                                                                                                                                                                                                                 | Ovidijus Narkevicius |
| 01.12.2026 | 2.60    | Added memberDidReg and the missing management services to the list in Section 4.2.3; described the SYSTEM DID and member DID sections of the management request details and corrected the DID check reason wording (Sections 6.5 and 7.2.1)                                                                                                                                                                                            | Justas Samuolis      |
| 01.12.2026 | 2.61    | Added the published values in the Security Server address dialog (Section 8.2) and the effect of an address change on them (Section 6.3) | Justas Samuolis      |
| 08.12.2026 | 2.62    | Added the setting of the enabled SOAP message protocol versions                                                                                                                                                                                                                                                                                                                                                                         | Egidijus Milierius   |
| 08.12.2026 | 2.63    | Removed the access rights line from section 5.10                                                                                                                                                                                                                                                                                                                                                                                        | Egidijus Milierius   |
| 11.12.2026 | 2.64    | Corrected the backup encryption settings in section 12.6: they are database properties set with `db_property.sh`, not `local.ini` settings                                                                                                                                                                                                                                                                                             | Petteri Kivimäki     |
| 13.12.2026 | 2.65    | Updated the system services and the logging configuration in [16](#16-logs-and-system-services) to match X-Road 8                                                                                                                                                                                                                                      | Petteri Kivimäki     |
| 14.12.2026 | 2.66    | Updated terminology: Connector, Registry, Registry Proxy, Participant and Dataspace; updated links to the Connector User Guide sections                                                                                                                                                                                                                | Egidijus Milierius   |
| 14.12.2026 | 2.67    | Use the Registry file names for the automatic backup cron job and the audit log rotation                                                                                                                                                                                                                                                                                                                                               | Egidijus Milierius   |
| 15.12.2026 | 2.68    | Reviewed the guide against X-Road 8.0.0 and corrected outdated content; added section 5.11 on ending X-Road 7 support                                                                                                                                                                                                                                  | Ovidijus Narkevicius |
| 21.12.2026 | 2.69    | The logs of `xroad-registry-core`, `xroad-registry-registration-service` and `xroad-registry-management-service` are named after the services (section 16 and the correlation id note)                                                                                                                                                                                                                                                       | Justas Samuolis      |
| 22.12.2026 | 2.70    | Backup encryption settings added to Settings --> System Parameters and the REST API; backup encryption configuration in section 12.6 updated                                                                                                                                                                                                                                                                                                 | Justas Samuolis      |

## Table of Contents <!-- omit in toc -->

<!-- toc -->
- [License](#license)
- [1. Introduction](#1-introduction)
  - [1.1 Target Audience](#11-target-audience)
  - [1.2 Terms and abbreviations](#12-terms-and-abbreviations)
  - [1.3 References](#13-references)
- [2. User and Role Management](#2-user-and-role-management)
  - [2.1 User Roles](#21-user-roles)
  - [2.2 Managing the Users](#22-managing-the-users)
  - [2.3 LDAP User Authentication](#23-ldap-user-authentication)
  - [2.4 Managing API Keys](#24-managing-api-keys)
- [3. Standalone and High-Availability Systems](#3-standalone-and-high-availability-systems)
  - [3.1 Detecting the Type of Deployment in the User Interface](#31-detecting-the-type-of-deployment-in-the-user-interface)
  - [3.2 Checking the Status of the Nodes of the Cluster](#32-checking-the-status-of-the-nodes-of-the-cluster)
  - [3.3 API key considerations in High-Availability setup](#33-api-key-considerations-in-high-availability-setup)
- [4. System Settings](#4-system-settings)
  - [4.1 Managing the Participant Classes](#41-managing-the-participant-classes)
  - [4.2 Configuring the Management Service Provider](#42-configuring-the-management-service-provider)
    - [4.2.1 Appointing the Management Service Provider](#421-appointing-the-management-service-provider)
    - [4.2.2 Registering the Management Service Provider as a Connector Client](#422-registering-the-management-service-provider-as-a-connector-client)
    - [4.2.3 Configuring the Management Services in the Management Services’ Connector](#423-configuring-the-management-services-in-the-management-services-connector)
  - [4.3 Configuring the Registry Address](#43-configuring-the-registry-address)
    - [4.3.1 Notes on HA Setup](#431-notes-on-ha-setup)
    - [4.3.2 Changing the Registry Address](#432-changing-the-registry-address)
  - [4.4 Managing the TLS certificates](#44-managing-the-tls-certificates)
    - [4.4.1 Registration and Management Service TLS certificate](#441-registration-and-management-service-tls-certificate)
      - [4.4.1.1 Necessary activities after changing certificate](#4411-necessary-activities-after-changing-certificate)
  - [4.5 Setting Up the Issuer Service](#45-setting-up-the-issuer-service)
    - [4.5.1 The Issuer Service Tab](#451-the-issuer-service-tab)
    - [4.5.2 Setting the Issuer Host](#452-setting-the-issuer-host)
    - [4.5.3 Getting a Dataspace TLS Certificate](#453-getting-a-dataspace-tls-certificate)
    - [4.5.4 Initializing the Issuer Service](#454-initializing-the-issuer-service)
    - [4.5.5 Issuer Service Alerts](#455-issuer-service-alerts)
    - [4.5.6 Configuring the Issuer Service Host via the REST API](#456-configuring-the-issuer-service-host-via-the-rest-api)
    - [4.5.7 Trusted Issuers](#457-trusted-issuers)
  - [4.6 Issuer Service Issuance Settings and Statuslist Capacity](#46-issuer-service-issuance-settings-and-statuslist-capacity)
    - [4.6.1 Issuance Settings](#461-issuance-settings)
    - [4.6.2 Statuslist Capacity](#462-statuslist-capacity)
  - [4.7 System Parameters](#47-system-parameters)
- [5. Configuration Management](#5-configuration-management)
  - [5.1 Viewing the Configuration Settings](#51-viewing-the-configuration-settings)
  - [5.2 Downloading the Configuration Anchor](#52-downloading-the-configuration-anchor)
  - [5.3 Re-Creating the Configuration Anchor](#53-re-creating-the-configuration-anchor)
  - [5.4 Changing the Configuration Signing Keys](#54-changing-the-configuration-signing-keys)
    - [5.4.1 Generating a Configuration Signing Key](#541-generating-a-configuration-signing-key)
    - [5.4.2 Activating a Configuration Signing Key](#542-activating-a-configuration-signing-key)
    - [5.4.3 Deleting a Configuration Signing Key](#543-deleting-a-configuration-signing-key)
  - [5.5 Managing the Contents of a Configuration Part](#55-managing-the-contents-of-a-configuration-part)
  - [5.6 Uploading a Trusted Anchor](#56-uploading-a-trusted-anchor)
  - [5.7 Viewing the Contents of a Trusted Anchor](#57-viewing-the-contents-of-a-trusted-anchor)
  - [5.8 Deleting a Trusted Anchor](#58-deleting-a-trusted-anchor)
  - [5.9 Publishing global configuration over HTTPS](#59-publishing-global-configuration-over-https)
  - [5.10 Enabled SOAP message protocol versions](#510-enabled-soap-message-protocol-versions)
  - [5.11 Ending X-Road 7 Support](#511-ending-x-road-7-support)
    - [5.11.1 Legacy Global Configuration Cut-off](#5111-legacy-global-configuration-cut-off)
    - [5.11.2 Instance-Wide Refusal of Legacy Calls](#5112-instance-wide-refusal-of-legacy-calls)
    - [5.11.3 Finding Connectors Without Published Values](#5113-finding-connectors-without-published-values)
- [6. The Management Requests System](#6-the-management-requests-system)
  - [6.1 Registration Requests](#61-registration-requests)
    - [6.1.1 State Model for Registration Requests](#611-state-model-for-registration-requests)
  - [6.2 Deletion Requests](#62-deletion-requests)
  - [6.3 Address Change Request](#63-address-change-request)
  - [6.4 Temporarily Disabling Client Requests](#64-temporarily-disabling-client-requests)
  - [6.5 Client Subsystem Rename Request](#65-client-subsystem-rename-request)
  - [6.6 Maintenance Mode Requests](#66-maintenance-mode-requests)
  - [6.7 Viewing the Management Request Details](#67-viewing-the-management-request-details)
- [7. Managing the Participants](#7-managing-the-participants)
  - [7.1 Adding a Participant](#71-adding-a-participant)
  - [7.2 Viewing the Participant Details](#72-viewing-the-participant-details)
    - [7.2.1 Viewing and Correcting the Participant DID](#721-viewing-and-correcting-the-participant-did)
  - [7.3 Adding a Subsystem to a Participant](#73-adding-a-subsystem-to-a-participant)
  - [7.4 Registering a Participant's Connector](#74-registering-a-participants-connector)
  - [7.5 Registering a Client to a Connector](#75-registering-a-client-to-a-connector)
  - [7.6 Removing a Client from a Connector](#76-removing-a-client-from-a-connector)
  - [7.7 Changing the Owner of a Connector](#77-changing-the-owner-of-a-connector)
  - [7.8 Renaming a Subsystem](#78-renaming-a-subsystem)
  - [7.9 Deleting a Subsystem](#79-deleting-a-subsystem)
  - [7.10 Deleting a Participant](#710-deleting-a-participant)
- [8. Managing the Connectors](#8-managing-the-connectors)
  - [8.1 Viewing the Connector Details](#81-viewing-the-connector-details)
  - [8.2 Changing the Connector Address](#82-changing-the-connector-address)
  - [8.3 Registering a Connector's Authentication Certificate](#83-registering-a-connectors-authentication-certificate)
  - [8.4 Deleting a Connector's Authentication Certificate](#84-deleting-a-connectors-authentication-certificate)
  - [8.5 Deleting a Connector](#85-deleting-a-connector)
- [9. Managing the Global Groups](#9-managing-the-global-groups)
  - [9.1 Adding a Global Group](#91-adding-a-global-group)
  - [9.2 Viewing the Global Group Details](#92-viewing-the-global-group-details)
  - [9.3 Changing the Description of a Global Group](#93-changing-the-description-of-a-global-group)
  - [9.4 Changing the Members of a Global Group](#94-changing-the-members-of-a-global-group)
  - [9.5 Deleting a Global Group](#95-deleting-a-global-group)
- [10. Managing the Approved Certification Services](#10-managing-the-approved-certification-services)
  - [10.1 Adding an Approved Certification Service](#101-adding-an-approved-certification-service)
  - [10.2 Changing an Approved Certification Service](#102-changing-an-approved-certification-service)
  - [10.3 Deleting an Approved Certification Service](#103-deleting-an-approved-certification-service)
  - [10.4 Managing the Approved Dataspace TLS Certification Authorities](#104-managing-the-approved-dataspace-tls-certification-authorities)
    - [10.4.1 Adding a Dataspace TLS Certification Authority](#1041-adding-a-dataspace-tls-certification-authority)
    - [10.4.2 Changing the Dataspace TLS CA Settings](#1042-changing-the-dataspace-tls-ca-settings)
    - [10.4.3 Managing Intermediate CAs](#1043-managing-intermediate-cas)
    - [10.4.4 Deleting a Dataspace TLS Certification Authority](#1044-deleting-a-dataspace-tls-certification-authority)
- [11. Managing the Approved Timestamping Services](#11-managing-the-approved-timestamping-services)
  - [11.1 Adding an Approved Timestamping Service](#111-adding-an-approved-timestamping-service)
  - [11.2 Changing an Approved Timestamping Service](#112-changing-an-approved-timestamping-service)
  - [11.3 Deleting an Approved Timestamping Service](#113-deleting-an-approved-timestamping-service)
- [12. Configuration Backup and Restore](#12-configuration-backup-and-restore)
  - [12.1 Backing Up the System Configuration](#121-backing-up-the-system-configuration)
  - [12.2 Restoring the System Configuration in the User Interface](#122-restoring-the-system-configuration-in-the-user-interface)
  - [12.3 Restoring the Configuration from the Command Line](#123-restoring-the-configuration-from-the-command-line)
  - [12.4 Downloading, Uploading and Deleting Configuration Backup Files](#124-downloading-uploading-and-deleting-configuration-backup-files)
  - [12.5 Automatic Backups](#125-automatic-backups)
  - [12.6 Backup Encryption Configuration](#126-backup-encryption-configuration)
  - [12.7 Verifying Backup Archive Consistency](#127-verifying-backup-archive-consistency)
- [13. Audit Log](#13-audit-log)
  - [13.1 Changing the Configuration of the Audit Log](#131-changing-the-configuration-of-the-audit-log)
  - [13.2 Archiving the Audit Log](#132-archiving-the-audit-log)
- [14. Monitoring](#14-monitoring)
- [15. Additional configuration options](#15-additional-configuration-options)
  - [15.1 Verify next update](#151-verify-next-update)
  - [15.2 OCSP fetch interval](#152-ocsp-fetch-interval)
- [16. Logs and System Services](#16-logs-and-system-services)
- [17 Management REST API](#17-management-rest-api)
  - [17.1 API key management operations](#171-api-key-management-operations)
    - [17.1.1 Creating new API keys](#1711-creating-new-api-keys)
    - [17.1.2 Listing API keys](#1712-listing-api-keys)
    - [17.1.3 Updating API keys](#1713-updating-api-keys)
    - [17.1.4 Revoking API keys](#1714-revoking-api-keys)
  - [17.2 Executing REST calls](#172-executing-rest-calls)
  - [17.3 Correlation ID HTTP header](#173-correlation-id-http-header)
  - [17.4 Data Integrity errors](#174-data-integrity-errors)
  - [17.5 Warning responses](#175-warning-responses)
- [18 Migrating to Remote Database Host](#18-migrating-to-remote-database-host)
- [19 Additional Security Hardening](#19-additional-security-hardening)
- [20 Passing additional parameters to psql](#20-passing-additional-parameters-to-psql)
- [21 Migrating to EC Based Configuration Signing Keys](#21-migrating-to-ec-based-configuration-signing-keys)
  - [21.1 Steps to Enable EC Based Signing Keys](#211-Steps-to-enable-EC-based-signing-keys)
  - [21.2 Backwards Compatibility](#212-Backwards-compatibility)
<!-- tocstop -->

# License

This document is licensed under the Creative Commons Attribution-ShareAlike 3.0 Unported License. To view a copy of this license, visit http://creativecommons.org/licenses/by-sa/3.0/.

## 1. Introduction

### 1.1 Target Audience

The intended audience of this User Guide are Registry administrators who are responsible for everyday management of the Registry.

Instructions for the installation and initial configuration of the Registry can be found in the Registry Installation Guide [CSI](#13-references). Instructions for installing the Registry in a cluster for achieving high availability can be found in the Registry High Availability Installation Guide [IG-CSHA](#13-references).

### 1.2 Terms and abbreviations

See X-Road terms and abbreviations documentation \[[TA-TERMS](#Ref_TERMS)\].

### 1.3 References

1. [CSI] X-Road 8. Central Server Installation Guide. Document ID: [IG-CS](ig-cs_x-road_8_central_server_installation_guide.md)
2. [IG-CSHA] X-Road: Central Server High Availability Installation Guide. Document ID: [IG-CSHA](ig-csha_x-road_6_ha_installation_guide.md)
3. [JSON] Introducing JSON, [http://json.org/](http://json.org/)
4. [SPEC-AL] X-Road: Audit log events. Document ID: SPEC-AL
5. [SSI] X-Road 8. Security Server Installation Guide. Document ID: [IG-SS](ig-ss_x-road_v8_security_server_installation_guide.md)
6. [IG-CS] X-Road 8. Central Server Installation Guide. Document ID: [IG-CS](ig-cs_x-road_8_central_server_installation_guide.md)
7. [UC-GCONF] X-Road: Use Case Model for Global Configuration Distribution. Document ID: [UC-GCONF](../UseCases/uc-gconf_x-road_use_case_model_for_global_configuration_distribution_1.4_Y-883-8.md)
8. [RFC-OCSP] Online Certificate Status Protocol – OCSP, [https://tools.ietf.org/html/rfc6960](https://tools.ietf.org/html/rfc6960)
9. <a id="Ref_TERMS" class="anchor"></a>\[TA-TERMS\] X-Road Terms and Abbreviations. Document ID: [TA-TERMS](../terms_x-road_docs.md).
10. <a id="Ref_UG-SYSPAR" class="anchor"></a>\[UG-SYSPAR\] X-Road: System Parameters User Guide. Document ID: [UG-SYSPAR](../Manuals/ug-syspar_x-road_v6_system_parameters.md).
11. <a id="Ref_REST_UI-API" class="anchor"></a>\[REST_UI-API\] X-Road Registry Admin API OpenAPI Specification: <https://github.com/nordic-institute/X-Road/blob/develop/src/central-server/openapi-model/src/main/resources/openapi-definition.yaml>.
12. [UG-SS] X-Road: Connector User Guide. Document ID: [UG-SS](ug-ss_x-road_6_security_server_user_guide.md)

## 2. User and Role Management

### 2.1 User Roles

The Registry supports the following user roles:

- <a id="xroad-registration-officer" class="anchor"></a>**Registration Officer** (`xroad-registration-officer`) is responsible for handling the information about Participants.
- <a id="xroad-system-administrator" class="anchor"></a>**System Administrator** (`xroad-system-administrator`) is responsible for the installation, configuration, and maintenance of the Registry.
- <a id="xroad-security-officer" class="anchor"></a>**Security Officer** (`xroad-security-officer`) is responsible for the application of the security policy and security requirements.

One user can have multiple roles, and multiple users can fulfill the same role. Each role has a corresponding system group, created upon the installation of the system. The system user names are used for logging in to the user interface of the Registry.

The document indicates in sections similar to the following example, which user role is required for performing a particular action in the user interface. For example

`Access rights: System Administrator`

Caution: If the logged-in user does not have a permission to carry out a task, the button that initiates the action is hidden (and neither is it possible to run the task using its corresponding keyboard combinations or mouse actions). Only the permitted information and actions are visible and available to the user.

### 2.2 Managing the Users

During the installation, a super user equipped with all the roles is created. You can create additional users that have restricted rights. User management is carried out in root user's permissions using the command line.

To add a new user, issue the command:

`adduser username`

To grant permissions to the user you created, add it to the corresponding system groups, for example:

`adduser username xroad-registration-officer`<br>
`adduser username xroad-system-administrator`<br>
`adduser username xroad-security-officer`

To remove a user’s permission, remove the user from the corresponding system group, for example:

`deluser username xroad-registration-officer`

To remove a user, enter:

`deluser username`

### 2.3 LDAP user authentication

X-Road leverages PAM (Pluggable Authentication Modules) for user authentication, which facilitates LDAP integration.

A detailed setup guide for PAM and LDAP itself can be found under Connector user guide [2.3 LDAP user authentication](ug-ss_x-road_6_security_server_user_guide.md#23-ldap-user-authentication).
Skip its role mapping step: the Registry does not read role mappings from `local.ini`.

The Registry maps an LDAP group to an X-Road role with the database property
`xroad.admin-service.complementary-user-role-mappings.<role>`, one property per role. It is not shown in the
user interface. The value is a comma-separated list of LDAP group names. Set it with `db_property.sh`, installed
at `/usr/share/xroad/scripts/db_property.sh`:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set --yes -- xroad.admin-service.complementary-user-role-mappings.<role> <groups>
```

The admin service (`xroad-registry-core`) reads the property once, when it starts, so restart it for the change to
take effect:

```bash
sudo systemctl restart xroad-registry-core
```

### 2.4 Managing API Keys

API keys are used to authenticate API calls to the Registry's management REST API. API keys are associated with roles that define the permissions granted to the API key. If an API key is lost, it can be revoked.

In addition to the user roles, an API key can be added to the Management Services role. The Management Services role is used for registration and management services to authenticate and successfully communicate with the management REST API. Registration and management services are automatically configured with valid API keys during installation.

Access rights: System Administrator

To create API key, follow these steps.

1. In the Navigation tabs, select Settings --> API Keys, click Create API key.
2. In the window that opens, check the roles for the key and click Create Key.
3. Copy and save the API key in a secure place. _The API key is visible only at the time of key generation. It will not be presented again and cannot be retrieved later_.
4. Click Finish.

To edit API key related roles, follow these steps.

1. In the Navigation tabs, select Settings --> API Keys.
2. Select a API key and click Edit.
3. In the window that opens, check selected roles checkbox and click Save.

To revoke API key from roles, follow these steps.

1. In the Navigation tabs, select Settings --> API Keys.
2. Select a API key and click Revoke key.
3. Confirm the revoking by clicking Yes.

## 3. Standalone and High-Availability Systems

The Registry can be installed and configured in several ways:
- A standalone server with local database
- A standalone server with remote database
- A cluster of Registries (nodes) using a remote database. The system continues to function if one or more of the Registry nodes are experiencing problems or are down for maintenance. If the database is highly available (e.g using hot-standby with automatic fail-over or multi-master replication), the system can also recover from database problems with minimal downtime.

When the system is configured with the most basic option standalone server with local database, there is no high-availability support. If either the web server or the database server break, the system goes down.

In the case of an HA setup, the Registries share configuration via an optionally highly-available database. While most of the system settings described in this document apply to the whole cluster, some have a meaning that is local to each node. In addition, all the configuration signing keys are local to each node and must be generated separately. This distinction will be stated explicitly throughout this document, where necessary.

In an HA setup, if the system is configured using different nodes in parallel, the effect will be similar to several people updating the configuration of a standalone server at the same time.

### 3.1 Detecting the Type of Deployment in the User Interface

In order to detect the type of deployment and the name of the node in the cluster in the case of HA setup, the logged-in user should check the Dataspace Identifier displayed in the left upper corner of the user interface. In the case of an HA setup, the name of the node is displayed in the right upper corner of the user interface.

### 3.2 Checking the Status of the Nodes of the Cluster

Access rights: Registration Office, System Administrator, Security Officer

In order to check the status of the nodes in an HA setup, execute the following command on the Registry node's command line:

```bash
curl --header "Authorization: X-Road-ApiKey token=<api key>" -k https://localhost:4000/api/v1/system/high-availability-cluster/status`
```

**Note:** This endpoint requires authentication which can be provided with a valid API KEY (with at least one of the aforementioned roles) in the `Authorization` header of the request. See [Managing API Keys](#24-managing-api-keys) for instructions regarding setting up an API KEY.

### 3.3 API key considerations in High-Availability setup

API keys are cached in memory, which is typically not a problem in non-clustered Registry configuration.
However, in case of High-Availability setup, the caches of different nodes can become out of sync.

For instance, revoking an API key from `node 1` may not be recognized by `node 2`, which can still grant access to REST API endpoints with the revoked API key. To address this issue, there are a few potential solutions:

- **Option A:** Consider decreasing [time-to-live](ug-syspar_x-road_v6_system_parameters.md#413-center-parameters-admin-service) value for API key cache from the default of **60 seconds** to a more lenient value. Doing so will reduce the risk of stale values being returned, thus improving security.
- **Option B:** Direct all REST API operations to the same Registry node.
- **Option C:** Always restart REST API modules when API key operations are executed.
- **Option D:** Disable Api key cache. (See [admin-service parameters](ug-syspar_x-road_v6_system_parameters.md#413-center-parameters-admin-service) for more details). This option will degrade API throughput and should only be used when other options do not work.

## 4. System Settings

### 4.1 Managing the Participant Classes

Access rights: Security Officer

To add a Participant Class, follow these steps.

1. In the Navigation tabs, select Settings --> System Settings.
2. Locate the Participant Classes section and click Add.
3. In the window that opens, enter the Participant Class code and description. Click Save.

To edit the description of a Participant Class, follow these steps.

1. In the Navigation tabs, select Settings --> System Settings.
2. Locate the Participant Classes section, select a Participant Class and click Edit.
3. In the window that opens, enter the Participant Class description and click Save.

To delete a Participant Class, follow these steps.

1. In the Navigation tabs, select Settings --> System Settings.
2. Locate the Participant Classes section, select a Participant Class and click Delete.
3. Confirm the deletion by clicking Yes.

Only the Participant Classes that are used by none of the Participants can be deleted.

### 4.2 Configuring the Management Service Provider

The Registry provides management services to the Connectors that are part of the (local) X-Road infrastructure (see Chapter 6).

A subsystem of a Participant acting as a service provider for the management services must be appointed in the Registry (see 4.2.1), registered as a client of the management services’ Connector (see 4.2.2) and configured to provide the services in the management services’ Connector (see 4.2.3).

The management services’ Connector must be installed and registered in the Registry before the management service provider can be registered as a client of the Connector and the management services can be configured (see [SSI](#13-references)).

#### 4.2.1 Appointing the Management Service Provider

Access rights: Security Officer

To appoint the management service provider in the Registry, follow these steps.

1. In the Navigation tabs, select Settings --> System Settings.
2. Locate the Management Services section and click Edit on the Service Provider Identifier field.
3. In the window that opens, find the subsystem of a Participant to be appointed as the management service provider and check the subsystem checkbox and then click Select.

#### 4.2.2 Registering the Management Service Provider as a Connector Client

The management service provider can be registered as a Connector client as described in this section only if the management service provider is not registered as a client of any Connectors. In case the management service provider is already a client of a Connector then the Edit button is not shown next to the identifier of the Management Services' Connector.

To register the appointed management service provider as a Connector client to the management services’ Connector, follow these steps.

1. In the Navigation tabs, select Settings --> System Settings.
2. Locate the Management Services section and click Edit button next to the identifier of the Management Services' Connector.
3. In the window that opens, find the Connector that will be used as the management services’ Connector and check checkbox.
4. Click Select button to submit the registration request.

On successful registration the identifier of the management services’ Connector is displayed and Edit button should hide.

#### 4.2.3 Configuring the Management Services in the Management Services’ Connector

Access rights: Connector’s Service Administrator

The data necessary for configuring the management services in the Connector can be found at the Registry Settings tab -> System Settings -> Management Services section.

To configure management services in the management services’ Connector, follow these steps.

1. In the Clients tab of the Connector, select the client who will provide the management services. On the details view click Services sub-tab.
2. Click Add WSDL, enter the management services WSDL address in the window that opens and click Add.
3. Expand the WSDL, by clicking the > icon, select a service by click Service Code.
4. In the window that opens, enter the management services address. If necessary, edit other service parameters. Check the Apply to All in WSDL checkbox and click Save. Ensure that the parameters of all the management services have changed.
5. Activate the management service’s WSDL by selecting the row of the WSDL and clicking Enable.
6. Navigate to the Service Clients tab.
7. Click Add subject and search for the global group `security-server-owners`. Select the group and click Next.
8. In the window that opens, check management services checkboxes (addressChange, authCertDeletion, clientDeletion, clientDisable, clientEnable, clientReg, clientRename, maintenanceModeDisable, maintenanceModeEnable, memberDidReg, ownerChange) and click Add Selected to add the `security-server-owners` group’s access rights list. The service memberDidReg registers the Decentralised Identifiers (DIDs) of the Participants of a Connector in the Registry, so that other servers can call the Participants over the Dataspace Protocol (DSP).

### 4.3 Configuring the Registry Address

Access rights: Security Officer

In the System Settings view (Settings tab --> System Settings), the Registry's public DNS name or its external IP address is displayed. This address is used by the Connectors to access the services provided by the Registry (configuration download, management services).

**ATTENTION!** When the Registry address is changed,

- the management services address in the management services’ Connector needs to be reconfigured,
- the internal configuration anchor need to be redistributed to the Connector administrators and
- the external configuration anchor needs to be redistributed to the federation partners.

The services provided by the Registry must be available from both the new and old address, until all servers using the services have uploaded the configuration anchor containing the new address.

#### 4.3.1 Notes on HA Setup

In an HA setup, the address of the Registry is local to the node that is being configured.

In an HA setup, internal and external configuration anchors contain information about each Registry that is part of the cluster. If the address of one of the servers is changed, configuration anchors will be re-generated automatically on all the nodes.

#### 4.3.2 Changing the Registry Address

To change the Registry address, follow these steps.

1. In the Navigation tabs, select Settings --> System Settings.
2. Locate the System Parameters section and click Edit.
3. Enter the Registry’s address and click Save. When the address is changed, the system:
  - changes the management services WSDL address,
  - changes the management services address,
  - changes the configuration source addresses,
  - generates new configuration anchors for the internal and external configuration sources.
4. After the Registry address is changed, act as follows.
  - Download the internal configuration source anchor and distribute the anchor along with the anchor’s hash value to the Connector administrators of the local X-Road infrastructure.
    > **NOTE**: Starting from version 7.5.0 new Registry address is automatically distributed to Connectors within the global configuration. Distribution will take place within two global configuration refresh cycles. However, the new Registry address is not updated to the configuration anchor stored on the Connector. If the Connector's local copy of the global configuration expires, the Connector returns using the Registry address from the configuration anchor. Therefore, if the Connector's local copy of the global configuration is expired, importing a new version of the configuration anchor is required if the current Registry address doesn't match with the address in the original configuration anchor.
  - In case of federated X-Road systems, download the external configuration source anchor and distribute the anchor along with the anchor’s hash value to the federation partners.
    > **NOTE**: Starting from version 7.5.0 new Registry address is automatically distributed to the federation partners within the global configuration. Distribution will take place within two global configuration refresh cycles. However, the new Registry address is not updated to the configuration anchor stored on the Connector. If the Connector's local copy of the global configuration expires, the Connector returns using the Registry address from the configuration anchor. Therefore, if the Connector's local copy of the global configuration is expired, importing a new version of the configuration anchor is required if the current Registry address doesn't match with the address in the original configuration anchor.
  - Reconfigure the management services addresses in the management service Connector.

### 4.4 Managing the TLS certificates

Access rights: Security Officer

#### 4.4.1 Registration and Management Service TLS certificate

Registration and Management Service TLS certificate is used to secure the communication between:
- the management Connector and the Participant management web service;
- a Connector and the registration web service.

To see Registration and Management Service TLS certificate info, follow these steps.

1. In the Navigation tabs, select Settings --> TLS Certificates.
2. Locate the Management Service TLS key section and click certificate hash.

To download Management Service TLS certificate, follow these steps.

1. In the Navigation tabs, select Settings --> TLS Certificates.
2. Locate the Management Service TLS key section.
3. Click button Download certificate and save the prompted file.

To re-create Management Service key and certificate, follow these steps.

1. In the Navigation tabs, select Settings --> TLS Certificates.
2. Locate the Management Service TLS key section and click button Re-create key.
3. Confirm the re-creating by clicking Yes.
4. Complete the activities defined in section [4.4.1.1 Necessary activities after changing certificate](#4411-necessary-activities-after-changing-certificate)

The new certificate gets the names that are stored in the configuration database. The user interface service `xroad-registry-core` reads these names once, when it starts. If you changed the names after `xroad-registry-core` started, restart `xroad-registry-core` before you click Re-create key. Otherwise the new certificate gets the old names. See [IG-CS](ig-cs_x-road_8_central_server_installation_guide.md#262-provisioning-tls-certificates-for-management-services-and-user-interface) section 2.6.2 for how to change the names.

To generate Management Service certificate signing request, follow these steps.

1. In the Navigation tabs, select Settings --> TLS Certificates.
2. Locate the Management Service TLS key section and click button Generate CSR.
3. Read the information and enter Distinguished name and click button Generate CSR.
4. Save prompted file into a safe place.
5. Apply for a TLS/SSL certificate from a trusted Certification Authority (CA) using the CSR file.

To upload Management Service certificate, follow these steps.

1. In the Navigation tabs, select Settings --> TLS Certificates.
2. Locate the Management Service TLS key section and click button Upload certificate.
3. Find the proper certificate file and click Open, to finish certificate uploading click button Upload.
4. Complete the activities defined in section [4.4.1.1 Necessary activities after changing certificate](#4411-necessary-activities-after-changing-certificate)

##### 4.4.1.1 Necessary activities after changing certificate

When the key and certificate are rotated, and mTLS is enabled between the management Connector and the management services, the new certificate must be updated to the management Connector. To add new certificate follow Connector User Guide [UG-SS](#13-references) instruction in section "Managing Information System TLS Certificates".

**ATTENTION!**
- The changed TLS certificate is added in the global configuration `private-params.xml` part. The global configuration generation interval on the Registry and the global configuration fetching interval on the Connector depend on the system parameters. The system parameters are specified in the [UG-SYSPAR](#13-references) section "Center parameters: [admin-service]" and "Configuration Client parameters: [configuration-client]". With the default values (60 seconds each), a new Registration and Management service TLS certificate is usable for the authentication certificate registration request on the Connector side after up to ~2 min.
- The running management services keep serving the old certificate until they are restarted. Restart `xroad-registry-management-service`, then `xroad-registry-registration-service`, in this order. See [IG-CS](ig-cs_x-road_8_central_server_installation_guide.md#262-provisioning-tls-certificates-for-management-services-and-user-interface) section 2.6.2.

### 4.5 Setting Up the Issuer Service

Access rights: Security Officer

The Issuer Service gives Connectors their membership credentials. Before it can do that, it must be set up in order: set the issuer host, get a Dataspace TLS certificate for that host, then initialize the service. Every membership credential names the Issuer Service by its host, so the host becomes part of the Issuer Service's permanent identity once that identity is bound.

Only the Security Officer role can view the Issuer Service tab, edit the host or initialize the service; a user without that role does not see the tab. Adding, editing or deleting the Dataspace TLS CA in the Trust Services tab needs the System Administrator role.

#### 4.5.1 The Issuer Service Tab

In the Navigation tabs, select Settings --> Issuer Service. The tab lists the set-up state as four rows, each green when its condition holds and red otherwise:

- **Issuer host** — green once a host is set, red as "Not set" otherwise. An Edit button opens a dialog to set it, shown while the host is still editable.
- **Dataspace TLS certificate** — green once a certificate for the host is present, unexpired and valid; red as "Not ready" otherwise. A View certificate button goes to the Dataspace TLS certificate page, where the certificate is requested by CSR or ACME.
- **Issuer Service** — green as "Can sign" when the Issuer Service on this node can currently sign; red with the cause otherwise: no active issuer key is configured, the issuer key's secret could not be read, the issuer DID has not yet been published, the bound DID does not match this node's active signing key, the Issuer Service could not be reached, or it did not answer in time; red as "Removed" once the bound issuer identity has been removed from the trusted issuers list (see [4.5.7 Trusted Issuers](#457-trusted-issuers)).
- **Issuer identity** — the DID (decentralised identifier) that initializing will bind, or, once bound, the bound DID. Green once bound. Before that, the row is red: it shows the DID to be bound once a host is set, and "Not yet bound" while no host is set.

#### 4.5.2 Setting the Issuer Host

Click Edit next to the Issuer host row. The dialog explains the host's two constraints: a cluster needs the cluster DNS name; on a single server, use a dedicated DNS name instead of the node's own host name, because the host cannot change once the issuer identity is bound, and a dedicated name keeps a later move to a cluster possible. Enter the host and click Save.

Only a valid DNS name is accepted: not an IP address, not `localhost` or a name ending in `.localhost`, and not a name ending in a dot. The host is stored in lower case. If the host is rejected, the dialog shows the error returned by the API, and nothing is stored. The Issuer host row stays editable until the issuer identity is bound; after that, it is read-only.

**Recommendation:** use a separate cluster DNS name for the Issuer Service host, not the host name of a Registry node, even on a single node. The host cannot change after binding. If you use the node's own host name and add a node later, the existing node needs a new address, and every Connector needs a new configuration anchor. With more than one node, the host must be the cluster DNS name, never a node's own host name.

#### 4.5.3 Getting a Dataspace TLS Certificate

Once the host is set, click View certificate on the Dataspace TLS certificate row to open the Dataspace TLS certificate page, and request a certificate there by CSR or ACME for that host (wildcards included). The certificate's issuing CA must be an approved Dataspace TLS Certification Authority (see [10.4 Managing the Approved Dataspace TLS Certification Authorities](#104-managing-the-approved-dataspace-tls-certification-authorities)). The Dataspace TLS certificate row turns green once a matching, unexpired certificate is in place.

#### 4.5.4 Initializing the Issuer Service

Once the Issuer host and Dataspace TLS certificate rows are both green, no issuer identity is bound and no initialization is running, the Initialize button is enabled. Clicking it shows the DID to be bound and warns that the host and the DID cannot change afterwards; clicking Initialize in the dialog starts the one-time initialization.

The tab shows "Initialization in progress" and keeps refreshing until the run ends. If a run stopped before the identity was bound, for example after a restart, clicking Initialize again resumes it. Once the identity is bound, the button stays disabled, whether or not the Issuer Service can currently sign.

#### 4.5.5 Issuer Service Alerts

Five alerts about the Issuer Service can appear on every page until they are resolved:

- **"Issuer Service not initialized"** — shown while no issuer identity is bound. Its action, "Set up", opens the tab. Set the host, get a certificate, and initialize, as above.
- **"Issuer Service identity removed"** — shown once every bound issuer has been removed (see [4.5.7 Trusted Issuers](#457-trusted-issuers)). Dataspace Protocol (DSP) traffic has stopped, because no Connector has a trusted issuer left. This alert has no action.
- **"Issuer Service signing key missing"** — shown while an identity is bound but the issuer's signing key has no secret in the secret store (OpenBao). The Issuer Service cannot sign until the secret is restored. Its action, "View status", opens the tab.
- **"Failed to check the Issuer Service signing key"** — shown when the Registry cannot read whether the issuer's signing key has a secret. Its action, "View status", opens the tab.
- **"Failed to check the Issuer Service set-up status"** — shown when the Registry cannot read the Issuer Service's set-up state. This alert has no action.

Only users who can see the Issuer Service tab get the "Set up" and "View status" actions. The alerts also appear on the Issuer Service tab, but without these actions.

#### 4.5.6 Configuring the Issuer Service Host via the REST API

The tab calls the same management REST API described here. The calls need an API key with the Security Officer role; see [Managing API Keys](#24-managing-api-keys).

To read the current host, binding and initialization status, call:

```bash
curl --header "Authorization: X-Road-ApiKey token=<api key>" "https://localhost:4000/api/v1/issuer-service" -k
{
    "host": "issuer.example.org",
    "bound": false,
    "host_set": true,
    "certificate_ready": true,
    "run_in_progress": false,
    "did_to_bind": "did:web:issuer.example.org%3A6183:issuer",
    "can_sign": false,
    "can_sign_cause": "NO_ACTIVE_KEY",
    "status": "READY_TO_INITIALIZE"
}
```

`host_set`, `certificate_ready` and `run_in_progress` are the host and certificate state and whether an initialization run is in progress. `did_to_bind` is the identifier the Issuer Service would bind on initialization; it is present once the host is set. `bound_did` is the identifier the Issuer Service bound; it is present once `bound` is `true`. `status` summarizes these into one value:

- `NOT_CONFIGURED` — the host is not set yet.
- `WAITING_FOR_CERTIFICATE` — the host is set, but the Dataspace TLS certificate is not yet present, valid and unexpired.
- `READY_TO_INITIALIZE` — the host and certificate are ready; initialization has not started.
- `INITIALIZING` — an initialization run is in progress.
- `READY` — the issuer identity is bound and the Issuer Service can sign for it.
- `FAILED` — the Issuer Service cannot sign for the bound (or to-be-bound) identity.
- `REMOVED` — the bound issuer identity has been removed from the trusted issuers list (see [4.5.7 Trusted Issuers](#457-trusted-issuers)).

`can_sign` and `can_sign_cause` show whether the Issuer Service can currently sign for the identity; `can_sign_cause` is present only when `can_sign` is `false`. Before initialization, `can_sign` is normally `false` with `NO_ACTIVE_KEY`, because the signing key does not exist yet. This does not block initialization.

To set the host, call:

```bash
curl -X PUT --header "Authorization: X-Road-ApiKey token=<api key>" --header "Content-Type: application/json" --data '{"host": "issuer.example.org"}' "https://localhost:4000/api/v1/issuer-service/host" -k
```

The accepted values and the host recommendation are the same as in [4.5.2 Setting the Issuer Host](#452-setting-the-issuer-host).

Once the host is set and its Dataspace TLS certificate is ready, start the one-time initialization:

```bash
curl -X POST --header "Authorization: X-Road-ApiKey token=<api key>" "https://localhost:4000/api/v1/issuer-service/initialize" -k
```

The call answers at once, without waiting for the run to finish:

- `202` — accepted; the run continues in the background.
- `409` — refused, with the first failing cause: the issuer is already initialized, the bound issuer was removed (see [4.5.7 Trusted Issuers](#457-trusted-issuers)), the host is not set, the Dataspace TLS certificate is missing, expired or not valid for the issuer host, or an initialization run is already in progress.

**ATTENTION!** Once the identity is bound, a valid new host, even the same one again, is refused, and the response names the bound host.

#### 4.5.7 Trusted Issuers

Below the set-up rows, the Issuer Service tab shows a Trusted issuers card. It lists every issuer that global configuration (globalconf) names as trusted, with its DID (decentralised identifier) and when it was added, in the DID and Created columns. A Connector accepts a dataspace membership credential only if its issuer's DID is on this list. Only the Security Officer role sees the card and its Remove action; a user without that role sees neither.

To remove a trusted issuer, click Remove on its row. A "Remove trusted issuer?" dialog opens. It warns that Connectors refuse new access with the issuer's credentials within a few minutes (up to four refresh intervals of about 60 seconds each by default). Access already authorized before the Connector refuses new access can continue until its agreement token expires (60 seconds by default, set on the providing Connector). If the issuer is the last one left on the list, the dialog gives a stronger warning instead: removing it stops all Dataspace Protocol (DSP) traffic, because no Connector would then have any trusted issuer left.

Clicking Yes takes the issuer off the list at once. Connectors refuse new access with the issuer's credentials within a few minutes. Access already authorized before the Connector refuses new access can continue until its agreement token expires (60 seconds by default, set on the providing Connector).

**ATTENTION!** Removal cannot be undone, except by restoring an earlier configuration backup (see below). Once an issuer is removed:
- its host stays locked, the same as for a bound issuer that was never removed;
- a later set-up (initialize) call is refused, with a cause that says the issuer was removed;
- the Issuer Service row on this tab (see [4.5.1 The Issuer Service Tab](#451-the-issuer-service-tab)) shows "Removed" instead of "Can sign" or a cause.

Restoring a configuration backup taken before the removal (see [12. Configuration Backup and Restore](#12-configuration-backup-and-restore)) brings the issuer back as trusted: the restored database row carries no removal, so the next global configuration lists the issuer again. If the issuer must still be removed, repeat the removal after such a restore.

Once every bound issuer has been removed, the "Issuer Service identity removed" alert (see [4.5.5 Issuer Service Alerts](#455-issuer-service-alerts)) appears on every page until a configuration backup taken before the removal is restored (see [12. Configuration Backup and Restore](#12-configuration-backup-and-restore)).

### 4.6 Issuer Service Issuance Settings and Statuslist Capacity

#### 4.6.1 Issuance Settings

The Issuer Service issues credentials in batches. In each state-machine iteration it takes a time-limited lease on a whole batch of issuance requests, not one lease per delivery. If a node stalls for longer than the lease, another node can take the requests over, and a credential can be delivered twice. A full batch must therefore finish shorter than the lease: the batch size multiplied by the delivery call timeout must be smaller than the lease duration.

The shipped configuration sets these values explicitly, so that a software upgrade cannot change them unnoticed:

| Setting                                                   | Value  | Meaning                                                              |
|-----------------------------------------------------------|--------|----------------------------------------------------------------------|
| `edc.issuer.issuance.state-machine.lease-duration-millis` | 300000 | How long a node holds the lease on an issuance request, in ms        |
| `edc.issuer.issuance.state-machine.batch-size`            | 10     | How many issuance requests a node processes in one batch             |
| `edc.issuer.issuance.send.call-timeout.ms`                | 15000  | Time limit for one delivery call to a Connector, in ms         |
| `edc.issuer.issuance.send.connect-timeout.ms`             | 5000   | Time limit for opening the connection of a delivery call, in ms      |

The default values need no change. To override a value, set the same key in `/etc/xroad/conf.d/local-ds-issuer-service.yaml` and restart the `xroad-ds-issuer-service` service. The override file is local to the node. On a clustered Registry, set the override on every node and restart the service on each of them. Keep the batch size multiplied by the call timeout smaller than the lease duration.

#### 4.6.2 Statuslist Capacity

Every credential holds one slot in a statuslist, which records whether the credential is revoked. A statuslist has at least 131072 slots. Each renewal of a credential takes a new slot. Credentials are valid for a fixed 30 days. By default, the Connector renews a credential 7 days before it expires, so with this default a participant uses about 15.87 slots per year.

The number of participants N counts each Participant once for every Connector that hosts it, plus each Connector. A Participant has a separate dataspace identity on every Connector that hosts it. The number of statuslists needed after Y years is:

`lists after Y years = ceil(N × 15.87 × Y / 131072)`

For example, 5000 participants after 5 years need ceil(5000 × 15.87 × 5 / 131072) = 4 statuslists.

When a statuslist is full, the Issuer Service adds a new one automatically and issues later credentials from it. The size of a statuslist is set by `edc.issuer.statuslist.bitstring.size`. Its minimum and default is 131072. X-Road does not set it, so no action is needed.

### 4.7 System Parameters

Access rights: System Administrator

In the Navigation tabs, select Settings --> System Parameters. The Configurable System Properties card lists the Registry's configurable database properties, grouped into expandable panels, the common scope first and the others by name. Use Search configurable properties to filter the list by property name. Click Collapse All to close every open panel.

Each panel is a table with the columns Property Name, Current Value, Source, Default Value and Description. Source shows where the current value comes from: Default, Country profile \<country\>, or Database.

To change a property, follow these steps.
1. In the Navigation tabs, select Settings --> System Parameters.
2. Open the panel that holds the property, or find it with Search configurable properties.
3. In the property's row, click Edit.
4. In the Edit Property Value window, enter the new value (up to 4096 characters) and click Save. Save is enabled once the value changes and is not empty. The screen confirms with "Property updated successfully".

A row whose property needs a service restart to take effect shows a warning icon with "Restart required for changes to take effect." once its value has changed. A banner then lists which services to restart: "The following services need to be restarted for the changes to take effect: \<services\>." or, when every service needs it, "All X-Road services need to be restarted for the changes to take effect."

The Configurable System Properties screen and `db_property.sh` (see [5.11.1 Legacy Global Configuration Cut-off](#5111-legacy-global-configuration-cut-off)) write the same database properties, but the screen lists only the properties exposed to it. A property that is not exposed to the screen can be viewed and changed only with `db_property.sh`.

## 5. Configuration Management

### 5.1 Viewing the Configuration Settings

Access rights: Security Officer, System Administrator

The Global Configuration view consists of three sub-tabs.
- The Internal Configuration view. The internal configuration is distributed by the Registry to the Connectors of the local X-Road infrastructure. The information needed to download and verify the internal configuration is included in the internal configuration anchor, which must be distributed to the Connector administrators and uploaded to the Connectors. Along with the internal configuration anchor, the anchor file hash value must be distributed. The hash value is used by the Connector administrators to verify the integrity of the anchor file.
- The External Configuration view. The external configuration is distributed by the Registry to the federation partners (either to the Connectors directly or through a Registry Proxy). The information needed to download and verify the external configuration is included in the external configuration anchor, which must be distributed to the federation partner’s Registry (or Registry Proxy) administrators and uploaded to the Registry (or Registry Proxy). Along with the external configuration anchor, the anchor file hash value must be distributed. The hash value is used by the federation partners to verify the integrity of the anchor file.
- The Trusted Anchors view. A trusted anchor is the configuration anchor of the configuration source(s) distributing the external configuration of a federation partner. Upon loading the trusted anchor into the Registry, the anchor is included into the internal configuration, allowing the Connectors to download the external configuration of a federation partner as well as the internal configuration of the local X-Road infrastructure.

### 5.2 Downloading the Configuration Anchor

Access rights: Security Officer

To download a configuration anchor, follow these steps.

1. In the Navigation tabs, select Global Configuration and select either the Internal Configuration or External Configuration sub-tab, as appropriate.
2. In the Anchor section, click Download and save the prompted file.

### 5.3 Re-Creating the Configuration Anchor

Access rights: Security Officer

Normally, the configuration anchors are generated (and in an HA setup, distributed to every node) automatically by the system upon changes in the data included in the anchor (one or more Registry addresses, signing keys). The re-creation of an anchor is necessary mostly for recovering from error situations.

To re-create an anchor, follow these steps.

1. In the Navigation tabs, select Global Configuration and select either the Internal Configuration or External Configuration sub-tab, as appropriate.
2. In the Anchor section, click Re-create.

### 5.4 Changing the Configuration Signing Keys

Access rights: Security Officer

Key change can be either
- regular change – the key is changed periodically (for example, annually) to minimize the risk of exposure;
- emergency change – the key and all its back-ups have been destroyed or the key has been exposed.

As the key change must be carried out efficiently without disrupting the operation of X-Road, the procedure is completed in two stages, wherein the old key and the new key can exist in parallel.

Note that in an HA setup, each node has its own set of configuration signing keys. The old and new key can exist in parallel on each node. Regular key change should cover all the nodes in a cluster and the new configuration anchor should be distributed after the keys have been changed on each node.

The steps of key change are as follows:

- First, a new key is generated (on each node in HA setups) and the configuration anchor containing the public key part(s) of the key(s) is distributed to X-Road participants. Until all participants have received the public key(s), the old (i.e. current) key(s) is/are used for signing configuration.
- Then, after all participants have received & applied the new public key(s), the old key(s) is/are removed and the new key(s) is/are used to sign configuration.

To perform a regular key change, follow these steps.

1. Generate, but do not activate a new configuration signing key (see 5.4.1) (in an HA setup, for each node). The system uses the old (active) key(s) to sign the configuration. Upon the generation of a new key, the system generates a new anchor for the corresponding configuration sources.
2. If there are pre 7.4.0 Connectors within the ecosystem (including federations) then download the anchor (see 5.2) containing the public key part(s) of the new signing key(s) and distribute the anchor along with the anchor file hash value either to these Connectors' administrators (in case of internal configuration anchor) or to the federation partners (in case of external configuration anchor).
   > **NOTE**: Starting from version 7.4.0 new configuration signing keys are automatically distributed to Connectors within the global configuration. Distribution will take place within two global configuration refresh cycles. However, the new sign keys are not updated to the configuration anchor stored on the Connector. If the Connector's local copy of the global configuration expires, the Connector returns using sign keys from the configuration anchor. Therefore, if the Connector's local copy of the global configuration is expired, importing a new version of the configuration anchor is required if the current sign keys don't match with the sign keys in the original configuration anchor.
3. Activate the new signing key(s) (see 5.4.2).
The new signing key(s) should only be activated after all the affected Connectors have received & applied the new public key (either through automatic configuration signing key rotation or uploading the distributed anchor manually). The Registries use the active key to sign configuration. If a server administrator has not applied the new public key before the key is activated, the verification of the downloaded configuration in the Connectors will fail and the services exchange with the X-Road participants described in the configuration will be discontinued.
4. Delete the old signing key (in an HA setup, delete the old keys on all the nodes) (see 5.4.3). Upon the deletion of a key, the system generates a new configuration anchor.
5. Download the generated anchor (it does not contain the public key part(s) of the old signing key(s)) and distribute the anchor along with the anchor file hash value either to the Connector administrators (in case of internal configuration anchor) or to the federation partners (in case of external configuration anchor).

To perform an emergency key change, the new key must be activated and the old key deleted immediately after the generation of the new key (in the steps described above, step 2 is skipped). The configuration anchor distributed to the Connector administrators (in case of internal configuration anchor) or to the federation partners (in case of external configuration anchor) must only contain the public key part of the new signing key.

#### 5.4.1 Generating a Configuration Signing Key

Access rights: Security Officer

To generate a configuration signing key, follow these steps.

1. In the Navigation tabs, select Global Configuration and select either the Internal Configuration or External Configuration sub-tab, as appropriate.
2. In the Signing Keys section, expand the token's information by clicking the caret next to the token name and then click Add key.
3. In a window that opens, insert signing key friendly name, and click Add.
4. Add key button is only active when the token has been logged in to.

The system will automatically generate the corresponding configuration anchor containing the public key part of the generated key.
If the generated key is the only signing key for the configuration source, the key will automatically be set as active.

#### 5.4.2 Activating a Configuration Signing Key

Access rights: Security Officer

To activate a configuration signing key, follow these steps.

1. In the Navigation tabs, select Global Configuration and select either the Internal Configuration or External Configuration sub-tab, as appropriate.
2. In the Signing Keys section, expand the token's information by clicking the caret next to the token name and select an inactive key (only for an inactive key are the Activate and Delete buttons displayed) and click Activate.

#### 5.4.3 Deleting a Configuration Signing Key

Access rights: Security Officer

To delete a configuration signing key, follow these steps.

1. In the Navigation tabs, select Global Configuration and select either the Internal Configuration or External Configuration sub-tab, as appropriate.
2. In the Signing Keys section,expand the token's information by clicking the caret next to the token name and select an inactive key (only for an inactive key are the Activate and Delete buttons displayed) and click Delete.
3. Confirm the deletion by clicking Delete.

### 5.5 Managing the Contents of a Configuration Part

Access rights: Security Officer, System Administrator

The contents of a configuration part can be viewed by downloading the configuration part file. Also, configuration file can be uploaded.

To download or upload a configuration file, follow these steps.

1. In the Navigation tabs, select Global Configuration and select either the Internal Configuration or External Configuration sub-tab, as appropriate
2. In the Configuration Parts section, select a configuration part file and click Download or Upload

### 5.6 Uploading a Trusted Anchor

Access rights: Security Officer

To upload a trusted anchor, follow these steps.

1. In the Navigation tabs, select Global Configuration and select the Trusted Anchors sub-tab.
2. Click Upload button, find the external configuration anchor received from a federation partner and click Open.
3. Verify the integrity of the anchor file by comparing the displayed anchor file hash value with the hash value provided by the federation partner and confirm the anchor upload by clicking Confirm.

In case a previous anchor from the same federation partner has been uploaded to the system, the new anchor will replace the old one.

### 5.7 Viewing the Contents of a Trusted Anchor

Access rights: Security Officer, System Administrator

The contents of a trusted anchor can be viewed by downloading the anchor file.
To download an anchor file, follow these steps.

1. In the Navigation tabs, select Global Configuration and select the Trusted Anchors sub-tab.
2. In an anchor section, click Download.
3. Save or open the prompted file.

### 5.8 Deleting a Trusted Anchor

Access rights: Security Officer

To delete an anchor file, follow these steps.
1. In the Navigation tabs, select Global Configuration and select the Trusted Anchors sub-tab.
2. In the anchor section, click Delete.
3. Confirm the deletion by clicking Yes.

### 5.9 Publishing global configuration over HTTPS

Starting from version 7.4.0, the Registry supports publishing global configuration over HTTP and HTTPS. Instead, before version 7.4.0, only HTTP was supported.

Starting from version 7.4.0, a new private key and a self-signed TLS certificate are created automatically when installing a new Registry or upgrading an existing installation from an older version. After the installation or upgrade, the Registry Administrator must manually apply for a TLS certificate from a trusted Certification Authority (CA) and then configure the certificate. The CA must be trusted by the Connector's Java installation. More information about configuring the TLS certificate on the Registry is available in the Registry Installation Guide [CSI](#13-references).

Applying for a TLS certificate issued by a trusted CA is required, because the Connector does not trust the new automatically generated self-signed certificate by default. The Connector supports disabling certificate verification, but disabling it in production environments is not recommended. More information is available in the `[configuration-client]` section of the System Parameters User Guide [UG-SYSPAR](#13-references).

> **NOTE**: When upgrading from a version < 7.4.0 to a version 7.4.*, the configuration anchor must be re-generated and imported to all the Connectors to enable downloading global configuration over HTTPS.

> **NOTE**: Starting from version 7.5.0, it's not required to re-generate and import the configuration anchor to all the Connectors to enable downloading global configuration over HTTPS.

### 5.10 Enabled SOAP message protocol versions

The Registry publishes in global configuration version 7 the major versions of the SOAP message protocol that the Dataspace enables. By default only version 4 is enabled. The setting is independent of the refusal of legacy calls, and it does not apply to the REST message protocol.

The setting is the system parameter *soapProtocolVersions*. Its value is a comma-separated list of major versions, for example `4,5`. There is no user interface for it. To change it:

1. Insert or update the parameter in the *system_parameters* table of the Registry database, as described in the System Parameters User Guide [UG-SYSPAR](#13-references), section "Changing the System Parameter Values in the Registry Database". For example:

    ```sql
    INSERT INTO system_parameters (key, value, created_at, updated_at) VALUES ('soapProtocolVersions', '4,5', (now() at time zone 'utc'), (now() at time zone 'utc'));
    ```

2. Wait for the next global configuration generation. The new list is then published in global configuration version 7. Global configuration versions 2 to 6 never contain the setting.

If the value is blank or not a list of integers, the Registry uses the default value 4 and writes a warning to its log. To restore the default value, delete the parameter from the *system_parameters* table.

> **NOTE**: Connectors of X-Road 8.0 read the setting but accept only version 4 of the SOAP message protocol. Listing other versions does not make 8.0 Connectors accept them.

### 5.11 Ending X-Road 7 Support

X-Road 8 lets the administrator end X-Road 7 support in the instance with two independent settings: a cut-off of
the global configuration versions the Registry generates, and a refusal of legacy (unnegotiated) calls that
reaches every Connector of the instance. An instance can use either setting, or both.

#### 5.11.1 Legacy Global Configuration Cut-off

The Registry property *minimum-global-configuration-version* is the oldest global configuration version the
Registry still generates. It accepts values 1 to 7, default 2; an invalid value stops `xroad-registry-core` from
starting. Setting it to `7` ends X-Road 7 support:

- The Registry then generates only global configuration version 7, for both its own and its federated
  configuration.
- X-Road 7 Connectors of the instance refuse all traffic once their local copy of the global configuration
  expires.
- Federation with X-Road 7 instances ends.

The property is `xroad.admin-service.global-conf-generator.minimum-global-configuration-version`. It is not on
the Configurable System Properties screen (see [4.7 System Parameters](#47-system-parameters)); set it with
`db_property.sh`, installed at `/usr/share/xroad/scripts/db_property.sh`:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set --yes -- xroad.admin-service.global-conf-generator.minimum-global-configuration-version 7
```

The admin service (`xroad-registry-core`) reads the property once, when it starts, so restart it for the change to take
effect:

```bash
sudo systemctl restart xroad-registry-core
```

In a cluster, the nodes share the Registry database. Without `--node`, `db_property.sh` sets the value once
for every node. A node-specific value, set with `--node`, overrides the shared value on that node, and nothing in
X-Road 8 checks that the nodes agree. To check that no node has its own value, run
`db_property.sh get xroad.admin-service.global-conf-generator.minimum-global-configuration-version --node <node name>`
for each node; exit status 1 means the node uses the shared value. Each node reads the property at its own startup,
so restart `xroad-registry-core` on every node.

> **NOTE**: This cut-off has no guard and no warning. Once the restarted admin service picks up the new value,
> the Registry no longer generates the older global configuration versions. X-Road 7 Connectors of this instance
> keep working until their copy of the global configuration expires. Connectors of federated X-Road 7 instances
> can exchange messages with this instance only until their copy of this instance's global configuration expires.

#### 5.11.2 Instance-Wide Refusal of Legacy Calls

While the refusal is off, an X-Road 8 Connector accepts a request without a negotiated Dataspace Protocol (DSP)
agreement from any caller, subject to its access rights, not only from one that has not yet published its
values, so that X-Road 7 Connectors and not-yet-migrated X-Road 8 Connectors keep working during migration. The
system parameter *legacyProtocolDisabled* closes this gap for the whole instance. Once it is `true`:

- As a service provider, every Connector of the instance refuses a request that carries no valid DSP agreement
  token, including a token it cannot verify. Metaservice and monitoring requests are exempt and need no token.
- As a service consumer, a Connector does not make an unnegotiated call to a service provider in this
  instance. Only metaservice calls are exempt. The setting of the provider's instance decides: a call to a provider
  in another instance follows that instance's setting.
- A refused call fails with an error: the consumer gets `client.legacy_call_refused`; a refusing provider
  returns `server.serverproxy.agreement_token_rejected`.

This setting only adds to the per-Connector setting `xroad.proxy.legacy-protocol-disabled` (default `false`; when
`true`, that one Connector refuses calls without a negotiated agreement, both as provider and as consumer; set
in the Connector UI under Settings → System Parameters, or with `db_property.sh`); it never lifts it. A legacy
call is refused if either setting applies to it, and turning the instance-wide refusal back off does not lift a
Connector's own refusal.

The parameter has no user interface in X-Road 8.0.0; set it the same way as the related parameter
*soapProtocolVersions* in section [5.10](#510-enabled-soap-message-protocol-versions).

> **NOTE**: X-Road 8.0.0 shows no warning before the refusal takes effect. Run the query in section
> [5.11.3](#5113-finding-connectors-without-published-values) first to find the Connectors it would cut
> off; the query does not cover federated consumers (see the caveat there).

Insert the parameter in the *system_parameters* table of the Registry database:

```sql
INSERT INTO system_parameters (key, value, created_at, updated_at) VALUES ('legacyProtocolDisabled', 'true', (now() at time zone 'utc'), (now() at time zone 'utc'));
```

Insert it only once. If the parameter already exists, change its value instead; a second row with the same key
makes the Registry read one of the rows in no fixed order:

```sql
UPDATE system_parameters SET value = 'true', updated_at = (now() at time zone 'utc') WHERE key = 'legacyProtocolDisabled';
```

Each Connector enforces the refusal itself, and the Registry reads the parameter again on every global
configuration generation cycle; no service restart is needed. The setting reaches every Connector of the
instance within one global configuration refresh after the next generation cycle. To turn the instance-wide
refusal off again, update the parameter to `false`, or delete it from the *system_parameters* table to restore
the default.

See "Legacy calls", under "Enable memberDidReg on the management Security Server" in the
[Central Server Upgrade Guide](ig-cs_x-road_v8_central_server_upgrade_guide.md#enable-memberdidreg-on-the-management-security-server),
for keeping legacy calls allowed during an upgrade window.

#### 5.11.3 Finding Connectors Without Published Values

A Connector publishes its SYSTEM Decentralized Identifier (DID) and its Dataspace Protocol (DSP) base URL, and
one DID for each of its Participants, to the Registry (see "SYSTEM values" in the
[Central Server Upgrade Guide](ig-cs_x-road_v8_central_server_upgrade_guide.md#enable-memberdidreg-on-the-management-security-server)).
A Connector that has not yet published these values is cut off as soon as the instance-wide refusal of legacy
calls is turned on. Before turning it on, run this query against the Registry database to list the affected
Connectors:

```sql
WITH served_members AS (
    SELECT ss.id AS security_server_id, ss.owner_id AS member_id
    FROM security_servers ss
    UNION
    SELECT sc.security_server_id, coalesce(c.xroad_member_id, c.id)
    FROM server_clients sc
    JOIN security_server_clients c ON c.id = sc.security_server_client_id
),
servers_with_member_without_did AS (
    SELECT sm.security_server_id
    FROM served_members sm
    JOIN security_server_clients m ON m.id = sm.member_id AND m.type = 'XRoadMember'
    LEFT JOIN member_dids md ON md.security_server_id = sm.security_server_id AND md.member_id = sm.member_id
    WHERE md.id IS NULL
)
SELECT mc.code                                                         AS owner_member_class,
       owner.member_code                                               AS owner_member_code,
       ss.server_code,
       ss.system_did IS NULL                                           AS missing_system_did,
       ss.dsp_base_url IS NULL                                         AS missing_dsp_base_url,
       ss.id IN (SELECT security_server_id FROM servers_with_member_without_did) AS member_without_did
FROM security_servers ss
JOIN security_server_clients owner ON owner.id = ss.owner_id
JOIN member_classes mc ON mc.id = owner.member_class_id
WHERE ss.system_did IS NULL
   OR ss.dsp_base_url IS NULL
   OR ss.id IN (SELECT security_server_id FROM servers_with_member_without_did)
ORDER BY mc.code, owner.member_code, ss.server_code;
```

Each listed row names a Connector by its owner's Participant Class and code and its own server code, for example
`COM`, `222`, `server1` for a Connector owned by `DEV/COM/222`, and shows which value is missing. The Participants of a Connector are its owner and the Participants of its
clients; `member_without_did` is true when any of them has no published DID for that server. A server
with `missing_system_did` and `missing_dsp_base_url` both true is X-Road 7, or X-Road 8 before its first
publication. A registration that is no longer in use (a dead Connector) also shows up here; the query does not
tell the two apart, so confirm with the Participant or the Connector list before relying on the result.

The query reads only this Registry's own tables. It does not cover a federated consumer that calls without a
negotiated agreement, X-Road 7 ones included: an empty result does not mean every such consumer is accounted
for, and the instance-wide refusal cuts them off too.

## 6. The Management Requests System
### 6.1 Registration Requests

As the registration of associations in the Dataspace Governance Authority is security-critical, the following measures are applied to increase security by default:

- The registration request must be submitted to the Registry through the Connector. Manual approval is still required by default.
- The association must be approved by the Dataspace Governance Authority.

There are three types of registration requests:

- authentication certificate registration request (see Sections 7.4 and 8.3);
- Connector client registration request (see Section 7.5);
- Connector owner change request (see Section 7.7)

It is possible to streamline the registration process of authentication certificates and Connector clients by enabling automatic approval.

- authentication certificate registration requests
  - When automatic approval is enabled, it is enough to submit an authentication certificate registration request to the Registry through the Connector, and the request will be automatically approved immediately.
  - Automatic approval is applied to existing Participants only.
  - By default, automatic approval of authentication certificate registration requests is disabled. It can be enabled by setting the `auto-approve-auth-cert-reg-requests` property value to `true` on the Registry.
- Connector client registration requests
  - When automatic approval is enabled, it is enough to submit a Connector client registration request to the Registry through the Connector, and the request will be automatically approved immediately.
  - Automatic approval is applied to existing Participants only. In addition, automatic approval is applied only if the client registration request has been signed by the Participant owning the subsystem to be registered as a Connector client.
  - By default, automatic approval of Connector client registration requests is disabled. It can be enabled by setting the `auto-approve-client-reg-requests` property value to `true` on the Registry.
- Connector owner change requests
  - When automatic approval is enabled, it is enough to submit a Connector owner change request to the Registry through the Connector, and the request will be automatically approved immediately.
  - Automatic approval is applied to existing Participants only.
  - By default, automatic approval of Connector owner change requests is disabled. It can be enabled by setting the `auto-approve-owner-change-requests` property value to `true` on the Registry.

#### 6.1.1 State Model for Registration Requests

A registration request can be in one of the following states. See Figure 1 for the state diagram.

![State diagram for registration requests](img/ug-cs_state_diagram_for_registration_requests.svg)

Figure 1. State diagram for registration requests

Pending – a registration request has been submitted from a Connector. From this state, the request can move to the following states.
- “Approved”, if the registration request is approved in the Registry (see 7.4, 7.5 and 8.3). The association between the objects of the registration request has been created.
- “Rejected”, if the registration request is declined in the Registry (see 7.4, 7.5 and 8.3).
- “Revoked”.
  - Registration request received from a Connector are automatically revoked by deletion requests sent from the Connector for the same object that was submitted for registration with the registration request.

If automatic approval of authentication certificate registration requests, Connector client registration requests and/or Connector owner change requests is enabled, the request is approved automatically. Therefore, the request moves directly to Approved state.

### 6.2 Deletion Requests

Deleted requests is submitted through a Connector or formalized in the Registry.

Deletion requests are
- authentication certificate deletion request (see Section 8.4);
- Connector client deletion request (see Section 7.6).

### 6.3 Address Change Request

Address change request is submitted through a Connector to change its address. The request does not require any additional approvals on the Registry.

The request changes only the address and carries no published values. The DIDs and the DSP base URL of the Connector contain the host of the address, so the Connector re-identifies after the address changed (see [UG-SS](ug-ss_x-road_6_security_server_user_guide.md#274-re-identification)), and the Registry replaces the stale stored values with the new values (see section [2.6](../Protocols/pr-mserv_x-road_protocol_for_management_services.md#26-addresschange---connector-address-change) of the management services protocol). Until then, the stale values stay stored: for the SYSTEM DID and the DSP base URL see Section [8.2](#82-changing-the-connector-address), for a Participant DID see Section [7.2.1](#721-viewing-and-correcting-the-participant-did).

### 6.4 Temporarily Disabling Client Requests

Connector can disable client subsystem temporarily by issuing "Disable client" request. Disabled client can be enabled again to with "Enable client" request.
These requests do not require any additional approvals on the Registry.

### 6.5 Client Subsystem Rename Request

A Connector sends a client rename request when its Registration Officer renames one of its registered client subsystems (see [UG-SS](ug-ss_x-road_6_security_server_user_guide.md#48-renaming-client-subsystem)). The request does not require any additional approvals on the Registry: the Registry stores the new subsystem name when it receives the request. A subsystem that is not registered yet sends no rename request: its latest name goes to the Registry in its client registration request.

The Registry refuses a client rename request in these cases:
- the request renames something other than a subsystem;
- the new subsystem name is not valid;
- the subsystem is not a client of the Connector that sent the request.

### 6.6 Maintenance Mode Requests

A Connector sends a maintenance mode enable or disable request when its administrator turns maintenance mode on or off for the Connector (see [UG-SS](ug-ss_x-road_6_security_server_user_guide.md#106-enabledisable-maintenance-mode-for-the-connector)). These requests do not require any additional approvals on the Registry.

The Registry refuses a maintenance mode request in these cases:
- an enable request from a Connector that has the management services provider as a client;
- an enable request from a Connector that is already in maintenance mode;
- a disable request from a Connector that is not in maintenance mode.

### 6.7 Viewing the Management Request Details

Access rights: Registration Officer

To open the detail view, follow these steps.
1. In the Management Requests tab.
2. Select from the table a request and click Id field.
3. Uncheck "Show only pending requests" checkbox, if you want to see all requests.

The view shows sections 1 and 2 for every request, and at most one of sections 3, 4 and 5, depending on the type of the request.

1. Information about the request.
  - Request ID – the identifier of the request;
  - Received – the date and time of saving the request in the Registry;
  - Source – the source of the request. The request can be either submitted through a Connector (SECURITY_SERVER) or automatically generated in the Registry (CENTER);
  - Status (only for registration requests) – the state of the request, see Figure 1;
  - Comments – the source event for the automatic generation of the request. For example, when a Connector is deleted from the Registry, deletion requests are automatically generated for all the clients and authentication certificates registered for this Connector. In the "Comments" field of the generated requests, a comment with the server identifier is added in such case. This field is left empty for requests that are not automatically generated by the Registry.
2. Information about the Connector associated with the request.
  - Owner Name – the name of the Connector owner (Participant);
  - Owner Class – the Participant Class of the Connector owner;
  - Owner Code – the Participant Code of the Connector owner;
  - Connector Code – the code of the Connector;
  - Address – the address of the Connector. The field is filled only for authentication certificate registration and Connector address change requests.
3. Information about the request object – that is, the client or the authentication certificate being registered or deleted.

  For the authentication certificate:
  - CA – the name of the certification authority that issued the certificate;
  - Serial Number – the serial number of the certificate;
  - Subject – all attributes of the certificate's Subject field;
  - Expires – the expiration date of the certificate;

  For the Connector client:

  - Name – the name of the Participant managing the subsystem;
  - Class – the Participant Class of the Participant managing the subsystem;
  - Code – the Participant Code of the Participant managing the subsystem;
  - Subsystem – the code of the subsystem.

4. Information about the SYSTEM DID of the Connector. The "SYSTEM Values Submitted for Registration" section appears only for a "Register system DID" request.
  - SYSTEM DID – the SYSTEM DID that the Connector submitted;
  - DSP base URL – the DSP base URL that the Connector submitted.

5. Information about the Participant DIDs. The "Participant DIDs Submitted for Registration" section appears only for a "Register Participant DIDs" request. It is shown below the other sections and uses the full width of the view. The table has one row for each Participant DID that the Connector submitted, in the order of the request. You can sort the rows by Result. The columns are:
  - Participant Name – the name of the Participant. The cell is empty when the Participant is not registered in the Registry;
  - Participant Identifier – the identifier of the Participant, for example DEV:COM:222;
  - DID – the DID that the Connector submitted for the Participant;
  - Result – the result of the registration of the DID: "Stored", "Final conflict", "Fixable conflict" or "Not resolved". The cell is empty when the Registry has no result for the row;
  - Reason – the reason for the result, shown when the result has a reason. If the Registry knows the reason code, the cell shows a readable text and, below it in smaller text, the reason code. If the Registry does not know the reason code, the cell shows only the code.

  The "Stored" result means that the Registry stored the DID. The other three results mean that the Registry did not store the DID. The reason tells why.

## 7. Managing the Participants
### 7.1 Adding a Participant

Access rights: Registration Officer

To add a new Participant, follow these steps.
1. In the Participants tab, click Add Participant.
2. In the window that opens, enter the Participant's information and click Add. The new Participant appears in the list of Participants.

### 7.2 Viewing the Participant Details

Access rights: Registration Officer

To open the detail view, follow these steps.
1. In the Participants tab.
2. Select from the table a Participant and click Participants name.

The view consists of five sections and a tab Subsystems.
1. "Participant name"
2. "Participant Class"
3. "Participant Code"
4. "Owned Connectors" – displays the codes of the Connectors owned by this Participant and the Participant's DID on each Connector (see [7.2.1](#721-viewing-and-correcting-the-participant-did)).
5. "Global Groups" – displays information about the group membership of the Participant or its subsystems.
6. "Subsystems" tab – displays a list of Participant's subsystems. If a subsystem is not a client of any Connectors, then subsystem status is UNREGISTERED.

#### 7.2.1 Viewing and Correcting the Participant DID

Access rights: Registration Officer

The "Owned Connectors" and "Used Connectors" lists have a "Participant DID" column. The column shows the DID that the global configuration announces for the Participant on that Connector. Other Connectors use this DID to reach the Participant. If the Participant has no DID on the Connector, the column shows "-".

If the host of the DID does not match the address of the Connector, for example after the address of the Connector was changed, a warning is shown below the DID. The warning means that other Connectors still use the old DID to reach the Participant.

To correct the DID of the Participant on a Connector, follow these steps.
1. In the "Owned Connectors" or "Used Connectors" list, click Edit next to the DID. The button is disabled where the Participant has no DID.
2. In the window that opens, change the DID.
3. Optionally, click Check DID. The Registry asks the Issuer Service to resolve the DID, that is, to fetch the DID document from the host that the DID names. The window shows one of these results:
   - the DID resolves;
   - the DID does not resolve, with the reason: the DID is malformed, no DID document was found, the DID document belongs to another DID, or the DID document could not be fetched;
   - the DID could not be checked because the Issuer Service is unreachable;
   - the DID is refused, with the reason from the table below.

   The result of the check does not prevent saving the DID.
4. Click Save. The Registry replaces the stored DID, and the next global configuration contains the new DID. The "Owned Connectors" and "Used Connectors" lists are reloaded.
5. Inform the Connector operator about the change, for example by email. The Registry shows a reminder after saving. The Connector keeps its own values until the operator re-identifies it.

If the new DID is the same as the stored DID, saving changes nothing. This works only while the DID is valid for the address of the Connector. If the stored DID is stale, or the address cannot be read as a host, the Registry refuses it like any other DID.

The Registry refuses a DID that does not meet the rules below. The window stays open, shows the message of the reason, and the stored DID does not change.

| Reason | Message shown |
|--------|---------------|
| The DID is not a did:web DID of version v1 | The DID must be a did:web DID of version v1 |
| The DID is too long | The DID is too long |
| The host of the DID or the address of the Connector contains non-ASCII characters | The host of the DID and the Connector address must be ASCII |
| The DID cannot be decoded | The DID cannot be decoded |
| The DID is not in its canonical form | The DID is not in its canonical form |
| The host of the DID does not match the address of the Connector | The host of the DID must match the Connector address |
| The DID is the DID of another Participant | The DID belongs to another Participant |
| The Connector does not serve the Participant | The Connector does not serve this Participant |
| The address of the Connector cannot be read as a host | The Connector address cannot be read as a host |
| Another Connector already uses the DID, including when another administrator saved it at the same time | The DID is already used by another Connector |
| The Participant has no stored DID on the Connector, so there is nothing to replace | The Connector has no stored DID to replace |

The Registry writes the events "Edit member DID" and "Check member DID" to the audit log (see [Chapter 13](#13-audit-log) and [SPEC-AL](#13-references)).

### 7.3 Adding a Subsystem to a Participant

Access rights: Registration Officer

To add a subsystem to a Participant, follow these steps.
1. In the Participants tab, select the Participant to whom you wish to add a subsystem and click Participants name.
2. In the view that opens, locate the Subsystems tab and click Add new subsystem to database.
3. Enter the subsystem code, name (optional) and click Add.

### 7.4 Registering a Participant's Connector

Access rights: Registration Officer

The actions required to register a Participant's Connector depend on whether automatic approval of authentication certificate registration requests is enabled or disabled (_default_).

When automatic approval of authentication certificate registration requests is enabled, the following action must be taken:
- An authentication certificate registration request must be sent from the Connector to the Registry by the Connector administrator.

Automatic approval of authentication certificate registration requests is disabled by default. In that case, to register a Participant's Connector, the following actions must be taken.
- An authentication certificate registration request must be sent from the Connector to the Registry by the Connector administrator;
- The requests must be approved or declined by the Registry administrator.

To approve a request, it can be done either through in the Management request view list or in the Management request details view.

On the approval of the request
- the request moves to the "Approved" state;
- the registered Connector appears both in the "Owned Connectors" section of its owner’s detail view and in the list of Connectors (in the Connectors tab);
- the Connector's owner is added to the global `security-server-owners` group.

Declining a request can be done either in the Management request view list or in the Management request details view.
On the decline of the request
- the request moves to the "Rejected" state.

**Note:** The Connector administrator is not automatically notified about the rejection of the request. Therefore, they must be notified about the rejection through an external channel, e.g., email. Otherwise, the request remains pending in the "Registration in progress" state on the Connector.

### 7.5 Registering a Client to a Connector

Access rights: Registration Officer

The actions required to register a subsystem of a Participant as a Connector client depend on whether automatic approval of Connector client registration requests is enabled or disabled (_default_).

When automatic approval of Connector client registration requests is enabled, the following action must be taken:
- A Connector client registration request must be sent from the Connector to the Registry by the Connector administrator.

Automatic approval of Connector client registration requests is disabled by default. In that case, to register a subsystem of a Participant as a Connector client, the following actions must be taken.
- A Connector client registration request must be sent from the Connector to the Registry by the Connector administrator;
- The requests must be approved or declined by the Registry administrator.

To approve a request, it can be done either through in the Management request view list or in the Management request details view.

On the approval of the request, follow these steps.
- The request moves to the "Approved" state.
- The client's information is displayed in the "Clients" section of the detailed view of the Connector to which the client was registered.

To decline a request, it can be done either through in the Management request view list or in the Management request details view.
On the decline of the request
- the request moves to the "Rejected" state.

**Note:** The Connector administrator is not automatically notified about the rejection of the request. Therefore, they must be notified about the rejection through an external channel, e.g., email. Otherwise, the request remains pending in the "Registration in progress" state on the Connector.

### 7.6 Removing a Client from a Connector

Access rights: Registration Officer

The association between a Participant and a Connector is deleted by the corresponding Connector's client deletion request. The request can be submitted through the Connector or in the Registry.

The association between the Connector's owner and the Connector cannot be deleted.

Removing a client from the Connector clients can be carried out through a Participant's detail view.

To submit a Connector client deletion request through a Participant's detail view, follow these steps.
1. In the Participants tab, select the Participant whose subsystem is to be removed from a Connector and click Participants name.
2. In the window that opens, select Subsystems tab and select the client subsystem, and click Unregister.
3. Review the information displayed on the client deletion request and click Yes to submit the request.

### 7.7 Changing the Owner of a Connector

Access rights: Registration Officer

The actions required to change a Connector's owner depend on whether automatic approval of Connector owner change requests is enabled or disabled (_default_).

When automatic approval of Connector owner change requests is enabled, the following action must be taken:
- A Connector owner change request must be sent from the Connector to the Registry by the Connector administrator.

Automatic approval of Connector owner change requests is disabled by default. In that case, to change the owner of a Connector, the following action must be taken.
- A Connector owner change request must be sent from the Connector to the Registry by the Connector administrator.
- The requests must be approved or declined by the Registry administrator.

To approve/decline a request, it can be done either through in the Management request view list or in the Management request details view.

### 7.8 Renaming a Subsystem

Access rights: Registration Officer

In the Registry, the Participant's subsystem can be renamed if needed.

To rename a Participant's subsystem, follow these steps.
1. In the Participants tab, select the Participant whose subsystem you wish to rename and click Participant's name.
2. In the window that opens, select Subsystems tab and select the client subsystem, and click Rename button next to its name, in case subsystem doesn't have name, click Add subsystem name.


### 7.9 Deleting a Subsystem

Access rights: Registration Officer

In the Registry, the Participant's subsystem can be deleted only if the subsystem is not associated with any Connectors, that is, not registered as a client of any Connectors.

To delete a Participant's subsystem, follow these steps.
1. In the Participants tab, select the Participant whose subsystem you wish to delete and click Participants name.
2. In the window that opens, select Subsystems tab and select the client subsystem, and click Delete. Note: The "Delete" button is displayed only if the subsystem is not a client of any Connectors.

### 7.10 Deleting a Participant

Access rights: Registration Officer

When a Participant is deleted, information about all Connectors in its ownership will be deleted as well.

To delete a Participant, follow these steps.
1. In the Participants tab, select a Participant that you wish to delete, and click Participants name.
2. In the view that opens, click Delete Participant "\<Participant name\>". In the confirmation window that opens, enter Participant Code and click Delete.

## 8. Managing the Connectors
### 8.1 Viewing the Connector Details

Access rights: Registration Officer

To open the detail view, follow these steps.
1. In the Connectors tab, choose a Connector from the table.
2. Click the Connector code.

The view contains three sections.
- "Details" – information about the server and its owner.
- "Clients" – information about clients registered for this Connector.
Hint: Click a client's Participant name to open the client's detail view.
- "Authentication Certificates" – information about the Connector's registered authentication certificates.
Hint: Click a certificate's certification authority to open the certificate's detail view.

### 8.2 Changing the Connector Address

Access rights: Registration Officer

By default, the Connector's address is provided in the registration request of the authentication certificate sent from the Connector. The address must be changed if it was not set when the request was submitted or if it is no longer valid.

There are several reasons why setting the Connector’s address matters.
- The services that are relayed through a Connector become available once the Connector’s address is set.
- By registering the addresses of Connectors, the service clients are certain to receive a response to their queries in a reasonable time, even if the relaying Connector is overloaded with service requests (e.g., the requests from addresses belonging to registered Connectors are served before requests coming from unknown addresses).

The request can be submitted through the Connector or changed in the Registry.

To change the Connector address from the Registry, follow these steps.
1. In the Connectors tab, select the Connector whose address you wish to change and click the Connector Code.
2. In the view that opens, locate the "Address" section and click Edit adjacent to the "Address" field.
3. In the "Edit Connector address" window that opens, enter the Connector's address in the "Connector address" field.
4. If the window has a "Published values" group, edit the SYSTEM DID and the DSP base URL when needed (see below).
5. Click Save.

The Registry stores two published values for a Connector: the SYSTEM DID and the DSP base URL. The Connector sends them to the Registry, and the global configuration announces them to other servers. The "Details" section of the Connector shows them in the "SYSTEM DID" and "DSP base URL" rows. The rows are shown only when the Registry has stored both values.

The "Published values" group in the window has the fields "SYSTEM DID" and "DSP base URL". The window edits the address, the SYSTEM DID and the DSP base URL together, in one save. It only edits values that are already stored. It never adds them. If the Registry has no stored published values for the Connector, the window shows only the address. A Connector sends its published values itself (see Section [6.3](#63-address-change-request)).

To check the SYSTEM DID before saving, click Check DID. The Registry asks the Issuer Service to resolve the DID, that is, to fetch the DID document from the host that the DID names. The window shows one of these results:
- the SYSTEM DID resolves;
- the SYSTEM DID does not resolve, with the reason: the DID is malformed, no DID document was found, the DID document belongs to another DID, or the DID document could not be fetched;
- the SYSTEM DID could not be checked because the Issuer Service is unreachable;
- the SYSTEM DID is refused, with the reason, for example "The host of the DID must match the Connector address" when only the address was changed.

Check DID only shows a result. The result does not prevent saving. If the Registry refuses a value when you save, the window stays open and shows the error, and nothing is changed.

A published value is stale when its host is not the address of the Connector, for example after the address was changed. The Registry keeps stale values until they are replaced. Other servers use the stale values to reach the Connector. When the SYSTEM DID or the DSP base URL is stale, the "Details" section and the window show a warning. The warning asks you to edit the values, or to ask the Connector operator to re-identify the server. When you change the address and leave the published values as they are, the window warns that the SYSTEM DID and the DSP base URL may still use the old host. Change them too, or leave them for the Connector operator to re-identify the server.

If the Registry has a stored SYSTEM DID and DSP base URL for the Connector, after a save that changed the address or the published values, the Registry asks you to inform the Connector operator about the change through an external channel, for example by email. The Registry does not send the new values to the Connector. The Connector keeps its own values. When the address changed, the operator re-identifies the Connector (see [UG-SS](ug-ss_x-road_6_security_server_user_guide.md#274-re-identification)). When only the SYSTEM DID or the DSP base URL changed and the host is the same, re-identification does not apply, and the Connector shows a mismatch (see [UG-SS](ug-ss_x-road_6_security_server_user_guide.md#272-host-status-and-mismatch-signals)).

To correct the DID of a Participant on the Connector, see Section [7.2.1](#721-viewing-and-correcting-the-participant-did).

The Registry writes the events "Edit security server" and "Check security server SYSTEM DID" to the audit log (see [Chapter 13](#13-audit-log) and [SPEC-AL](#13-references)).

### 8.3 Registering a Connector's Authentication Certificate

Access rights: Registration Officer

The actions required to register a Connector's authentication certificate depend on whether automatic approval of authentication certificate registration requests is enabled or disabled (_default_).

When automatic approval of authentication certificate registration requests is enabled, the following action must be taken:
- An authentication certificate registration request must be sent from the Connector to the Registry by the Connector administrator.

Automatic approval of authentication certificate registration requests is disabled by default. In that case, to register a Connector's authentication certificate, the following actions must be taken.
- An authentication certificate registration request must be sent from the Connector to the Registry by the Connector administrator;
- The requests must be approved or declined by the Registry administrator.

To approve/decline a request, it can be done either through in the Management request view list or in the Management request details view.

Upon approving the request
- the request moves to the "Approved" state;
- the registered authentication certificate appears in the Connector's detail view, in the "Authentication Certificates" section.

To decline the request
- the request moves to the "Rejected" state;

### 8.4 Deleting a Connector's Authentication Certificate

Access rights: Registration Officer

The authentication certificate registered for a Connector is deleted when an authentication certificate deletion request is received for that certificate. The request can be submitted through the Connector or in the Registry.

To submit an authentication certificate deletion request in the Registry, follow these steps.
1. In the Connectors tab, select the Connector whose certificate you wish to delete and click the Connector Code.
2. In the view that opens, locate the Authentication Certificates section, find the correct authentication certificate and click Delete.
3. Review the information displayed on the deletion request and enter Connector Code and click Delete to submit the request.
4. The submitted request appears in the management requests view (Management Requests tab).

### 8.5 Deleting a Connector

Access rights: Registration Officer

To delete a Connector, follow these steps.
1. In the Connectors tab, select the Connector that you wish to delete and click the Connector Code.
2. In the view that opens, on the bottom left, click Delete Connector "\<Connector code\>". Confirm the action by entering Connector Code and clicking Delete.

If the Connector being deleted has registered clients or authentication certificates, deletion requests for those associations are automatically generated.

## 9. Managing the Global Groups
### 9.1 Adding a Global Group

Access rights: Registration Officer

To add a new global group, follow these steps.
1. In the Navigation tabs, select Settings --> Global Resources and click Add Global Group.
2. In the window that opens, enter the new group's code and description, and click Add. The new group is added to the list of global groups.

### 9.2 Viewing the Global Group Details

Access rights: Registration Officer

To see the details of a global group, follow these steps.
1. In the Navigation tabs, select Settings --> Global Resources.
2. Select a global group from the table and click code.

In the global group detail view, a list of the group's members is displayed. The detail view allows you to change the group's description, delete the group, and add or remove its members.

### 9.3 Changing the Description of a Global Group

Access rights: Registration Officer

To change the description of a global group, follow these steps.
1. In the Navigation tabs, select Settings --> Global Resources.
2. Select a global group from the table and click its Code.
3. In the view that opens, click Edit, change the group’s description and click Save.

### 9.4 Changing the Members of a Global Group

Access rights: Registration Officer

Note that the members of the global group `security-server-owners` are managed automatically by the Registry and cannot be added or removed manually.

To add members (can be Participants or subsystems) to a global group, follow these steps.
1. In the Navigation tabs, select Settings --> Global Resources.
2. Select a global group from the table and click its Code.
3. In the view that opens, click Add Members.
4. Select one or more subsystems from the list and click Add. Or filter a selection of subsystems with the search function.

To remove members from a group, follow these steps.
1. In the Navigation tabs, select Settings --> Global Resources.
2. Select a global group from the table and click its Code.
3. Click Remove button on the selected subsystem row.
4. In the confirmation window that opens, enter the Participant Code and then click Delete.

### 9.5 Deleting a Global Group

Access rights: Registration Officer

To delete a global group, follow these steps.
1. In the Navigation tabs, select Settings --> Global Resources.
2. Select a global group from the table and click its Code.
3. In the view that opens, click Delete Group and in the confirmation window click Yes.

## 10. Managing the Approved Certification Services

A Certification Authority (CA) issues certificates to Connectors (authentication certificates) and to Participant organizations (signing certificates). Authentication certificates secure the TLS connection between two Connectors, while signing certificates are used to digitally sign messages sent by Participants. Only certificates issued by an approved CA, as defined on the Registry by the Dataspace Operator, may be used. Information about approved CAs is distributed to the Connectors via the global configuration. All approved CAs must comply with the [technical requirements](https://nordic-institute.atlassian.net/wiki/spaces/XRDKB/pages/16252930/What+Are+the+Technical+Requirements+for+Trust+Service+Providers#Certification-Authority) defined by X-Road.

**Certificate Chains**

In X-Road, the certificate chain may consist of either two or three levels. The chain has two levels when authentication (3) and signing certificates (3) are issued directly by a root CA (1), and three levels when they are issued by an intermediate CA (2).

> Root CA (1) → Intermediate CA (2) → End certificate (3)

If both the root CA (1) and the intermediate CA (2) are configured separately as top-level approved CAs, the system still treats the intermediate (2) as an intermediate certificate, even though it is configured as a top-level CA. In other words, the outcome is the same as if (2) had been configured as an intermediate of (1). Conversely, if (2) is configured as a top-level approved CA but (1) is not included in the configuration, then (2) is treated as a root CA.

**OCSP Checks**

The Connector verifies the validity of signing and authentication certificates using the Online Certificate Status Protocol (OCSP). The OCSP responder service that provides certificate status information is maintained by the issuing CA. The details of the OCSP checks depend on the [configuration](https://nordic-institute.atlassian.net/wiki/spaces/XRDKB/pages/858226698/How+Is+the+OCSP+Responder+Service+Used+in+X-Road) of the Registry.

Understanding how the certificate chain works and how certificates are treated is important, because it affects how OCSP checks are performed. In X-Road, both end certificates (3) and intermediate certificates (2) require OCSP responses. When a Connector checks an end certificate (3), it first uses the OCSP responder configured for its issuer (2). If none is configured, it falls back to the Authority Information Access (AIA) data in the certificate, if available. Intermediate certificates (2) also require OCSP responses: their status is retrieved from the root CA’s (1) responder, or from the certificate’s AIA data if no responder is configured. However, if an intermediate is configured alone as a trusted CA (without the root), no OCSP response is required for it.

**Certificate Profile**

Every CA uses a [certificate profile](https://nordic-institute.atlassian.net/wiki/spaces/XRDKB/pages/16449539/What+Is+a+Certificate+Profile) that defines how information is stored in the certificate — including which fields are required, which are optional, and what values are allowed. The information required by X-Road must be present in the certificates, although the specific fields used to store it may vary between CAs. The following information is mandatory in X-Road certificates:

* Dataspace Identifier
* Participant Class
* Participant Code

X-Road supports multiple certificate profiles, but adding a new profile requires coding and the release of a new software version. Typically, profiles are country-specific and include a hard-coded country code.

X-Road includes a basic certificate profile implementation that does not contain a hard-coded country code and is therefore not tied to any specific country. The basic profile can be used to get started with X-Road. It can be enabled by setting the following `CertificateProfileInfo` value on the Registry:

```java
ee.ria.xroad.common.certificateprofile.impl.BasicCertificateProfileInfoProvider
```

### 10.1 Adding an Approved Certification Service

Access rights: System Administrator

To add a certification service, follow these steps.
1. In the Trust Services tab, click Add certification service
2. Locate the certification service CA certificate file and click Upload.
3. Set the certification service settings as follows.
  - If the certification service issues only authentication certificates, check the "This CA can only be used for TLS authentication" checkbox. However, if the certification service issues additionally or only signing certificates, leave the checkbox empty.
  - Enter the fully qualified class name that implements the ee.ria.xroad.common.certificateprofile.CertificateProfileInfo interface to the field Certificate profile info (for example: ee.ria.xroad.common.certificateprofile.impl.SkKlass3CertificateProfileInfoProvider).
  - Choose whether the default CSR format will be PEM or DER. When a Connector user creates a new authentication or signing key and chooses this CA, then the chosen format will automatically be selected for the new CSR. The user can still manually change the format.
  - If the certification service supports ACME, then check the "This CA can be used for ACME" checkbox. This will reveal additional ACME specific fields:
    - ACME server directory URL (required): used by the Connectors to do certificate related operations via the ACME Server API.
    - ACME server IP address(es): a list of ACME Server source IPs that are used to complete the ACME HTTP challenge with the Connector. Multiple addresses are separated by a comma. This information is shown in the Connector UI.
    - Authentication certificate profile ID: profile ID used for some ACME servers to let them know the certificate usage type when ordering an authentication certificate.
    - Signing certificate profile ID: profile ID used for some ACME servers to let them know the certificate usage type when ordering a signing certificate.
  - If the CA certificate contains the certification service CA’s OCSP service information, and the PKI does not have intermediate CAs, the procedure is complete.
4. If necessary, enter the certification service CA’s OCSP service URL, its cost type (free or paid) and certificate in the OCSP Responders tab by clicking Add.
5. Information about intermediate CAs can be added in the Intermediate CAs tab.
To add a new intermediate CA
  - click Add;
  - in the window that opens, locate the certificate file of the intermediate CA and click Save;
  - to add OCSP service information to the new intermediate CA, click on the added intermediate CA, in the window that opens, locate OCSP Responders tab and click Add.

### 10.2 Changing an Approved Certification Service

Access rights: System Administrator

While it is not possible to change the certification service's CA certificate, it is possible to
- change the service settings;
- add, change, and delete the certificate service CA’s OCSP services;
- add, change, and delete the certificates and OCSP service information of intermediate CAs.

To edit a certification service, follow these steps.
1. In the Trust Services tab, select Certification Services.
2. Select from the list the certification service you want to edit and click on the approved certification service field.

### 10.3 Deleting an Approved Certification Service

Access rights: System Administrator

To delete a certification service from the list of approved services, follow these steps.
1. In the Trust Services tab, select Certification Services.
2. Select from the list the approved certification service you wish to remove and click on the approved certification service field.
3. In the window that opens, click Delete trust service "\<certification service name\>" and in the confirmation window click Yes.

### 10.4 Managing the Approved Dataspace TLS Certification Authorities

Dataspace TLS Certification Authorities validate the Dataspace TLS certificates of Connectors and of the Issuer Service. A CA marked for ACME also serves certificate requests made by ACME.

Access rights: System Administrator

The Trust Services tab lists them in the Dataspace TLS Certification Authorities section, below the certification and timestamping services, with the columns Dataspace TLS Certification Authority, Valid from and Valid to.

#### 10.4.1 Adding a Dataspace TLS Certification Authority

To add a Dataspace TLS Certification Authority, follow these steps.
1. In the Trust Services tab, in the Dataspace TLS Certification Authorities section, click Add.
2. In the Add Dataspace TLS Certification Authority window, choose the CA certificate file in "Upload the certificate file from your computer" and click Upload.
3. Enter a Name for the CA (a free-form name identifying this Certification Authority, for example "Let's Encrypt"). The name cannot be changed in the user interface later.
4. If the CA is used for ACME, check This CA can be used for ACME to reveal the ACME server directory URL and Dataspace TLS certificate profile id fields, and fill them in.
5. Click Add. The screen confirms with "Certificate imported successfully".

#### 10.4.2 Changing the Dataspace TLS CA Settings

To view a CA or change its ACME settings, follow these steps.
1. In the Trust Services tab, in the Dataspace TLS Certification Authorities section, click the CA to open its detail view. To see the CA certificate's details, click View Certificate in the header of the view.
2. The Details tab shows the Subject distinguished name, Issuer distinguished name, Valid from and Valid to.
3. The CA Settings tab shows This CA can be used for ACME, ACME server directory URL and Dataspace TLS certificate profile id.
4. To change them, click Edit. In the Dataspace TLS CA Settings window, change the fields and click Save. The screen confirms with "CA Settings successfully saved".

#### 10.4.3 Managing Intermediate CAs

To add an intermediate CA, follow these steps.
1. In the CA's detail view, select the Intermediate CAs tab.
2. Click Add. In the Add Intermediate CAs window, upload the intermediate CA's certificate and click Add.
3. The screen confirms with "Intermediate CA added successfully".

To delete an intermediate CA, in the Intermediate CAs tab click Delete on the intermediate CA's row, and in the confirmation window click Yes to confirm "Are you sure you want to delete the Intermediate CA \<name\>?". The screen confirms with "Intermediate CA deleted successfully".

#### 10.4.4 Deleting a Dataspace TLS Certification Authority

To delete a Dataspace TLS Certification Authority, follow these steps.
1. In the Trust Services tab, in the Dataspace TLS Certification Authorities section, click the CA to open its detail view.
2. Click Delete in the header of the view, and in the confirmation window click Yes to confirm "Are you sure you want to delete the Dataspace TLS Certification Authority "\<name\>"?".
3. The view returns to Trust Services, confirming with "Dataspace TLS Certification Authority deleted successfully".

## 11. Managing the Approved Timestamping Services

All messages sent via X-Road are timestamped and logged by the Connector. The purpose of timestamping is to certify the existence of data at a specific point in time. A Timestamping Authority (TSA) provides the timestamping service used by the Connector for all incoming and outgoing requests and responses. Only approved TSAs, as defined on the Registry by the Dataspace Operator, may be used. Information about approved TSAs is distributed to the Connectors through the global configuration. All approved TSAs must comply with the [technical requirements](https://nordic-institute.atlassian.net/wiki/spaces/XRDKB/pages/16252930/What+Are+the+Technical+Requirements+for+Trust+Service+Providers#Time-Stamping-Authority) defined by X-Road.

### 11.1 Adding an Approved Timestamping Service

Access rights: System Administrator

To add an approved timestamping service, follow these steps.
1. In the Trust Services tab, click Add timestamping service.
2. In the window that opens, enter the timestamping service URL, choose whether the service is paid or free, and locate the certificate file of the timestamping service and click Add.
3. Information about the new timestamping service appears in the list.

### 11.2 Changing an Approved Timestamping Service

Access rights: System Administrator

To change the timestamping service, follow these steps.
1. In the Trust Services tab, select Timestamping Services, select a timestamping service from the list and click Edit.
2. In the window that opens, edit the URL, change the cost type (paid or free), and/or upload new certificate. Click Save.

### 11.3 Deleting an Approved Timestamping Service

Access rights: System Administrator

To remove a timestamping service, follow these steps.
1. In the Trust Services tab, select Timestamping Services, select a timestamping service from the list and click Delete.
2. In the window that opens, click Yes.

## 12. Configuration Backup and Restore

Access rights: System Administrator

The Registry backs up
the database (excluding the database schema) and
the directories `/etc/xroad/` and `/etc/nginx/sites-enabled/`.

With a local secret store, the backup also includes `/etc/openbao` (without the root token and unseal keys)
and a dump of the OpenBao database; restoring a backup overwrites OpenBao. A remote secret store is not
backed up.

Backups contain sensitive information that must be kept secret (for example, private keys and database credentials). In other words, leaking this information could easily lead to full compromise of the Registry. Therefore, it is highly recommended that backup archives are encrypted and stored securely. Should the information still leak for whatever reason the Registry should be considered as compromised and reinstalled from scratch.

Registry backups are signed and optionally encrypted. The GNU Privacy Guard [GnuPG] is used for encryption and signing. The Registry's backup encryption key is generated during Registry initialisation. In addition to the automatically generated backup encryption key, additional public keys can be used to encrypt backups.

### 12.1 Backing Up the System Configuration

To back up the configuration, follow these steps.
1. In the Settings tab, select Back Up and Restore sub-tab.
2. Click Back up config. to start the backup process.
3. When done, the configuration backup file appears in the list of configuration backup files.

### 12.2 Restoring the System Configuration in the User Interface

To restore configuration, follow these steps.
1. In the Settings tab, select Back Up and Restore sub-tab.
2. Select a file from the list of configuration backup files and click Restore.
3. Click Yes to proceed.
4. A popup notification shows after the restore whether the restoring was successful or not.

If something goes wrong while restoring the configuration it is possible to revert back to the old configuration. The Registry stores so called pre-restore configuration automatically to `/var/lib/xroad/conf_prerestore_backup.tar`. Move it to `/var/lib/xroad/backup/` folder and use the command line interface described in the next chapter (some specific switches with the restore command is required).

### 12.3 Restoring the Configuration from the Command Line

To restore configuration from the command line, the following data must be available:
- the instance ID of the Registry and,
- in HA setup, the node name of the Registry.

It is expected that the restore command is run by the xroad user.

Use the following command to restore configuration in non-HA setup:
```bash
/usr/share/xroad/scripts/restore_xroad_center_configuration.sh -i <instance_ID> -f <path + filename> [-P -N]
```

In HA setup, this command has an additional mandatory parameter, the node name:
```bash
/usr/share/xroad/scripts/restore_xroad_center_configuration.sh -i <instance_ID> -n <node_name> -f <path + filename> [-P -N]
```

For example (all in one line, non-HA setup):
```bash
/usr/share/xroad/scripts/restore_xroad_center_configuration.sh -i EE -f /var/lib/xroad/backup/conf_backup_20230515-114736.gpg
```

For example (all in one line, HA setup):
```bash
/usr/share/xroad/scripts/restore_xroad_center_configuration.sh -i EE -n node_0 -f /var/lib/xroad/backup/conf_backup_20230515-114736.gpg
```

In case original backup encryption and signing key is lost additional parameters can be specified to skip decryption and/or signature verification. Use `-P` command line switch when backup archive is already decrypted externally and `-N` switch to skip checking archive signature.

If a backup is restored on a new uninitialized (the initial configuration hasn't been completed) Registry, the Registry's gpg key must be manually created before restoring the backup:
```bash
/usr/share/xroad/scripts/generate_gpg_keypair.sh /etc/xroad/gpghome <instance_ID>
```

If it is absolutely necessary to restore the system from a backup made on a different Registry, the forced mode of the restore command can be used with the –F option. For example:
```bash
/usr/share/xroad/scripts/restore_xroad_center_configuration.sh -F -P -f /var/lib/xroad/backup/conf_backup_20230515-114736.tar
```

In case backup archives were encrypted they have to be first unencrypted in external safe environment and then securely transported to the Registry filesystem.

It is possible to restore the configuration while skipping the database restoration by appending the -S switch, e.g.
```bash
/usr/share/xroad/scripts/restore_xroad_center_configuration.sh -i <instance_ID> -f <path + filename> -S
```

To see all the possible parameters use the -h switch, e.g.
```bash
/usr/share/xroad/scripts/restore_xroad_center_configuration.sh -h
```

### 12.4 Downloading, Uploading and Deleting Configuration Backup Files

The following actions can be performed in the Backup And Restore view.

To save the configuration backup file locally:
- click Download on the respective row and save the prompted file.

To delete the configuration backup file:
- click Delete on the respective row and confirm the action by clicking Yes.

To upload a configuration file from the local file system to the Registry:
- click Upload backup, select a file to be uploaded and click Open. The uploaded configuration file appears in the list of configuration files.

### 12.5 Automatic Backups

By default the Registry backs up its configuration automatically once every day. Backups older than 30 days are automatically removed from the server. If needed, the automatic backup policies can be adjusted by editing the `/etc/cron.d/xroad-registry-core` file.

### 12.6 Backup Encryption Configuration

Backups are always signed, but backup encryption is initially turned off. The backup encryption settings are stored in
the Registry database, and the backup script reads them each time a backup is taken. A change applies from the next
backup, whether the backup starts in the user interface or by the daily automatic backup. No restart is needed. The
settings are shared by every node of a Registry cluster.

There are two settings:

| Property                                  | Value                                                                              | Default |
|-------------------------------------------|------------------------------------------------------------------------------------|---------|
| `xroad.backups.backup-encryption-enabled` | `true` turns encryption on. `false` turns it off.                                  | `false` |
| `xroad.backups.backup-encryption-keyids`  | The identifiers of the additional keys, separated by commas. Spaces are allowed.   | empty   |

The backup script turns encryption on for the values `true`, `t`, `1`, `y`, `yes` and `on`, in any letter case. Any
other value, or an empty value, gives a signed backup without encryption.

**Setting the properties in the user interface**

Access rights: System Administrator

In the Navigation tabs, select Settings --> System Parameters. The two properties are in the `backups` panel (see
[4.7 System Parameters](#47-system-parameters)). Click Edit on the property's row, enter the new value and click Save.
The panel shows no restart notice, because the backup script reads the values at the next backup.
The user interface cannot clear a property: Save is disabled for an empty value.

**Setting the properties with the REST API**

The call needs an API key with the System Administrator role; see [Managing API Keys](#24-managing-api-keys).

```bash
curl --request PATCH --header "Authorization: X-Road-ApiKey token=<api key>" --header "Content-Type: application/json" \
  --data '{"property_name": "xroad.backups.backup-encryption-keyids", "property_value": "<keyid1>, <keyid2>"}' \
  "https://localhost:4000/api/v1/system/property" -k
```

A value that is not a boolean is refused for `xroad.backups.backup-encryption-enabled`. The API cannot clear the key
list.

**Setting the properties with `db_property.sh`**

`db_property.sh` is installed at `/usr/share/xroad/scripts/db_property.sh`:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set --yes -- xroad.backups.backup-encryption-enabled true
sudo /usr/share/xroad/scripts/db_property.sh set --yes -- xroad.backups.backup-encryption-keyids "<keyid1>, <keyid2>"
```

To check a value, run `db_property.sh get <key>`. To clear the key list, run
`db_property.sh remove --yes -- xroad.backups.backup-encryption-keyids`. The user interface and the REST API cannot
clear the key list.

The backup script reads only the shared value of these two properties. Do not use `--node` for them: a value set with
`db_property.sh --node` is not used for backups.

**Encryption keys**

To turn backup encryption on, set the `xroad.backups.backup-encryption-enabled` property to true. Additional
encryption keys can be imported in the `/etc/xroad/gpghome` keyring and key identifiers listed using the `xroad.backups.backup-encryption-keyids` property, separated by commas. Spaces after the commas are allowed. It is recommended to set up at least one additional key, otherwise the backups will be unusable in case Registry private key is lost. It is up to the Registry administrator to check that keys used are sufficiently strong, there are no automatic checks.

Warning. All keys listed in `xroad.backups.backup-encryption-keyids` must be present in the gpg keyring or backup fails.

In a Registry cluster, the key list is shared, but each node has its own keyring. Import the additional keys into
`/etc/xroad/gpghome` on every node. If a listed key is missing on a node, the backup of that node fails.

Additional keys for backup encryption should be generated and stored outside Registry in a secure environment.
After gpg keypair has been generated, public key can be exported to a file (backupadmin@example.org is the name of the
key being exported) using this command:

```bash
gpg --output backupadmin.publickey --armor --export backupadmin@example.org
```

Resulting file `backupadmin.publickey` should be moved to the Registry and imported to back up gpg keyring. Administrator should make sure that the key has not been changed during transfer, for example by validating the key fingerprint.

Private keys corresponding to additional backup encryption public keys must be handled safely and kept in secret. Any of
them can be used to decrypt backups and thus mount attacks on the Registries.

**Configuration example**

Generate a keypair for encryption with defaults and no expiration and export the public key:
```bash
gpg [--homedir <admin gpghome>] --quick-generate-key backupadmin@example.org default default never
gpg [--homedir <admin gpghome>] --export backupadmin@example.org >backupadmin@example.org.pgp
```

Import the public key to the gpg keyring in `/etc/xroad/gpghome` directory and take note of the key id.
```bash
gpg --homedir /etc/xroad/gpghome --import backupadmin@example.org.pgp
```

Edit the key and add ultimate trust.
```bash
gpg --homedir /etc/xroad/gpghome/ --edit-key <key id>
```

At the `gpg>` prompt, type `trust`, then type `5` for ultimate trust, then `y` to confirm, then `quit`.

Turn encryption on and add the key id to the backup encryption settings. In Settings --> System Parameters, open the
`backups` panel, set `xroad.backups.backup-encryption-enabled` to `true` and `xroad.backups.backup-encryption-keyids`
to `87268CC66939CFF3`. The same with `db_property.sh`:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set --yes -- xroad.backups.backup-encryption-enabled true
sudo /usr/share/xroad/scripts/db_property.sh set --yes -- xroad.backups.backup-encryption-keyids 87268CC66939CFF3
```

To decrypt the encrypted backups, use the following syntax:

```bash
gpg --homedir /etc/xroad/gpghome --output <output file name> --decrypt <backup name>  
```

### 12.7 Verifying Backup Archive Consistency

During restore Registry verifies consistency of backup archives automatically, archives are not checked during upload.
Also, it is possible to verify the consistency of the archives externally. For verifying the consistency externally,
The Registry's public key is needed. When backups are encrypted, then a private key for decrypting archive is also needed.
GPG uses "sign then encrypt" scheme, so it is not possible to verify encrypted archives without decrypting them.

Automatic backup verification is only possible when original Registry keypair is available. Should keypair on the
Registry be lost for whatever reason, automatic verification is no longer possible. Therefore, it is recommended
to export backup encryption public key and import it into separate secure environment. If backups are encrypted,
The Registry public key should be imported to keyrings holding additional encryption keys, so that backups can be
decrypted and verified in these separate environments.

To export Registries backup encryption public key use the following command:

```bash
gpg --homedir /etc/xroad/gpghome --armor --output server-public-key.gpg --export <instanceId>
```

where `<instanceId>` is the Registry instance id,
for example, `EE`.

Resulting file (`server-public-key.gpg`) should then be exported from the Registry and imported to GPG keystore used
for backup archive consistency verification.

## 13. Audit Log

The Registry keeps an audit log of the events performed by the Registry administrator. The audit log events are generated by the user interface and the management REST API when the user changes the system’s state or configuration. The user actions are logged regardless of whether the outcome of the action was a success or a failure. The complete list of the audit log events is described in [SPEC-AL](#13-references).

Actions that change the system’s state or configuration but are not carried out using the user interface or the management REST API are not logged (for example, X-Road software installation and upgrade, user creation and permission granting, and changing of the configuration files in the file system).

An audit log record contains correlation-id, which can be used to link the record to other log messages about the same request.

An audit log record contains:

- the description of the user action,
- the date and time of the event,
- the username of the user that performed the action,
- the authentication type used for this request (Session, ApiKey or HttpBasicPam)
  - `Session` – session based authentication (web application)
  - `ApiKey` - direct API call using API key authentication
  - `HttpBasicPam` – HTTP basic authentication with PAM login (for api key management API operations),
- the API url for this request,
- the IP address of the user, and
- the data related to the event.

For example, adding a new Participant in the Registry produces the following log record:

`2023-05-21T16:20:06+03:00 my-central-server-host correlation-id: [655a2150c4688558] INFO  [X-Road Central Server Admin Service] 2023-05-21T16:20:06.267+03:00 - {"event":"Add member","user":"xrd","ipaddress":"192.0.2.1","auth":"Session","url":"/api/v1/members","data":{"memberName":"SS2 OWNER","memberClass":"TEST","memberCode":"SS2_OWNER"}}`

The event is present in JSON [JSON](#13-references) format, in order to ensure machine processability. The field event represents the description of the event, the field user represents the user name of the performer, and the field data represents data related with the event. The failed action event record contains an additional field reason for the error message. For example:

`2023-05-21T12:16:11+03:00 my-central-server-host correlation-id: [f9ee1a7bdf3e3d19] INFO  [X-Road Central Server Admin Service] 2023-05-21T12:16:11.232+03:00 - {"event":"Log in to token failed","user":"xrd","ipaddress":"192.0.2.1","reason":"Token action not possible","warning":false,"auth":"Session","url":"/api/v1/tokens/0/login","data":{"tokenId":"0","tokenSerialNumber":null,"tokenFriendlyName":"softToken-0"}}`

By default, audit log is located in the file

`/var/log/xroad/audit.log`

### 13.1 Changing the Configuration of the Audit Log

The X-Road software writes the audit log to the syslog (rsyslog) using UDP interface (default port is 514). Corresponding configuration is located in the file

`/etc/rsyslog.d/90-udp.conf`

The audit log records are written with level INFO and facility LOCAL0. By default, log records of that level and facility are saved to the X-Road audit log file

`/var/log/xroad/audit.log`

The default behavior can be changed by editing the rsyslog configuration file

`/etc/rsyslog.d/40-xroad.conf`

Restart the rsyslog service to apply the changes made to the configuration file

`service rsyslog restart`

The audit log is rotated monthly by logrotate. To configure the audit log rotation, edit the logrotate configuration file

`/etc/logrotate.d/xroad-registry-core`

### 13.2 Archiving the Audit Log

In order to save hard disk space and avoid loss of the audit log records during Registry crash, it is recommended to archive the audit log files periodically to an external storage or a log server.

The X-Road software does not offer special tools for archiving the audit log. The rsyslog can be configured to redirect the audit log to an external location.

## 14. Monitoring

Monitoring is taken to use by installing the monitoring support and appointing the central monitoring client as specified below. Monitoring installation for X-Road 8 is not yet documented.

Identity of central monitoring client (if any) is configured using Registry's admin user interface. Configuration is done by updating a specific optional configuration file (see [UC-GCONF](#13-references)) monitoring-params.xml. This configuration file is distributed to all Connectors through the global configuration distribution process (see [UC-GCONF](#13-references)).

```xml
<tns:conf xmlns:id="http://x-road.eu/xsd/identifiers" xmlns:tns="http://x-road.eu/xsd/xroad.xsd" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:schemaLocation="http://x-road.eu/xsd/xroad.xsd">
    <monitoringClient>
        <monitoringClientId id:objectType="SUBSYSTEM">
            <id:xRoadInstance>fdev</id:xRoadInstance>
            <id:memberClass>GOV</id:memberClass>
            <id:memberCode>1710128-9</id:memberCode>
            <id:subsystemCode>LIPPIS</id:subsystemCode>
        </monitoringClientId>
    </monitoringClient>
</tns:conf>
```

One can configure either one Participant or a Participant's subsystem to be the central monitoring client. Permission to execute monitoring queries is strictly limited to that single Participant or subsystem - defining one subsystem to be a monitoring client does not grant the corresponding Participant access to querying monitoring data (and vice versa).

To disable central monitoring client altogether, update configuration to one which has no client:

```xml
<tns:conf xmlns:id="http://x-road.eu/xsd/identifiers" xmlns:tns="http://x-road.eu/xsd/xroad.xsd" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xsi:schemaLocation="http://x-road.eu/xsd/xroad.xsd">
    <monitoringClient>
    </monitoringClient>
</tns:conf>
```

## 15. Additional configuration options

### 15.1 Verify next update

For additional robustness the OCSP [RFC-OCSP](#13-references) response verifier can be configured to skip checking of nextUpdate parameter. By default the checking is turned on and to turn it off the user has to take action.

Configuration is done by updating a specific optional configuration file (see [UC-GCONF](#13-references)) nextupdate-params.xml. This configuration file is distributed to all Connectors through the global configuration distribution process (see [UC-GCONF](#13-references)).

```xml
<xro:conf xmlns:xro="http://x-road.eu/xsd/xroad.xsd">
  <verifyNextUpdate>true</verifyNextUpdate>
</xro:conf>
```

With verifyNextUpdate element value “false” the nextUpdate parameter checking is switched off.

### 15.2 OCSP fetch interval

The xroad-signer component has a specific interval how often it downloads new OCSP [RFC-OCSP](#13-references) responses. By default the fetch interval is configured to 1200 seconds. To use something else than the default value a global configuration extension part (see [UC-GCONF](#13-references)) of specific format can be uploaded to the Registry.

```xml
<xro:conf xmlns:xro="http://x-road.eu/xsd/xroad.xsd">
    <ocspFetchInterval>1200</ocspFetchInterval>
</xro:conf>
```

The value is the fetch interval in seconds for new OCSP responses.

## 16. Logs and System Services

Most significant Registry services are the following:

| Service                             | Purpose                                                                                                                                                         | Log                                                                                                                  |
|-------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------------------|
| `xroad-registry-core`               | Registry user interface and management REST API                                                                                                           | `/var/log/xroad/registry-core.log`                                                                                    |
| `xroad-registry-registration-service` | Registration service: authentication certificate and system DID registration requests from Connectors                                                    | `/var/log/xroad/registry-registration-service.log` and <br/>`/var/log/xroad/registry-registration-service-access.log` |
| `xroad-registry-management-service` | Management service: management requests from the management Connector                                                                                     | `/var/log/xroad/registry-management-service.log` and <br/>`/var/log/xroad/registry-management-service-access.log`     |
| `xroad-ds-issuer-service`           | Issuer Service: the DID document of the Registry, issuing of credentials to Connectors and the credential status lists                              | `/var/log/xroad/ds-issuer-service.log`                                                                               |
| `xroad-signer`                      | Manager process for keys and certificates                                                                                                                       | `/var/log/xroad/signer.log`                                                                                          |
| `nginx`                             | Web server that distributes the global configuration and forwards ACME challenge requests                                                                      | `/var/log/nginx/`                                                                                                    |
| `openbao`                           | Secret store. Present only when the local secret store (package `xroad-secret-store-local`) is installed.                                                       | systemd journal (`journalctl -u openbao`)                                                                            |
| `xroad-secret-store-local`          | Sets up the local secret store at every start: initializes and unseals OpenBao when needed, and then exits. Its state is `active (exited)` after a successful run. | systemd journal (`journalctl -u xroad-secret-store-local`)                                                           |

The installation stops and disables the service `xroad-confclient` on the Registry. The Registry writes its local copy of the global configuration itself, and runs the configuration client only to verify an uploaded trusted anchor. The configuration client then writes to `/var/log/xroad/confclient.log`.

The audit log events are sent to the local syslog and written by `rsyslog` to `/var/log/xroad/audit.log`.

System services can be managed using the systemd facility.
To start a service, issue the following command as a root user:

`systemctl start <service>`

To stop a service, enter:

`systemctl stop <service>`

To restart a service, enter:

`systemctl restart <service>`

To list the X-Road services and their states, enter:

`systemctl list-units "xroad-*" openbao.service nginx.service`

To read logs, a user must have root user's rights or belong to the xroad system group.

The logging configuration is stored in the `/etc/xroad/conf.d/` directory. Restart the service after changing its logging configuration.

Default settings for logging are the following:
- logging level: INFO;
- rolling policy: whenever file size reaches 100 MB. The rotated files are compressed.

## 17. Management REST API

The Registry has a REST API that can be used to do all the same server configuration operations that can be done
using the web UI.

Management REST API is protected with an API key based authentication. To execute REST calls, API keys need to be created.

REST API is protected by TLS. The Registry provisions this TLS certificate automatically from its OpenBao PKI (see
[IG-CS](ig-cs_x-road_8_central_server_installation_guide.md#262-provisioning-tls-certificates-for-management-services-and-user-interface)).
The certificate is not trusted by the caller by default, so the caller needs to accept it (for example with `curl` you
might use `--insecure` or `-k` option).

Requests sent to REST API have a *limit for maximum size*. If a too large request is sent
to REST API, it will not be processed, and http status 413 Payload too large will be returned.
There is a different limit for binary file uploads, and for other requests.

Limits are
- 10MB for file uploads
- 50KB for other requests

REST API is also *rate limited*. Rate limits apply per each calling IP. If the number of calls
from one IP address exceeds the limit, endpoints return http status 429 Too Many Requests.

Limits are
- 600 requests per minute
- 20 requests per second

If the default limits are too restricting (or too loose), they can be overridden with [admin-service](ug-syspar_x-road_v6_system_parameters.md#413-center-parameters-admin-service) parameters:
- `request-size-limit-regular`
- `request-size-limit-binary-upload`
- `rate-limit-requests-per-second`
- `rate-limit-requests-per-minute`

Size limit parameters support formats from Formats from [DataSize](https://docs.spring.io/spring/docs/current/javadoc-api/org/springframework/util/unit/DataSize.html),
for example `5MB`.

### 17.1 API key management operations

**Access rights:** [System Administrator](#xroad-system-administrator)

An API key is linked to a role or roles, and grants access to the operations that are allowed for that role/roles.
Separate REST endpoints exist for API key management.
API key management endpoints are authenticated to with [HTTP basic authentication](https://en.wikipedia.org/wiki/Basic_access_authentication) (username and password)
or with session authentication (for admin web application).
Basic authentication access is limited to localhost by default, but this can
be changed using System Parameters \[[UG-SYSPAR](#Ref_UG-SYSPAR)\].

#### 17.1.1 Creating new API keys

A new API key is created with a `POST` request to `/api/v1/api-keys`. Message body must contain the roles to be
associated with the key. Server responds with data that contains the actual API key. After this point the key
cannot be retrieved, as it is not stored in plaintext.

```bash
curl -X POST -u <user>:<password> https://localhost:4000/api/v1/api-keys --data '["XROAD_REGISTRATION_OFFICER"]' --header "Content-Type: application/json" -k
{
    "id": 5,
    "key": "68117d38-8613-40b4-a9ff-5afe5ea4d27b",
    "roles": [
        "XROAD_REGISTRATION_OFFICER"
    ]
}

```

In this example the created key was `68117d38-8613-40b4-a9ff-5afe5ea4d27b`.

#### 17.1.2 Listing API keys

Existing API keys can be listed with a `GET` request to `/api/v1/api-keys`. This lists all keys, regardless of who has created them.

```bash
curl -X GET -u <user>:<password> https://localhost:4000/api/v1/api-keys -k
[
...
    {
        "id": 5,
        "roles": [
            "XROAD_REGISTRATION_OFFICER"
        ]
    },
    {
        "id": 6,
...
]

```

You can also retrieve a single API key with a `GET` request to `/api/v1/api-keys/{id}`.

```bash
curl -X GET -u <user>:<password> https://localhost:4000/api/v1/api-keys/5 -k
{
    "id": 5,
    "roles": [
        "XROAD_REGISTRATION_OFFICER"
    ]
}

```

#### 17.1.3 Updating API keys

An existing API key is updated with a `PUT` request to `/api/v1/api-keys/{id}`. Message body must contain the roles to be
associated with the key. Server responds with data that contains the key id and roles associated with the key.

```bash
curl -X PUT -u <user>:<password> https://localhost:4000/api/v1/api-keys/5 --data '["XROAD_SECURITY_OFFICER","XROAD_REGISTRATION_OFFICER"]' --header "Content-Type: application/json" -k
{
  "id": 5,
  "roles": [
    "XROAD_SECURITY_OFFICER",
    "XROAD_REGISTRATION_OFFICER"
  ]
}

```

#### 17.1.4 Revoking API keys

An API key can be revoked with a `DELETE` request to `/api/v1/api-keys/{id}`. Server responds with `HTTP 200` if
revocation was successful and `HTTP 404` if key did not exist.

```bash
curl -X DELETE -u <user>:<password> https://localhost:4000/api/v1/api-keys/5  -k

```

### 17.2 Executing REST calls

**Access rights:** Depends on the API.

Once a valid API key has been created, it is used by providing an `Authorization: X-Road-ApiKey token=<api key>` HTTP
header in the REST calls. For example

```bash
curl --header "Authorization: X-Road-ApiKey token=ff6f55a8-cc63-4e83-aa4c-55f99dc77bbf" "https://localhost:4000/api/v1/clients" -k
{
    "clients": [
        {
            "client_id": {
                "instance_id": "DEV",
                "type": "MEMBER",
                "member_class": "COM",
                "member_code": "222",
                "encoded_id": "DEV:COM:222"
            },
            "member_name": "Foo Name"
        },
...
```

The available APIs are documented in OpenAPI specification \[[REST_UI-API](#Ref_REST_UI-API)\]. Access rights for different APIs follow the same rules
as the corresponding UI operations.
Access to regular APIs is allowed from all IP addresses by default, but this can
be changed using System Parameters \[[UG-SYSPAR](#Ref_UG-SYSPAR)\].

### 17.3 Correlation ID HTTP header

The REST API endpoints return an **x-road-ui-correlation-id** HTTP header. This header is also logged in `registry-core.log`, so it
can be used to find the log messages related to a specific API call.

The correlation ID header is returned for all requests, both successful and failed ones.

For example, these log messages are related to an API call with correlation ID `3d5f193102435242`:
```
2019-08-26 13:16:23,611 [https-jsse-nio-4000-exec-10] correlation-id:[3d5f193102435242] DEBUG o.s.s.w.c.HttpSessionSecurityContextRepository - The HttpSession is currently null, and the HttpSessionSecurityContextRepository is prohibited from creating an HttpSession (because the allowSessionCreation property is false) - SecurityContext thus not stored for next request
2019-08-26 13:16:23,611 [https-jsse-nio-4000-exec-10] correlation-id:[3d5f193102435242] DEBUG o.s.s.w.a.ExceptionTranslationFilter - Chain processed normally
```

### 17.4 Data Integrity errors

An error response from the REST API can include data integrity errors if incorrect data was provided with the request.
When

Example request and response of adding a new Participant when Participant already exist:
```
POST https://cs:4000/api/v1/members

Request body:
{
    "member_name": "Member",
    "member_id": {
        "member_class": "COM",
        "member_code": "222"
    }
}

Response body:
{
    "status": 409,
    "error": {
        "code": "member_exists",
        "metadata": [
            "DEV/COM/222"
        ]
    }
}
```

Possible data integrity error codes and messages declared in [Registry ErrorMessage](https://github.com/nordic-institute/X-Road/blob/develop/src/central-server/admin-service/core-api/src/main/java/org/niis/xroad/cs/admin/api/exception/ErrorMessage.java)

### 17.5 Warning responses

Error response from the Management API can include additional warnings that you can ignore if seen necessary. The warnings can be ignored by your decision, by executing the same operation with `ignore_warnings` boolean parameter set to `true`. *Always consider the warning before making the decision to ignore it.*

An example case:
1. Client executes a REST request, without `ignore_warnings` parameter, to backend.
2. Backend notices warnings and responds with error message that contains the warnings. Nothing is updated at this point.
3. Client determines if warnings can be ignored.
4. If the warnings can be ignored, client resends the REST request, but with `ignore_warnings` parameter set to `true`.
5. Backend ignores the warnings and executes the operation.

Error response with warnings always contains the error code `warnings_detected`.

Like errors, warnings contain an identifier (code) and possibly some metadata.

Warning example when trying to upload backup file which already exist produces non-fatal validation warnings:
```
POST https://cs:4000/api/v1/backups/upload?ignore_warnings=false

Response:
{
  "status": 400,
  "error": {
    "code": "warnings_detected"
  },
  "warnings": [
    {
      "code": "warning_file_already_exists",
      "metadata": [
        "backup.gpg"
      ]
    }
  ]
}
```

Note that when you are using the admin UI and you encounter warnings, you will always be provided with a popup window with a `CONTINUE` button in it. When you click the `CONTINUE` button in the popup, the request is sent again but this time warnings will be ignored.

## 18. Migrating to Remote Database Host

> **WARNING**: This is the X-Road 7 procedure. It is not valid for X-Road 8: it does not move the
> `ds-issuer-service` schema or the `openbao` database, and step 3 stops the local PostgreSQL that a local
> OpenBao depends on. Do not follow it on a Registry with a local secret store.

Since version 6.23.0 Registry supports using remote databases. In case you have an already running standalone Registry with local database, it is possible to migrate it to use remote database host instead. The instructions for this process are listed below.

Prerequisites

* Same version (15 or later) of PostgreSQL installed on the remote database host.
* Network connections to PostgreSQL port (tcp/5432) are allowed from the Registry to the remote database server.

1. Shutdown X-Road processes.

    ```bash
    systemctl stop "xroad*"
    ```

2. Dump the local database centerui_production to be migrated. The credentials of the database admin user can be found in `/etc/xroad.properties`. Notice that the versions of the local PostgreSQL client and remote PostgreSQL server must match.

    ```bash
    pg_dump -F t -h 127.0.0.1 -p 5432 -U centerui_admin -f centerui_production.dat centerui_production
    ```

3. Shut down and mask local postgresql so it won't start when `xroad-ds-issuer-service` starts.

    ```bash
    systemctl stop postgresql
    ```

    ```bash
    systemctl mask postgresql
    ```

4. Connect to the remote database server as the superuser postgres and create roles, databases and access permissions as follows.

    ```bash
    psql -h <remote-db-url> -p <remote-db-port> -U postgres
    CREATE DATABASE centerui_production ENCODING 'UTF8';
    REVOKE ALL ON DATABASE centerui_production FROM PUBLIC;
    CREATE ROLE centerui_admin LOGIN PASSWORD '<centerui_admin password>';
    GRANT centerui_admin TO postgres;
    GRANT CREATE,TEMPORARY,CONNECT ON DATABASE centerui_production TO centerui_admin;
    \c centerui_production
    CREATE EXTENSION hstore;
    CREATE SCHEMA centerui AUTHORIZATION centerui_admin;
    REVOKE ALL ON SCHEMA public FROM PUBLIC;
    GRANT USAGE ON SCHEMA public TO centerui_admin;
    CREATE ROLE centerui LOGIN PASSWORD '<centerui password>';
    GRANT centerui TO postgres;
    GRANT TEMPORARY,CONNECT ON DATABASE centerui_production TO centerui;
    GRANT USAGE ON SCHEMA public TO centerui;
    GRANT USAGE ON SCHEMA centerui TO centerui;
    GRANT SELECT,UPDATE,INSERT,DELETE ON ALL TABLES IN SCHEMA centerui TO centerui;
    GRANT SELECT,UPDATE ON ALL SEQUENCES IN SCHEMA centerui TO centerui;
    GRANT EXECUTE ON ALL FUNCTIONS IN SCHEMA centerui to centerui;
    ```

5. Restore the database dumps on the remote database host.

    ```bash
    pg_restore -h <remote-db-url> -p <remote-db-port> -U centerui_admin -O -n centerui -1 -d centerui_production centerui_production.dat
    ```

6. Create properties file `/etc/xroad.properties` if it does not exist.

    ```bash
    sudo touch /etc/xroad.properties
    sudo chown root:root /etc/xroad.properties
    sudo chmod 600 /etc/xroad.properties
    ```

7. Make sure `/etc/xroad.properties` is containing the admin user & its password.

    ```properties
    centerui.database.admin_user = centerui_admin
    centerui.database.admin_password = <centerui_admin password>
    ```

8. Update `/etc/xroad/db.properties` contents with correct database host URLs and passwords.

    ```properties
    spring.datasource.username=<database_username>
    spring.datasource.password=<database_password>
    spring.datasource.hikari.data-source-properties.currentSchema=<database_schema>
    spring.datasource.url=jdbc:postgresql://<database_host>:<database_port>/<database>
    ```

9. Start again the X-Road services.

    ```bash
    systemctl start "xroad*"
    ```

## 19. Additional Security Hardening

For the guidelines on security hardening, please refer to [UG-SEC](ug-sec_x_road_security_hardening.md).

## 20. Passing additional parameters to psql

By default any scripts(for example backup/restore) that uses `psql` utility tries to parse `/etc/xroad/db.properties` file for database related configurations like: database name, user, password, host, port. If the file is not found, the script may use default values which will point to local database. When such behaviour doesn't cover the requirements, it is possible to pass additional configurations to `psql` utility using environment variables from file.

First step to pass additional configurations is to create `db_libpq.env` file in `/etc/xroad/` folder if it isn't created yet. It may also require adjustments of access rights to file.

Example of file contents:

```
export PGSSLMODE="verify-full"
export PGSSLCERT="/etc/xroad/db-ssl/client.crt"
export PGSSLKEY="/etc/xroad/db-ssl/client.key"
export PGSSLROOTCERT="/etc/xroad/db-ssl/root.crt"
#export PGTARGETSESSIONATTRS="read-write"
```

This example shows how SSL configurations for _psql_ could look like. The administrator supplies the certificate and key files; X-Road does not create them. List of possible environment variables can be found in [Postgres documentation](https://www.postgresql.org/docs/current/libpq-envars.html).

Some of the variables like `PGOPTIONS`, `PGDATABASE`, `PGUSER`, `PGPASSWORD` are already used by scripts(created and initialized with values from `/etc/xroad/db.properties` file) so adding same variables to `db_libpq.env` won't have any effect on script behaviour.

In case it is needed to pass additional flags to internally initialized `PGOPTIONS` variable, then `PGOPTIONS_EXTRA` variable can be used. It will be appended to `PGOPTIONS` variable.

## 21. Migrating to EC Based Configuration Signing Keys

### 21.1 Steps to Enable EC Based Signing Keys

Since version 7.6.0 Registry supports ECDSA based configuration signing keys. By default, both internal and external configuration signing keys use the RSA algorithm as in previous versions. The EC algorithm can be enabled separately for internal and external keys so migration can be done in steps, e.g., first internal and then external keys or vice versa. The instructions on how to start using internal and external signing EC keys are listed below.

1. Set the key algorithm properties to use EC based keys. The settings are stored in the Registry database,
and the admin service (`xroad-registry-core`) reads them once, when it starts. Set them with `db_property.sh`, installed at
`/usr/share/xroad/scripts/db_property.sh`:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set --yes -- xroad.admin-service.internal-key-algorithm EC
sudo /usr/share/xroad/scripts/db_property.sh set --yes -- xroad.admin-service.external-key-algorithm EC
```

Set only the property for the key you are migrating; the two can be changed separately. The settings are not shown
in the user interface. To check them, run `db_property.sh get <key>`. Without `--node`, the settings apply to every
node of a Registry cluster.

2. Restart the `xroad-registry-core` service to apply the changed properties. In a cluster, restart it on every node that
   generates new configuration signing keys.
3. Follow the instructions in the [Generating a Configuration Signing Key](#541-generating-a-configuration-signing-key) to generate new keys, which will be using EC algorithm now.

### 21.2 Backwards Compatibility

When Registry is configured to use EC based signing keys, then Connectors prior to version 7.6.0 are not be able to use the global configuration. In other words, EC based internal signing keys can be used only when all the Connectors in the local ecosystem use X-Road version 7.6.0 or later. Instead, in a federated setup, EC based external signing keys can be used only when all the Connectors in all the federated ecosystems use X-Road version 7.6.0 or later.
Before migrating to EC based configuration signing keys, always remember to make sure that all the Connectors in all the affected ecosystems use X-Road version 7.6.0 or later.
