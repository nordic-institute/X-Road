# CONNECTOR USER GUIDE <!-- omit in toc -->

**X-ROAD 8**

Version: 2.132
Doc. ID: UG-SS

---


## Version history <!-- omit in toc -->

| Date       | Version | Description                                                                                                                                                                                                                                                                                                                                                                                                 | Author               |
|------------|---------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|----------------------|
| 05.09.2014 | 0.1     | Initial draft                                                                                                                                                                                                                                                                                                                                                                                               |                      |
| 24.09.2014 | 0.2     | Translation to English                                                                                                                                                                                                                                                                                                                                                                                      |                      |
| 10.10.2014 | 0.3     | Update                                                                                                                                                                                                                                                                                                                                                                                                      |                      |
| 14.10.2014 | 0.4     | Title page, header, footer added                                                                                                                                                                                                                                                                                                                                                                            |                      |
| 16.10.2014 | 0.5     | Minor corrections done                                                                                                                                                                                                                                                                                                                                                                                      |                      |
| 12.11.2014 | 0.6     | Asynchronous messages section removed. Global Configuration distributors section replaced with Configuration Anchor section ([10.2](#102-managing-the-configuration-anchor)). Added Logback information (Chapter [17](#17-logs-and-system-services)). A note added about the order of timestamping services (Section [10.3](#103-managing-the-timestamping-services)).                                      |                      |
| 1.12.2014  | 1.0     | Minor corrections done                                                                                                                                                                                                                                                                                                                                                                                      |                      |
| 19.01.2015 | 1.1     | License information added                                                                                                                                                                                                                                                                                                                                                                                   |                      |
| 27.01.2015 | 1.2     | Minor corrections done                                                                                                                                                                                                                                                                                                                                                                                      |                      |
| 30.04.2015 | 1.3     | "sdsb" changed to "xroad"                                                                                                                                                                                                                                                                                                                                                                                   |                      |
| 29.05.2015 | 1.4     | Message Log chapter added (Chapter [11](#11-message-log))                                                                                                                                                                                                                                                                                                                                                   |                      |
| 30.06.2015 | 1.5     | Minor corrections done                                                                                                                                                                                                                                                                                                                                                                                      |                      |
| 3.07.2015  | 1.6     | Audit Log chapter added (Chapter [12](#12-audit-log))                                                                                                                                                                                                                                                                                                                                                       |                      |
| 7.09.2015  | 1.7     | Message Log – how to use remote database (Section [11.3](#113-using-a-remote-database))                                                                                                                                                                                                                                                                                                                     |                      |
| 14.09.2015 | 1.8     | Reference to the audit log events added                                                                                                                                                                                                                                                                                                                                                                     |                      |
| 18.09.2015 | 1.9     | Minor corrections done                                                                                                                                                                                                                                                                                                                                                                                      |                      |
| 21.09.2015 | 2.0     | References fixed                                                                                                                                                                                                                                                                                                                                                                                            |                      |
| 07.10.2015 | 2.1     | Default value of the parameter *acceptable-timestamp-failure-period* set to 14400                                                                                                                                                                                                                                                                                                                           |                      |
| 14.10.2015 | 2.2     | Instructions for using an external database for the message log corrected                                                                                                                                                                                                                                                                                                                                   |                      |
| 05.11.2015 | 2.3     | Updates related to backup and restore (Chapter [13](#13-back-up-and-restore))                                                                                                                                                                                                                                                                                                                               |                      |
| 30.11.2015 | 2.4     | X-Road concepts updated (Section [1.2](#12-terms-and-abbreviations)). Security server registration updated (Chapter [3](#3-connector-registration)). Security server clients updated (Chapter [4](#4-connector-clients)); only subsystems (and not members) can be registered as Security Server clients and have services or access rights configured. Cross-references fixed. Editorial changes made. |                      |
| 09.12.2015 | 2.5     | Security server client deletion updated (Section [4.6.2](#462-deleting-a-client)). Editorial changes made.                                                                                                                                                                                                                                                                                                  |                      |
| 14.12.2015 | 2.6     | Message log updated (Chapter [11](#11-message-log))                                                                                                                                                                                                                                                                                                                                                         |                      |
| 14.01.2016 | 2.7     | Logs updated (Chapter [17](#17-logs-and-system-services))                                                                                                                                                                                                                                                                                                                                                   |                      |
| 08.02.2016 | 2.8     | Corrections in chapter [17](#17-logs-and-system-services)                                                                                                                                                                                                                                                                                                                                                   |                      |
| 20.05.2016 | 2.9     | Merged changes from xtee6-doc repo. Added Chapter [14](#14-diagnostics) Diagnostics and updated content of [10.4](#104-changing-the-internal-tls-key-and-certificate) Changing the Internal TLS Key and Certificate.                                                                                                                                                                                        |                      |
| 29.11.2016 | 2.10    | User Management updated (Chapter [2](#2-user-management)). XTE-297: Internal Servers tab is displayed to Security Server owner (Chapter [9](#9-communication-with-information-systems)).                                                                                                                                                                                                         |                      |
| 19.12.2016 | 2.11    | Added Chapter [15](#15-operational-monitoring) Operational Monitoring                                                                                                                                                                                                                                                                                                                                       |                      |
| 20.12.2016 | 2.12    | Minor corrections in Chapter [15](#15-operational-monitoring)                                                                                                                                                                                                                                                                                                                                               |                      |
| 22.12.2016 | 2.13    | Corrections in Chapter 15.2.5                                                                                                                                                                                                                                                                                                                                                                               |                      |
| 04.01.2016 | 2.14    | Corrections in Chapter 15.2.5                                                                                                                                                                                                                                                                                                                                                                               |                      |
| 20.02.2017 | 2.15    | Converted to Github flavoured Markdown, added license text, adjusted tables for better output in PDF                                                                                                                                                                                                                                                                                                        | Toomas Mölder        |
| 16.03.2017 | 2.16    | Added observer role to Chapters [2.1](#21-user-roles) and [2.2](#22-managing-the-users)                                                                                                                                                                                                                                                                                                                     | Tatu Repo            |
| 15.06.2017 | 2.17    | Added [Chapter 17](#18-federation) on federation                                                                                                                                                                                                                                                                                                                                                            | Olli Lindgren        |
| 25.09.2017 | 2.18    | Added chapter [16 Environmental Monitoring](#16-environmental-monitoring)                                                                                                                                                                                                                                                                                                                                   | Tomi Tolvanen        |
| 17.10.2017 | 2.19    | Added section [16.2 Limiting environmental monitoring remote data set](#162-limiting-environmental-monitoring-remote-data-set)                                                                                                                                                                                                                                                                              | Joni Laurila         |
| 05.03.2018 | 2.20    | Added terms and abbreviations reference, document links, moved concepts to terms and abbreviations.                                                                                                                                                                                                                                                                                                         | Tatu Repo            |
| 10.04.2018 | 2.21    | Update internal server certificate documentation.                                                                                                                                                                                                                                                                                                                                                           | Jarkko Hyöty         |
| 25.05.2018 | 2.22    | Update system parameters documentation.                                                                                                                                                                                                                                                                                                                                                                     | Jarkko Hyöty         |
| 15.11.2018 | 2.23    | Minor updates for Ubuntu 18.04                                                                                                                                                                                                                                                                                                                                                                              | Jarkko Hyöty         |
| 06.02.2019 | 2.24    | Minor updates on Security Server client registration in Chapters [4.4](#44-configuring-a-signing-key-and-certificate-for-a-connector-client) and [4.5](#45-registering-a-connector-client-in-the-dataspace-governance-authority).                                                                                                                                                                   | Petteri Kivimäki     |
| 15.03.2019 | 2.25    | Update documentation to cover REST service usage in chapter [6]                                                                                                                                                                                                                                                                                                                                             | Jarkko Hyöty         |
| 26.03.2019 | 2.26    | Added chapter on API keys [19](#19-management-rest-api)                                                                                                                                                                                                                                                                                                                                                     | Janne Mattila        |
| 16.04.2019 | 2.27    | Minor updates regarding REST services in chapter [6]                                                                                                                                                                                                                                                                                                                                                        | Petteri Kivimäki     |
| 30.06.2019 | 2.28    | Update the default connection type from HTTP to HTTPS in chapter [9]                                                                                                                                                                                                                                                                                                                                        | Petteri Kivimäki     |
| 01.07.2019 | 2.29    | Changing the Security Server Owner chapter added (Chapter [3.4](#34-changing-the-connector-owner))                                                                                                                                                                                                                                                                                                    | Petteri Kivimäki     |
| 14.08.2019 | 2.30    | Added automatic backups                                                                                                                                                                                                                                                                                                                                                                                     | Ilkka Seppälä        |
| 29.09.2019 | 2.31    | Added chapter [19.3](#193-correlation-id-http-header) on REST API correlation id                                                                                                                                                                                                                                                                                                                            | Janne Mattila        |
| 30.09.2019 | 2.32    | Added remote database migration guide                                                                                                                                                                                                                                                                                                                                                                       | Ilkka Seppälä        |
| 15.10.2019 | 2.33    | Updated REST services in chapter [6]                                                                                                                                                                                                                                                                                                                                                                        | Ilkka Seppälä        |
| 04.11.2019 | 2.34    | Added information about REST API request rate and size limits                                                                                                                                                                                                                                                                                                                                               | Janne Mattila        |
| 07.11.2019 | 2.35    | Add more information about service descriptions to chapter [6]                                                                                                                                                                                                                                                                                                                                              | Ilkka Seppälä        |
| 05.12.2019 | 2.36    | Add information about timestamping failover capabilities in chapter [10.3](#103-managing-the-timestamping-services)                                                                                                                                                                                                                                                                                         | Petteri Kivimäki     |
| 24.02.2020 | 2.37    | Updated notes about key caching after changing internal TLS key and certificate [10.4](#104-changing-the-internal-tls-key-and-certificate)                                                                                                                                                                                                                                                                  | Caro Hautamäki       |
| 26.03.2020 | 2.38    | Added chapter on updating API keys [19.1.3](#1913-updating-api-keys)                                                                                                                                                                                                                                                                                                                                        | Petteri Kivimäki     |
| 30.03.2020 | 2.39    | Added description of pre-restore backups                                                                                                                                                                                                                                                                                                                                                                    | Ilkka Seppälä        |
| 01.04.2020 | 2.40    | Added notes about IP whitelists for REST API                                                                                                                                                                                                                                                                                                                                                                | Janne Mattila        |
| 03.06.2020 | 2.41    | Updated audit logging description                                                                                                                                                                                                                                                                                                                                                                           | Janne Mattila        |
| 05.06.2020 | 2.42    | Added chapter about validation errors [19.4](#194-validation-errors)                                                                                                                                                                                                                                                                                                                                        | Caro Hautamäki       |
| 25.06.2020 | 2.43    | Update environmental and operational monitoring JMXMP details                                                                                                                                                                                                                                                                                                                                               | Petteri Kivimäki     |
| 08.07.2020 | 2.44    | Update chapter on access rights [7](#7-access-rights)                                                                                                                                                                                                                                                                                                                                                       | Petteri Kivimäki     |
| 30.07.2020 | 2.45    | Added mention about proxy_ui_api.log to [17 Logs and System Services](#17-logs-and-system-services)                                                                                                                                                                                                                                                                                                         | Janne Mattila        |
| 10.08.2020 | 2.46    | Added mention about unit start rate limits to [17.1 System Services](#171-system-services)                                                                                                                                                                                                                                                                                                                  | Janne Mattila        |
| 21.09.2020 | 2.47    | Added a validation error example to [19.4 Validation errors](#194-validation-errors)                                                                                                                                                                                                                                                                                                                        | Caro Hautamäki       |
| 29.09.2020 | 2.48    | Update chapters [3](#3-connector-registration), [4](#4-connector-clients), [6](#6-x-road-services), [7](#7-access-rights), [8](#8-local-access-right-groups) and [13](#13-back-up-and-restore) to match the new management API                                                                                                                                                                  | Tapio Jaakkola       |
| 30.09.2020 | 2.49    | Update chapters [3](#3-connector-registration), [5](#5-security-tokens-keys-and-certificates), [9](#9-communication-with-information-systems), [10](#10-system-parameters), [14](#14-diagnostics) and [17](#17-logs-and-system-services) to match the new management API                                                                                                                   | Caro Hautamäki       |
| 10.10.2020 | 2.50    | Corrections in Chapter [19 Management REST API](#19-management-rest-api)                                                                                                                                                                                                                                                                                                                                    | Janne Mattila        |
| 13.10.2020 | 2.51    | Added a section about the warning responses [19.5 Warning responses](#195-warning-responses)                                                                                                                                                                                                                                                                                                                | Caro Hautamäki       |
| 15.10.2020 | 2.52    | Added chapter [2.4 Managing API Keys](#24-managing-api-keys)                                                                                                                                                                                                                                                                                                                                                | Caro Hautamäki       |
| 22.10.2020 | 2.53    | Added reference to management REST API's OpenAPI description                                                                                                                                                                                                                                                                                                                                                | Petteri Kivimäki     |
| 01.12.2020 | 2.54    | Added endpoint for getting one API key to [19.1.2 Listing API keys](#1912-listing-api-keys)                                                                                                                                                                                                                                                                                                                 | Janne Mattila        |
| 25.02.2020 | 2.55    | Added information to find X-Road ID from conf backup file in chapter [13.2 Restore from the Command Line](#132-restore-from-the-command-line)                                                                                                                                                                                                                                                               | Karl Talumäe         |
| 31.05.2021 | 2.56    | Added information about backup archive contents and encryption                                                                                                                                                                                                                                                                                                                                              | Andres Allkivi       |
| 23.06.2021 | 2.57    | Fix incorrect link in Chapter [3.1](#31-configuring-the-signing-key-and-certificate-for-the-connector-owner)                                                                                                                                                                                                                                                                                          | Petteri Kivimäki     |
| 11.08.2021 | 2.58    | Minor updates to backup archive contents and encryption                                                                                                                                                                                                                                                                                                                                                     | Petteri Kivimäki     |
| 13.08.2021 | 2.59    | Add documentation about message log archive grouping and encryption                                                                                                                                                                                                                                                                                                                                         | Jarkko Hyöty         |
| 25.08.2021 | 2.60    | Update X-Road references from version 6 to 7                                                                                                                                                                                                                                                                                                                                                                | Caro Hautamäki       |
| 31.08.2021 | 2.61    | Describe new messagelog and message archive functionality                                                                                                                                                                                                                                                                                                                                                   | Ilkka Seppälä        |
| 13.09.2021 | 2.62    | Added a new chapter about custom command line arguments [21](#21-adding-command-line-arguments)                                                                                                                                                                                                                                                                                                             | Caro Hautamäki       |
| 22.09.2021 | 2.63    | Update backup encryption instructions                                                                                                                                                                                                                                                                                                                                                                       | Jarkko Hyöty         |
| 05.10.2021 | 2.64    | Moved the chapter about command line arguments to the system parameters document                                                                                                                                                                                                                                                                                                                            | Caro Hautamäki       |
| 24.11.2021 | 2.65    | Updated anchors to match correct sections                                                                                                                                                                                                                                                                                                                                                                   | Raido Kaju           |
| 30.11.2021 | 2.66    | Added chapter about configuring account lockouts                                                                                                                                                                                                                                                                                                                                                            | Caro Hautamäki       |
| 09.12.2021 | 2.67    | Added instructions for ensuring user account security                                                                                                                                                                                                                                                                                                                                                       | Ilkka Seppälä        |
| 09.12.2021 | 2.68    | Updated chapter [22](#22-additional-security-hardening) and added information about password policies                                                                                                                                                                                                                                                                                                       | Caro Hautamäki       |
| 13.04.2022 | 2.69    | Updated max loggable body size parameter name to correct one                                                                                                                                                                                                                                                                                                                                                | Raido Kaju           |
| 03.05.2022 | 2.70    | Minor updates to system services                                                                                                                                                                                                                                                                                                                                                                            | Petteri Kivimäki     |
| 17.05.2022 | 2.71    | Updates to Diagnostics section, minor updates to backup encryption, message log database encryption and archive encryption and grouping                                                                                                                                                                                                                                                                     | Petteri Kivimäki     |
| 13.07.2022 | 2.72    | Updated chapter [21](#21-adding-command-line-arguments) and added `XROAD_MESSAGELOG_ARCHIVER_PARAMS` argument                                                                                                                                                                                                                                                                                               | Petteri Kivimäki     |
| 09.01.2023 | 2.73    | Improved chapter [9](#9-communication-with-information-systems)                                                                                                                                                                                                                                                                                                                                             | Andres Rosenthal     |
| 30.01.2023 | 2.74    | Updated chapter [13.3 Automatic Backups](#133-automatic-backups) to reflect recent configuration changes.                                                                                                                                                                                                                                                                                                   | Ričardas Bučiūnas    |
| 01.06.2023 | 2.75    | Update references                                                                                                                                                                                                                                                                                                                                                                                           | Petteri Kivimäki     |
| 31.05.2023 | 2.76    | Updated chapter [19.1.5 API key caching](#1915-api-key-caching) with additional configuration suggestions.                                                                                                                                                                                                                                                                                                  | Ričardas Bučiūnas    |
| 11.07.2023 | 2.77    | Minor updates                                                                                                                                                                                                                                                                                                                                                                                               | Petteri Kivimäki     |
| 12.07.2023 | 2.78    | Removed deprecated request.sizelimit.* and ratelimit.requests.* parameters                                                                                                                                                                                                                                                                                                                                  | Justas Samuolis      |
| 20.11.2023 | 2.79    | Added Security Server address change chapter                                                                                                                                                                                                                                                                                                                                                                | Justas Samuolis      |
| 08.12.2023 | 2.80    | Add a chapter about configuring a minimum required client Security Server version                                                                                                                                                                                                                                                                                                                           | Petteri Kivimäki     |
| 11.12.2023 | 2.81    | Add a chapter about LDAP over PAM configuration                                                                                                                                                                                                                                                                                                                                                             | Ričardas Bučiūnas    |
| 08.12.2023 | 2.82    | Disabled client state                                                                                                                                                                                                                                                                                                                                                                                       | Madis Loitmaa        |
| 26.03.2024 | 2.83    | Passing additional parameters to psql                                                                                                                                                                                                                                                                                                                                                                       | Ovidijus Narkevicius |
| 09.06.2024 | 2.84    | Acme related updates                                                                                                                                                                                                                                                                                                                                                                                        | Mikk-Erik Bachmann   |
| 12.06.2024 | 2.85    | Acme related updates                                                                                                                                                                                                                                                                                                                                                                                        | Petteri Kivimäki     |
| 16.09.2024 | 2.86    | Acme automatic renewal related updates                                                                                                                                                                                                                                                                                                                                                                      | Mikk-Erik Bachmann   |
| 28.10.2024 | 2.87    | Minor updates to remote database migration                                                                                                                                                                                                                                                                                                                                                                  | Eneli Reimets        |
| 08.11.2024 | 2.88    | Add EC key support for authentication and signing certificates                                                                                                                                                                                                                                                                                                                                              | Ovidijus Narkevicius |
| 17.12.2024 | 2.89    | Acme related updates                                                                                                                                                                                                                                                                                                                                                                                        | Mikk-Erik Bachmann   |
| 07.01.2025 | 2.90    | Updated references                                                                                                                                                                                                                                                                                                                                                                                          | Petteri Kivimäki     |
| 15.01.2025 | 2.91    | Minor updates                                                                                                                                                                                                                                                                                                                                                                                               | Petteri Kivimäki     |
| 29.01.2025 | 2.92    | Inactive token deletion                                                                                                                                                                                                                                                                                                                                                                                     | Eneli Reimets        |
| 07.02.2025 | 2.93    | Automatic certificate activation related updates                                                                                                                                                                                                                                                                                                                                                            | Mikk-Erik Bachmann   |
| 13.02.2025 | 2.94    | Add helper script for allocating memory for proxy service                                                                                                                                                                                                                                                                                                                                                   | Ovidijus Narkevicius |
| 09.03.2025 | 2.95    | Naming/Renaming subsystems                                                                                                                                                                                                                                                                                                                                                                                  | Ovidijus Narkevicius |
| 26.03.2025 | 2.96    | Syntax and styling                                                                                                                                                                                                                                                                                                                                                                                          | Pauline Dimmek       |
| 30.04.2025 | 2.97    | Added ACME challenge port environment variable toggle                                                                                                                                                                                                                                                                                                                                                       | Mikk-Erik Bachmann   |
| 20.05.2025 | 2.98    | Enabling/Disabling maintenance mode for the Security Server                                                                                                                                                                                                                                                                                                                                                 | Ovidijus Narkevicius |
| 18.06.2025 | 2.99    | ACME-related updates                                                                                                                                                                                                                                                                                                                                                                                        | Petteri Kivimäki     |
| 01.07.2025 | 2.100   | Added configuration notes for external op-monitor's gRPC                                                                                                                                                                                                                                                                                                                                                    | Mikk-Erik Bachmann   |
| 07.07.2025 | 2.101   | Added chapter on Security Server Traffic visualisation                                                                                                                                                                                                                                                                                                                                                      | Madis Loitmaa        |
| 11.11.2025 | 2.102   | Drop monitoring JMX interfaces                                                                                                                                                                                                                                                                                                                                                                              | Justas Samuolis      |
| 01.12.2025 | 2.103   | Added chapter on Security Server Connection Testing                                                                                                                                                                                                                                                                                                                                                         | Eneli Reimets        |
| 07.12.2025 | 2.104   | Added notes about CSR format preselection                                                                                                                                                                                                                                                                                                                                                                   | Madis Loitmaa        |
| 15.12.2025 | 2.105   | Added information about the handling of the ACME account keystore password                                                                                                                                                                                                                                                                                                                                  | Mikk-Erik Bachmann   |
| 29.01.2026 | 2.106   | Added information on how to delete a subsystem from the Security Server                                                                                                                                                                                                                                                                                                                                     | Raido Kaju           |
| 02.03.2026 | 2.107   | Fix broken link                                                                                                                                                                                                                                                                                                                                                                                             | Petteri Kivimäki     |
| 13.05.2026 | 2.108   | Correct tab placement for managing services                                                                                                                                                                                                                                                                                                                                                                 | Urmet Jänes          |
| 22.05.2026 | 2.109   | Added ACME automatic certificate renewal clarification in a clustered setup                                                                                                                                                                                                                                                                                                                                 | Mikk-Erik Bachmann   |
| 24.08.2026 | 2.110   | Removed the ACME account keystore password: the account key pair is now generated and stored in OpenBao automatically                                                                                                                                                                                                                                                                                       | Stefan Cvetkovski    |
| 29.09.2026 | 2.111   | Message log archive upload example script demo-upload.pl is no longer included in the Security Server packages                                                                                                                                                                                                                                                                                              | Eneli Reimets        |
| 13.10.2026 | 2.112   | Added the CA certificate exchange with an external operational monitoring daemon in section [15.3.3](#1533-exchanging-ca-certificates-with-an-external-operational-monitoring-daemon). Removed the outdated TLS certificate and gRPC keystore steps from section [15.3.1](#1531-installing-and-configuring-an-external-operational-monitoring-daemon)                                                       | Stefan Cvetkovski    |
| 19.10.2026 | 2.113   | Updated the Diagnostics traffic limits and the operational monitoring daemon endpoint parameters for gRPC                                                                                                                                                                                                                                                                                                   | Eneli Reimets        |
| 19.10.2026 | 2.114   | Added chapter [26](#26-managing-the-agreement-token-signing-key) on viewing and rotating the agreement token signing key                                                                                                                                                                                                                                                                                    | Andres Rosenthal     |
| 20.10.2026 | 2.115   | Added automatic rotation, key retention and the remote secret store requirements to chapter [26](#26-managing-the-agreement-token-signing-key)                                                                                                                                                                                                                                                              | Andres Rosenthal     |
| 05.11.2026 | 2.116   | Added section [7.4](#74-access-rights-over-the-dataspace-protocol) on when local group membership changes take effect over the dataspace protocol                                                                                                                                                                                                                                                           | Andres Rosenthal     |
| 06.11.2026 | 2.117   | Added section [15.2.3](#1523-connection-and-trust-between-the-connector-and-the-operational-monitoring-daemon) on the trust settings of the operational monitoring connection                                                                                                                                                                                                                         | Eneli Reimets        |
| 11.11.2026 | 2.118   | Added section [15.3.2](#1532-generating-the-tls-identity-of-an-external-operational-monitoring-daemon) on the file-based TLS identity of an external operational monitoring daemon.                                                                                                                                                                                                                         | Eneli Reimets        |
| 23.11.2026 | 2.119   | Restructured chapter [15](#15-operational-monitoring)                                                                                                                                                                                                                                                                                                                                                       | Eneli Reimets        |
| 30.11.2026 | 2.120   | Corrected the file name of the management UI and REST API log in [17 Logs and System Services](#17-logs-and-system-services)                                                                                                                                                                                                                                                                                | Justas Samuolis      |
| 01.12.2026 | 2.121   | Added chapter [27](#27-dataspace-publication) on publication states, host and mismatch status and re-identification, and the effect of an address change on the published values in section [10.1](#101-managing-the-connector-address)                                                                                                                                                               | Justas Samuolis      |
| 07.12.2026 | 2.122   | Updated the access rights of chapter [14](#14-diagnostics) and described the view without the connection test right in section [14.3](#143-connector-connection-testing)                                                                                                                                                                                                                              | Eneli Reimets        |
| 09.12.2026 | 2.123   | Described how the dataspace TLS certificate follows an address change in section [10.1](#101-managing-the-connector-address)                                                                                                                                                                                                                                                                          | Andres Rosenthal     |
| 11.12.2026 | 2.124   | Corrected the backup encryption settings in section [13.4](#134-backup-encryption-configuration): they are system parameters changed in the user interface, the REST API or with `db_property.sh`, not `local.ini` settings                                                                                                                                                                                 | Petteri Kivimäki     |
| 13.12.2026 | 2.125   | Updated the system services in [17.1 System Services](#171-system-services) to match X-Road 8. Updated [17.2 Logging configuration](#172-logging-configuration) and removed the remaining references to `xroad-addon-messagelog`                                                                                                                                                                         | Petteri Kivimäki     |
| 14.12.2026 | 2.126   | Updated terminology: Connector, Registry, Registry Proxy, Participant and Dataspace, and the quoted user interface labels                                                                                                                                                                                                                                                                                | Egidijus Milierius   |
| 14.12.2026 | 2.127   | Removed the system parameter `dataspace.identity-hub-url` from section [10.1](#101-managing-the-connector-address): the dataspace TLS certificate always names the registered address                                                                                                                                                                                                              | Andres Rosenthal           |
| 14.12.2026 | 2.128   | Reviewed the guide against X-Road 8 and corrected outdated statements, including the title banner and the Security Server Installation Guide reference in the references list                                                                                                                                                                                                                             | Marc David           |
| 21.12.2026 | 2.129   | The log files in [17.1 System Services](#171-system-services) are named after the services: `confclient.log`, `opmonitor.log`, `auxiliary-service.log`, `clientproxy-access.log`, `serverproxy-access.log` and `proxy-ui-api-access.log` | Justas Samuolis      |
| 23.12.2026 | 2.130   | Updated the references to the X-Road 8: System Parameters User Guide                                                                                                                                                                     | Eneli Reimets        |
| 30.12.2026 | 2.131   | Described the logging of SOAP attachments in sections [11.1.2](#1112-logging-parameters) and [11.1.3](#1113-message-log-encryption) | Petteri Kivimäki     |
| 30.12.2026 | 2.132   | Described the initial configuration wizard in section [2.5](#25-initial-configuration)                                                                                                                                                  | Eneli Reimets        |
## Table of Contents <!-- omit in toc -->

<!-- toc -->
<!-- vim-markdown-toc GFM -->

- [License](#license)
- [1 Introduction](#1-introduction)
  - [1.1 The X-Road Connector](#11-the-x-road-connector)
  - [1.2 Terms and abbreviations](#12-terms-and-abbreviations)
  - [1.3 References](#13-references)
- [2 User Management](#2-user-management)
  - [2.1 User Roles](#21-user-roles)
  - [2.2 Managing the Users](#22-managing-the-users)
    - [2.2.1 Adding and Removing Users](#221-adding-and-removing-users)
  - [2.3 LDAP user authentication](#23-ldap-user-authentication)
    - [2.3.1 Setting up LDAP User Authentication for X-Road Connector using SSSD](#231-setting-up-ldap-user-authentication-for-x-road-connector-using-sssd)
  - [2.4 Managing API Keys](#24-managing-api-keys)
    - [2.4.1 Creating a new API key](#241-creating-a-new-api-key)
    - [2.4.2 Editing the roles of an API key](#242-editing-the-roles-of-an-api-key)
    - [2.4.3 Revoking an API key](#243-revoking-an-api-key)
  - [2.5 Initial Configuration](#25-initial-configuration)
- [3 Connector Registration](#3-connector-registration)
  - [3.1 Configuring the Signing Key and Certificate for the Connector Owner](#31-configuring-the-signing-key-and-certificate-for-the-connector-owner)
    - [3.1.1 Generating a Signing Key and Certificate Signing Request](#311-generating-a-signing-key-and-certificate-signing-request)
    - [3.1.2 Importing a Certificate from the Local File System](#312-importing-a-certificate-from-the-local-file-system)
    - [3.1.3 Importing a Certificate from a Security Token](#313-importing-a-certificate-from-a-security-token)
    - [3.1.4 Ordering the Signing Certificate from the ACME server](#314-ordering-the-signing-certificate-from-the-acme-server)
  - [3.2 Configuring the Authentication Key and Certificate for the Connector](#32-configuring-the-authentication-key-and-certificate-for-the-connector)
    - [3.2.1 Generating an Authentication Key](#321-generating-an-authentication-key)
    - [3.2.2 Generating a Certificate Signing Request for an Authentication Key](#322-generating-a-certificate-signing-request-for-an-authentication-key)
    - [3.2.3 Importing an Authentication Certificate from the Local File System](#323-importing-an-authentication-certificate-from-the-local-file-system)
    - [3.2.4 Ordering the Authentication Certificate from the ACME server](#324-ordering-the-authentication-certificate-from-the-acme-server)
  - [3.3 Registering the Connector in the Dataspace Governance Authority](#33-registering-the-connector-in-the-dataspace-governance-authority)
    - [3.3.1 Registering an Authentication Certificate](#331-registering-an-authentication-certificate)
  - [3.4 Changing the Connector Owner](#34-changing-the-connector-owner)
- [4 Connector Clients](#4-connector-clients)
  - [4.1 Connector Client States](#41-connector-client-states)
  - [4.2 Adding a Connector Client](#42-adding-a-connector-client)
  - [4.3 Adding a Connector Participant Subsystem](#43-adding-a-connector-participant-subsystem)
  - [4.4 Configuring a Signing Key and Certificate for a Connector Client](#44-configuring-a-signing-key-and-certificate-for-a-connector-client)
  - [4.5 Registering a Connector Client in the Dataspace Governance Authority](#45-registering-a-connector-client-in-the-dataspace-governance-authority)
    - [4.5.1 Registering a Connector Client](#451-registering-a-connector-client)
  - [4.6 Deleting a Client from the Connector](#46-deleting-a-client-from-the-connector)
    - [4.6.1 Unregistering a Client](#461-unregistering-a-client)
    - [4.6.2 Deleting a Client](#462-deleting-a-client)
  - [4.7 Disabling Client Subsystem Temporarily](#47-disabling-client-subsystem-temporarily)
    - [4.7.1 Disabling Client Subsystem](#471-disabling-client-subsystem)
    - [4.7.2 Enabling Client Subsystem](#472-enabling-client-subsystem)
  - [4.8 Renaming Client Subsystem](#48-renaming-client-subsystem)
  - [4.9 Deleting Client Subsystem](#49-deleting-client-subsystem)
- [5 Security Tokens, Keys, and Certificates](#5-security-tokens-keys-and-certificates)
  - [5.1 Availability States of Security Tokens](#51-availability-states-of-security-tokens)
  - [5.2 Registration States of Certificates](#52-registration-states-of-certificates)
    - [5.2.1 Registration States of the Signing Certificate](#521-registration-states-of-the-signing-certificate)
    - [5.2.2 Registration States of the Authentication Certificate](#522-registration-states-of-the-authentication-certificate)
  - [5.3 Validity States of Certificates](#53-validity-states-of-certificates)
  - [5.4 Activating and Disabling the Certificates](#54-activating-and-disabling-the-certificates)
  - [5.5 Configuring and Registering an Authentication key and Certificate](#55-configuring-and-registering-an-authentication-key-and-certificate)
  - [5.6 Deleting a Certificate](#56-deleting-a-certificate)
    - [5.6.1 Unregistering an Authentication Certificate](#561-unregistering-an-authentication-certificate)
    - [5.6.2 Deleting a Certificate or a certificate Signing Request notice](#562-deleting-a-certificate-or-a-certificate-signing-request-notice)
  - [5.7 Deleting a Key](#57-deleting-a-key)
  - [5.8 Deleting an inactive Token](#58-deleting-an-inactive-token)
- [6 X-Road Services](#6-x-road-services)
  - [6.1 Adding a service description](#61-adding-a-service-description)
    - [6.1.1 SOAP](#611-soap)
    - [6.1.2 REST](#612-rest)
  - [6.2 Refreshing a service description](#62-refreshing-a-service-description)
  - [6.3 Enabling and Disabling a service description](#63-enabling-and-disabling-a-service-description)
  - [6.4 Changing the Address of a service description](#64-changing-the-address-of-a-service-description)
  - [6.5 Deleting a service description](#65-deleting-a-service-description)
  - [6.6 Changing the Parameters of a Service](#66-changing-the-parameters-of-a-service)
  - [6.7 Managing REST Endpoints](#67-managing-rest-endpoints)
  - [6.8 Configuring a Minimum Required Client Connector Version](#68-configuring-a-minimum-required-client-connector-version)
- [7 Access Rights](#7-access-rights)
  - [7.1 Changing the Access Rights of a Service](#71-changing-the-access-rights-of-a-service)
  - [7.2 Adding a Service Client](#72-adding-a-service-client)
  - [7.3 Changing the Access Rights of a Service Client](#73-changing-the-access-rights-of-a-service-client)
  - [7.4 Access Rights over the Dataspace Protocol](#74-access-rights-over-the-dataspace-protocol)
- [8 Local Access Right Groups](#8-local-access-right-groups)
  - [8.1 Adding a Local Group](#81-adding-a-local-group)
  - [8.2 Displaying and Changing the Members of a Local Group](#82-displaying-and-changing-the-members-of-a-local-group)
  - [8.3 Changing the description of a Local Group](#83-changing-the-description-of-a-local-group)
  - [8.4 Deleting a Local Group](#84-deleting-a-local-group)
- [9 Communication with Information Systems](#9-communication-with-information-systems)
  - [9.1 Communication with Service Consumer Information Systems](#91-communication-with-service-consumer-information-systems)
  - [9.2 Communication with Service Provider Information Systems](#92-communication-with-service-provider-information-systems)
  - [9.3 Managing Information System TLS Certificates](#93-managing-information-system-tls-certificates)
- [10 System Parameters](#10-system-parameters)
  - [10.1 Managing the Connector address](#101-managing-the-connector-address)
  - [10.2 Managing the Configuration Anchor](#102-managing-the-configuration-anchor)
  - [10.3 Managing the Timestamping Services](#103-managing-the-timestamping-services)
  - [10.4 Changing the Internal TLS Key and Certificate](#104-changing-the-internal-tls-key-and-certificate)
  - [10.5 Approved Certification Authorities](#105-approved-certification-authorities)
  - [10.6 Enable/Disable maintenance mode for the Connector](#106-enabledisable-maintenance-mode-for-the-connector)
  - [10.7 Changing a System Parameter](#107-changing-a-system-parameter)
- [11 Message Log](#11-message-log)
  - [11.1 Changing the Configuration of the Message Log](#111-changing-the-configuration-of-the-message-log)
    - [11.1.1 Common Parameters](#1111-common-parameters)
    - [11.1.2 Logging Parameters](#1112-logging-parameters)
    - [11.1.3 Message Log Encryption](#1113-message-log-encryption)
    - [11.1.4 Timestamping Parameters](#1114-timestamping-parameters)
    - [11.1.5 Archiving Parameters](#1115-archiving-parameters)
    - [11.1.6 Archive Files](#1116-archive-files)
    - [11.1.7 Archive Encryption and Grouping](#1117-archive-encryption-and-grouping)
  - [11.2 Transferring the Archive Files from the Connector](#112-transferring-the-archive-files-from-the-connector)
  - [11.3 Using a Remote Database](#113-using-a-remote-database)
- [12 Audit Log](#12-audit-log)
  - [12.1 Changing the Configuration of the Audit Log](#121-changing-the-configuration-of-the-audit-log)
  - [12.2 Archiving the Audit Log](#122-archiving-the-audit-log)
- [13 Back up and restore](#13-back-up-and-restore)
  - [13.1 Back up and Restore in the User Interface](#131-back-up-and-restore-in-the-user-interface)
  - [13.2 Restore from the Command Line](#132-restore-from-the-command-line)
  - [13.3 Automatic Backups](#133-automatic-backups)
  - [13.4 Backup Encryption Configuration](#134-backup-encryption-configuration)
  - [13.5 Verifying Backup Archive Consistency](#135-verifying-backup-archive-consistency)
- [14 Diagnostics](#14-diagnostics)
  - [14.1 Diagnostics Overview](#141-diagnostics-overview)
    - [14.1.1 Examine Connector Java version information](#1411-examine-connector-java-version-information)
    - [14.1.2 Examine Connector mail notification status information](#1412-examine-connector-mail-notification-status-information)
    - [14.1.3 Examine Connector services status information](#1413-examine-connector-services-status-information)
    - [14.1.4 Examine Connector encryption status information](#1414-examine-connector-encryption-status-information)
    - [14.1.5 Examine Connector proxy memory usage information](#1415-examine-connector-proxy-memory-usage-information)
    - [14.1.6 Download diagnostics report](#1416-download-diagnostics-report)
  - [14.2 Connector Traffic](#142-connector-traffic)
  - [14.3 Connector Connection Testing](#143-connector-connection-testing)
- [14.3.1 Testing the connection to the Registry](#1431-testing-the-connection-to-the-registry)
- [14.3.2 Testing the connection to other Connectors](#1432-testing-the-connection-to-other-connectors)
- [14.3.3 Testing the connection to Management Connector](#1433-testing-the-connection-to-management-connector)
- [15 Operational Monitoring](#15-operational-monitoring)
  - [15.1 Operational Monitoring Buffer](#151-operational-monitoring-buffer)
    - [15.1.1 Stopping the Collecting of Operational Data](#1511-stopping-the-collecting-of-operational-data)
    - [15.1.2 Enabling Operational Monitoring on a Connector](#1512-enabling-operational-monitoring-on-a-connector)
  - [15.2 Operational Monitoring Daemon](#152-operational-monitoring-daemon)
    - [15.2.1 Configuring the Health Statistics Period](#1521-configuring-the-health-statistics-period)
    - [15.2.2 Configuring the Parameters Related to Database Cleanup](#1522-configuring-the-parameters-related-to-database-cleanup)
    - [15.2.3 Connection and Trust Between the Connector and the Operational Monitoring Daemon](#1523-connection-and-trust-between-the-connector-and-the-operational-monitoring-daemon)
  - [15.3 External Operational Monitoring Daemon](#153-external-operational-monitoring-daemon)
    - [15.3.1 Installing and Configuring an External Operational Monitoring Daemon](#1531-installing-and-configuring-an-external-operational-monitoring-daemon)
    - [15.3.2 Generating the TLS Identity of an External Operational Monitoring Daemon](#1532-generating-the-tls-identity-of-an-external-operational-monitoring-daemon)
    - [15.3.3 Exchanging CA Certificates with an External Operational Monitoring Daemon](#1533-exchanging-ca-certificates-with-an-external-operational-monitoring-daemon)
    - [15.3.4 Switching Back to a Local Operational Monitoring Daemon](#1534-switching-back-to-a-local-operational-monitoring-daemon)
- [16 Environmental Monitoring](#16-environmental-monitoring)
  - [16.1 Usage via SOAP API](#161-usage-via-soap-api)
  - [16.2 Limiting environmental monitoring remote data set](#162-limiting-environmental-monitoring-remote-data-set)
- [17 Logs and System Services](#17-logs-and-system-services)
  - [17.1 System Services](#171-system-services)
  - [17.2 Logging configuration](#172-logging-configuration)
  - [17.3 Fault Detail UUID](#173-fault-detail-uuid)
- [18 Federation](#18-federation)
- [19 Management REST API](#19-management-rest-api)
  - [19.1 API key management operations](#191-api-key-management-operations)
    - [19.1.1 Creating new API keys](#1911-creating-new-api-keys)
    - [19.1.2 Listing API keys](#1912-listing-api-keys)
    - [19.1.3 Updating API keys](#1913-updating-api-keys)
    - [19.1.4 Revoking API keys](#1914-revoking-api-keys)
    - [19.1.5 API key caching](#1915-api-key-caching)
  - [19.2 Executing REST calls](#192-executing-rest-calls)
  - [19.3 Correlation ID HTTP header](#193-correlation-id-http-header)
  - [19.4 Validation errors](#194-validation-errors)
  - [19.5 Warning responses](#195-warning-responses)
- [20 Migrating to Remote Database Host](#20-migrating-to-remote-database-host)
- [21 Adding command line arguments](#21-adding-command-line-arguments)
  - [21.1 Updating Proxy Service's memory allocation command line arguments](#211-updating-proxy-services-memory-allocation-command-line-arguments)
- [22 Additional Security Hardening](#22-additional-security-hardening)
- [23 Passing additional parameters to psql](#23-passing-additional-parameters-to-psql)
- [24 Configuring ACME](#24-configuring-acme)
- [25 Migrating to EC Based Authentication and Signing Certificates](#25-migrating-to-ec-based-authentication-and-signing-certificates)
  - [25.1 Steps to Enable EC Based Certificates](#251-steps-to-enable-ec-based-certificates)
  - [25.2 Backwards Compatibility](#252-backwards-compatibility)
- [26 Managing the Agreement Token Signing Key](#26-managing-the-agreement-token-signing-key)
  - [26.1 Viewing the Signing Key Status](#261-viewing-the-signing-key-status)
  - [26.2 Rotating the Signing Key](#262-rotating-the-signing-key)
  - [26.3 Automatic Rotation](#263-automatic-rotation)
  - [26.4 Key Retention](#264-key-retention)
  - [26.5 Secret Store Requirements](#265-secret-store-requirements)
- [27 Dataspace Publication](#27-dataspace-publication)
  - [27.1 Publication States](#271-publication-states)
  - [27.2 Host Status and Mismatch Signals](#272-host-status-and-mismatch-signals)
  - [27.3 Viewing the Publication Status](#273-viewing-the-publication-status)
  - [27.4 Re-identification](#274-re-identification)

<!-- vim-markdown-toc -->
<!-- tocstop -->

## License

This document is licensed under the Creative Commons Attribution-ShareAlike 3.0 Unported License. To view a copy of this license, visit http://creativecommons.org/licenses/by-sa/3.0/

## 1 Introduction

This document describes the management and maintenance of an X-Road version 8 Connector.


### 1.1 The X-Road Connector

The main function of a Connector is to mediate requests in a way that preserves their evidential value.

The Connector is connected to the public Internet from one side and to the information system within the organization's internal network from the other side. In a sense, the Connector can be seen as a specialized application-level firewall that supports the SOAP and REST protocols; hence, it should be set up in parallel with the organization's firewall, which mediates other protocols.

The Connector is equipped with the functionality needed to secure the message exchange between a client and a service provider.

-   Messages transmitted over the public Internet are secured using digital signatures and encryption.

-   The service provider's Connector applies access control to incoming messages, thus ensuring that only those users that have signed an appropriate agreement with the service provider can access the data.

To increase the availability of the entire system, the service user's and service provider's Connectors can be set up in a redundant configuration as follows.

-   One service user can use multiple Connectors in parallel to perform requests.

-   If a service provider connects multiple Connectors to the network to provide the same services, the requests are load-balanced between the Connectors.

-   If one of the service provider's Connectors goes offline, the requests are automatically redirected to other available Connectors.

The Connector also depends on a Registry, which provides the global configuration.

### 1.2 Terms and abbreviations

See X-Road terms and abbreviations documentation \[[TA-TERMS](#Ref_TERMS)\].

### 1.3 References

1. <a id="Ref_ASiC" class="anchor"></a>\[ASiC\] ETSI TS 102 918, Electronic Signatures and Infrastructures (ESI); Associated Signature Containers (ASiC)

2. <a id="Ref_CRON" class="anchor"></a>\[CRON\] Quartz Scheduler CRON expression,  
    <http://www.quartz-scheduler.org/documentation/quartz-2.3.0/tutorials/tutorial-lesson-06.html>

3. <a id="Ref_INI" class="anchor"></a>\[INI\] INI file,  
    <http://en.wikipedia.org/wiki/INI_file>

4. <a id="Ref_JDBC" class="anchor"></a>\[JDBC\] Connecting to the Database,   
    <https://jdbc.postgresql.org/documentation/use/#connecting-to-the-database>

5. <a id="Ref_JSON" class="anchor"></a>\[JSON\] Introducing JSON,  
    <http://json.org/>

6. <a id="Ref_PR-MESS" class="anchor"></a>\[PR-MESS\] X-Road: Message Protocol v4.0. Document ID: [PR-MESS](../Protocols/pr-mess_x-road_message_protocol.md)

7. <a id="Ref_SPEC-AL" class="anchor"></a>\[SPEC-AL\] X-Road: Audit log events. Document ID: [SPEC-AL](../Architecture/spec-al_x-road_audit_log_events.md)

8. <a id="Ref_PR-OPMON" class="anchor"></a>\[PR-OPMON\] X-Road: Operational Monitoring Protocol. Document ID: [PR-OPMON](../OperationalMonitoring/Protocols/pr-opmon_x-road_operational_monitoring_protocol_Y-1096-2.md)

9. <a id="Ref_UG-OPMONSYSPAR" class="anchor"></a>\[UG-OPMONSYSPAR\] X-Road: Operational Monitoring System Parameters. Document ID: [PR-OPMONSYSPAR](../OperationalMonitoring/Manuals/ug-opmonsyspar_x-road_operational_monitoring_system_parameters_Y-1099-1.md)

10. <a id="Ref_IG-SS" class="anchor"></a>\[IG-SS\] X-Road: Security Server Installation Guide. Document ID: [IG-SS](ig-ss_x-road_v8_security_server_installation_guide.md)

11. <a id="Ref_PR-ENVMONMES" class="anchor"></a>\[PR-ENVMONMES\] X-Road: Environmental Monitoring Messages. Document ID: [PR-ENVMONMES](../EnvironmentalMonitoring/Monitoring-messages.md).

12. <a id="Ref_MONITORING_XSD" class="anchor"></a>\[MONITORING_XSD\] X-Road XML schema for monitoring extension. [monitoring.xsd](https://github.com/nordic-institute/X-Road/blob/develop/src/service/proxy/proxy-monitoring-api/src/main/resources/monitoring.xsd).

13. <a id="Ref_TERMS" class="anchor"></a>\[TA-TERMS\] X-Road Terms and Abbreviations. Document ID: [TA-TERMS](../terms_x-road_docs.md).

14. <a id="Ref_PR-META" class="anchor"></a>\[PR-META\] X-Road: Service Metadata Protocol. Document ID: [PR-META](../Protocols/pr-meta_x-road_service_metadata_protocol.md).

15. <a id="Ref_PR-MREST" class="anchor"></a>\[PR-MREST\] X-Road: Service Metadata Protocol for REST. Document ID: [PR-MREST](../Protocols/pr-mrest_x-road_service_metadata_protocol_for_rest.md).

16. <a id="Ref_UG-SYSPAR-8" class="anchor"></a>\[UG-SYSPAR-8\] X-Road 8: System Parameters User Guide. Document ID: [UG-SYSPAR-8](../Manuals/ug-syspar_x-road_v8_system_parameters.md).

17. <a id="Ref_REST_UI-API" class="anchor"></a>\[REST_UI-API\] X-Road Connector Admin API OpenAPI Specification, <https://github.com/nordic-institute/X-Road/blob/develop/src/security-server/openapi-model/src/main/resources/META-INF/openapi-definition.yaml>.

18. <a id="Ref_GnuPG" class="anchor"></a>\[GnuPG\] The GNU Privacy Guard, <https://gnupg.org>.

19. <a id="Ref_UG-SIGDOC" class="anchor"></a>\[UG-SIGDOC\] X-Road: Signed Document Download and Verification Manual. Document ID: [UG-SIGDOC](../Manuals/ug-sigdoc_x-road_signed_document_download_and_verification_manual.md).

20. <a id="Ref_ACME" class="anchor"></a>\[ACME\] RFC8555: Automatic Certificate Management Environment (ACME), <https://datatracker.ietf.org/doc/html/rfc8555>

21. <a id="Ref_ACME-ARI" class="anchor"></a>\[ACME-ARI\] draft-ietf-acme-ari-05:  Automated Certificate Management Environment (ACME) Renewal Information (ARI) Extension , <https://datatracker.ietf.org/doc/draft-ietf-acme-ari/>

## 2 User Management


### 2.1 User Roles

Connectors support the following user roles:

-   <a id="xroad-security-officer" class="anchor"></a>**Security Officer** (`xroad-security-officer`) is responsible for the application of the security policy and security requirements, including the management of key settings, keys, and certificates.

-   <a id="xroad-registration-officer" class="anchor"></a>**Registration Officer** (`xroad-registration-officer`) is responsible for the registration and removal of Connector clients.

-   <a id="xroad-service-administrator" class="anchor"></a>**Service Administrator** (`xroad-service-administrator`) manages the data of and access rights to services

-   <a id="xroad-system-administrator" class="anchor"></a>**System Administrator** (`xroad-system-administrator`) is responsible for the installation, configuration, and maintenance of the Connector.

-   <a id="xroad-securityserver-observer" class="anchor"></a>**Connector Observer** (`xroad-securityserver-observer`) can view the status of the Connector without having access rights to edit the configuration. This role can be used to offer users read-only access to the Connector admin user interface.

One user can have multiple roles and multiple users can be in the same role. Each role has a corresponding system group, created upon the installation of the system.

Henceforth each applicable section of the guide indicates, which user role is required to perform a particular action. For example:

**Access rights:** [Security Officer](#xroad-security-officer)

If the logged-in user does not have a permission to carry out a particular task, the button that would initiate the action is hidden (and neither is it possible to run the task using its corresponding keyboard combinations or mouse actions). Only the permitted data and actions are visible and available to the user.


### 2.2 Managing the Users

User management is carried out on the command line in root user permissions.

#### 2.2.1 Adding and Removing Users

To add a new user, enter the command:

```bash
adduser username
```

To grant permissions to the user you created, add it to the corresponding system groups, for example:

```bash
adduser username xroad-security-officer
adduser username xroad-registration-officer
adduser username xroad-service-administrator
adduser username xroad-system-administrator
adduser username xroad-securityserver-observer
```

To remove user permission, remove the user from the corresponding system group, for example:

```bash
deluser username xroad-security-officer
```

Modified user permissions are applied only after a user does a new login.

To remove a user, enter:

```bash
deluser username
```

### 2.3 LDAP user authentication

X-Road leverages PAM (Pluggable Authentication Modules) for user authentication, which facilitates LDAP integration.

**Prerequisites:**
- The LDAP server is properly configured and operational.
- The LDAP server is reachable from the Connector.

#### 2.3.1 Setting up LDAP User Authentication for X-Road Connector using SSSD

To configure LDAP user authentication on the X-Road Connector using SSSD, follow these steps:

1. **Install the SSSD Package**:
   - On Ubuntu systems, use the following command:
      ```shell
      sudo apt-get -y install sssd sssd-ldap
      ```
    - On RHEL systems, use the following command:
      ```shell
      sudo yum install -y sssd sssd-ldap
      ```

2. **Configure SSSD**:
    - Create and edit the `/etc/sssd/sssd.conf` file to set up the connection to your LDAP server with the following configurations:
        - `[sssd]`
        - `services = nss, pam`
        - `domains = LDAP`
        - `[domain/LDAP]`
        - `id_provider = ldap`
        - `auth_provider = ldap`
        - `chpass_provider = ldap`
        - `ldap_uri = ldap://<LDAP_SERVER_IP_OR_DNS>/`
        - `ldap_search_base = dc=example,dc=com`
        - `ldap_default_bind_dn = cn=admin,dc=example,dc=com`
        - `ldap_default_authtok_type = password`
        - `ldap_default_authtok = <BIND_PASSWORD>`
        - Ensure that the file permissions are secure:
          ```shell
          sudo chmod 600 /etc/sssd/sssd.conf
          ```
    - Replace placeholders like `<LDAP_SERVER_IP_OR_DNS>`, `<BIND_PASSWORD>`, authentication parameters, etc., with actual values specific to your LDAP setup.

3. **Modify NSS Configuration**:
    - Update the `/etc/nsswitch.conf` file to include SSSD as a source for user and group information:
      ```conf
      passwd:         sss files
      group:          sss files
      shadow:         sss files
      ```
   Note: This step is typically automated by the installation process.

4. **Map LDAP Groups to X-Road Roles** (Optional):
    - If LDAP groups do not align with X-Road's requirements, map them to X-Road roles with one role mapping configuration property per role. These properties do not appear in the **System Parameters** view, so set them with the script `/usr/share/xroad/scripts/db_property.sh`, for example:
      ```bash
      sudo /usr/share/xroad/scripts/db_property.sh set --yes -- xroad.proxy-ui-api.complementary-user-role-mappings.xroad-security-officer ldap_group1,ldap_group2
      sudo /usr/share/xroad/scripts/db_property.sh set --yes -- xroad.proxy-ui-api.complementary-user-role-mappings.xroad-service-administrator ldap_group3,ldap_group4
      ```
    - Replace `ldap_group1`, `ldap_group2`, etc., with actual LDAP group names that correspond to X-Road roles. Set the property as described in Section [10.7](#107-changing-a-system-parameter) and restart the `xroad-proxy-ui-api` service.

5. **Enable and Start SSSD Service**:
    - Enable and start the SSSD service to apply the changes:
      ```shell
      sudo systemctl enable sssd
      sudo systemctl start sssd
      ```

6. **Restart X-Road Services**:
    - Restart the `xroad-proxy-ui-api` service to apply the changes:
      ```shell
      sudo systemctl restart xroad-proxy-ui-api
      ```

### 2.4 Managing API Keys

API keys are used to authenticate API calls to Connector's management REST API. API keys are associated with roles that define the permissions granted to the API key. If the API key is lost, it can be revoked.

#### 2.4.1 Creating a new API key

**Access rights**

-   All activities: [System Administrator](#xroad-system-administrator)

1.  In the main menu, select **Keys and certificates**.

2.  In the opening view, select **API Keys**.

3.  In the opening view, click **Create API key**. In the wizard that opens:

    1. Select the roles to associate with the API key. Click **Create Key**.

    2. The API key, API key ID and assigned roles appear in the view. **The API key appears only this once, so save it in a secure location**. Click **Finish**.

#### 2.4.2 Editing the roles of an API key

**Access rights**

-   All activities: [System Administrator](#xroad-system-administrator)

1.  In the main menu, select **Keys and certificates**.

2.  In the opening view, select **API Keys**.

3.  In the opening view, in the API key list, locate the API key you want to edit and click **Edit** at the end of the API key row. In the dialog that opens

    1. Select the roles to associate with the API key. Click **Save**.

#### 2.4.3 Revoking an API key

**Access rights**

-   All activities: [System Administrator](#xroad-system-administrator)

1.  In the main menu, select **Keys and certificates**.

2.  In the opening view, select **API Keys**.

3.  In the opening view, in the API key list, locate the API key you want to revoke and click **Revoke key** at the end of the API key row. In the dialog that opens click **Yes**.


### 2.5 Initial Configuration

**Access rights:** [System Administrator](#xroad-system-administrator)

A new Connector must be configured once in the user interface before it can be used. The installation guides \[[IG-SS](#Ref_IG-SS)\] for Ubuntu and [IG-SS-RHEL-8](ig-ss_x-road_v8_security_server_installation_guide_for_rhel.md) for RHEL end at this point. The initial configuration wizard sets the configuration anchor of the Registry, the owner Participant and the code of the Connector, and the PIN of the software token. When the wizard is finished, configure the keys and certificates of the Connector and register it, as described in chapter [3](#3-connector-registration).

The Connector owner is assumed to be a Participant that is already registered in the Registry.

The Registry's administrator provides the data in rows 1 to 3 of the following table. The person who installs the Connector chooses the data in rows 4 and 5.

| Ref | Example value                           | Explanation                                                   |
|-----|-----------------------------------------|---------------------------------------------------------------|
| 1   | `<configuration anchor file>`           | Configuration anchor of the Registry                          |
| 2   | `COM`                                   | Participant class of the Connector owner, in `DEV/COM/222`    |
| 3   | `222`                                   | Participant code of the Connector owner, in `DEV/COM/222`     |
| 4   | `SS1`                                   | Connector code, unique among the Connectors of the same owner |
| 5   | `<choose a PIN for the software token>` | PIN of the software token                                     |

To do the initial configuration, follow these steps.

1.  Open the address `https://SECURITYSERVER:4000/` in a Web browser and log in with a user account that has the System Administrator role. A user who does not have this role cannot do the initial configuration: the user interface shows the message "This Connector is currently not initialised, please contact an administrator to do the initial configuration" and logs the user out.

    The **Initial configuration** wizard opens.

2.  **Configuration Anchor** step. The wizard shows this step only if the Connector has no configuration anchor yet.

    2.1 Import the configuration anchor provided by the Registry's administrator: click **Upload** and select the anchor file (**row 1**).

    2.2 In the **Confirm configuration anchor details** dialog, compare the **Hash (SHA-224)** value with the value published by the Registry's administrator. The dialog also shows the **Generated** time of the anchor.

    **Verify the hash value of the anchor before you continue. A wrong anchor connects the Connector to a wrong Registry.**

    2.3 If the values match, click **Confirm** to answer "Continue with import?". The Connector downloads the global configuration and shows the notification "Configuration anchor uploaded". The step then shows the **Hash (SHA-224)** and **Generated** values of the imported anchor.

    2.4 Click **Continue**.

3.  **Owner Participant** step. Enter the following data.

    3.1 In the **Participant Class** list, select the class of the Connector owner (**row 2**). The list contains the Participant classes of the Registry's instance. If the list has only one class, the wizard selects it.

    3.2 In the **Participant Code** field, enter the code of the Connector owner (**row 3**).

    3.3 In the **Connector Code** field, enter the code that identifies this Connector (**row 4**). The code must be unique among all the Connectors of the same owner.

    When the Participant class and code are correct, the wizard shows the name of the Participant, as registered in the Registry, above the fields.

    The values must not contain the characters `:`, `/`, `;`, `%` and `\`. If the owner Participant or the Connector code is already set in the Connector, the field shows the existing value and cannot be changed.

    Click **Continue**. Click **Previous** to go back to the **Configuration Anchor** step. The button is available only if the wizard shows that step.

4.  **Token PIN** step.

    4.1 In the **PIN** field, enter the PIN of the software token (**row 5**). In the **Confirm PIN** field, enter the same PIN again.

    The software token holds the authentication keys of the Connector. The wizard shows the token PIN policy. The Connector enforces the policy only if the system parameter `xroad.signer.enforce-token-pin-policy` is `true` (see [UG-SYSPAR-8](ug-syspar_x-road_v8_system_parameters.md#67-signer-xroadsigner)). The policy requires a PIN of at least 10 ASCII characters from at least three character classes: lowercase letters, uppercase letters, digits and special characters.

    4.2 Select or clear **Enable token autologin**.

    4.3 Click **Submit**.

    If the Connector finds a condition that can be a mistake, for example **Participant is unregistered**, it shows a **Warning** dialog that lists the conditions. Check the entered data. Click **Continue** to accept the conditions and complete the initial configuration, or click **Cancel** to return to the wizard.

    Keep the PIN in a secure place. The private keys on the token cannot be used without the PIN, and the PIN is needed to log in to the token manually.

When the initial configuration is complete, the Connector shows the notification "Connector initialised" and opens the main view of the user interface.

**The PIN of the software token.** The Connector does not store the PIN in a file. The signer service keeps the PIN in the secret store of the Connector (OpenBao) while the token is logged in, and removes it when the token is logged out.

**Token autologin.**

-   If **Enable token autologin** is selected, the Connector sets the system parameter `xroad.signer.autologin.enabled` to `true` and logs in to the software token when the initial configuration is complete. The token is then ready for use without manual action.

-   If **Enable token autologin** is cleared, the Connector sets `xroad.signer.autologin.enabled` to `false`. The software token stays logged out after the initial configuration, and a user must log in to the token once as described in section [3.2.1](#321-generating-an-authentication-key) before using its keys.

A logged-in software token stays logged in after a restart of the signer service, because the PIN stays in the secret store until a user logs out of the token.


## 3 Connector Registration

To use a Connector for mediating (exchanging) messages, the Connector and its owner must be certified by a certification service provider approved by the Dataspace Governance Authority, and the Connector has to be registered in the Dataspace Governance Authority.


### 3.1 Configuring the Signing Key and Certificate for the Connector Owner

The signing keys used by the Connectors for signing X-Road messages can be stored on software or hardware based (a Hardware Security Module or a smartcard) security tokens, according to the security policy of the Dataspace.

Depending on the certification policy, the signing keys are generated either in the Connector or by the certification service provider. Sections [3.1.1](#311-generating-a-signing-key-and-certificate-signing-request) and [3.1.2](#312-importing-a-certificate-from-the-local-file-system) describe the actions necessary to configure the signing key and certificate in case the key is generated in the Connector. Section [3.1.3](#313-importing-a-certificate-from-a-security-token) describes the importing of the signing key and certificate in case the key is generated by the certification service provider.

The token name color and the status chip are explained in Section [5.1](#51-availability-states-of-security-tokens).


#### 3.1.1 Generating a Signing Key and Certificate Signing Request

**Access rights:**

-   All activities: [Security Officer](#xroad-security-officer)

-   All activities except logging into the key device: [Registration Officer](#xroad-registration-officer)

-   Logging in to the key device: [System Administrator](#xroad-system-administrator)

To generate a Signing key and a Certificate Signing Request, follow these steps.

1.  In the main menu, select **Keys and certificates**.

2.  If you are using a hardware security token, ensure that the device is connected to the Connector. The device information must be displayed in the **SIGN and AUTH Keys** table.

3.  To log in to the token, click **Log in** on the token's row in the table and enter the PIN code. Once the correct PIN is entered, the **Log in** button changes to **Log out**.

4.  To generate a signing key and CSR for it, expand the token's information by clicking the caret next to the token name and click **Add key**. In the wizard that opens

    1. Define a label for the newly created signing key (not mandatory) and click **Next**.

    2. In the dialog page that opens

       1. Select the certificate usage policy from the **Usage** drop down list (SIGNING for signing certificates)

       2. Select the Participant the certificate will be issued for from the **Client** drop-down list

       3. Select the issuer of the certificate from the **Certification Service** drop-down list

       4. Select the format of the certificate signing request (PEM or DER) from the **CSR Format** drop-down list, according to the certification service provider's requirements

          Note: If the global configuration specifies a preferred CSR format for the selected Certification Service, that format is preselected and the CSR Format field is read-only.

       5. Click **Next**

    3. In the dialog that opens

       1. Review the certificate owner's information that will be included in the CSR and fill in the empty fields, if needed

       2. Click **Generate CSR**

       3. Click **Done**

After the generation of the CSR, a "Request" record is added under the key's row in the table, indicating that a certificate signing request has been created for this key. The record is added even if the request file was not saved to the local file system.

**To certify the signing key, transmit the certificate signing request to the approved certification service provider and accept the signing certificate created from the certificate signing request.**


#### 3.1.2 Importing a Certificate from the Local File System

**Access rights:** [Security Officer](#xroad-security-officer), [Registration Officer](#xroad-registration-officer)

To import the signing certificate to the Connector, follow these steps.

1.  In the main menu, select **Keys and certificates**.

2.  Show more details about a token by clicking the caret next to the token name.

3.  Click **Import cert.**.

4.  Locate the certificate file from the local file system and click **OK**. After importing the certificate, the "Request" record under the signing key's row is replaced with the information from the imported certificate. By default, the signing certificate is imported in the "Registered" state.


#### 3.1.3 Importing a Certificate from a Security Token

**Access rights:** [Security Officer](#xroad-security-officer), [Registration Officer](#xroad-registration-officer)

To import a certificate from a security token, follow these steps.

1.  In the main menu, select **Keys and certificates**.

2.  Show more details about a token by clicking the caret next to the token name.

3.  Make sure that a key device containing the signing key and the signing certificate is connected to the Connector. The device and the keys and certificates stored on the device must be displayed in the **SIGN and AUTH Keys** view.

4.  To log in to the security token, click **Log in** on the token's row in the table and enter the PIN. Once the correct PIN is entered, the **Log in** button changes to **Log out**.

5.  Click the **Import cert.** button on the row of the certificate. By default, the certificate is imported in the "Registered" state.

#### 3.1.4 Ordering the Signing Certificate from the ACME server

If an approved CA supports ACME, then an alternative to creating the CSR, sending it to be signed by the CA by some outside means and later importing it manually, is to order the certificate from the ACME server of the CA. In this case all these steps are done automatically. To do this:

1. Start the same way as in Section [3.1.1](#311-generating-a-signing-key-and-certificate-signing-request)

2. In step 4.ii.c choose a **Certification Service** that supports ACME.

3. Some Certification Services require their ACME Server account to be bound to an external account for added security. If that is the case, the chosen **Client** in step 4.ii.b needs to have external account credentials configured in the `xroad.acme` configuration property (see section [24. Configuring ACME](#24-configuring-acme)).

4. In step 4.iii make sure the **SAN** field has the correct DNS name. This is used by the ACME server to check that the Participant owns the domain the certificate is ordered for.

5. Press the **Order Certificate** button. This will generate the CSR similarly to the **Generate CSR** button and also order the certificate from the ACME Server. When the order is successful, then certificate is returned and imported to the new key automatically.

Signing Certificate can also be ordered with an already existing CSR. For that follow these steps.

1. In the main menu, select **Keys and certificates**

2. Show more details about a token by clicking the caret next to the token name.

3. On the row of the desired signing key, click **Order Certificate**. This link is only shown if the CSR has been generated beforehand and there are Certification Authorities available that support ACME and use the same Certificate Profile that the CSR was created with.

4. In the dialog that opens select the issuer of the certificate from the **Certification Service** drop-down list.

5. Click **Order**. When the order succeeds, the certificate is downloaded and imported to the chosen key automatically.


### 3.2 Configuring the Authentication Key and Certificate for the Connector

The token name color and the status chip are explained in Section [5.1](#51-availability-states-of-security-tokens).


#### 3.2.1 Generating an Authentication Key

**Access rights**

-   All activities: [Security Officer](#xroad-security-officer)

-   Logging in to the key device: [System Administrator](#xroad-system-administrator)

**The Connector's authentication keys can only be generated on software security tokens.**

1.  In the main menu, select **Keys and certificates**.

2.  To log in to the software token, click **Log in** on the token's row in the table and enter the token's PIN code. Once the correct PIN is entered, the **Log in** button changes to **Log out**.

3.  Show more details about the token by clicking the caret next to the token name.

4.  To generate an authentication key and CSR for it, click the **Add key** button below the token row. In the wizard that opens

    1. Define a label for the newly created authentication key (not mandatory) and click **Next**.

    2. In the dialog page that opens

       1. Select the certificate usage policy from the **Usage** drop down list (AUTHENTICATION for authentication certificates)

       2. Select the issuer of the certificate from the **Certification Service** drop-down list

       3. Select the format of the certificate signing request (PEM or DER) from the **CSR Format** drop-down list, according to the certification service provider's requirements

          Note: If the global configuration specifies a preferred CSR format for the selected Certification Service, that format is preselected and the CSR Format field is read-only.

       4. Click **Next**

    3. In the dialog that opens

       1. Review the certificate owner's information that will be included in the CSR and fill in the empty fields, if needed

       2. Click **Generate CSR**

       3. Click **Done**


#### 3.2.2 Generating a Certificate Signing Request for an Authentication Key

**Access rights:** [Security Officer](#xroad-security-officer)

To generate a certificate signing request (CSR) for the authentication key, follow these steps.

1.  In the main menu, select **Keys and certificates**.

2.  Show more details about a token by clicking the caret next to the token name.

3.  On the row of the desired key, click **Generate CSR**. In the dialog that opens

    1.   Select the certificate usage policy from the **Usage** drop down list (AUTH for authentication certificates);

    2.  select the issuer of the certificate from the **Certification Service** drop-down list;

    3.  select the format of the certificate signing request (PEM or DER), according to the certification service provider's requirements

        Note: If the global configuration specifies a preferred CSR format for the selected Certification Service, that format is preselected and the CSR Format field is read-only.

    4.  click **Next**;

4.  In the form that opens, review the information that will be included in the CSR and fill in the empty fields, if needed.

5.  Click **Generate CSR** to complete the generation of the CSR and save the prompted file to the local file system.

    1. Or click **Order Certificate** to also use the CSR to immediately make an order to the ACME server if the chosen Certification Service supports it.

6. Click **Done**

After the generation of the CSR, a "Request" record is added under the key's row in the table, indicating that a certificate signing request has been created for this key. The record is added even if the request file was not saved to the local file system. (In case of a successful ACME order, the certificate will also be imported to the Connector and be shown under the key's row instead of the CSR.)

**To certify the authentication key, transmit the certificate signing request to the approved certification service provider and accept the authentication certificate created from the certificate signing request.**


#### 3.2.3 Importing an Authentication Certificate from the Local File System

**Access rights:** [Security Officer](#xroad-security-officer)

To import the authentication certificate to the Connector, follow these steps.

1.  In the main menu, select **Keys and certificates**.

2.  Show more details about a token by clicking the caret next to the token name.

3.  Click **Import cert.**.

4.  Locate the certificate file from the local file system and click **OK**. After importing the certificate, the "Request" record under the authentication key's row is replaced with the information from the imported certificate. By default, the certificate is imported in the "Saved" (see Section [5.2.2](#522-registration-states-of-the-authentication-certificate)) and "Disabled" states (see Section [5.3](#53-validity-states-of-certificates)).


#### 3.2.4 Ordering the Authentication Certificate from the ACME server

If an approved CA supports ACME, then an alternative to creating the CSR, sending it to be signed by the CA by some outside means and later importing it manually, is to order the certificate from the ACME server of the CA. In this case all these steps are done automatically. To do this:

1. Start the same way as in Section [3.2.1](#321-generating-an-authentication-key) or [3.2.2](#322-generating-a-certificate-signing-request-for-an-authentication-key).

2. Choose a **Certification Service** that supports ACME.

3. Some Certification Services require their ACME Server account to be bound to an external account for added security. If that is the case, the Connector owner needs to have external account credentials configured in the `xroad.acme` configuration property (see section [24. Configuring ACME](#24-configuring-acme)).

4. On the CSR fields page make sure the **CN** field (and **SAN** if present) field has the correct DNS name. This is used by the ACME server to check that the Participant owns the domain the certificate is ordered for.

5. Press the **Order Certificate** button. This will generate the CSR similarly to the **Generate CSR** button and also order the certificate from the ACME Server. When the order is successful, then certificate is returned and imported to the new key automatically.

Authentication Certificate can also be ordered with an already existing CSR. For that follow these steps.

1. In the main menu, select **Keys and certificates**

2. Show more details about a token by clicking the caret next to the token name.

3. On the row of the desired authentication key, click **Order Certificate**. This link is only shown if the CSR has been generated beforehand and there are Certification Authorities available that support ACME and use the same Certificate Profile that the CSR was created with.

4. In the dialog that opens select the issuer of the certificate from the **Certification Service** drop-down list.

5. Click **Order**. When the order succeeds, the certificate is downloaded and imported to the chosen key automatically.

### 3.3 Registering the Connector in the Dataspace Governance Authority

To register the Connector in the Dataspace Governance Authority, the following actions must be completed.

-   The authentication certificate registration request must be submitted from the Connector (see [3.3.1](#331-registering-an-authentication-certificate)).

-   A request for registering the Connector must be submitted to the Dataspace Governance Authority according to the organizational procedures of the Dataspace.

-   The registration request must be approved by the Dataspace Governance Authority.


#### 3.3.1 Registering an Authentication Certificate

**Access rights:** [Security Officer](#xroad-security-officer)

The Connector's registration request is signed in the Connector with the server owner's signing key and the server's authentication key. Therefore, ensure that the corresponding certificates are imported to the Connector and are in a usable state (the tokens holding the keys are in logged in state and the OCSP status of the certificates is "good").

To submit an authentication certificate registration request, follow these steps.

1.  In the main menu, select **Keys and certificates**.

2.  Show more details about a token by clicking the caret next to the token name.

3.  Click **Register** at the end of the desired certificate row. Note that the certificate must be in "Saved" state.

4.  In the dialog that opens, enter the Connector's public DNS name or its external IP address and click **Add**.

On submitting the request, the message "Certificate registration request sent successfully" is displayed, and the authentication certificate's state is set to "Registration in progress".

After the Dataspace Governance Authority has accepted the registration, the registration state of the authentication certificate is set to "Registered" and the registration process is completed.

**Note:** If the registration request is rejected by the Dataspace Governance Authority, no automatic notification is sent to the Connector administrator and the authentication certificate remains in the "Registration in progress" state on the Connector. The Dataspace Governance Authority must notify the Connector administrator about the rejection of the request through an external channel, e.g., email.

After a rejected authentication certificate registration request, complete the following steps to send a new authentication certificate registration request:

1.  Unregister the authentication certificate (see [5.6.1](#561-unregistering-an-authentication-certificate)).
2.  Delete the authentication certificate (see [5.6.2](#562-deleting-a-certificate-or-a-certificate-signing-request-notice)).
3.  Import an authentication certificate from the local file system (see [3.2.3](#323-importing-an-authentication-certificate-from-the-local-file-system)).
4.  Register the authentication certificate (see [3.3.1](#331-registering-an-authentication-certificate)).

### 3.4 Changing the Connector Owner

**Access rights:** [Registration Officer](#xroad-registration-officer)

To change the Connector owner, two registered Owner Participants must be available. If a registered Participant is already available, jump directly to step 3.

To add a new Participant and change it to Owner Participant, the following actions must be completed.

1.  Add a new Owner Participant to the Connector

    1.1 On the **Clients** view, select **Add Participant**.

    1.2 In the opening wizard, select the new Owner Participant from the list of Connector clients.

    1.3 Add the selected Participant.

    Note: a Signing Key and Certificate must be configured for the new Owner Participant. If needed, the wizard automatically shows the dedicated steps for Key and Certificate configuration (see [3.1](#31-configuring-the-signing-key-and-certificate-for-the-connector-owner)) to collect the needed information.

2.  Register the new Participant

    2.1 On the **Clients** view, locate the new Participant in the Clients list and click **Register** in the corresponding row.

    2.2 In the opening dialog, click **Yes**. A registration request is sent to the Dataspace Governance Authority.

    Note: once the request is approved, the new Participant appears as "Registered" - it can be set as Owner Participant.

3.  Request a change of the Connector owner

    3.1 On the **Clients** view, locate the new Participant and click its name to open the Participant's detail view.

    3.2 In the detail view, click **Make Owner**.

    3.3 In the opening dialog, click **Make Owner**. An owner change request is sent to the Dataspace Governance Authority.

Once the owner change request is approved, the new Participant is automatically shown as the Connector Owner Participant. A new authentication key and certificate must then be configured for the new Connector owner (see [3.2](#32-configuring-the-authentication-key-and-certificate-for-the-connector)).

## 4 Connector Clients

**Important: to use or provide X-Road services, a Connector client needs to be certified by a certification service provider approved by the Dataspace Governance Authority, and the association between the client and the Connector used by the client must be registered at the Dataspace Governance Authority.**

**This section does not address managing the owner to a Connector.** The owner's information has been already added to the Connector upon the installation, and registered upon the Connector's registration. The owner's registration status can be looked up by selecting **Clients** on the main menu. In the list the item with text "(Owner)" after the name is Connector's owner. Before the registration of the Connector, the owner is in the "Saved" state and after the completion of the registration process, in the "Registered" state.

The registration of the Connector's owner does not extend to the owner's subsystems. The subsystems must be registered as individual clients.


### 4.1 Connector Client States

The Connector distinguishes between the following client states.

![](img/ug-ss_saved.svg) **Saved** – the client's information has been entered and saved into the Connector's configuration (see [4.2](#42-adding-a-connector-client)), but the association between the client and the Connector is not registered in the Dataspace Governance Authority. (If the association is registered in the Registry prior to the entry of data, the client will move to the "Registered" state upon data entry.) From this state, the client can move to the following states:

-   "Registration in progress", if a registration request for the client is submitted from the Connector (see [4.5.1](#451-registering-a-connector-client));

-   "Deleted", if the client's information is deleted from the Connector configuration (see [4.6.2](#462-deleting-a-client)).

![](img/ug-ss_registration_in_progress.svg) **Registration in progress** – a registration request for the client is submitted from the Connector to the Registry, but the association between the client and the Connector is not yet approved by the Dataspace Governance Authority. From this state, the client can move to the following states:

-   "Registered", if the association between the client and the Connector is approved by the Dataspace Governance Authority (see [4.5.1](#451-registering-a-connector-client));

-   "Deletion in progress", if a client deletion request is submitted from the Connector (see [4.6.1](#461-unregistering-a-client)).

![](img/ug-ss_registered.svg) **Registered** – the association between the client and the Connector has been approved in the Dataspace Governance Authority. In this state, the client can provide and use X-Road services (assuming all other prerequisites are fulfilled). From this state, the client can move to the following states:

-   "Global error", if the association between the client and the Connector has been revoked by the Dataspace Governance Authority;

-   "Deletion in progress", if a client deletion request is submitted from the Connector (see [4.6.1](#461-unregistering-a-client)).

-   "Disabling in progress", if a client disabling request is submitted from the Connector (see [4.7.1](#471-disabling-client-subsystem))

![](img/ug-ss_disabled.svg) **Disabled** - The association between the client and the Connector is disabled temporarily (see [4.7](#47-disabling-client-subsystem-temporarily)). From this state the client can move to the following states:

- "Enabling in progress", if client enabling request is submitted from the Connector (see [4.7.2](#472-enabling-client-subsystem))
- "Deletion in progress", if a client deletion request is submitted from the Connector (see [4.6.1](#461-unregistering-a-client)).

![](img/ug-ss_disabling_in_progress.svg) **Disabling in progress** - a request is made from Connector to disable client subsystem temporarily, but it has not propagated yet through global configuration. Once the configuration is propagated, client enters the "Disabled" state.

![](img/ug-ss_enabling_in_progress.svg)  **Enabling in progress** - a request is made from Connector to enable client subsystem, but it has not propagated yet through global configuration. Once the configuration is propagated, client returns to "Registered" state.

![](img/ug-ss_global_error.svg) **Global error** – the association between the client and the Connector has been revoked in the Registry. From this state, the client can move to the following states:

-   "Registered", if the association between the client and the Connector has been restored in the Registry (e.g., the association between the client and the Connector was lost due to an error);

-   "Deleted", if the client's information is deleted from the Connector's configuration (see [4.6.2](#462-deleting-a-client)).

![](img/ug-ss_deletion_in_progress.svg) **Deletion in progress** – a client deletion request has been submitted from the Connector. From this state, the client can move to the following state:

-   "Deleted", if the client's information is deleted from the Connector's configuration (see [4.6.2](#462-deleting-a-client)).

**Deleted** – the client's information has been deleted from the Connector's configuration.


### 4.2 Adding a Connector Client

**Access rights:** [Registration Officer](#xroad-registration-officer)

Follow these steps.

1.  In the **Clients** view, click **Add client**.

2.  In the wizard that opens

    1. Client details page: Select an existing client from the Global list by pressing **Select Client** or specify the details of the Client to be added manually. Also renaming existing or adding name for new subsystem is possible by editing the value in the **Subsystem Name** field. The **Subsystem Name** field is shown only when the global configuration version is 5 or later. Click **Next**

    2. Token page: Select the token where you want to add the SIGN key for the new Client. Click **Next**

    3. Sign Key page: Define a label (optional) for the newly created SIGN key and click **Next**

    4. CSR details page: Select the Certification Authority (CA) that will issue the certificate in **Certification Service** field and format of the certificate signing request according to the CA's requirements in the **CSR Format** field. Click **Next**.

        Note: If the global configuration specifies a preferred CSR format for the selected Certification Service, that format is preselected and the CSR Format field is read-only.

    5. Generate CSR page: Fill in empty CSR fields as needed (like **Organization Name (O)** and **Subject Alternative Name (SAN)**) that are based on the certificate profile that the chosen CA uses, and click **Next**

       1. If the CA supports it, an ACME certificate order can be made with the generated CSR by checking the "**Order certificate from ACME Server with the generated CSR and import the returned certificate to the token.**" checkbox.

    6. Finish page: click **Submit** and the new client will be added to the Clients list and the new key and CSR (or certificate in case of ACME) will appear in the **Keys and certificates** view.

The new client is added to the list of Connector clients in the "Saved" state.

### 4.3 Adding a Connector Participant Subsystem

**Access rights:** [Registration Officer](#xroad-registration-officer)

Follow these steps.

1.  In the **Clients** view in the client list, locate the Participant you want to add a subsystem to and click **Add subsystem** at the end of the row.

2.  In the wizard that opens

    2.1. Select an existing subsystem from the Global list by pressing **Select Subsystem** or specify the **Subsystem Code** manually. Also renaming existing or adding name for new subsystem is possible by editing the value in the **Subsystem Name** field. The **Subsystem Name** field is shown only when the global configuration version is 5 or later.

    2.2. The **Register subsystem** checkbox is checked by default. Keep it checked to register the new subsystem at once, or clear it to only save the subsystem. Click **Add subsystem**.

    (2.3.) If the **Register subsystem** checkbox is checked, a dialog will appear asking whether you wish to register the subsystem immediately. In the dialog, click **Yes**.

If you confirm the registration, the new subsystem is added to the list of Connector clients in the "Registration in progress" state. If you do not register it, the new subsystem is added to the list in the "Saved" state.

### 4.4 Configuring a Signing Key and Certificate for a Connector Client

A signing key and certificate must be configured for the Connector client to sign messages exchanged over the X-Road. In addition, a signing key and certificate are required for registering a Connector client.

Certificates are not issued to subsystems; therefore, the certificate of the subsystem's owner (that is, a Participant) is used for the subsystem.

All particular Participant's subsystems that are registered in the same Connector use the same signing certificate for signing messages. Hence, if the Connector already contains the Participant's signing certificate, it is not necessary to configure a new signing key and/or certificate when adding a subsystem of that Participant.

The process of configuring the signing key and certificate for a Connector client is the same as for the Connector owner. The process is described in Section [3.1](#31-configuring-the-signing-key-and-certificate-for-the-connector-owner).


### 4.5 Registering a Connector Client in the Dataspace Governance Authority

To register a Connector client in the Dataspace Governance Authority, the following actions must be completed.

-   A signing key and certificate must be configured for the Participant that owns the subsystem to be registered as a the Connector client (see [4.4](#44-configuring-a-signing-key-and-certificate-for-a-connector-client)).

-   The Connector client registration request must be submitted from the Connector (see [4.5.1](#451-registering-a-connector-client)).

-   A request for registering the client must be submitted to the Dataspace Governance Authority according to the organizational procedures of the Dataspace.

-   The registration request must be approved by the Dataspace Governance Authority.


#### 4.5.1 Registering a Connector Client

**Access rights:** [Registration Officer](#xroad-registration-officer)

To submit a client registration request follow these steps.

1.  In the **Clients** view, click **Register** on the row of the client you want to register.

2.  Click **Yes** to submit the request.

On submitting the request, the message "Client registration request sent successfully" is displayed, and the client's state is set to "Registration in progress".

After the Dataspace Governance Authority has accepted the registration, the state of the client is set to "Registered" and the registration process is completed.

**Note:** If the registration request is rejected by the Dataspace Governance Authority, no automatic notification is sent to the Connector administrator and the client remains in the "Registration in progress" state on the Connector. The Dataspace Governance Authority must notify the Connector administrator about the rejection of the request through an external channel, e.g., email.

After a rejected client registration request, complete the following steps to send a new client registration request:

1.  Unregister the client (see [4.6.1](#461-unregistering-a-client)).
2.  Delete the client (see [4.6.2](#462-deleting-a-client)).
3.  Add a client (see [4.2](#42-adding-a-connector-client)) or a subsystem (see [4.3](#43-adding-a-connector-participant-subsystem)).
4.  Register the client (see [4.5.1](#451-registering-a-connector-client)).

### 4.6 Deleting a Client from the Connector

If a client is deleted from the Connector, all the information related to the client is deleted from the server as well – that is, the WSDLs, services, access rights, and, if necessary, the certificates.

When one of the clients is deleted, it is not advisable to delete the signing certificate if the certificate is used by other clients registered to the Connector, e.g., other subsystems belonging the same Participant as the deleted subsystem.

A client registered or submitted for registration in the Dataspace Governance Authority (indicated by the "Registered", "Registration in progress" or "Disabled" state) must be unregistered before it can be deleted. The unregistering event sends a Connector client deletion request from the Connector to the Registry.


#### 4.6.1 Unregistering a Client

**Access rights:** [Registration Officer](#xroad-registration-officer)

To unregister a client, follow these steps.

1.  In the **Clients** view click the name of client that you wish to remove from the server

2.  In the view that opens, click **Unregister** and then click **Yes**. The Connector automatically sends a client deletion request to the X-Road Registry, upon the receipt of which the association between the Connector and the client is revoked.

3.  Next, the message "Client unregistered" is displayed. Now the client is moved to the "Deletion in progress" state, wherein the client cannot mediate messages and cannot be registered again in the Dataspace Governance Authority.

**Note:** It is possible to unregister a registered client from the Registry without sending a deletion request through the Connector. In this case, the Connector's administrator responsible for the client must transmit a request containing information about the client to be unregistered to the Registry's administrator. If the client has been deleted from the Registry without a prior deletion request from the Connector, the client is shown in the "Global error" state in the Connector.


#### 4.6.2 Deleting a Client

**Access rights:** [Registration Officer](#xroad-registration-officer)

A Connector client can be deleted if its state is "Saved", "Global error" or "Deletion in progress". Clients that are in states "Registered" or "Registration in progress" need to be unregistered before they can be deleted (see Section [4.6.1](#461-unregistering-a-client)).

To delete a client, follow these steps.

1.  In the **Clients** view click the name of the client you wish to remove from the Connector.

2.  In the view that opens, click **Delete** and then click **Yes**. If there are no users for the signature key nor for the certificate associated then an option is presented to delete the client's certificates. To delete the certificates, click **Yes** again.


### 4.7 Disabling Client Subsystem Temporarily

Connector client subsystem in "Registered" state may be disabled temporarily for maintenance purposes.

When client subsystem is disabled in Connector it first enters "Disabling in progress" state. Once the state change is propagated through the global configuration, client subsystem enters the "Disabled" state.

Client subsystem in "Disabled" state may be enabled again. When it is enabled in the Connector it first enters "Enabling in progress" state.

Subsystem can use and provide X-Road services only in "Registered" state. Subsystem cannot be used while in "Disabled", "Disabling in progress" or "Enabling in progress" states.

#### 4.7.1 Disabling Client Subsystem

**Access rights:** [Registration Officer](#xroad-registration-officer)

Connector client subsystem can be disabled only in "Registered" state.

To disable client subsystem, follow these steps.

1.  In the **Clients** view click the name of the subsystem you wish to disable.

2.  In the view that opens, click **Disable** and then click **Yes** in the confirmation dialog.

Notice that if the Client Subsystem is provider of management services, then the **Disable** button is disabled.

#### 4.7.2 Enabling Client Subsystem

**Access rights:** [Registration Officer](#xroad-registration-officer)

Connector client subsystem can be enabled only in "Disabled" state.

To enable client subsystem, follow these steps.

1.  In the **Clients** view click the name of the subsystem you wish to enable.

2.  In the view that opens, click **Enable** and then click **Yes** in the confirmation dialog.


### 4.8 Renaming Client Subsystem

**Access rights:** [Registration Officer](#xroad-registration-officer)

To rename a client subsystem, follow these steps.

1.  In the **Clients** view click the name of subsystem that you wish to rename.

2.  In the view that opens, click **Edit**.

3.  In the dialog that opens, enter the name for the subsystem and click **Save**. The Connector automatically sends a client rename request to the X-Road Registry.

4.  Next, a subsystem is put into "Name change is submitted" state, which doesn't affect the subsystem functionality. Once the name change is propagated through the global configuration, subsystem name is updated.

**Note:** In case of "Registered" no additional renames are allowed for the subsystem while its rename isn't propagated through global configuration. Only exception is "Saved" subsystem in which case multiple renames are allowed, where the latest rename replaces the previous one and rename will be executed on client registration request using last provided name.

### 4.9 Deleting Client Subsystem

Deleting a client subsystem can be completed by following the steps described in section [4.6 Deleting a Client from the Connector](#46-deleting-a-client-from-the-connector). In this context, the subsystem is treated as a client (i.e., a client subsystem).

## 5 Security Tokens, Keys, and Certificates


### 5.1 Availability States of Security Tokens

**Notice that the colors were introduced in version 6.25.0**

To show the availability of a token, the **Keys and certificates** view colors the token's name and, for some states, adds a status chip with a label.

-   **Red** text and a status chip labeled **Not saved** – the token is connected to the Connector, but it has not been initialized and its information has not been saved to the Connector configuration. For example, a smartcard could be connected to the server, but the certificates on the smartcard may not have been imported to the server. The user cannot interact with the token or its content.

-   **Red** text and a status chip labeled **Blocked** – the token is available to the Connector and its information has been saved to the Connector's configuration, but the token is unavailable. The user cannot interact with the token or its content.

-   **Gray** text and a status chip labeled **Inactive** – the token is not available to the Connector. The user cannot interact with the token or its content.

-   **Black** text and a **Log in** button – the token is logged out. The user must log in to the token before interacting with its content.

-   **Black** text and a **Log out** button – the token is logged in. The user can interact with the token and its content.

**Caution:** The key device's and key's information is automatically saved to the configuration when a certificate associated with either of them is imported to the Connector, or when a certificate signing request is generated for the key. Similarly, the key device's and key's information is deleted from the Connector configuration automatically upon the deletion of the last associated certificate and/or certificate signing request.


### 5.2 Registration States of Certificates

Registration states indicate if and how a certificate can be used in the X-Road system. In the **Keys and certificates** view, a certificate's registration state is displayed in the **Status** column. A certificate that has been deleted from the server configuration no longer appears in the table; if it is still stored on a hardware token, the **Status** column instead shows **Only in token**.


#### 5.2.1 Registration States of the Signing Certificate

A Connector signing certificate is saved to the server configuration already in the **Registered** state; unlike an authentication certificate, it is never submitted to the X-Road Registry for registration.

-   **Registered** – the certificate has been imported to the Connector and saved to its configuration. A signing certificate in a "Registered" state can be used for signing X-Road messages.

If the signing certificate is deleted from the server configuration and it was stored on a soft token key, it no longer appears in the table. If it was stored on a hardware key device connected to the Connector, the certificate status shows a **red circle** and the text **Only in token**.


#### 5.2.2 Registration States of the Authentication Certificate

A Connector authentication certificate can be in one of the following registration states.

**Saved** – the certificate has been imported to the Connector and saved to its configuration, but the certificate has not been submitted for registration. From this state, the certificate can move to the following states:

-   "Registration in progress", if the authentication certificate registration request is sent from the Connector to the Registry (see [3.3.1](#331-registering-an-authentication-certificate));

-   it is removed from the table, if the authentication certificate's information is deleted from the Connector configuration (see Section [5.6](#56-deleting-a-certificate)).

**Registration in progress** – an authentication certificate registration request has been created and sent to the Registry, but the association between the certificate and the Connector has not yet been approved. From this state, the certificate can move to the following states:

-   "Registered", if the association between the authentication certificate and the Connector is approved by the Dataspace Governance Authority (see [3.3](#33-registering-the-connector-in-the-dataspace-governance-authority));

-   "Deletion in progress", if the certificate deletion request has been submitted to the Registry (see [5.6.1](#561-unregistering-an-authentication-certificate)). The user can force this state transition even if the sending of the authentication certificate deletion request fails.

**Registered** – the association between the authentication certificate and the Connector has been approved in the Registry. An authentication certificate in this state can be used to establish a secure data exchange channel for exchanging X-Road messages. From this state, the certificate can move to the following states:

-   "Global error", if the association between the authentication certificate and the Connector has been revoked in the Registry;

-   "Deletion in progress", if the certificate deletion request has been transmitted to the Registry (see [5.6.1](#561-unregistering-an-authentication-certificate)). The user can force this state transition even if the sending of the authentication certificate deletion request fails.

**Global error** – the association between the authentication certificate and the Connector has been revoked in the Registry. From this state, the certificate can move to the following states:

-   "Registered", if the association between the authentication certificate and the Connector has been restored in the Registry (e.g., the association between the client and the Connector was lost due to an error);

-   it is removed from the table, if the authentication certificate's information is deleted from the Connector configuration (see [5.6](#56-deleting-a-certificate)).

**Deletion in progress** – an authentication certificate deletion request has been created for the certificate and sent to the Registry. From this state, the certificate can be deleted. Once the certificate has been deleted from the Connector configuration, it no longer appears in the table; if it is still stored on a hardware token, the **Status** column shows **Only in token** instead.


### 5.3 Validity States of Certificates

Validity states indicate if and how a certificate can be used independent of the X-Road system. In the **Keys and certificates** view, the certificate's validity states are displayed in the **OCSP** column. Validity states (except "Disabled") are displayed for certificates that are in the "Registered" registration state.

A Connector certificate can be in one of the following validity states.

-   **Unknown** (validity information missing) – the certificate does not have a valid OCSP response (the OCSP response validity period is set by the Dataspace Governance Authority) or the last OCSP response was either "unknown" (the responder doesn't know about the certificate being requested) or an error.

-   **Suspended** – the last OCSP response about the certificate was "suspended".

-   **Good** (valid) – the last OCSP response about the certificate was "good". Only certificates in the "good" (valid) state can be used to sign messages or establish a connection between Connectors.

-   **Expired** – the certificate's validity end date has passed. The certificate is not active and OCSP queries are not performed about it.

-   **Revoked** – the last OCSP response about the certificate was "revoked". The certificate is not active and OCSP queries are not performed about it.

-   **Disabled** – the user has marked the certificate as disabled. The certificate is not active and OCSP queries are not performed about it.


### 5.4 Activating and Disabling the Certificates

**Access rights**

-   For authentication certificates: [Security Officer](#xroad-security-officer)

-   For signing certificates: [Security Officer](#xroad-security-officer), [Registration Officer](#xroad-registration-officer)

Disabled certificates are not used for signing messages or for establishing secure channels between Connectors (authentication). If a certificate is disabled, its status in the **OCSP** column in the **Keys and certificates** table is "Disabled". Certificate can be activated only when OCSP responses are valid.

To activate or disable a certificate, follow these steps.

1.  In the main menu, select **Keys and certificates**.

2.  Show more details about a token by clicking the caret next to the token name.

3.  To activate a certificate, click on the desired certificate's name.

    3.1 In the opening **Certificate** view, click **Activate**. To deactivate a certificate, click **Disable** in the **Certificate** view.


### 5.5 Configuring and Registering an Authentication key and Certificate

A Connector can have multiple authentication keys and certificates (e.g., during authentication key change).

The process of configuring another authentication key and certificate is described in Section [3.2](#32-configuring-the-authentication-key-and-certificate-for-the-connector).

The process of registering an authentication certificate is described in Section [3.3.1](#331-registering-an-authentication-certificate).


### 5.6 Deleting a Certificate

An authentication certificate registered or submitted for registration in the Dataspace Governance Authority (indicated by the "Registered" or "Registration in progress" state) must be unregistered before it can be deleted. The unregistering event sends an authentication certificate deletion request from the Connector to the Registry.


#### 5.6.1 Unregistering an Authentication Certificate

**Access rights:** [Security Officer](#xroad-security-officer)

To unregister an authentication certificate, follow these steps.

1.  In the main menu, select **Keys and certificates**.

2.  Show more details about a token by clicking the caret next to the token name.

3.  Click on an authentication certificate that is in the state "Registered" or "Registration in progress".

    3.1 In the opening **Certificate** view, click **Unregister**. In the opening **Unregister certificate** dialog, click **Yes**.

    Next, an authentication certificate deletion request is automatically sent to the X-Road Registry, upon the receipt of which the associated authentication certificate is deleted from the Registry. If the request was successfully sent, the message "Certificate unregistration request sent successfully" is displayed and the authentication certificate is moved to the "Deletion in progress" state. If the request cannot be sent, a dialog warns that unregistering the certificate failed and asks whether to continue with deleting the certificate anyway; click **Yes** to mark the certificate for deletion.

A registered authentication certificate can be deleted from the Registry without sending a deletion request through the Connector. In this case, the Connector's administrator must transmit a request containing information about the authentication certificate to be deleted to the Registry's administrator. If the authentication certificate has been deleted from the Registry without a deletion request from the Connector, the certificate is shown in the "Global error" state in the Connector.


#### 5.6.2 Deleting a Certificate or a certificate Signing Request notice

**Access rights**

-   For authentication certificates: [Security Officer](#xroad-security-officer)

-   For signing certificates: [Security Officer](#xroad-security-officer), [Registration Officer](#xroad-registration-officer)

An authentication certificate saved in the system configuration can be deleted if its state is "Saved", "Global error" or "Deletion in progress". The signing certificate and request notices can always be deleted from the system configuration.

**If a certificate is stored on a hardware security token, then the deletion works on two levels:**

-   if the certificate is saved in the server configuration, then the deletion **deletes the certificate from server configuration**, but not from the security token;

-   if the certificate is not saved in the server configuration (the certificate's status shows a **red circle** and the text **Only in token**), then the deletion deletes the certificate from the security token (assuming the token supports this operation).

**To delete a certificate, follow these steps.**

1.  In the main menu, select **Keys and certificates**.

2.  Show more details about a token by clicking the caret next to the token name.

3.  Click on the certificate that you want to delete.

    3.1 In the opening **Certificate** view, click **Delete**. Confirm the deletion by clicking **Yes**.

**To delete a certificate signing request notice (CSR), follow these steps.**

1.  In the main menu, select **Keys and certificates**.

2.  Show more details about a token by clicking the caret next to the token name.

3.  At the end of the desired CSR row click **Delete CSR**. Confirm the deletion by clicking **Yes**.

### 5.7 Deleting a Key

**Warning:** Deleting a key from the server configuration also deletes all certificates (and certificate signing request notices) associated with the key.

**Access rights**

-   For authentication keys: [Security Officer](#xroad-security-officer)

-   For signing keys: [Security Officer](#xroad-security-officer), [Registration Officer](#xroad-registration-officer)

-   For keys without a role: [Security Officer](#xroad-security-officer), [Registration Officer](#xroad-registration-officer)

To delete a key, follow these steps.

1.  In the main menu, select **Keys and certificates**.

2.  Show more details about a token by clicking the caret next to the token name.

3.  Click on the desired key.

    3.1 In the opening **Key details** view (titled **SIGN Key details** or **AUTH Key details** for a signing or authentication key), click **Delete**. Confirm the deletion of the key (and its associated certificates) by clicking **Yes**.

### 5.8 Deleting an inactive Token

**Warning:** Deleting an inactive token from the server configuration also deletes all associated information of the token.

**Access rights:** [Service Administrator](#xroad-service-administrator)

To delete a token, follow these steps.

1.  In the main menu, select **Keys and certificates**.

2.  Select the inactive token, then at the end of the token name click the edit icon.

3.  In the opening **Token details** dialog, click **Delete**. Confirm the deletion of the token (and its associated information) by clicking **Yes**.

## 6 X-Road Services

X-Road supports both SOAP and REST services. The services are managed on two levels:

-   the addition, deletion, and deactivation of services is carried out on the WSDL / REST API / OpenAPI 3 level;

-   the service address, internal network connection method, and the service timeout values are configured at the service level for SOAP services and at the API level for REST / OpenAPI 3 services. In addition, for SOAP / WSDL, it is easy to extend the configuration of one service to all the other services.


### 6.1 Adding a service description

**Access rights:** [Service Administrator](#xroad-service-administrator)

#### 6.1.1 SOAP

When a new WSDL file is added, the Connector reads service information from it and displays the information in the table of services. The service code, title and address are read from the WSDL.

**To add a WSDL**, follow these steps.

1.  In the main menu, select **Clients**. Click the name of the client subsystem for which you want to add a WSDL, then select the **Services** tab.

3.  Click **Add WSDL**, enter the URL in the dialog that opens and click **Add**. Once the dialog is closed, the WSDL and the information about the services it contains are added to the client subsystem. By default, the WSDL is added in disabled state (see [6.3](#63-enabling-and-disabling-a-service-description)).

**To see a list of services contained in the WSDL**

-   click the caret next to the WSDL service url to expand the list.

#### 6.1.2 REST

After a new REST service is added, the Connector displays the service description type ("REST" or "OPENAPI3") and the URL for that service description.

**To add a REST service**, follow these steps.

1.  In the main menu, select **Clients**. Click the name of the client subsystem for which you want to add a REST service, then select the **Services** tab.

3.  Click **Add REST**. Select whether the **URL type** is **REST API Base Path** or **OpenAPI 3 Description**. Enter the **URL** and **Service Code** in the dialog that opens and click **Add**.

4.  Once the dialog is closed, the URL and the service code are added to the service list. If the added URL type was **OpenAPI 3 Description**, the service description is parsed and endpoints are added under the service. By default, the REST service is added in disabled state (see [6.3](#63-enabling-and-disabling-a-service-description)).

**To see the service details under the REST service**

-   click the caret on the REST service description row to expand the service details.

### 6.2 Refreshing a service description

**Access rights:** [Service Administrator](#xroad-service-administrator)

Upon refreshing, the Connector reloads the service description file from the service description URL to the Connector and checks the service information in the reloaded file against existing services. If the composition of services in the new service description has changed compared to the current version, a warning is displayed and you can either continue with the refresh or cancel.

To refresh the service description, follow these steps.

1.  In the main menu, select **Clients**. Click the name of the client subsystem containing the service you want to refresh, then select the **Services** tab.

2.  Click the arrow symbol in front of the WSDL or REST to be refreshed and click the **Refresh** button.

3.  If the new service description contains changes compared to the current service description in the Connector, a warning is displayed. To proceed with the refresh, click **Continue**.

When the service description is refreshed, the existing services' settings (URL, timeout, verify TLS certificate) are not overwritten.


### 6.3 Enabling and Disabling a service description

**Access rights:** [Service Administrator](#xroad-service-administrator)

A disabled service description is shown in the services list with a **Disabled** status and an **Enable** button on the same row; an enabled service description shows **Enabled** and a **Disable** button.

Services described by a disabled service description cannot be accessed by the service clients – if an attempt is made to access the service, an error message is returned, containing the information entered by the Connector's administrator when the service description was disabled.

If a service description is enabled, the services described there become accessible to users. Therefore it is necessary to ensure that before enabling the service description, the parameters of all its services are correctly configured (see [6.6](#66-changing-the-parameters-of-a-service)).

To **enable** or **disable** a service description, follow these steps.

1.  In the main menu, select **Clients**. Click the name of the client subsystem containing the service you want to view, then select the **Services** tab.

2. Click the **Enable** or **Disable** button on the same row as the WSDL or REST service description you want to enable or disable.

(3.) If you disable the service description, the **Disable?** dialog opens. Enter a **Disable notice**, which is shown to clients who try to access any of the services in the service description, and click **Ok**.


### 6.4 Changing the Address of a service description

**Access rights:** [Service Administrator](#xroad-service-administrator)

To change the service description address, follow these steps.

1.  In the main menu, select **Clients**. Click the name of the client subsystem containing the service you want to view, then select the **Services** tab.

2. Click the edit icon next to the service description type and URL.

3.  In the **WSDL details** (or **REST details** / **OpenAPI 3 details**) view that opens, edit the URL in the **Edit URL** field; for REST and OpenAPI 3 service descriptions the **Service Code** field can also be changed. Click **Save**. The service information updates accordingly (see section [6.2](#62-refreshing-a-service-description)).


### 6.5 Deleting a service description

**Access rights:** [Service Administrator](#xroad-service-administrator)

When a service description is deleted, all information related to the services described in the service description, including access rights, are deleted.

To delete a service description, follow these steps.

1.  In the main menu, select **Clients**. Click the name of the client subsystem containing the service you want to view, then select the **Services** tab.

2. Click the edit icon next to the service description type and URL. The **WSDL details** (or **REST details** / **OpenAPI 3 details**) view opens.

3. Click **Delete** and confirm the deletion by clicking **Yes** in the **Delete service description?** dialog that opens.

### 6.6 Changing the Parameters of a Service

**Access rights:** [Service Administrator](#xroad-service-administrator)

Service parameters are

-   **Service URL** – the URL where requests targeted at the service are directed;

-   **Timeout (s)** – the maximum duration of a request to the service, in seconds;

-   **Verify TLS certificate** – toggles the verification of the certificate when a TLS connection is established. This option is used for two different scenarios:
    -   Between Connector and service endpoint.
    -   Between Connector and service description URL, when metaservices getWsdl or getOpenAPI are used for this subsystem and service. See \[[PR-META](#Ref_PR-META)\] and \[[PR-MREST](#Ref_PR-MREST)\].

To change service parameters, follow these steps.

1.  In the main menu, select **Clients**. Click the name of the client subsystem containing the service you want to view, then select the **Services** tab.

2.  Click the arrow symbol in front of a REST or WSDL service and in the list that is displayed click the service code you want to edit. A view titled with the full service code opens. For REST and OpenAPI 3 services it has a **Service Parameters** tab and an **Endpoints** tab (see [6.7](#67-managing-rest-endpoints)).

3.  In the view that opens, configure the service parameters. To apply the selected parameter to all services described in the same service description, select the checkbox adjacent to this parameter in the **Apply to all in WSDL** column. To apply the configured parameters, click **Save**.


### 6.7 Managing REST Endpoints

**Access rights:** [Service Administrator](#xroad-service-administrator)

REST type service descriptions can contain API endpoints. The purpose of the endpoints is more fine-grained access control. More about that in chapter [7 Access Rights](#7-access-rights).

When URL type of the REST service is an OpenAPI 3 description, endpoints are parsed from the service description automatically. These endpoints cannot be manually updated or deleted. Additionally manual endpoints can be added as needed. When URL type is REST API base path, all the endpoints need to be created manually. Manually created endpoints can also be edited and deleted as needed.

To create API endpoint manually, follow these steps

1.  In the main menu, select **Clients**. Click the name of the client subsystem containing the service you want to view, then select the **Services** tab.

2.  Click the arrow symbol in front of a REST service and click the service code that is displayed.

3.  Click the **Endpoints** tab and in the following view click **Add Endpoint**.

4.  In the dialog that opens fill in the **HTTP Request Method** and **Path** fields for the endpoint and click **Add**.

### 6.8 Configuring a Minimum Required Client Connector Version

Service providers can configure a minimum required X-Road software version for client Connectors. It means that client Connectors older than the configured version cannot access the services.

Service providers can configure the required minimum version with the `xroad.proxy.server.min-supported-client-version` system parameter. Set the property as described in Section [10.7](#107-changing-a-system-parameter) and restart the `xroad-proxy` service.

The property has no value by default, meaning a minimum version hasn't been set. Instead, when the value is set, all the minor and patch versions starting from the configured version are approved.

## 7 Access Rights

Access rights can be granted to the following access right subjects.

-   **A Participant's subsystem.**

-   **A global access rights group.** Global groups are created in the Dataspace Governance Authority. If a group is granted an access right, it extends to all group members.

-   **A local access rights group.** To simplify access rights management, each client in the Connector can create local access rights groups (see section [8](#8-local-access-right-groups)). If a group is granted an access right, it extends to all group members.

There are two options for managing access rights in a Connector.

-   Service-based access rights management – if a single service needs to be opened/closed to multiple service clients (see [7.1](#71-changing-the-access-rights-of-a-service)).

-   Service client-based access rights management – if a single service client needs multiple services opened/closed (see [7.2](#72-adding-a-service-client)).

It is possible to define access rights on two levels for REST services:

-   REST service level
-   endpoint level

In general, a REST service usually has multiple endpoints. When access rights are defined on the service level, they apply to all the endpoints of the REST service. Instead, defining access rights on the endpoint level gives access to specific endpoint(s) only. The service level access rights support both service-based and service client-based access rights management. The endpoint level access rights support only service based access rights management.


### 7.1 Changing the Access Rights of a Service

**Access rights:** [Service Administrator](#xroad-service-administrator)

To change the access rights to a **service**, follow these steps.

1.  In the main menu, select **Clients**. Click the name of the client subsystem containing the service you want to view, then select the **Services** tab.

2.  Click the arrow symbol in front of a service and click the service code that is displayed.

3.  A view titled with the full service code opens (for REST and OpenAPI 3 services, on its **Service Parameters** tab). Its **Access Rights** table displays information about all X-Road subsystems and groups that have access to the selected service.

4.  To add one or more access right subjects to the service, click **Add subjects**. The **Add Subjects** dialog opens. You can search among all subsystems and global groups registered in the Dataspace Governance Authority and among the Connector client's local groups. Fill in optional filters for subjects and click **Search**. Select one or more subjects from the list and click **Add**.

5.  To remove service access rights subjects, click **Remove** on the respective row in the **Access Rights** table and click **Yes** in the confirmation dialog. To clear the access rights list (that is, remove all subjects), click **Remove All** and click **Yes** in the confirmation dialog.

To change access rights to an **endpoint**, follow these steps.

1.  In the main menu, select **Clients**. Click the name of the client subsystem containing the service you want to view, then select the **Services** tab.

2.  Click the arrow symbol in front of a REST service and click the service code that is displayed.

3.  Click the **Endpoints** tab and in the endpoint list that opens click **Access Rights** on the respective row of an endpoint.

4.  To add one or more access right subjects to the endpoint, click **Add subjects**. The **Add Subjects** dialog opens. You can search among all subsystems and global groups registered in the Dataspace Governance Authority and among the Connector client's local groups. Fill in optional filters for subjects and click **Search**. Select one or more subjects from the list and click **Add**.

5. To remove endpoint access rights subjects, click **Remove** on the respective row in the **Access Rights** table and click **Yes** in the confirmation dialog. To clear the access rights list (that is, remove all subjects), click **Remove All** and click **Yes** in the confirmation dialog.


### 7.2 Adding a Service Client

**Access rights:** [Service Administrator](#xroad-service-administrator)

The **Service clients** view (main menu **Clients** -&gt; client subsystem -&gt; **Service clients** tab) displays all the service level access rights subjects of the services mediated by this Connector client subsystem. In other words, if an X-Road subsystem or group has been granted a service level access right to a service of this client subsystem, then the subject is shown in this view. Subjects that have been granted an endpoint level access right to a REST service, are not shown in the view.

To add a service client, follow these steps.

1.  In the main menu, select **Clients**. Click the name of the client subsystem you want to view, then select the **Service clients** tab.

2.  Click **Add subject**. In the **Add a subject** wizard that opens

    1. Select a subject (a subsystem, or a local or global group) to which you want to grant access rights to and click **Next**

    2. Select service(s) whose access rights you want to grant to the selected subject. Click **Add Selected** to grant access rights to the selected services to this subject. Note that access rights to REST API endpoints can not be added using this view, those need to be added on the **Services** tab as described in [7.1](#71-changing-the-access-rights-of-a-service).

The subject is added to the list of service clients, after which the **Service clients** view is displayed.


### 7.3 Changing the Access Rights of a Service Client

**Access rights:** [Service Administrator](#xroad-service-administrator)

To change the service client's access rights, follow these steps.

1.  In the main menu, select **Clients**. Click the name of the client subsystem containing the service you want to view, then select the **Service clients** tab.

2.  In the view that opens, click the name of a subject (a subsystem, or a local or global group) whose access rights you want to change.

3.  The view that opens is titled with the subject's ID and shows the **Access rights** heading. A list of services opened in the Connector to the selected subject is displayed.

    - To add access rights to a service client, start by clicking **Add service**. In the **Add service** dialog that opens, select the service(s) that you wish to grant to the subject and click **Add**. Note that access rights to REST API endpoints can not be added using this view, those need to be added on the **Services** tab as described in [7.1](#71-changing-the-access-rights-of-a-service).

    - To remove a single access right to a service from the service client, click **Remove** on the corresponding row and click **Yes** in the confirmation dialog.

    - To remove all access rights to a service from the service client, click **Remove all** and click **Yes** in the confirmation dialog.

    - Removing service level access rights from the service client also removes all REST API endpoint level access rights to the endpoints of the service. In other words, removing access rights from the service client removes all access rights to a service and its endpoints.


### 7.4 Access Rights over the Dataspace Protocol

When the dataspace protocol is enabled on the Connector, the access rights granted to subsystems and to local and global groups also apply to data exchange in a dataspace. The Connector keeps the service catalog and the group memberships it publishes in a cache. A change to the access rights or to the members of a local group is therefore not visible in a dataspace immediately.

Adding or removing a member of a local group (see section [8.2](#82-displaying-and-changing-the-members-of-a-local-group)) sends a signal, in the background after the change is saved, to the control plane instance that the Connector administration service is connected to. When the signal is delivered, that instance clears these caches and the change takes effect there at once. If delivery fails, the failure is only logged, and that instance refreshes its caches when the cache period expires. Other control plane instances and the proxy do not receive the signal and always refresh their caches when the cache period expires. The worst-case time until a removal of a local group member takes effect on every instance is about 120 seconds (the membership cache period `xroad.common-server-conf.cache-period` plus the service catalog cache period `xroad.dsp.catalog.cache.ttl-seconds`, 60 seconds each by default).


## 8 Local Access Right Groups

A local access rights group can be created for a Connector client in order to facilitate the management of service access rights for a group of X-Road subsystems that use the same services. The access rights granted for a group apply for all the members of the group. Local groups are client-based, that is, a local group can only be used to manage the service access rights of one Connector client in one Connector.


### 8.1 Adding a Local Group

**Access rights:** [Service Administrator](#xroad-service-administrator)

To create a local group for a Connector client subsystem, follow these steps.

1.  In the main menu, select **Clients**. Click the name of the client subsystem, then select the **Local groups** tab. In the view that opens, a list of the client subsystem's local groups is displayed.

2.  To create a new group, click **Add group**. In the **Add Local Group** dialog that opens, enter the code and description for the new group and click **Add**.


### 8.2 Displaying and Changing the Members of a Local Group

**Access rights:** [Service Administrator](#xroad-service-administrator)

To **view the members** of a local group, follow these steps.

1.  In the main menu, select **Clients**. Click the name of the client subsystem, then select the **Local groups** tab.

2.  In the view that opens click the code of the group you wish to edit.

To **add one or more members** to a local group, follow these steps in the group's detail view.

1.  Click **Add Members**.

2.  In the **Add Members** dialog that opens, add optional filters to your members search and click **Search**. Select the subsystems that you wish to add to the group and click **Add selected**.

To **remove members** from a local group, click **Remove** on the row of the member you want to remove in the group's detail view and then click **Yes** in the confirmation dialog. To remove all group members from the group, click **Remove All** and then click **Yes** in the confirmation dialog.


### 8.3 Changing the description of a Local Group

**Access rights:** [Service Administrator](#xroad-service-administrator)

To change the description of a local group, follow these steps.

1.  In the main menu, select **Clients**. Click the name of the client subsystem, then select the **Local groups** tab.

2.  In the view that opens click the code of the group you wish to edit.

3.  In the group's detail view, change the description. The description is saved when the input field loses focus.


### 8.4 Deleting a Local Group

**Access rights:** [Service Administrator](#xroad-service-administrator)

**Warning:** When a local group is deleted, all the group members' access rights, which were granted through belonging to the group, are revoked.

To delete a local group, follow these steps.

1.  In the main menu, select **Clients**. Click the name of the client subsystem, then select the **Local groups** tab.

2.  In the view that opens, click the code of the group you wish to delete.

3.  In the group detail view, click **Delete** and confirm the deletion by clicking **Yes** in the **Delete group?** dialog that opens.


## 9 Communication with Information Systems

**Access rights:** [Registration Officer](#xroad-registration-officer), [Service Administrator](#xroad-service-administrator)


### 9.1 Communication with Service Consumer Information Systems

A Connector can be configured to require either the HTTP, HTTPS, or HTTPS with Client Authentication (i.e. HTTP over mTLS) protocol from the consumer role information systems for communication.

- HTTP protocol should be used if the consumer information system and the Connector communicate in a private network segment where no other computers are connected to. Furthermore, the information system must not allow interactive log-in.


- HTTPS NO AUTH - a.k.a plain HTTPS protocol should be used if it is not possible to provide a separate network segment for the communication between the information system and the Connector. In that case, cryptographic methods are used to protect their communication against potential eavesdropping and interception.


- HTTPS - a.k.a. HTTPS with Client Authentication protocol (**default for new clients**) should be used to protect against unauthorised communication in addition to potential eavesdropping and interception. Before HTTPS can be used, internal TLS certificates must be created for the information systems and uploaded to the Connector.

**By default the connection type for all the Connector clients is set to HTTPS to prevent unauthorised use of the clients.**

**It is strongly recommended to keep the connection type of the Connector owner as HTTPS to prevent Connector clients from making operational monitoring data requests as a Connector owner.**

To set the connection method for information systems in the **service consumer role**, follow these steps:

1.  In the main menu, select **Clients**. Click the name of the Connector owner or client in the table.

2.  In the view that opens, select the **Internal servers** tab.

3. On the **Connection type** drop-down, select the connection method between HTTP, HTTPS NO AUTH or HTTPS. The changes will be saved immediately on selecting the new method and a "Connection type updated" message is displayed.


   **Note:** If the HTTP connection method is selected, but the information system connects to the Connector over HTTPS, then the connection is accepted, but the client's internal TLS certificate is not verified (same behavior as with HTTPS NO AUTH).

   **Note:** If HTTPS NO AUTH method is selected keep in mind that the consumer information system must trust the Connector's TLS certificate. This can be achieved by exporting Connector's internal TLS certificate into information system's truststore (see section [9.3](#93-managing-information-system-tls-certificates)).

   **Note:** If HTTPS method is selected then additionally the client information system's TLS certificate must be trusted. In order to accomplish that the certificate must be added into Connector's **Information System TLS certificate** list (see section [9.3](#93-managing-information-system-tls-certificates)).

Depending on the configured connection method, the request URL for information system is **`http://SECURITYSERVER/`** or **`https://SECURITYSERVER/`**. When making the request, the address `SECURITYSERVER` must be replaced with the actual address of the Connector.

### 9.2 Communication with Service Provider Information Systems


The connection method for information systems in the **service provider role** is determined by the protocol in the **Service URL**. To change the connection method, follow these steps.

1.  In the main menu, select **Clients**. Click the name of the client subsystem that provides the service in the table.

2.  In the view that opens, select the **Services** tab.

3.  Click the caret next to the desired service description to show all services related to it.

4.  Click on a service code in the table.

5.  In the view that opens, titled with the full service code (for REST and OpenAPI 3 services, on its **Service Parameters** tab), change the protocol (a.k.a. scheme) part in the **Service URL** field to either **http://** or **https://**.

- HTTP – the service/adapter URL begins with "**http:**//...".

- HTTPS – the service/adapter URL begins with "**https:**//...".
  - If the **Verify TLS certificate** checkbox is left unchecked it means that service provider information system's TLS certificate is not verified and trusted by default.
  - If the **Verify TLS certificate** checkbox is checked it means that service provider information system's TLS certificate is verified. In order to make the information system's TLS certificate trusted, it must be added into Connector's **Information System TLS certificate** list (see section [9.3](#93-managing-information-system-tls-certificates)).
  - When the service provider information system needs to verify the Connector's internal TLS certificate, the certificate must be first exported and then imported into the service provider information system's truststore (see section [9.3](#93-managing-information-system-tls-certificates)).

### 9.3 Managing Information System TLS Certificates

To add an internal TLS certificate for a Connector owner or Connector client (for HTTPS connections), follow these steps.

1.  In the main menu, select **Clients**. Click the name of the Connector owner or client in the table.

2.  In the view that opens, select the **Internal servers** tab.

3.  In the **Information System TLS certificate** card, click **Upload** and select a certificate file from the local file system. The certificate is uploaded immediately and its fingerprint appears in the **Information System TLS certificate** table.

To display the detailed information of an internal TLS certificate, follow these steps.

1.  In the main menu, select **Clients**. Click the name of the Connector owner or client in the table.

2.  In the view that opens, select the **Internal servers** tab.

3.  Click on a certificate in the **Information System TLS certificate** table.

To delete an internal TLS certificate, follow these steps.

1.  In the main menu, select **Clients**. Click the name of the Connector owner or client in the table.

2.  In the view that opens, select the **Internal servers** tab.

3.  Click on a certificate in the **Information System TLS certificate** table.

4. In the **Certificate** view that opens, click **Delete**. Confirm the deletion by clicking **Yes** in the **Delete certificate?** dialog that opens.

To export the Connector's internal TLS certificate, follow these steps.

1.  In the main menu, select **Clients**. Click the name of the Connector owner or client in the table.

2.  In the view that opens, select the **Internal servers** tab.

3.  Click **Export** at the end of a certificate row in the **Internal TLS certificate** table and save the prompted file to the local file system.


## 10 System Parameters

The Connector system parameters are:

-   **Connector address.** The Connector address.

-   **Configuration anchor's information.** The configuration anchor contains data that is used to periodically download signed configuration from the Registry and to verify the signature of the downloaded configuration.

-   **Timestamping service information.** Timestamping is used to preserve the evidential value of messages exchanged over X-Road.

-   **Approved Certification Authorities.** A read-only list of approved Certification Authorities (defined in the global configuration). The Connector trusts authentication and signing certificates signed by the listed authorities.

-   **The internal TLS key and certificate.** The internal TLS certificate is used to establish a TLS connection with the Connector client's information system if the "HTTPS" connection method is chosen for the client's servers.

-   **Configurable System Properties.** A searchable list of configuration properties exposed in the admin UI. Each property shows its current, source and default value, and whether changing it needs a service restart.

### 10.1 Managing the Connector address

**Access rights:** [System Administrator](#xroad-system-administrator)

To change the Connector address, follow these steps.

1. In the main menu, select **Settings**.

2. Open the **System Parameters** tab.

3. In the **Connector** section, click **Edit** at the end of the row.

4. Enter the new Connector address and click **Save**.

*Note*: The updated Connector address will come into effect after the global configuration refresh.

The address change also affects the published values of the Connector, that is, its DIDs and its DSP base URL (see chapter [27](#27-dataspace-publication)). After the global configuration carries the new address, the Connector re-identifies and publishes new values; section [27.4](#274-re-identification) describes the steps and when the Connector starts them by itself. Section [2.6](../Protocols/pr-mserv_x-road_protocol_for_management_services.md#26-addresschange---connector-address-change) of the management services protocol describes how the Registry replaces the old values.

The dataspace TLS certificate of the Connector must name the host that other parties use to reach the Connector, because they check the host name of the certificate. This host is the registered address. The identity hub of the Connector uses the same host in its credential service URL and its Security Token Service URL. When the certificate was issued by an approved dataspace TLS certification authority that has an ACME server, the Connector orders a new certificate for the host by itself. It does this right after it moves its Dataspace identifiers to the new address (see section [27.4](#274-re-identification)), and otherwise at its next certificate check, which runs once an hour by default (see the parameter `acme-renewal-interval` in \[[UG-SYSPAR-8](#Ref_UG-SYSPAR-8)\]). If the order fails, the Connector tries again after `acme-renewal-retry-delay` (60 seconds by default). The Connector keeps a certificate that already names the host. In all other cases the Connector orders no certificate: order a certificate for the new address, or upload one, as described in the [Connector upgrade guide](ig-ss_x-road_v8_security_server_upgrade_guide.md#post-upgrade-dataspace).

### 10.2 Managing the Configuration Anchor

**Access rights**

-   For uploading the configuration anchor: [Security Officer](#xroad-security-officer), [System Administrator](#xroad-system-administrator)

-   For downloading the configuration anchor: [Security Officer](#xroad-security-officer), [System Administrator](#xroad-system-administrator)

To upload the configuration anchor, follow these steps.

1.  In the main menu, select **Settings**.

2.  Open the **System Parameters** tab.

3.  In the **Configuration Anchor** section, click **Upload**.

4.  Choose the anchor file from the local file system.

5.  Ensure that the anchor file you are uploading is valid by comparing the hash value shown in the **Confirm configuration anchor details** dialog with the hash value of the currently valid anchor published by the Dataspace Governance Authority. If the hash values match, confirm the upload by clicking **Confirm**.

To download the configuration anchor, follow these steps.

1.  In the main menu, select **Settings**.

2.  Open the **System Parameters** tab.

3.  In the **Configuration Anchor** section, click **Download** and save the prompted file.


### 10.3 Managing the Timestamping Services

**Access rights:** [Security Officer](#xroad-security-officer)

To add a timestamping service, follow these steps.

1.  In the main menu, select **Settings**.

2.  Open the **System Parameters** tab.

3.  In the **Timestamping Services** section, click **Add**.

4.  In the **Add Timestamping Service** dialog, select a service and click **Add**.

To delete a timestamping service, follow these steps.

1.  In the main menu, select **Settings**.

2.  Open the **System Parameters** tab.

3.  In the **Timestamping Services** section, click **Delete** at the end of the row of the service you wish to delete, then click **Yes** in the **Are you sure?** dialog.

*Note*: If more than one timestamping service is configured, the Connector will try to get a timestamp from the topmost service in the table, moving down to the next service if the try was unsuccessful. The failover covers both connection and timestamp response verification issues. For example, Connector is not able to establish a connection to a timestamping service because of a misconfigured firewall, or verification of a timestamp response fails because of the signing certificate of the timestamping service is changed.


### 10.4 Changing the Internal TLS Key and Certificate

**Access rights:** [Security Officer](#xroad-security-officer), [System Administrator](#xroad-system-administrator). A [Service Administrator](#xroad-service-administrator) or [Registration Officer](#xroad-registration-officer) can view and download the certificate.

_To change the Connector's internal TLS key and certificate_, follow these steps.

1. In the main menu, select **Keys and certificates**.

2. Select the **Internal TLS Key** tab.

3. Click **Re-create key** and in the dialog that opens, click **Yes**.

   The Connector generates a key used for communication with the client information systems, and the corresponding self-signed certificate. The Connector's certificate fingerprint will also change. The Connector's domain name is saved to the certificate's **Common Name** field, and the internal IP address to the **subjectAltName** extension field.

_To generate a new certificate request_, follow these steps.

1. In the main menu, select **Keys and certificates**.

2. Select the **Internal TLS Key** tab.

3. Next to the internal TLS key, click **Generate CSR**.

4. In the dialog that opens, enter the distinguished name and click **Generate CSR**.

   The Connector generates a certificate request using the current key and the provided distinguished name, and the browser downloads the request as `internal_tls_cert_request_<date>.p10`.

_To import a new TLS certificate_, follow these steps.

1. In the main menu, select **Keys and certificates**.

2. Select the **Internal TLS Key** tab.

3. Click **Upload certificate**, choose the certificate file from the local file system, and click **Upload**.

   The imported certificate must be in PEM-format to be accepted. Certificate chains are supported; concatenate possible intermediate certificate(s) to the server certificate before importing the file.

_To export the Connector's internal TLS certificate_, follow these steps.

1. In the main menu, select **Keys and certificates**.

2. Select the **Internal TLS Key** tab.

3. Click **Download certificate** and save the prompted file to the local file system.

   Note that only the internal server certificate is exported, not the possible intermediate certificates.

_To view the detailed information of the Connector's internal TLS certificate_, follow these steps.

1. In the main menu, select **Keys and certificates**.

2. Select the **Internal TLS Key** tab.

3. Click the certificate hash to open the **Certificate** view.

### 10.5 Approved Certification Authorities

_To list the approved Certification Authorities_, follow these steps.

1.  In the main menu, select **Settings**.

2.  Open the **System Parameters** tab. Approved Certification Authorities are listed in the **Approved Certification Authorities** section.

The listing contains the following information:

* CA certificate subject distinguished name. Top-level CAs are **emphasized**.
* ACME server IP addresses, if the CA has an ACME server; otherwise N/A.
* OCSP responder URL and cost type.
* OCSP response status (not applicable to top-level CAs, shown as N/A). See [5.3 Validity States of Certificates](#53-validity-states-of-certificates) for explanation, with the following exceptions:
  * Disabled status is not used
  * Additional status **N/A** if the OCSP response is not available at all, e.g. due to an error.
* Certificate expiration date.

### 10.6 Enable/Disable maintenance mode for the Connector

**Access rights:** [System Administrator](#xroad-system-administrator)

To enable or disable maintenance mode for the Connector, follow these steps.
1. In the main menu, select **Settings**.
2. Open the **System Parameters** tab.
3. At the top of the view, click the **Maintenance mode** switch to turn it on or off.
4. To enable maintenance mode, the **Enable maintenance mode** dialog opens with an optional message field; the message is included in error messages returned to clients that try to access services while maintenance mode is enabled. Click **Confirm** to proceed.
5. To disable maintenance mode, the **Disable maintenance mode** dialog asks for confirmation. Click **Yes** to proceed.
6. Next, the maintenance mode request is submitted to the Registry. This does not affect the Connector functionality until the change is propagated through the global configuration - the Connector downloads a new version of the global configuration where the maintenance mode is enabled. Once propagated, the Connector will have the maintenance mode set to "On" or "Off." Other Connectors will recognize the change and start/stop sending requests to the Connector depending on the maintenance mode status.

Notice that if the Connector is provider of management services, then the maintenance mode is disabled without possibility to enable it.

### 10.7 Changing a System Parameter

**Access rights:** [System Administrator](#xroad-system-administrator)

The Connector stores system parameters in its `configuration_properties` database table, under keys of the form `xroad.<category>.<name>`. The Connector does not read system parameters from `/etc/xroad/conf.d/local.ini`. The system parameters are described in \[[UG-SYSPAR-8](#Ref_UG-SYSPAR-8)\].

There are three channels for changing a system parameter.

- **Admin UI:** In the main menu, select **Settings**, open the **System Parameters** tab, find the property, click **Edit**, set the value and click **Save**. Only the keys exposed in the UI appear there.
- **Management REST API:** send `PATCH /api/v1/system/property` for the same keys; see chapter [19 Management REST API](#19-management-rest-api).
- **Command line:** run `sudo /usr/share/xroad/scripts/db_property.sh set --yes -- <key> <value>` for any key. This is the only channel for a key that is not exposed in the UI. `sudo /usr/share/xroad/scripts/db_property.sh remove --yes -- <key>` deletes the row, so the default value applies again. Pass a multi-line value, such as a YAML document, as a quoted heredoc, for example:

  ```bash
  sudo /usr/share/xroad/scripts/db_property.sh set --yes -- <key> "$(cat <<'VALUE'
  key: value
  VALUE
  )"
  ```

After a change, restart the service that owns the key, for example `xroad-proxy`, `xroad-proxy-ui-api`, `xroad-auxiliary-service`, `xroad-monitor` or `xroad-confclient`; a key shared by several services needs a restart of every X-Road service, and some keys, such as the message log archiver keys, need no restart. Each section of this guide names the service, or services, to restart for its keys. For example:

```bash
sudo systemctl restart xroad-proxy-ui-api
```

## 11 Message Log

The purpose of the message log is to provide means to prove the reception of a regular request or response message to a third party. The Connector supports three options for configuring message log:

- Full logging
  - The whole message including both message body and metadata is logged. The log records can be verified afterwards and they can be used as evidence.
- Metadata logging
  - Only metadata is logged while message body is not logged. Verifying the log records afterwards is not possible and they cannot be used as evidence.
- No message logging
  - Message logging is fully disabled, neither message body nor metadata is logged. No log records are generated.

Full logging and metadata logging can be configured on Connector and subsystem level. When the Connector level configuration is used, the same configuration is applied to all the subsystems. Instead, when the subsystem level configuration is used, the configuration is applied to specific subsystems only. In addition, combining the Connector and subsystem level configurations is also possible, e.g., set metadata logging on the Connector level and enable full logging for specific subsystems only. Instead, message logging is fully disabled on a Connector level. Therefore, a subsystem that requires full or metadata logging should not be registered on the same Connector with a subsystem that requires fully disabling message logging.

Regardless of how logging is configured, messages exchanged between Connectors are always signed and encrypted. Also, when full logging or metadata logging is enabled, the Connector produces a signed and timestamped document (Associated Signature Container [ASiC]) for regular requests and responses.

Message log data is stored to the database of the Connector during message exchange. When storing messages to the database, the message body can be optionally encrypted, but by default the encryption is switched off. According to the configuration ([11.1.4 Timestamping Parameters](#1114-timestamping-parameters)), the timestamping of the signatures of the exchanged messages is either synchronous to the message exchange process or is done asynchronously using the time period set by the Dataspace Governance Authority. In case message logging is fully disabled, timestamping doesn't occur at all.

In case of synchronous timestamping, the timestamping is an integral part of the message exchange process (one timestamp is taken for the request and another for the response). If the timestamping fails, the message exchange fails as well and the Connector responds with an error message.

In case of asynchronous timestamping, all the messages (maximum limit is determined in the configuration, see [11.1.4 Timestamping Parameters](#1114-timestamping-parameters)) stored in the message log since the last periodical timestamping event are timestamped with a single (batch) timestamp. By default, the Connector uses asynchronous timestamping for better performance and availability.

The Connector periodically composes signed (and timestamped) documents from the (optionally encrypted) message log data and archives them in the local file system. Archive files are ZIP containers containing one or more signed documents and a special linking information file for additional integrity verification purpose. Message log archive encryption and grouping can be enabled and configured separately. By default, both are disabled. Message grouping can be configured by Participant or subsystem. By default, all archive files go to the same default group. Grouping and encryption are enabled/disabled on a Connector level - they are either enabled or disabled for all the Participants and subsystems. It's not possible to enable/disable neither of them for selected Participants or subsystems only.

### 11.1 Changing the Configuration of the Message Log

The message log settings are X-Road system parameters, each identified by a full dotted key. Set a property as described in Section [10.7](#107-changing-a-system-parameter). The keys described in this chapter fall into four groups, each with its own restart target:

- `xroad.proxy.message-log.*`, including its `timestamper.*` keys ([11.1.1](#1111-common-parameters), [11.1.2](#1112-logging-parameters), [11.1.4](#1114-timestamping-parameters)): restart `xroad-proxy`.
- `xroad.message-log-archiver.*` ([11.1.1](#1111-common-parameters), [11.1.5](#1115-archiving-parameters), [11.2](#112-transferring-the-archive-files-from-the-connector)): read by the message log archiver each time it runs; no restart needed.
- `xroad.message-log-encryption.*` ([11.1.3](#1113-message-log-encryption), [11.1.5](#1115-archiving-parameters), [11.1.7](#1117-archive-encryption-and-grouping)): restart all X-Road services.
- `xroad.auxiliary-service.message-log.*` ([11.1.5](#1115-archiving-parameters)): restart `xroad-auxiliary-service`.

#### 11.1.1 Common Parameters

1.  `xroad.proxy.message-log.hash-algo-id` – the hash algorithm used for hashing in the message log records. Possible choices are `SHA-256`, `SHA-384`, `SHA-512`. Defaults to `SHA-512`.
2.  `xroad.message-log-archiver.hash-algo-id` – the hash algorithm used by the message log archiver for the archive linking info digests. Possible choices are `SHA-256`, `SHA-384`, `SHA-512`. Defaults to `SHA-512`.

#### 11.1.2 Logging Parameters

1.  `xroad.proxy.message-log.message-body-logging` - if set to true, the messages are logged in their original form. If false, the message body is emptied of its contents, and SOAP attachments are not logged. Defaults to `true`.

2.  `xroad.proxy.message-log.enabled-body-logging-local-producer-subsystems` - when message-body-logging is set to false, this field contains the overrides for the local producer subsystems.

3.  `xroad.proxy.message-log.enabled-body-logging-remote-producer-subsystems` - when message-body-logging is set to false, this field contains the overrides for the remote producer subsystems.

4.  `xroad.proxy.message-log.disabled-body-logging-local-producer-subsystems` - when message-body-logging is set to true, this field contains the overrides for the local producer subsystems.

5.  `xroad.proxy.message-log.disabled-body-logging-remote-producer-subsystems` - when message-body-logging is set to true, this field contains the overrides for the remote producer subsystems.

6.  `xroad.proxy.message-log.max-loggable-message-body-size` - the maximum size, in bytes, of a REST message body or a SOAP attachment that will be written to the messagelog. The limit applies to each SOAP attachment separately. If set to `0`, REST message bodies and SOAP attachments are not logged. Defaults to `10485760` (10 MB).

7.  `xroad.proxy.message-log.truncated-body-allowed` - if the size of a REST message body or a SOAP attachment exceeds the max-loggable-message-body-size, truncate the body or attachment in the messagelog (true) or reject the message (false). Defaults to `false`.

SOAP attachments are logged only for messages that have a non-batch signature. When a message has a batch signature, its attachments are not logged, and the hash chain stored with the message contains their digests instead. REST message bodies are logged regardless of the signature type.

The signature type is determined by the Connector that signs the message. On this Connector, it is controlled by `xroad.proxy.batch-signing-enabled`, which defaults to `false` (non-batch signatures). The `EE` and `EE-sidecar` country profiles set it to `true`. The request and the response of the same message exchange are signed by different Connectors, so the attachments of one may be logged while the attachments of the other are not. If large SOAP attachments are exchanged, take them into account when estimating the disk space needed for the message log database and the archive files.

#### 11.1.3 Message Log Encryption

The message bodies can be encrypted (`xroad.message-log-encryption.db.encryption-enabled = true`) when stored to the database. By default, the encryption is disabled. Also, the encryption is fully transparent to all the external interfaces, e.g., the signed document download service. The encryption is symmetric, the used cipher is AES-CTR, and the encryption is performed using Java code.

In the message log database, the content of a message is stored in two places:

- The log record (the `logrecord` table) contains the SOAP message, including its SOAP body, or the REST message without its body, that is, the request or status line and the HTTP headers.
- The `message_attachment` table contains the attachments of a SOAP message, or the body of a REST message.

When encryption is enabled, the content is encrypted in both places. When it is disabled, the content is stored in plaintext in both places.

The log record has two separate columns for the content: `message` for plaintext and `ciphermessage` for encrypted content. The content is always stored in one of the two columns depending on the configuration. Instead, the other column that is not used is left empty. The `message_attachment` table has only one column for the content (`attachment`), which is used for both plaintext and encrypted content.

When message log database encryption is enabled/disabled, the change doesn't affect already existing records in the database. For example, when message log database encryption is enabled, all the records created after the configuration change will be encrypted and stored in the `ciphermessage` column. Instead, all the records stored before the change will remain in plaintext in the `message` column. The same applies to the `message_attachment` table: the content that is already stored there is not encrypted or decrypted afterwards.

The encryption key is a 256-bit AES master key, identified by `xroad.message-log-encryption.db.key-id` (defaults to `default`). It is generated automatically and stored in the Connector's secrets vault when the Connector is initialized; there is no keystore file to create or manage.

Change `xroad.message-log-encryption.db.encryption-enabled` as described in Section [10.7](#107-changing-a-system-parameter) and restart all X-Road services on the Connector.

To view the encrypted messages at some later stage, use the ASIC web service documented in \[[UG-SIGDOC](#Ref_UG-SIGDOC)\]. The web service performs automatic decryption, where needed.

#### 11.1.4 Timestamping Parameters

1.  `xroad.proxy.message-log.timestamper.timestamp-immediately` – if set to true, the timestamps are created synchronously with the message exchange, i.e., one timestamp is created for a request and another for a response. This is a security policy to guarantee the timestamp at the time of logging the message, but if the timestamping fails, the message exchange fails as well, and if load to the Connector increases, then the load to the timestamping service increases as well. The value of this parameter defaults to `false` for better performance and availability. In case the value of the parameter is false then the timestamping is performed as a periodic background process (the time period is determined in the Dataspace Governance Authority and propagated to the Connectors by global configuration) and signatures stored during the time period (see parameter `records-limit`) are timestamped in one batch.

2.  `xroad.proxy.message-log.timestamper.records-limit` – maximum number of signed messages that can be timestamped in one batch. The message exchanging load (messages per minute) and the timestamping interval of the Connector must be taken into account when changing the default value of this parameter. Do not modify this parameter without a good reason. Defaults to `10000`.

3.  `xroad.proxy.message-log.timestamper.acceptable-timestamp-failure-period` – time period in seconds, for how long the asynchronous timestamping is allowed to fail before message exchange between Connectors is stopped. Set to `0` to disable this check. Defaults to `14400`.

#### 11.1.5 Archiving Parameters

1. `xroad.message-log-archiver.clean-keep-records-for` – time in days for which to keep timestamped and archived records in the database. Defaults to `30`.
2. `xroad.message-log-archiver.max-filesize` – maximum size for archived files in bytes. Reaching the maximum value triggers the file rotation. Defaults to `33554432` (32 MB).
3. `xroad.auxiliary-service.message-log.archive-cron` – time interval as Cron expression \[[CRON](#Ref_CRON)\] for archiving timestamped records. Defaults to `0 0 0/6 1/1 * ?` (fire every 6 hours).
4. `xroad.message-log-archiver.archive-path` – the directory where the timestamped log records are archived. Defaults to `/var/lib/xroad`.
5. `xroad.auxiliary-service.message-log.clean-cron` – time interval as Cron expression \[[CRON](#Ref_CRON)\] for cleaning archived records from the database. Defaults to `0 0 0/12 1/1 * ?` (fire every 12 hours).
6. `xroad.message-log-archiver.archive-transfer-command` – the command executed after the (periodic) archiving process. This enables one to configure an external script to transfer archive files automatically from the Connector. No default value.
7. `xroad.message-log-encryption.archive.grouping-strategy` - archive file grouping; `NONE` (default), by `MEMBER` or by `SUBSYSTEM`.
8.  `xroad.message-log-encryption.archive.encryption-enabled` - archive file encryption enabled: `false` (default) or `true`.
9.  `xroad.message-log-encryption.archive.grouping-keys` - Participant-to-key mapping for grouped encryption; see [11.1.7 Archive Encryption and Grouping](#1117-archive-encryption-and-grouping). Not exposed in the **System Parameters** tab; set it as described in Section [10.7](#107-changing-a-system-parameter).
10. `xroad.message-log-encryption.archive.default-key-id` - fallback archive encryption key id, used when `grouping-strategy` is `MEMBER` or `SUBSYSTEM` and a Participant has no key configured. Not used when `grouping-strategy` is `NONE`. No default value.

Parameters 1, 2, 4 and 6 are read by the message log archiver each time it runs; changing them needs no service restart. Parameters 3 and 5 restart `xroad-auxiliary-service` after a change. Parameters 7-10 are `xroad.message-log-encryption.*` system parameters and restart all X-Road services; see [11.1.7 Archive Encryption and Grouping](#1117-archive-encryption-and-grouping).

#### 11.1.6 Archive Files

Archive files (ZIP containers) are located in the directory specified by the configuration parameter `xroad.message-log-archiver.archive-path`. File names are in the format `mlog[-grouping]-X-Y-Z.zip[.gpg]`, where X is the timestamp (UTC time in the format `YYYYMMDDHHmmss`) of the first message log record, Y is the timestamp of the last message log record (records are processed in chronological order) and Z is the first 16 characters of the last linking info digest entry. If grouping is enabled, [-grouping] is a (possibly truncated and filename safe) Participant identifier. If encryption is enabled, the `[.gpg]` suffix is added. Creating archive files is deterministic -- given the same input (grouping, message records, previous archive linking info digest), the output (file name and contents) is the same after possible encryption is removed.

The most basic example of an archive file name when the encryption and grouping are switched off:

```bash
mlog-20210901100858-20210901100905-95b1f27097524105.zip
```

When the archive encryption switched on:

```bash
mlog-20210901101923-20210901101926-95b1f27097524105.zip.gpg
```

Switching on archive grouping by Participant produces the following:

```bash
mlog-INSTANCE_CLASS_CODE-20210901102251-20210901102254-95b1f27097524105.zip.gpg
```

Finally, switching to archive grouping by subsystem gives:

```bash
mlog-INSTANCE_CLASS_CODE_CONSUMERSUBSYSTEM-20210901102521-20210901102524-95b1f27097524105.zip.gpg
mlog-INSTANCE_CLASS_CODE_PROVIDERSUBSYSTEM-20210901102521-20210901102524-b1f27097524105ac.zip.gpg
```

#### 11.1.7 Archive Encryption and Grouping

Archive files can be encrypted (when `xroad.message-log-encryption.archive.encryption-enabled = true`) using the OpenPGP \[RFC 4880\] format. Please see [RFC 4880](https://www.ietf.org/rfc/rfc4880.txt) for more information. The Connector performs the signing and encryption itself (it does not invoke an external `gpg` binary); the resulting files can still be decrypted with GnuPG ("gpg") or any other OpenPGP-compliant tool. The encryption keys are managed in the Connector's secrets vault, not in a local GnuPG keyring; there is no GPG home directory to configure. The encryption is enabled/disabled on a Connector level - it's not possible to enable/disable it for specific subsystems only.

By default, the produced archive files contain messages from all the Connector's Participants, but it's possible to group the archives by Participant or by subsystem if needed. The grouping is controlled by the setting `xroad.message-log-encryption.archive.grouping-strategy`. The grouping is enabled/disabled on a Connector level - it is either enabled or disabled for all the Participants and subsystems.

Message log archive encryption and grouping can be configured separately. For example, the archives can be encrypted but not grouped (or vice versa). By default, both features are disabled.

When the Connector is initialized, it generates its own archive signing keypair and stores it in the secrets vault; there is no manual key generation or import step. When archive encryption is enabled, this keypair signs the generated archive files and, when `grouping-strategy` is `NONE`, is also used to encrypt them, so the server can always decrypt its own archives. With archive encryption disabled, the archiver writes plain archive files without an archive-wide signature.

The `xroad.message-log-encryption.archive.default-key-id` property names the fallback encryption key id for `MEMBER` and `SUBSYSTEM` grouping; it is used for a Participant that has no key configured in `grouping-keys`. It has no effect when `grouping-strategy` is `NONE`. Like the other `xroad.message-log-encryption.*` parameters, a change takes effect after all X-Road services are restarted.

In case `grouping-strategy` is `MEMBER` or `SUBSYSTEM`, encryption keys are selected per Participant (subsystems of the same Participant share its keys). The mapping from Participant identifier to key ids is the `xroad.message-log-encryption.archive.grouping-keys` property: a single JSON object value where each key is a Participant identifier in `INSTANCE/CLASS/CODE` form (for example `DEV/COM/222`) and each value is an array of PGP long key ids (16 hexadecimal characters), for example:

```json
{"DEV/COM/222": ["E93952B01C2D2EA5"]}
```

This property is not shown in the **System Parameters** tab of the **Settings** view and is not accepted by the management REST API; set it with `db_property.sh`, for example:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set --yes -- xroad.message-log-encryption.archive.grouping-keys '{"DEV/COM/222": ["E93952B01C2D2EA5"]}'
```

The key ids named in `grouping-keys` and `default-key-id` must resolve to public keys known to the Connector's secrets vault. Importing additional recipient public keys into the vault is not covered by this guide.

Warning. If a Participant's configured key ids do not resolve to a known key, archiving for that Participant falls back to `default-key-id` (if set) and otherwise encrypts to all keys known to the server, rather than failing. Verify that `grouping-keys` and `default-key-id` are correct.

To decrypt an encrypted archive, the holder of the matching private key uses the following syntax:

```bash
gpg --decrypt <archive name> --output <output file name>
```

### 11.2 Transferring the Archive Files from the Connector

In order to save hard disk space, it is recommended to transfer archive files periodically from the Connector (manually or automatically) to an external location.

The message log package provides a helper script `/usr/share/xroad/scripts/archive-http-transporter.sh` for transferring archive files. This script uses the HTTP/HTTPS protocol (the POST method, the form name is file) to transfer archive files to an archiving server.

Usage of the script:

| Options:          | &nbsp;                                                                                                                                 |
|-------------------|----------------------------------------------------------------------------------------------------------------------------------------|
| `-d, --dir DIR`   | Archive directory. Defaults to '/var/lib/xroad'                                                                                        |
| `-r, --remove`    | Remove successfully transported files form the archive directory.                                                                      |
| `-k, --key KEY`   | Private key file name in PEM format (TLS). Defaults to '/etc/xroad/ssl/internal.key'                                                   |
| `-c, --cert CERT` | Client certificate file in PEM format (TLS). Defaults to '/etc/xroad/ssl/internal.crt'                                                 |
| `--cacert FILE`   | CA certificate file to verify the peer (TLS). The file may contain multiple CA certificates. The certificate(s) must be in PEM format. |
| `--noauth`        | Skip TLS client authentication (key and cert not required).                                                                            |
| `-h, --help`      | This help text.                                                                                                                        |

The archive file has been successfully transferred when the archiving server returns the HTTP status code `200`.

Set the system parameter `xroad.message-log-archiver.archive-transfer-command` to set up a transferring script, as described in Section [10.7](#107-changing-a-system-parameter), for example:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set --yes -- xroad.message-log-archiver.archive-transfer-command '/usr/share/xroad/scripts/archive-http-transporter.sh -r http://my-archiving-server/cgi-bin/upload'
```

The message log archiver reads the parameter each time it runs; no service restart is needed.

An example CGI script for a demo archiving server, for testing or development purposes, is available as [`demo-upload.pl`](https://github.com/nordic-institute/X-Road/blob/develop/src/service/message-log-archiver/scripts/demo-upload.pl) on GitHub.

### 11.3 Using a Remote Database

The message log database can be located outside of the Connector. The following guide describes how to configure and populate a remote database schema for the message log. It is assumed that access to the database from the Connector has been configured. For detailed information about the configuration of database connections, refer to \[[JDBC](#Ref_JDBC)\].

1.  Create a database user at remote database host:

    ```bash
    postgres@db_host:~$ createuser -P messagelog_user
    Enter password for new role: <messagelog_password>
    Enter it again: <messagelog_password>
    ```

2.  Create a database owned by the message log user at remote database host:

    ```bash
    postgres@db_host:~$ createdb messagelog_dbname -O messagelog_user -E UTF-8
    ```

3.  Verify connectivity from Connector to the remote database:

    ```bash
    user@security_server:~$ psql -h db_host -U messagelog_user messagelog_dbname
    Password for user messagelog_user: <messagelog_password>
    psql (9.3.9)
    SSL connection (cipher: DHE-RSA-AES256-GCM-SHA384, bits: 256)
    Type "help" for help.
    messagelog_dbname=>
    ```

4.  Stop the services that use the message log database, `xroad-proxy` and `xroad-auxiliary-service` (which runs the message log archiver):

    ```bash
    root@security_server:~# systemctl stop xroad-proxy xroad-auxiliary-service
    ```

5.  Configure the database connection parameters to achieve encrypted connections, in `/etc/xroad/db.properties`:

    ```properties
    xroad.db.messagelog.hibernate.jdbc.use_streams_for_binary = true
    xroad.db.messagelog.hibernate.connection.driver_class = org.postgresql.Driver
    xroad.db.messagelog.hibernate.connection.url = jdbc:postgresql://db_host:5432/messagelog_dbname?ssl=true&sslfactory=org.postgresql.ssl.NonValidatingFactory
    xroad.db.messagelog.hibernate.connection.username = messagelog_user
    xroad.db.messagelog.hibernate.connection.password = messagelog_password
    ```

    The property names are listed in [Annex A of the Connector Installation Guide](ig-ss_x-road_v8_security_server_installation_guide.md#annex-a-security-server-default-database-properties).

6.  Populate the database schema and start the services:

    ```bash
    root@security_server:~# /usr/share/xroad/scripts/setup_messagelog_db.sh
    root@security_server:~# systemctl start xroad-proxy xroad-auxiliary-service
    ```

    The script connects with the user in `/etc/xroad/db.properties` and creates the schema. When the database has a separate admin user, add it to `/etc/xroad.properties` (or `/etc/xroad/xroad.properties` if that file exists) (`messagelog.database.admin_user` and `messagelog.database.admin_password`) before running the script.

## 12 Audit Log

The Connector keeps an audit log. The audit log events are generated by the user interface and the management REST API when the user changes the system's state or configuration. The user actions are logged regardless of whether the outcome was a success or a failure. The complete list of the audit log events is described in \[[SPEC-AL](#Ref_SPEC-AL)\].

Actions that change the system state or configuration but are not carried out using the user interface or the management REST API are not logged (for example, X-Road software installation and upgrade, user creation and permission granting, and changing the configuration files).

An audit log record contains correlation-id, which can be used to link the record to other log messages about the same request.

An audit log record also contains:

-   the description of the user action,

-   the date and time of the event,

-   the username of the user performing the action,

-   the IP address of the request sender, when it is known,

-   the authentication type used for this request (Session, ApiKey or HttpBasicPam)
    - `Session` – session based authentication (web application)
    - `ApiKey` - direct API call using API key authentication
    - `HttpBasicPam` – HTTP basic authentication with PAM login (for api key management API operations)

-   the API url for this request, and

-   the data related to the event.

For example, registering a new client in the Connector produces the following log record:

  `2020-06-03T11:00:51+00:00 my-security-server-host correlation-id: [24b47d04dc6e1c49] INFO  [default] 2020-06-03T11:00:51.944Z - {"event":"Register client","user":"admin1","ipaddress":"192.0.2.10","auth":"Session","url":"/api/v1/clients/DEV:COM:222:SUB/register","data":{"memberSubsystemName":null,"clientIdentifier":{"objectType":"SUBSYSTEM","xroad_instance":"DEV","memberClass":"COM","memberCode":"222","subsystemCode":"SUB"},"managementRequestId":42,"clientStatus":"registration in progress"}}`

The event is present in JSON \[[JSON](#Ref_JSON)\] format, in order to ensure machine processability.
The field event represents the description of the event, the field user represents the user name of the performer, the field ipaddress represents the IP address of the request sender, and the field data represents data related with the event.
Field auth represents the authentication type, and url represents the API url.
The failed action event record contains additional fields reason for the error message, and boolean warning to document whether failure was due to an unhandled warning.
For example:

  `2020-06-03T10:57:46+00:00 my-security-server-host correlation-id: [49458d51a0bbe9ed] INFO  [default] 2020-06-03T10:57:46.417Z - {"event":"Log in to token failed","user":"admin1","ipaddress":"192.0.2.10","reason":"org.niis.xroad.securityserver.restapi.service.TokenService$PinIncorrectException: Signer.PinIncorrect: PIN incorrect","warning":false,"auth":"Session","url":"/api/v1/tokens/0/login","data":{"tokenId":"0","tokenSerialNumber":null,"tokenFriendlyName":"softToken-0"}}`

By default, audit log is located in the file

```
/var/log/xroad/audit.log
```


### 12.1 Changing the Configuration of the Audit Log

The X-Road software writes the audit log to the *syslog* (*rsyslog*) using UDP interface (default port is 514). Corresponding configuration is located in the file

```
/etc/rsyslog.d/90-udp.conf
```

The audit log records are written with level INFO and facility LOCAL0. By default, log records of that level and facility are saved to the X-Road audit log file

```
/var/log/xroad/audit.log
```

The default behavior can be changed by editing the *rsyslog* configuration file

```
/etc/rsyslog.d/40-xroad.conf
```

Restart the *rsyslog* service to apply the changes made to the configuration file

```bash
service rsyslog restart
```

The audit log is rotated by *logrotate* when the file reaches 100 MB. To configure the audit log rotation, edit the *logrotate* configuration file

```
/etc/logrotate.d/xroad-proxy
```

### 12.2 Archiving the Audit Log

In order to save hard disk space and avoid loss of the audit log records during Connector crash, it is recommended to archive the audit log files periodically to an external storage or a log server.

The X-Road software does not offer special tools for archiving the audit log. The `rsyslog` can be configured to redirect the audit log to an external location.


## 13 Back up and restore

It is possible to back up and later restore Connector configuration. A backup archive file contains the
following configuration:

- copy of serverconf database
- user modifiable configuration files
- keys and certificates
  - Connector's auth key and certificate
  - Participants' sign keys and certificates (that are stored in soft token)
  - Connector's internal TLS key and certificate
  - Connector's UI key and certificate
- database credentials
- OpenBao secret store data: `/etc/openbao` without the root token and unseal keys, and a dump of the OpenBao database

Notice that starting from X-Road v7.0, the backup archive file no longer contains the local override file `/etc/xroad/services/local.conf`, but instead `/etc/xroad/services/local.properties` file will be included.

**N.B.** Message log database encryption keys, and message log archives encryption and signing keys are included in the backups only if they are stored under the `/etc/xroad` directory. However, they should not be stored in the `/etc/xroad/gpghome` subdirectory since it is excluded from the backups.

Backups contain sensitive information that must be kept secret (for example, private keys and database credentials).
In other words, leaking this information could easily lead to full compromise of Connector. Therefore, it is
highly recommended that backup archives are encrypted and stored securely. Should the information still leak for whatever
reason the Connector should be considered as compromised and reinstalled from scratch.

Connector backups are signed and optionally encrypted. The GNU Privacy Guard [GnuPG] is used for encryption and signing.
Connector's backup encryption key is generated during Connector initialisation. In addition to the
automatically generated backup encryption key, additional public keys can be used to encrypt backups.

### 13.1 Back up and Restore in the User Interface

**Access rights:** [System Administrator](#xroad-system-administrator)

The backup and restore view can be accessed from the main menu by selecting **Settings**, then the **Backup And Restore** tab.

To **back up configuration**, follow these steps.

1.  In the main menu, select **Settings** and in the view that opens click the **Backup And Restore** tab.

2.  Click **Back up config.**

3.  The configuration backup file appears in the list of configuration backup files.

4.  To save the configuration backup file to the local file system, click **Download** on the configuration file's row.

To **restore configuration**, follow these steps.

1.  Click **Restore** on the appropriate row in the list of configuration backup files and click **Yes**.

2.  The Connector restarts and a dialog explains that you will be redirected to the login page once the service is available again. If the restore request itself fails, an error notification is shown instead.

If something goes wrong while restoring the configuration it is possible to revert back to the old configuration.
Connector stores so called pre-restore configuration automatically to `/var/lib/xroad/conf_prerestore_backup.tar`. The user interface lists only GPG-signed `.gpg` backups, so restore this file with the command line interface described in the next chapter. The restore script writes a new pre-restore archive to the same path before it extracts the backup, so first copy the file to another location, then restore the copy with the `-F` and `-P` options, for example `-F -P -f /root/conf_prerestore_backup.tar`.

To **delete a configuration backup file**, click **Delete** on the appropriate row in the configuration backup file list and then click **Yes**.

To **upload a configuration backup file** from the local file system to the Connector, click **Upload backup**
and select a file. If a backup file with the same name already exists, confirm the overwrite by clicking **Yes**. The uploaded configuration file appears in the list of configuration files. Bear in mind
that only files signed with current Connector encryption key can be restored via user interface. All other archives
can be restored only from command line.

As long as original keypair is intact no additional steps are needed even when backup encryption is turned on.

### 13.2 Restore from the Command Line

To restore configuration from the command line, the following data must be available:

-   The X-Road ID of the Connector

To find the X-Road ID of the Connector, the following command can be used:

```bash
cat /etc/xroad/gpghome/openpgp-revocs.d/<file-name>.rev | grep uid
```

It is expected that the restore command is run by the xroad user.

In order to restore configuration, the following command should be used:

```bash
/usr/share/xroad/scripts/restore_xroad_proxy_configuration.sh \
-s <Security Server ID> -f <path + filename> [-P -N]
```

For example:

```bash
/usr/share/xroad/scripts/restore_xroad_proxy_configuration.sh \
-s DEV/COM/222/SS1 \
-f /var/lib/xroad/backup/conf_backup_20140703-110438.gpg
```

In case original backup encryption and signing key is lost additional parameters can be specified to skip decryption and/or
signature verification. Use `-P` command line switch when backup archive is already decrypted externally and `-N` switch to
skip checking archive signature.

If a backup is restored on a new uninitialized (the initial configuration hasn't been completed) Connector, the
Connector's gpg key must be manually created before restoring the backup:

```bash
/usr/share/xroad/scripts/generate_gpg_keypair.sh /etc/xroad/gpghome <Security Server ID>
```

If it is absolutely necessary to restore the system from a backup made on a different Connector, the forced mode
of the restore command can be used with the -F option together with unencrypted backup archive flags. For example:

```bash
/usr/share/xroad/scripts/restore_xroad_proxy_configuration.sh \
-F -P -f /var/lib/xroad/backup/conf_backup_20140703-110438.tar
```

In case backup archives were encrypted they have to be first unencrypted in external safe environment and then securely
transported to Connector filesystem.

### 13.3 Automatic Backups

By default the Connector backs up its configuration automatically once every day, and removes automatic backups
older than 30 days once every day. The schedule and the retention period are X-Road system parameters:

- `xroad.auxiliary-service.backup.autobackup-cron-expression`: cron expression for the automatic backup, `0 15 3 * * ?` (default).
- `xroad.auxiliary-service.backup.autobackup-keep-for`: how long automatic backups are kept, 30 days (default, shown as `PT720H` in the UI).
- `xroad.auxiliary-service.backup.autobackup-delete-old-backups-cron`: cron expression for the job that removes automatic backups older than the retention period, `0 0 4 * * ?` (default).

Set the property as described in Section [10.7](#107-changing-a-system-parameter) and restart the `xroad-auxiliary-service`
service, for example:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set --yes -- xroad.auxiliary-service.backup.autobackup-cron-expression "0 15 3 * * ?"
```

In a clustered Connector setup, the automatic backup job and the backup removal job run only on the primary node. Secondary nodes skip both jobs.

**Note:** In cases where automatic backup is not required, it is suggested to disable it by setting
`xroad.auxiliary-service.backup.autobackup-cron-expression` to `off`. The same applies to the backup removal job
and `xroad.auxiliary-service.backup.autobackup-delete-old-backups-cron`.

### 13.4 Backup Encryption Configuration

Backups are always signed, but backup encryption is initially turned off. The backup encryption settings are X-Road
system parameters:

- `xroad.auxiliary-service.backup.encryption-enabled`: backup encryption enabled, false (default) or true.
- `xroad.auxiliary-service.backup.encryption-keyids`: a comma-separated list of the key ids of additional encryption keys.

Set the properties as described in Section [10.7](#107-changing-a-system-parameter) and restart the `xroad-auxiliary-service`
service.

To turn backup encryption on, set the `xroad.auxiliary-service.backup.encryption-enabled` parameter to true. Additional
encryption keys can be imported in the `/etc/xroad/gpghome` keyring and key identifiers listed using the `xroad.auxiliary-service.backup.encryption-keyids` parameter. It is recommended to set up at least one additional key, otherwise the backups will be unusable in case Connectors private key is lost. It is up to Connectors administrator to check that keys used are sufficiently strong, there are no automatic checks.

Warning. All keys listed in `xroad.auxiliary-service.backup.encryption-keyids` must be present in the gpg keyring or backup fails.

Additional keys for backup encryption should be generated and stored outside Connector in a secure environment.
After gpg keypair has been generated, public key can be exported to a file (backupadmin@example.org is the name of the
key being exported) using this command:

```bash
gpg --output backupadmin.publickey --armor --export backupadmin@example.org
```

Resulting file `backupadmin.publickey` should be moved to Connector and imported to backup gpg keyring. Administrator should make sure that the key has not been changed during transfer, for example by validating the key fingerprint.

Private keys corresponding to additional backup encryption public keys must be handled safely and kept in secret. Any of
them can be used to decrypt backups and thus mount attacks on the Connectors.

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

Turn encryption on and add the key id to the backup encryption parameters as described in Section [10.7](#107-changing-a-system-parameter), and restart the `xroad-auxiliary-service` service.

To decrypt the encrypted backups, use the following syntax:

```bash
gpg --homedir /etc/xroad/gpghome --decrypt <backup name> --output <output file name>
```

### 13.5 Verifying Backup Archive Consistency

During restore Connector verifies consistency of backup archives automatically, archives are not checked during upload.
Also, it is possible to verify the consistency of the archives externally. For verifying the consistency externally,
Connector's public key is needed. When backups are encrypted, then a private key for decrypting archive is also needed.
GPG uses "sign then encrypt" scheme, so it is not possible to verify encrypted archives without decrypting them.

Automatic backup verification is only possible when original Connector keypair is available. Should keypair on the
Connector be lost for whatever reason, automatic verification is no longer possible. Therefore, it is recommended
to export backup encryption public key and import it into separate secure environment. If backups are encrypted,
Connector public key should be imported to keyrings holding additional encryption keys, so that backups can be
decrypted and verified in these separate environments.

To export Connectors backup encryption public key use the following command:

```bash
gpg --homedir /etc/xroad/gpghome --armor --output server-public-key.gpg --export <instanceIdentifier>/<memberClass>/<memberCode>/<serverCode>
```

where `<instanceIdentifier>/<memberClass>/<memberCode>/<serverCode>` is the Connector id,
for example, `DEV/COM/222/SS1`.

Resulting file (`server-public-key.gpg`) should then be exported from Connector and imported to GPG keystore used
for backup archive consistency verification.

## 14 Diagnostics

**Access rights:** [System Administrator](#xroad-system-administrator), [Connector Observer](#xroad-securityserver-observer) (view only)

Click **Diagnostics** in the main menu.

The Diagnostics view contains the following tabs:
- **Overview** – overview of the Connector status information
- **Traffic** – visual overview of the Connector traffic
- **Connection Testing** – test connectivity to the Registry and other Connectors

### 14.1 Diagnostics Overview

In the **Overview** tab of the **Diagnostics** view you can view the status information of:

- Connector Java version;
- Connector mail notification configuration and status;
- Connector services;
    - global configuration client;
    - timestamping operation;
    - downloading OCSP responses from the OCSP responder;
- Connector encryption configuration;
    - backup encryption;
    - message log archive encryption and grouping;
    - message log database encryption;
- Connector proxy memory usage.

Each item is shown in its own card, in the order listed above.

#### 14.1.1 Examine Connector Java version information

Connector Java version information provides the following details:

| Column                     | Description                                           |
|----------------------------|-------------------------------------------------------|
| Status                     | Green/red                                             |
| Message                    | Status message                                        |
| Vendor name                | Vendor name of Java that the Connector is using |
| Java version               | Java version number that the Connector is using |
| Earliest supported version | Earliest supported Java version number                |
| Latest supported version   | Latest supported Java version number                  |

To refresh the status, refresh the page.

The status colors indicate the following:
- **Red indicator** – Connector's java version number isn't supported
- **Green indicator** – Connector's java version number is supported

#### 14.1.2 Examine Connector mail notification status information

Connector mail notification status information covers:

| Column                  | Description                                                                                 |
|-------------------------|-----------------------------------------------------------------------------------------------|
| Mail server configuration | **Configured** or **Configuration incomplete**                                              |
| Mail notification types | Each notification type with its own status, **Enabled** or **Disabled**                       |
| Recipients' emails      | The configured recipient addresses; a **Send test e-mail** button next to each address sends a test message to that address |

The mail notification types are: **ACME certificate automatically activated notifications**, **ACME certificate automatic activation failure notifications**, **ACME failure notifications**, **ACME success notifications**, and **AUTH certificate registered notifications**.

Mail notifications are sent automatically to the configured recipients for the following events, depending on the configuration: authentication certificate renewal over ACME succeeded or failed, signing certificate renewal over ACME succeeded or failed, and authentication certificate registration succeeded.

#### 14.1.3 Examine Connector services status information

Connector services status information is shown in three cards.

**Global configuration**

| Column              | Description                                                       |
|---------------------|---------------------------------------------------------------------|
| Status              | Green/blue/red                                                    |
| Message              | Status message                                                    |
| Last successful URL | The URL the global configuration was last downloaded from         |
| Previous Update     | The time of the global configuration client's last run            |
| Next Update         | The estimated time of the global configuration client's next run  |

**Timestamping**

One row per configured timestamping service:

| Column           | Description                                   |
|------------------|------------------------------------------------|
| Status           | Green/blue/red                                |
| Service URL      | The URL of the timestamping service            |
| Cost Type        | The cost type of the timestamping service      |
| Message          | Status message                                 |
| Previous Update  | The time of the last timestamping operation    |

**OCSP responders**

Grouped by certification service (the distinguished name of the certification authority). One row per OCSP responder of that certification service:

| Column          | Description                                            |
|-----------------|-----------------------------------------------------------|
| Status          | Green/blue/red                                         |
| Service URL     | The URL of the OCSP responder                          |
| Cost Type       | The cost type of the OCSP responder                    |
| Message         | Status message                                         |
| Previous Update | The time of the last contact with the OCSP responder   |
| Next Update     | The latest possible time for the next OCSP refresh     |

To refresh the service statuses, refresh the page.

The status colors indicate the following:
- **Red indicator** – service cannot be contacted or is not operational
- **Blue indicator** – service has been contacted but is yet to have been used to verify its status
- **Green indicator** – service has been successfully contacted and used to verify it is operational

The status message offers more detailed information on the current status.

If a section of the diagnostics view appears empty, it means that there either is no configured service available or that checking the service status has failed. If sections are empty, try refreshing the diagnostics view or check the service configuration.

#### 14.1.4 Examine Connector encryption status information

**Backup encryption**

The status shows whether backup encryption is **Enabled** or **Disabled**. The **Configured Key Id** list contains all the additional encryption keys that are present in the configuration. If the list is empty, only the system generated default encryption key is used. When the backup encryption is **Disabled**, the list is always empty.

The status colors indicate the following:
- **Red indicator** – there's an error with checking the backup encryption status
- **Blue indicator** – backup encryption is disabled
- **Green indicator** – backup encryption is enabled

**Message log archive encryption**

The status shows whether message log archive encryption is **Enabled** or **Disabled**. The Grouping rule shows the grouping level (`NONE`, `MEMBER`, `SUBSYSTEM`) of the message log archives.

The list of **Participant identifier** / **Key id** pairs includes a list of Participants using the Connector and the encryption key(s) associated with the Participant when the grouping level is `MEMBER` or `SUBSYSTEM`. When the grouping level is `NONE`, the list is always empty. If no Participant-specific key is associated with a Participant, there's a warning icon in the **Key id** column. If the key id is missing and there's only the warning icon in the **Key id** column, the Participant is using the system generated default encryption key. Instead, if the warning icon is after the key id, the Participant is using the user generated default encryption key, set with the configuration property `xroad.message-log-encryption.archive.default-key-id` in the **System Parameters** tab of the **Settings** view. It's strongly recommended to use user generated Participant-specific encryption keys.

Each Participant can have multiple Participant-specific encryption keys configured. If multiple keys are configured for a single Participant, the key IDs are presented as a comma separated list.

The status colors indicate the following:
- **Red indicator** – there's an error with checking the message log archive encryption status
- **Blue indicator** – message log archive encryption is disabled
- **Green indicator** – message log archive encryption is enabled

**Message log database encryption**

The status shows whether message log database encryption is **Enabled** or **Disabled**.

The status colors indicate the following:
- **Red indicator** – there's an error with checking the message log database encryption status
- **Blue indicator** – message log database encryption is disabled
- **Green indicator** – message log database encryption is enabled

#### 14.1.5 Examine Connector proxy memory usage information

Connector proxy memory usage information provides the following details:

| Column           | Description                                                     |
|------------------|----------------------------------------------------------------|
| Status           | Green/blue                                                      |
| Message          | Status message                                                  |
| Used memory (%)  | The proxy's used memory, and the used memory as a percentage of the maximum |
| Maximum memory   | The proxy's maximum allocated memory                            |
| Threshold        | The configured memory usage alert threshold, or "Not set." if no threshold is configured |

The status colors indicate the following:
- **Blue indicator** – the proxy's memory usage is above the configured threshold
- **Green indicator** – the proxy's memory usage is below the configured threshold, or no threshold is configured

#### 14.1.6 Download diagnostics report

It is possible to download a diagnostics report file which can be included as additional information when registering issues for the Connector.
File includes following information:
- X-Road and Java version
- OS version
- Configuration overrides from local.yaml (the full set of configured override values, not only the property names)
- Authentication certificates (name, status, is it active)
- Global configuration status
- OCSP responders status
- Timestamping status
- Whether the Connector runs in a container, and whether a cluster node configuration (`/etc/xroad/conf.d/node.ini`) exists
- Installed X-Road packages
- Running Java processes
- Is maintenance mode enabled

File is in JSON format and can be downloaded by clicking the **Download Diagnostic Report** button.

### 14.2 Connector Traffic

The **Traffic** tab of the **Diagnostics** view displays a graph representation of number of requests passed through the Connector.

**NOTE:** Connector Traffic view depends on data collected by the operational monitoring add-on of the proxy. The add-on must be enabled by setting the system parameter `xroad.proxy.addon.op-monitor.enabled` to `true` (see section [15.1.2](#1512-enabling-operational-monitoring-on-a-connector)).

By default, the tab displays all the requests handled during the last 7 days. The displayed data can be filtered using controls on top of the tab:
- **Period** - start and end date/time of the period to display.
- **Party** - Participant, subsystem, or service participating in the message exchange. The service dropdown displays only the services defined by the selected subsystem. If no subsystem is selected or subsystem has no defined services, the service dropdown is disabled.
- **Exchange role** - the role of this Connector in the message exchange. The options are **Producer** and **Client**.
- **Status** - the status of the message exchange. The options are "Success" and "Failure".

While the end of the period is before its start, the tab sends no request and displays no data. A client of the Connector REST API that sends such a request, or a request that is outside the supported limits, receives the HTTP status 400 with the error code `operational_data_intervals_out_of_range`. The limits are stated in the OpenAPI definition of the Connector REST API.

### 14.3 Connector Connection Testing

The **Connection Testing** tab of the **Diagnostics** view allows testing connectivity from the Connector to the Registry and other Connectors.

The tab is divided into three logical blocks:
- Registry
- Other Connector
- Management Connector

Each block contains predefined tests that validate communication with the corresponding service. Test results include a status indicator ("Green" or "Red") and a detailed message to assist troubleshooting.

A **Test** button next to each row allows re-running the specific connection test.

A [Connector Observer](#xroad-securityserver-observer) sees only the Registry block.

## 14.3.1 Testing the connection to the Registry

This block allows verifying that the Connector can reach the Registry and download the configuration necessary for normal operation.

**Global configuration download**

Tests ports `80` and `443` to verify that the Global Configuration can be downloaded from the Registry. If the Registry is clustered, then all clustered node addresses are included in the test. For federated Dataspaces, if the `configuration-client.allowed-federations` property is enabled, the configuration download URLs for the allowed federated Dataspaces are also included. Note that even if the global configuration contains multiple federated Dataspaces, not all of them may be enabled on the Connector.

✔ `Everything ok` — indicates that the Registry global configuration access via `HTTP`/`HTTPS` on ports `80`/`443` is reachable.

Examples of error messages:
- `Connection error, unknown host - cs: Name or service not known` — the Registry hostname cannot be resolved. Check DNS configuration.
- `IO error - (certificate_unknown) PKIX path building failed: sun.security.provider.certpath.SunCertPathBuilderException...` — the Connector doesn't trust the CA that issued Registry's TLS certificate. The root certificate of the CA that was used to issue Registry's TLS certificate must be added to the Connector's Java truststore. For the guidelines on Publish global configuration over HTTPS, please refer to [UG-SEC](ug-sec_x_road_security_hardening.md).

**Authentication certificate registration service**

Tests connectivity to the Registry on port `4001` (used by the registration service and must be accessible by every Connector registered to the ecosystem).

✔ `Everything ok` — indicates that the Authentication Certificate Registration Service is reachable and that the Connector’s authentication certificate has been added. However, only the existence of the authentication certificate is checked, not its validity.

Examples of error messages:
- `Connection error, unknown host - cs: Name or service not known | Certificate not found - No auth cert found` — the Registry hostname cannot be resolved, and the Connector has no authentication certificate added.
- `Certificate not found - No auth cert found` —  there are no connection issues, but the Connector's authentication certificate has not been added.

## 14.3.2 Testing the connection to other Connectors

**Access rights:** [System Administrator](#xroad-system-administrator)

This block enables testing communication with any other Connector in the same Dataspace (or federated Dataspaces). The functionality uses the `listMethods` meta service to test communication with other Connectors. Passing the test requires that the target Connector allows incoming connections to ports `5500` and `5577` from the source Connector.

Field descriptions:
- **Source Client** — a list of Participants and subsystems registered on the client Connector that can be used as a Source Client.
- **REST** / **SOAP** — radio buttons for the protocol used to complete the connection test.
- **Target** row, **Dataspace** dropdown — the Dataspace where the Target Client is registered. This can be the same Dataspace where the Source Client is registered or a federated Dataspace.
- **Target** row, **Target Client** — a list of clients registered on other Connectors. Also, clients registered on the same Connector with the Source Client are included to allow local testing. If federation is enabled and federated Dataspaces exist in the configuration, registered clients of federated Dataspaces are included as well.
- **Target** row, **Connector** — a list of Connectors where the Target Client is registered. If the Target Client is registered on multiple Connectors, all of them are listed for selection.

✔ `Everything ok` — indicates that there are no network, configuration, or certificate issues preventing communication between the two Connector client.

Examples of error messages:
- `server.clientproxy.ssl_authentication_failed - Security server has no valid authentication certificate`.

## 14.3.3 Testing the connection to Management Connector

**Access rights:** [System Administrator](#xroad-system-administrator)

This block tests communication with the Management Connector, including capability to send management requests (such as client register, client disable, ...).

Field descriptions:
- **Source Client** - the owner Participant of the client Connector (preset, cannot be changed).
- **REST** / **SOAP** - disabled radio buttons; **SOAP** is selected, since management services only support `SOAP`.
- **Target** row, **Dataspace** dropdown - the same Dataspace where the Source Client is registered (preset, cannot be changed).
- **Target** row, **Target Client** - the subsystem providing the management services (preset, cannot be changed).
- **Target** row, **Connector** - if management services are registered on multiple Connectors, the user is able to select the desired target Connector.

✔ `Everything ok` - indicates that there are no network, configuration, or certificate issues preventing communication with the management Connector.

## 15 Operational Monitoring

**Operational monitoring data** contains data about request exchange (such as the ID-s of the client and the service, various attributes of the message read from the message header, request and response timestamps, SOAP sizes etc.) of the X-Road Connector(s).

**The operational monitoring daemon** collects and shares operational monitoring data of the X-Road Connector(s) as part of request exchange, shares this data, calculates and shares health statistics (the timestamps and number of successful/unsuccessful requests, various metrics of the duration and the SOAP message size of the requests, etc.). The data fields that are stored and shared are described in \[[PR-OPMON](#Ref_PR-OPMON)\].

The Connector caches operational monitoring data in the **operational monitoring buffer**. One operational data record is created for each request during the message exchange. Connector forwards operational data cached in the operational monitoring buffer to the operational monitoring daemon. Successfully forwarded records are removed from the operational monitoring buffer.

The operational monitoring daemon makes operational and health data available to the owner of the Connector, regular clients and the central monitoring client via the Connector.

The owner of the Connector and the central monitoring client are able to query the records of all clients. For a regular client, only the records associated with that client are available. The internal IP of the Connector is included in the response only for the owner of the Connector and central monitoring client.

**NOTE:** All the commands in the following sections must be carried out using root permissions.

**NOTE:** The operational monitoring parameters are X-Road system parameters. Set them as described in Section [10.7](#107-changing-a-system-parameter). The services to restart after a change are listed in \[[UG-OPMONSYSPAR](#Ref_UG-OPMONSYSPAR)\].


### 15.1 Operational Monitoring Buffer

In general, the operational monitoring buffer is an internal component of the Connector and thus being not directly used by the end user.

The parameters of the operational monitoring buffer are X-Road system parameters. Their names start with `xroad.proxy.addon.op-monitor.`. They have been documented in \[[UG-OPMONSYSPAR](#Ref_UG-OPMONSYSPAR)\].

The default values of the parameters have been chosen to be sufficient under expected average load using the minimum hardware recommended.


#### 15.1.1 Stopping the Collecting of Operational Data

If, for any reason, operational data should not be collected and forwarded to the operational monitoring daemon, set the parameter `xroad.proxy.addon.op-monitor.buffer.size` to 0 as described in Section [10.7](#107-changing-a-system-parameter) and restart the `xroad-proxy` service.

In addition, if the package `xroad-opmonitor` is installed, stop the operational monitoring daemon and keep it from starting again, also after a reboot:

```bash
systemctl disable --now xroad-opmonitor
```


#### 15.1.2 Enabling Operational Monitoring on a Connector

The Connector sends operational data to the operational monitoring daemon only when the parameter `xroad.proxy.addon.op-monitor.enabled` is *true*. The default value is *false*. The country profiles EE, FI, IS and FO set it to *true*.

1. Install the package `xroad-opmonitor`. On Ubuntu:

   ```bash
   apt install xroad-opmonitor
   ```

   On RHEL:

   ```bash
   dnf install xroad-opmonitor
   ```

2. Set the parameter `xroad.proxy.addon.op-monitor.enabled` to *true* as described in Section [10.7](#107-changing-a-system-parameter).

3. If the collecting of operational data was stopped as described in section [15.1.1](#1511-stopping-the-collecting-of-operational-data), undo it. Remove the buffer size property as described in Section [10.7](#107-changing-a-system-parameter), so that the default value applies, and enable the daemon again:

   ```bash
   systemctl enable xroad-opmonitor
   ```

4. Restart the xroad-proxy service. The proxy reads the parameters only at startup. The restart also starts the xroad-opmonitor service:

   ```bash
   service xroad-proxy restart
   ```

5. Check that the daemon is active. The command must print `active`:

   ```bash
   systemctl is-active xroad-opmonitor
   ```

   Then open the **Traffic** tab of the **Diagnostics** view (see section [14.2](#142-connector-traffic)). The tab shows the requests that the Connector handles after the restart.

Keep the default values of the parameters `xroad.common-rpc.channel.op-monitor.host` and `xroad.common-rpc.channel.op-monitor.port`.


### 15.2 Operational Monitoring Daemon

The parameters of the operational monitoring daemon are X-Road system parameters. Their names start with `xroad.op-monitor.`. They have been documented in \[[UG-OPMONSYSPAR](#Ref_UG-OPMONSYSPAR)\].

Similarly to the operational monitoring buffer, the default values of the parameters have been chosen to be sufficient under expected average load using the minimum recommended hardware.

An external operational monitoring daemon reads its parameters from a settings file on its own host. See section [15.3.1](#1531-installing-and-configuring-an-external-operational-monitoring-daemon).

In the following sections, some parameters are described which may be required to be changed more likely.

#### 15.2.1 Configuring the Health Statistics Period

By default, health statistics are provided for a period of 600 seconds (10 minutes). This means that if no request exchange has taken place for 10 minutes, all the statistical metrics are reset. Please refer to \[[PR-OPMON](#Ref_PR-OPMON)\] for a detailed overview of the health metrics available.

To change the health statistics period, set the parameter `xroad.op-monitor.health-statistics-period-seconds`.

#### 15.2.2 Configuring the Parameters Related to Database Cleanup

Depending on the load and resources of the system, it may be necessary to change the interval of the removal of old database records.

The parameter `xroad.op-monitor.keep-records-for-days` should be edited, for instance if the disk fills up before cleanup occurs, or alternatively, if the default period of 7 days is too short. The parameter `xroad.op-monitor.clean-interval` (a Cron expression \[[CRON](#Ref_CRON)\]) defines how often the system checks whether cleanup should be done. If the default period of 12 hours is too long or short it should be edited according to your needs.

#### 15.2.3 Connection and Trust Between the Connector and the Operational Monitoring Daemon

The Connector communicates with the operational monitoring daemon over gRPC. The connection is secured with TLS. For configuring the endpoint, the following parameters are available.

In the configuration of the operational monitoring daemon (the listener):

`xroad.op-monitor.rpc.listen-address` – listening address of the daemon (by default the value is set to *127.0.0.1*).

`xroad.op-monitor.rpc.port` – listening port (by default the value is set to *2081*).

In the configuration of the Connector (the channel to the daemon):

`xroad.common-rpc.channel.op-monitor.host` – host of the daemon (by default the value is set to *127.0.0.1*).

`xroad.common-rpc.channel.op-monitor.port` – port of the daemon (by default the value is set to *2081*).

**How the trust is chosen**

The proxy and the admin-service connect to the operational monitoring daemon and present the shared internal gRPC certificate of the Connector. What they trust depends on the Operational Monitoring CA (see section [15.3.3](#1533-exchanging-ca-certificates-with-an-external-operational-monitoring-daemon)):

- When an Operational Monitoring CA is stored, the connections trust only this CA and verify the host name of the daemon against its certificate.
- When no Operational Monitoring CA is stored, the connections trust the Connector RPC CA.

The trust is chosen when a connection is created, on its first use. Therefore, after the Operational Monitoring CA is uploaded, replaced or deleted, restart the proxy and the admin-service. If the Operational Monitoring CA cannot be read from the secret store (OpenBao) or is not a valid certificate, the call fails with the error code `op_monitor_trust_failure`. Check the secret store and the stored CA.


### 15.3 External Operational Monitoring Daemon

By default, the operational monitoring daemon runs on the Connector host. It can run on a separate host instead. A daemon on a separate host is an external operational monitoring daemon.

One operational monitoring daemon serves one Connector. Do not connect several Connectors to the same daemon.


#### 15.3.1 Installing and Configuring an External Operational Monitoring Daemon

Install the package `xroad-opmonitor` on the external host. On Ubuntu, follow section 2.10 of the [Connector Installation Guide](ig-ss_x-road_v8_security_server_installation_guide.md#210-installing-an-external-operational-monitoring-daemon). On RHEL, follow section 2.10 of the [Connector Installation Guide for RHEL](ig-ss_x-road_v8_security_server_installation_guide_for_rhel.md#210-installing-an-external-operational-monitoring-daemon).

The external host and the Connector must run the same X-Road version. The external host needs no configuration client and no configuration anchor.

The daemon uses the clock of its own host for the time windows of the queries. Before you start, synchronise the clocks of the external host and the Connector host, for example with NTP.

To make a Connector use an external operational monitoring daemon, follow these steps. Steps 2, 4 and 5 are on the external host, steps 6 to 8 on the Connector host. Step 3 has parts on both hosts.

1. Install the package `xroad-opmonitor` as described above.

2. Generate the TLS identity of the daemon as described in section [15.3.2](#1532-generating-the-tls-identity-of-an-external-operational-monitoring-daemon). Give the host that the Connector connects to as the DNS name or IP address, so that the certificate carries it as a subject alternative name.

3. Exchange the CA certificates as described in section [15.3.3](#1533-exchanging-ca-certificates-with-an-external-operational-monitoring-daemon): install the Connector RPC CA on the external host and upload the CA of the daemon to the Connector. Restart the daemon and the Connector services only as step 5 and step 7 say.

4. Write the settings file of the daemon, as described in **The settings file** below.

5. Open the firewall of the external host for the listening port of the daemon (by default *2081*) from the Connector. Then start the daemon and check that it is active:

   ```bash
   service xroad-opmonitor restart
   systemctl is-active xroad-opmonitor
   ```

   The second command must print `active`. The first start after the installation fails until the host is configured (see **Startup failures** below).

6. On the Connector, set the parameters `xroad.common-rpc.channel.op-monitor.host` and `xroad.common-rpc.channel.op-monitor.port` to the address and the listening port of the external daemon, and set the parameter `xroad.proxy.addon.op-monitor.enabled` to *true*, as described in Section [10.7](#107-changing-a-system-parameter).

7. Restart the proxy and the admin-service on the Connector. A change of the channel host, the channel port or the Operational Monitoring CA takes effect only after this restart:

   ```bash
   service xroad-proxy restart
   service xroad-proxy-ui-api restart
   ```

   The proxy restart loses the operational monitoring records that are buffered in its memory and not yet stored (see the note in section [15.3.3](#1533-exchanging-ca-certificates-with-an-external-operational-monitoring-daemon)).

8. If the package `xroad-opmonitor` is installed on the Connector host, stop the local operational monitoring daemon and keep it from starting again, also after a reboot:

   ```bash
   systemctl disable --now xroad-opmonitor
   ```

**Settings that must agree on both hosts**

- `xroad.common-rpc.channel.op-monitor.host` (Connector) is an address on which the daemon listens (`xroad.op-monitor.rpc.listen-address`), and it is in the subject alternative names of the certificate of the daemon.
- `xroad.common-rpc.channel.op-monitor.port` (Connector) is the same as `xroad.op-monitor.rpc.port` (daemon).

**The settings file**

An external operational monitoring daemon reads its parameters from the file `/etc/xroad/conf.d/op-monitor-settings.yaml`. The system user `xroad` must be able to read the file. The daemon reads the file once, at startup. After a change, restart the daemon.

The file has one YAML document. Each line has one parameter, written as a full parameter name, a colon and a value. The daemon reads every value as text. Example of a file for an external host that the Connector reaches at 192.0.2.10:

```yaml
xroad.op-monitor.rpc.listen-address: 192.0.2.10
xroad.op-monitor.rpc.port: 2081
xroad.op-monitor.rpc.identity-source: file
xroad.op-monitor.rpc.file-identity.private-key-path: /etc/xroad-opmonitor/ssl/server.key
xroad.op-monitor.rpc.file-identity.certificate-path: /etc/xroad-opmonitor/ssl/server.crt
xroad.op-monitor.rpc.file-identity.trusted-ca-path: /etc/xroad-opmonitor/external-rpc-ca.pem
```

Other `xroad.op-monitor.*` parameters (see [UG-OPMONSYSPAR](#Ref_UG-OPMONSYSPAR)) are set in the same way. The daemon uses the default value of a parameter that is not in the file.

A file that is not valid or a value that cannot be parsed stops the daemon at startup, and the error names the file and the line, or the parameter. An unknown parameter name only produces a warning in the daemon log. An X-Road 7 `.ini` file is not valid.

**Loading the identity**

The daemon loads its identity from files when `xroad.op-monitor.rpc.identity-source` is `file`. The default value is `openbao`. In file mode, op-monitor does not use or connect to OpenBao for its TLS identity. The files are the private key and the certificate that the tool described in section [15.3.2](#1532-generating-the-tls-identity-of-an-external-operational-monitoring-daemon) creates, and the trusted CA file, which is the Connector RPC CA file `external-rpc-ca.pem` downloaded as described in section [15.3.3](#1533-exchanging-ca-certificates-with-an-external-operational-monitoring-daemon). The system user `xroad` must have permission to read the three files.

**Startup failures**

With `xroad.op-monitor.rpc.identity-source` set to *file*, the daemon does not start, and does not fall back to OpenBao, when a path parameter is not set or a file of the identity is missing, not readable or not valid. The error in the daemon log names the parameter, or the file and the reason. When the identity source is `openbao` (the default) and the host has no OpenBao token, the daemon stops with an error that begins with `op-monitor is not configured:`. This is the expected result of the first start after the installation.

**Backup**

A standalone external host has no X-Road backup tool. Include in its backup process the settings file `/etc/xroad/conf.d/op-monitor-settings.yaml`, `/etc/xroad/db.properties`, the file with the database administrator credentials `/etc/xroad.properties` (or `/etc/xroad/xroad.properties` if that file exists), the directory `/etc/xroad-opmonitor/ssl`, the Connector RPC CA file and the operational monitoring database. The backup holds private keys: protect it as carefully as the keys themselves.

#### 15.3.2 Generating the TLS Identity of an External Operational Monitoring Daemon

An external operational monitoring daemon takes its private key, certificate and trusted Connector RPC CA from files (see section [15.3.1](#1531-installing-and-configuring-an-external-operational-monitoring-daemon)).

The identity files are not part of the Connector configuration. The administrator creates them with the tool described below, and installs the Connector RPC CA downloaded as described in section [15.3.3](#1533-exchanging-ca-certificates-with-an-external-operational-monitoring-daemon).

**Creating the identity files**

The package `xroad-opmonitor` contains the tool `/usr/share/xroad/scripts/generate_opmonitor_rpc_identity.sh`. It needs `openssl`, does not need a secret store, and must be run as root on the external operational monitoring daemon host. The system user `xroad` must exist.

```bash
/usr/share/xroad/scripts/generate_opmonitor_rpc_identity.sh [--days <n>] [--ca-days <n>] [--force-new-ca] <dns-name|ip-address>...
```

| Option           | Description                                                                                                                                                               |
|------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `--days <n>`     | Validity of the server certificate in days. Default *3650* (10 years).                                                                                                    |
| `--ca-days <n>`  | Validity of the op-monitor CA in days. Default *7300* (20 years). Used only when a CA is created or replaced; on a rerun that keeps the CA, the tool ignores it and says so. |
| `--force-new-ca` | Replaces the existing op-monitor CA. See **Rerunning the tool and replacing the CA** below.                                                                               |
| `-h`, `--help`   | Shows the usage.                                                                                                                                                          |

Each value of `--days` and `--ca-days` must be a positive whole number of at most six digits. A server certificate must be shorter-lived than its CA: when the tool creates a CA, it refuses `--days` that is not smaller than `--ca-days`, and when it keeps the CA, it refuses `--days` that reaches past the end of the CA validity.

The tool needs at least one DNS name or IP address (IPv4 or IPv6) and refuses to run without one. The names become the subject alternative names (SAN) of the server certificate. The SAN must contain the exact host that the Connector connects to, which is the value of `xroad.common-rpc.channel.op-monitor.host`: a DNS name needs a DNS SAN, and an IP address needs an IP SAN. Give all names on every run. The new certificate holds only the names given in that run.

Example of creating the identity for an external operational monitoring daemon host that the Connector reaches by a name and by an address:

```bash
sudo /usr/share/xroad/scripts/generate_opmonitor_rpc_identity.sh opmonitor.example.org 192.0.2.10
```

The tool writes the files into the directory `/etc/xroad-opmonitor/ssl`, which it creates when it is missing. The directory is outside `/etc/xroad`, so the shared package scripts’ ownership changes under `/etc/xroad/ssl` do not affect it. The directory is controlled by root, so the user `xroad` cannot replace it or add, remove, or rename files in it. Of the files, the user `xroad` owns only `server.key`. On every run the tool sets the owners and permissions shown in the table below. The tool refuses to run before changing any files if it is not run as root; if the output directory, `ca.crt` or `ca.key` is a symbolic link; if an existing directory on the path from `/` to the output directory is not owned by root or is writable by its group or others; or if only one of `ca.crt` and `ca.key` exists and `--force-new-ca` is not given (see **Rerunning the tool and replacing the CA** below).

| File or directory          | Content                                                    | Public or private | Owner and permissions                           |
|----------------------------|------------------------------------------------------------|-------------------|-------------------------------------------------|
| `/etc/xroad-opmonitor`     | Parent directory                                           | -                 | `root:root`, `0755`                             |
| `/etc/xroad-opmonitor/ssl` | Directory of the identity files                            | -                 | `root:root`, `0755`                             |
| `ca.crt`                   | The op-monitor CA certificate, one PEM certificate         | Public            | `root:root`, `0644`                             |
| `ca.key`                   | The private key of the op-monitor CA                       | Private           | `root:root`, `0400`; readable by root only      |
| `server.key`               | The private key of the daemon, unencrypted PKCS#8          | Private           | `xroad:xroad`, `0400`; readable by `xroad` only |
| `server.crt`               | The certificate of the daemon, signed by the op-monitor CA | Public            | `root:root`, `0644`                             |

Both keys are RSA 2048 and the certificates are signed with SHA-256. The key algorithm is fixed; the tool has no option to change it. The op-monitor CA certificate has the basic constraint CA:TRUE and the key usages for signing certificates. The server certificate has the SAN given on the command line and the extended key usages for both server authentication and client authentication.

Only `ca.crt` is sent to the Connector: the administrator uploads it to the Connector as the Operational Monitoring CA (see section [15.3.3](#1533-exchanging-ca-certificates-with-an-external-operational-monitoring-daemon)). It holds a single certificate and no private key, so the Connector accepts it. Never copy `ca.key` or `server.key` to the Connector.

The daemon does not use `ca.key` while it runs. The tool needs it to issue a replacement server certificate under the existing CA. The tool stores it as `root:root` with mode `0400`. Protecting the CA private key, and any backup that contains it, is the administrator's responsibility.

Removing the package `xroad-opmonitor` leaves `/etc/xroad-opmonitor` in place.

**Rerunning the tool and replacing the CA**

Run the tool again, with the SAN, to renew or change the server certificate. The result depends on the option `--force-new-ca`.

*A rerun without `--force-new-ca`*:

- keeps `ca.crt` and `ca.key` unchanged;
- creates a new server private key and a new server certificate, signed by the same CA. The tool never reuses the current server key;
- needs no new import of the CA into the Connector.

Restart the operational monitoring daemon to load the new key and certificate:

```bash
service xroad-opmonitor restart
```

Renewing the server certificate under the existing CA requires `ca.key`. If only one of `ca.crt` and `ca.key` exists, the tool stops without changing anything. If `ca.key` is lost, the only way to issue a new server certificate is a new CA: run the tool with `--force-new-ca` and import the new CA into the Connector (see below). If neither file exists, the tool creates a new CA, which also needs a new import.

*A run with `--force-new-ca`* replaces the op-monitor CA with a new one, together with the server key and certificate. After the run:

1. Upload the new `ca.crt` to the Connector as the Operational Monitoring CA (see section [15.3.3](#1533-exchanging-ca-certificates-with-an-external-operational-monitoring-daemon)), and restart the proxy and admin-service as described there.
2. Restart the operational monitoring daemon to load the replaced identity.

Until the new CA has been imported into the Connector and the proxy, admin-service and op-monitor have been restarted, the Connector cannot connect to the operational monitoring daemon.


#### 15.3.3 Exchanging CA Certificates with an External Operational Monitoring Daemon


The Connector and an operational monitoring daemon on a separate host connect over TLS. Each side must trust the Certification Authority (CA) that issued the other side's certificate. Two CA certificates are exchanged:

- The **Connector RPC CA** is the CA of the Connector host. It signs the certificates of the Connector's RPC connections and is kept in the Connector's secret store (OpenBao). The administrator downloads it from the Connector and installs it on the operational monitoring daemon host.
- The **Operational Monitoring CA** is the CA that issued the certificate of the operational monitoring daemon. The administrator uploads it to the Connector.

Only CA certificates are exchanged. No private key is uploaded or downloaded.

Both CAs are managed in the Connector user interface and in the management REST API (see chapter [19](#19-management-rest-api)).

**Access rights:**

- View the CAs: [Security Officer](#xroad-security-officer), [Registration Officer](#xroad-registration-officer), [Service Administrator](#xroad-service-administrator), [System Administrator](#xroad-system-administrator), [Connector Observer](#xroad-securityserver-observer)
- Download the Connector RPC CA: [Security Officer](#xroad-security-officer), [Registration Officer](#xroad-registration-officer), [Service Administrator](#xroad-service-administrator), [System Administrator](#xroad-system-administrator)
- Upload, replace and delete the Operational Monitoring CA: [Security Officer](#xroad-security-officer), [System Administrator](#xroad-system-administrator)

**NOTE:** A change to the Operational Monitoring CA takes effect only after the proxy and admin-service are restarted. See **Applying the changes** below and section [15.2.3](#1523-connection-and-trust-between-the-connector-and-the-operational-monitoring-daemon).

**NOTE:** The proxy keeps operational monitoring records in memory until it stores them in the operational monitoring daemon. When the proxy restarts, the records that are not yet stored are lost. This holds for a graceful restart too. By default the buffer holds 20000 records. When the buffer is full, the oldest records are dropped.

**NOTE:** One download covers one Connector RPC CA. An external operational monitoring daemon with the file-based identity (see section [15.3.1](#1531-installing-and-configuring-an-external-operational-monitoring-daemon)) trusts exactly one configured Connector RPC CA.

_To view the Connector RPC CA and the Operational Monitoring CA_, follow these steps.

1. In the main menu, select **Keys and certificates**.

2. In the opening view, select the **Operational Monitoring Trust** tab.

   The **Connector RPC CA** section shows the SHA-256 hash (fingerprint) of the Connector RPC CA. The **Operational Monitoring CA** section shows the SHA-256 hash of the stored Operational Monitoring CA, or "No Operational Monitoring CA is stored".

3. To see all details of a CA, click its hash.

   The view shows the full certificate data, including the Subject Distinguished Name, the Issuer Distinguished Name and the validity dates (Not Before, Not After). To return to the tab, click **Operational Monitoring Trust** in the breadcrumbs or close the view.

_To upload the Operational Monitoring CA_, follow these steps.

1. In the main menu, select **Keys and certificates**.

2. In the opening view, select the **Operational Monitoring Trust** tab.

3. In the **Operational Monitoring CA** section, click **Upload** and select the CA certificate file.

   The Connector stores the certificate and shows its hash. The view reminds you to restart the proxy and admin-service to apply the change.

The file must hold exactly one CA certificate, in PEM or DER format. The CA can be a root CA or an intermediate CA, and it must be valid at the time of the upload. In a PEM file, text outside the certificate block is ignored.

The Connector rejects any other file with HTTP status 400 and one of the following error codes. The user interface shows the message in the second column.

| Error code                          | Message                                                                                                 | Cause                                                                                                     |
|-------------------------------------|---------------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------------|
| `ca_cert_empty`                     | The file is empty                                                                                       | The file has no content, or only whitespace.                                                              |
| `ca_cert_not_a_certificate`         | The file is not a PEM or DER encoded certificate                                                        | The file is neither a PEM certificate nor a DER certificate, for example a DER-encoded private key.       |
| `ca_cert_multiple_certificates`     | The file contains more than one certificate. Upload only the CA certificate that issues the certificate | The file has more than one certificate, or more than one PEM block of any type. Bundles are not accepted. |
| `ca_cert_key_material`              | The file contains private key material. Upload the CA certificate only                                  | The file has a PEM private key, alone or together with a certificate.                                     |
| `ca_cert_not_a_ca`                  | The certificate is not a CA certificate                                                                 | The certificate has no basic constraints extension with `cA=true`, for example a server certificate.      |
| `ca_cert_unsupported_key_algorithm` | The CA certificate public key must be RSA or EC                                                         | The public key of the certificate is neither RSA nor EC, for example Ed25519 or DSA.                      |
| `ca_cert_expired`                   | The CA certificate has expired                                                                          | The validity period of the certificate has ended.                                                         |
| `ca_cert_not_yet_valid`             | The CA certificate is not yet valid                                                                     | The validity period of the certificate has not started.                                                   |

A rejected upload leaves the stored Operational Monitoring CA unchanged. Uploading the stored certificate again succeeds and changes nothing.

_To replace the Operational Monitoring CA_, follow the steps for uploading. When a CA is stored, the button is named **Replace**. The new certificate replaces the stored one. The Connector keeps one Operational Monitoring CA at a time.

_To delete the Operational Monitoring CA_, follow these steps.

1. In the main menu, select **Keys and certificates**.

2. In the opening view, select the **Operational Monitoring Trust** tab.

3. In the **Operational Monitoring CA** section, click **Delete**, then click **Yes** in the confirmation dialog.

   The view reminds you to restart the proxy and admin-service to apply the change.

After the restart, the Connector trusts only the Connector RPC CA again, as for an operational monitoring daemon on the same host. Deleting does not change the host and port settings of the operational monitoring daemon connection. Deleting when no Operational Monitoring CA is stored succeeds and changes nothing.

_To download the Connector RPC CA_, follow these steps.

1. In the main menu, select **Keys and certificates**.

2. In the opening view, select the **Operational Monitoring Trust** tab.

3. In the **Connector RPC CA** section, click **Download** and save the file `external-rpc-ca.pem` to the local file system.

   The file contains exactly one certificate, in PEM format, and no private key. Downloading again returns the same file.

_To install the Connector RPC CA on the operational monitoring daemon host_, follow these steps.

1. Copy the file `external-rpc-ca.pem` to the operational monitoring daemon host by hand. The Connector does not deliver it.

2. Check that the file is the right one by comparing its SHA-256 fingerprint with the hash shown in the **Connector RPC CA** section. The two values must be the same:

   ```bash
   openssl x509 -in external-rpc-ca.pem -noout -fingerprint -sha256
   ```

3. Store the file in a directory of your choice. The system user `xroad` must have permission to read it.

4. Set the path of this file as `xroad.op-monitor.rpc.file-identity.trusted-ca-path` in the settings file (see **The settings file** in section [15.3.1](#1531-installing-and-configuring-an-external-operational-monitoring-daemon)). The daemon reads the file at startup. When the daemon is already running, restart it. During the setup in section 15.3.1, step 5 does this restart:

   ```bash
   service xroad-opmonitor restart
   ```

**Applying the changes**

The Connector uses the Operational Monitoring CA when it creates its connections to the operational monitoring daemon. After the Operational Monitoring CA is uploaded, replaced or deleted, restart the proxy and admin-service on the Connector. During the setup in section 15.3.1, step 7 does this restart:

```bash
service xroad-proxy restart
service xroad-proxy-ui-api restart
```

Until the restart, the stored Operational Monitoring CA and the CA in use can differ.

The proxy restart loses the operational monitoring records that are buffered in its memory and not yet stored (see the note at the beginning of this section). Plan the restart accordingly.

**Management REST API**

The same operations are available in the management REST API (see chapter [19](#19-management-rest-api) and \[[REST_UI-API](#Ref_REST_UI-API)\]). The roles are the same as in the user interface.

| Operation                                       | Request                                                                                      | Response                                                                                 |
|-------------------------------------------------|----------------------------------------------------------------------------------------------|------------------------------------------------------------------------------------------|
| View the Connector RPC CA                 | `GET /api/v1/system/external-rpc-ca`                                                         | `200` with the certificate details                                                       |
| Download the Connector RPC CA             | `GET /api/v1/system/external-rpc-ca/download`                                                | `200` with one PEM certificate, content type `application/x-pem-file`                    |
| View the Operational Monitoring CA              | `GET /api/v1/system/op-monitor-ca`                                                           | `200` with the certificate details, or `204` when no Operational Monitoring CA is stored |
| Upload or replace the Operational Monitoring CA | `POST /api/v1/system/op-monitor-ca`, multipart form with the file in the field `certificate` | `200` with the certificate details, or `400` with one of the error codes                 |
| Delete the Operational Monitoring CA            | `DELETE /api/v1/system/op-monitor-ca`                                                        | `204`, also when no Operational Monitoring CA is stored                                  |

A request without the required role returns `403`. If the Connector RPC CA is not available, the two Connector RPC CA requests return `404` with the error code `external_rpc_ca_not_available`. If the secret store cannot be read or written, the requests return `500`.

Examples of uploading the Operational Monitoring CA and downloading the Connector RPC CA:

```bash
curl -X POST --header "Authorization: X-Road-ApiKey token=<api key>" -F "certificate=@op-monitor-ca.pem" "https://localhost:4000/api/v1/system/op-monitor-ca" -k

curl -X GET --header "Authorization: X-Road-ApiKey token=<api key>" "https://localhost:4000/api/v1/system/external-rpc-ca/download" -o external-rpc-ca.pem -k
```

**Backup**

Both CAs are stored in the secret store (OpenBao).

- When the secret store is installed on the Connector host, the OpenBao data is included in the configuration backup described in chapter [13](#13-back-up-and-restore). The backup archive then contains both CAs.
- When the secret store is remote, the configuration backup does not include it. Back up the remote secret store separately.

#### 15.3.4 Switching Back to a Local Operational Monitoring Daemon

To make the Connector use the operational monitoring daemon on its own host again, follow these steps on the Connector host.

1. Delete the Operational Monitoring CA, as described in section [15.3.3](#1533-exchanging-ca-certificates-with-an-external-operational-monitoring-daemon).

2. Set the parameters `xroad.common-rpc.channel.op-monitor.host` and `xroad.common-rpc.channel.op-monitor.port` to their default values, *127.0.0.1* and *2081*, as described in Section [10.7](#107-changing-a-system-parameter).

3. Restart the proxy and the admin-service. The proxy restart loses the operational monitoring records that are buffered in its memory and not yet stored (see the note in section [15.3.3](#1533-exchanging-ca-certificates-with-an-external-operational-monitoring-daemon)):

   ```bash
   service xroad-proxy restart
   service xroad-proxy-ui-api restart
   ```

4. Make sure that the package `xroad-opmonitor` is installed (see section [15.1.2](#1512-enabling-operational-monitoring-on-a-connector), step 1). Then enable and start the local service:

   ```bash
   systemctl enable --now xroad-opmonitor
   ```

The records stored in the database of the external daemon stay on the external host. They are not moved to the local daemon.

## 16 Environmental Monitoring

Environmental monitoring provides details of the Connectors such as operating system, memory, disk space, CPU load, running processes and installed packages, etc.


### 16.1 Usage via SOAP API

Environmental monitoring provides SOAP API via X-Road message protocol extension. SOAP messages are described in \[[PR-ENVMONMES](#Ref_PR-ENVMONMES)\].

Monitoring extension schema is defined in \[[MONITORING_XSD](#Ref_MONITORING_XSD)\].

### 16.2 Limiting environmental monitoring remote data set

It is possible to limit what non-owners who are allowed to query environmental monitoring data can request, with the configuration property `xroad.env-monitor.limit-remote-data-set`. Set the property as described in Section [10.7](#107-changing-a-system-parameter) and restart `xroad-monitor`. When the property is set to `true`, non-owners get only the certificate, operating system and X-Road version information. The default value is `false`. The Connector owner always gets the full data set, regardless of this property.

## 17 Logs and System Services

**To read logs**, a user must have root user's rights or belong to the `xroad` and/or `adm` system group.


### 17.1 System Services

The most important system services of a Connector are as follows.

| **Service**                | **Purpose**                                                                                                                                                        | **Log**                                                                                                                  |
|----------------------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------|
| `xroad-proxy`              | Message exchanger. Also the data plane that the dataspace control plane calls.                                                                                     | `/var/log/xroad/proxy.log`, <br/>`/var/log/xroad/clientproxy-access.log` and <br/>`/var/log/xroad/serverproxy-access.log` |
| `xroad-signer`             | Manager process for keys and certificates                                                                                                                          | `/var/log/xroad/signer.log`                                                                                              |
| `xroad-confclient`         | Client process for the global configuration distributor                                                                                                            | `/var/log/xroad/confclient.log`                                                                                          |
| `xroad-proxy-ui-api`       | Management UI and REST API                                                                                                                                         | `/var/log/xroad/proxy-ui-api.log` and <br/>`/var/log/xroad/proxy-ui-api-access.log`                                      |
| `xroad-auxiliary-service`  | Backups of the configuration (manual and automatic) and removal of old automatic backups. Scheduled message log archiving and cleaning of the message logs.         | `/var/log/xroad/auxiliary-service.log` and <br/>`/var/log/xroad/message-log-archiver.log`                                |
| `xroad-ds-control-plane`   | Dataspace control plane: Dataspace Protocol catalog requests, contract negotiations and transfer processes with other Connectors                            | `/var/log/xroad/ds-control-plane.log`                                                                                    |
| `xroad-ds-identity-hub`    | Dataspace identity hub: the DID documents of the Connector, the Security Token Service and the Credentials API                                               | `/var/log/xroad/ds-identity-hub.log`                                                                                     |
| `xroad-monitor`            | Environmental monitoring                                                                                                                                           | `/var/log/xroad/monitor.log`                                                                                             |
| `xroad-opmonitor`          | Operational monitoring. Present only when the package `xroad-opmonitor` is installed.                                                                              | `/var/log/xroad/opmonitor.log`                                                                                           |
| `openbao`                  | Secret store. Present only when the local secret store (package `xroad-secret-store-local`) is installed.                                                          | systemd journal (`journalctl -u openbao`)                                                                                |
| `xroad-secret-store-local` | Sets up the local secret store at every start: initializes and unseals OpenBao when needed, and then exits. Its state is `active (exited)` after a successful run.  | systemd journal (`journalctl -u xroad-secret-store-local`)                                                               |

The message log archiver (`/usr/share/xroad/bin/xroad-message-log-archiver`, package `xroad-message-log-archiver`) is not a system service. The service `xroad-auxiliary-service` runs it on the schedules set by the parameters `xroad.auxiliary-service.message-log.archive-cron` and `xroad.auxiliary-service.message-log.clean-cron`, and the archiver writes its own log `/var/log/xroad/message-log-archiver.log`. When the message log is disabled (`xroad.proxy.message-log.enabled` is `false`), the archiving and cleaning do not run.

Starting `xroad-proxy` also starts other services, and the set depends on the operating system:

- On Ubuntu, it starts `xroad-signer`, `xroad-confclient`, `xroad-monitor` and, when installed, `xroad-opmonitor`.
- On RHEL, it starts the same services and also `xroad-proxy-ui-api` and `xroad-auxiliary-service`. Starting `xroad-proxy` therefore also brings back the user interface and the scheduled backup and message log jobs, if they were stopped.

On both, it does not start the dataspace services `xroad-ds-control-plane` and `xroad-ds-identity-hub`. Start, stop and restart services by name.

System services are managed through the *systemd* facility.

**To start a service**, issue the following command as a `root` user:

```bash
systemctl start <service>
```

**To stop a service**, enter:

```bash
systemctl stop <service>
```

**To restart a service**, enter:

```bash
systemctl restart <service>
```

**To list the X-Road services and their states**, enter:

```bash
systemctl list-units "xroad-*" openbao.service
```

Services use the [default unit start rate limits](https://www.freedesktop.org/software/systemd/man/systemd-system.conf.html#DefaultStartLimitIntervalSec=).
An exception to this is `xroad-proxy-ui-api`, which uses a longer start rate limit ([5 starts / 40 seconds](https://github.com/nordic-institute/X-Road/blob/develop/deployment/native-packages/src/xroad/ubuntu/generic/xroad-proxy-ui-api.service#L6-7))
to prevent infinite restart-loop in some specific error situations.

### 17.2 Logging configuration

The default logging configuration is packaged in the services. Changes to it are stored in the file `/etc/xroad/conf.d/local.yaml`, which all the services read. Restart the services after changing the file. The log files of the services are listed in [17.1 System Services](#171-system-services).

Default settings for logging are the following:

-   logging level: INFO;

-   rolling policy: whenever the file size reaches 100 MB. The rotated files are compressed.

The audit log events are sent to the local syslog and written by `rsyslog` to `/var/log/xroad/audit.log` (see [12 Audit Log](#12-audit-log)).


### 17.3 Fault Detail UUID

In case a Connector encounters an error condition during the message exchange, the Connector returns a SOAP Fault message \[[PR-MESS](#Ref_PR-MESS)\] containing a UUID (a universally unique identifier, e.g. `1328e974-4fe5-412c-a4c4-f1ac36f20b14`) as the fault detail to the service client's information system. The UUID can be used to find the details of the occurred error from the `xroad-proxy` log.

## 18 Federation

Federation allows Connectors of two different Dataspaces to exchange messages with each other. The Dataspaces
are federated at the Registry level. After this, Connectors can be configured to opt-in to the federation.
By default, federation is disabled and configuration data for other Dataspaces will not be downloaded.

The federation can be allowed for all Dataspaces that the Registry offers, or a list of specific
(comma-separated) Dataspaces. The default is to allow none. The values are case-insensitive.

To override the default value, set the configuration property `xroad.configuration-client.allowed-federations` as
described in Section [10.7](#107-changing-a-system-parameter), e.g.:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set --yes -- xroad.configuration-client.allowed-federations all
```

To restore the default, set the value to `none`, or remove the row with `db_property.sh remove` (the user interface and
the management REST API can only change the value, not remove the row). The `xroad-confclient` service needs to be
restarted for the change to take effect.

Below are some examples for the value of `xroad.configuration-client.allowed-federations`.

To allow federation with all offered Dataspaces:
```
all
```

To allow federation with specific Dataspaces `xe-test` and `ee-test`:
```
xe-test,ee-test
```

To disable federation, set the value to:
```
none
```

Please note that if the keyword `all` is present in the comma-separated list, it will override the single allowed
Dataspaces. The keyword `none` will override all other values. This means that the following setting will allow all
federations:
```
xe-test, all, ee-test
```
And the following will allow none:
```
xe-test, all, none, ee-test
```

## 19 Management REST API

Connector has a REST API that can be used to do all the same server configuration operations that can be done
using the web UI.

Management REST API is protected with an API key based authentication. To execute REST calls, API keys need to be created.

REST API is protected by TLS. Since server uses self signed certificate, the caller needs to accept this (for example
with `curl` you might use `--insecure` or `-k` option).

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

If the default limits are too restricting (or too loose), they can be overridden with these configuration properties:
- `xroad.proxy-ui-api.request-size-limit-regular`
- `xroad.proxy-ui-api.request-size-limit-binary-upload`
- `xroad.proxy-ui-api.rate-limit-requests-per-second`
- `xroad.proxy-ui-api.rate-limit-requests-per-minute`

Set them as described in Section [10.7](#107-changing-a-system-parameter) and restart the `xroad-proxy-ui-api` service.

Size limit parameters support formats from [DataSize](https://docs.spring.io/spring/docs/current/javadoc-api/org/springframework/util/unit/DataSize.html),
for example `5MB`.

### 19.1 API key management operations

**Access rights:** [System Administrator](#xroad-system-administrator). A [Connector Observer](#xroad-securityserver-observer) can list API keys.

An API key is linked to a role or roles, and grants access to the operations that are allowed for that role/roles.
Separate REST endpoints exist for API key management.
API key management endpoints are authenticated to with [HTTP basic authentication](https://en.wikipedia.org/wiki/Basic_access_authentication) (username and password)
or with session authentication (for admin web application).
Basic authentication access is limited to localhost by default, but this can
be changed using System Parameters \[[UG-SYSPAR-8](#Ref_UG-SYSPAR-8)\].

#### 19.1.1 Creating new API keys

A new API key is created with a `POST` request to `/api/v1/api-keys`. Message body must contain the roles to be
associated with the key. Server responds with data that contains the actual API key. After this point the key
cannot be retrieved, as it is not stored in plaintext.

```bash
curl -X POST -u <user>:<password> https://localhost:4000/api/v1/api-keys --data '["XROAD_SECURITYSERVER_OBSERVER","XROAD_REGISTRATION_OFFICER"]' --header "Content-Type: application/json" -k
{
  "roles": [
    "XROAD_REGISTRATION_OFFICER",
    "XROAD_SECURITYSERVER_OBSERVER"
  ],
  "id": 61,
  "key": "23bc57cd-b1ba-4702-9657-8d53e335c843"
}

```

In this example the created key was `23bc57cd-b1ba-4702-9657-8d53e335c843`.

#### 19.1.2 Listing API keys

Existing API keys can be listed with a `GET` request to `/api/v1/api-keys`. This lists all keys, regardless of who has created them.

```bash
curl -X GET -u <user>:<password> https://localhost:4000/api/v1/api-keys -k
[
  {
    "id": 59,
    "roles": [
      "XROAD_REGISTRATION_OFFICER",
      "XROAD_SECURITYSERVER_OBSERVER",
      "XROAD_SERVICE_ADMINISTRATOR"
    ]
  },
  {
    "id": 60,
...

```

You can also retrieve a single API key with a `GET` request to `/api/v1/api-keys/{id}`.

```bash
curl -X GET -u <user>:<password> https://localhost:4000/api/v1/api-keys/59 -k
{
  "id": 59,
  "roles": [
    "XROAD_REGISTRATION_OFFICER",
    "XROAD_SECURITYSERVER_OBSERVER",
    "XROAD_SERVICE_ADMINISTRATOR"
  ]
}

```

#### 19.1.3 Updating API keys

An existing API key is updated with a `PUT` request to `/api/v1/api-keys/{id}`. Message body must contain the roles to be
associated with the key. Server responds with data that contains the key id and roles associated with the key.

```bash
curl -X PUT -u <user>:<password> https://localhost:4000/api/v1/api-keys/60 --data '["XROAD_SECURITYSERVER_OBSERVER","XROAD_REGISTRATION_OFFICER"]' --header "Content-Type: application/json" -k
{
  "id": 60,
  "roles": [
    "XROAD_REGISTRATION_OFFICER",
    "XROAD_SECURITYSERVER_OBSERVER"
  ]
}

```

#### 19.1.4 Revoking API keys

An API key can be revoked with a `DELETE` request to `/api/v1/api-keys/{id}`. Server responds with `HTTP 200` if
revocation was successful and `HTTP 404` if key did not exist.

```bash
curl -X DELETE -u <user>:<password> https://localhost:4000/api/v1/api-keys/60  -k
```

#### 19.1.5 API key caching

API keys are cached in memory, which is typically not a problem in standard Connector configurations.
However, if you have multiple Connectors configured to share the same `serverconf` database
and use multiple nodes to access the REST API and execute API key management operations, the caches of different nodes can become out of sync.

For instance, revoking an API key from `node 1` may not be recognized by `node 2`, which can still grant access to REST API endpoints with the revoked API key. To address this issue, there are a few potential solutions:

- **Option A:** Consider decreasing the configuration property `xroad.proxy-ui-api.cache-api-key-ttl` (seconds) from its default of **60** to a shorter value. Doing so will reduce the risk of stale values being returned, thus improving security.
- **Option B:** Direct all REST API operations to the same Connector node.
- **Option C:** Always restart REST API modules when API key operations are executed.
- **Option D:** Disable the API key cache by setting `xroad.proxy-ui-api.cache-api-key-ttl` to `-1`. This option will degrade API throughput and should only be used when other options do not work.

Set the property as described in Section [10.7](#107-changing-a-system-parameter) and restart the `xroad-proxy-ui-api` service.

### 19.2 Executing REST calls

**Access rights:** Depends on the API.

Once a valid API key has been created, it is used by providing an `Authorization: X-Road-ApiKey token=<api key>` HTTP
header in the REST calls. For example

```bash
curl --header "Authorization: X-Road-ApiKey token=ff6f55a8-cc63-4e83-aa4c-55f99dc77bbf" "https://localhost:4000/api/v1/clients" -k
[
  {
    "id": "DEV:COM:222:SUBSYSTEM_1",
    "member_name": "Example Member",
    "member_class": "COM",
    "member_code": "222",
    "subsystem_code": "SUBSYSTEM_1",
    "status": "SAVED"
  }
...
```

The available APIs are documented in OpenAPI specification \[[REST_UI-API](#Ref_REST_UI-API)\]. Access rights for different APIs follow the same rules
as the corresponding UI operations.
Access to regular APIs is allowed from all IP addresses by default, but this can
be changed using System Parameters \[[UG-SYSPAR-8](#Ref_UG-SYSPAR-8)\].

### 19.3 Correlation ID HTTP header

The REST API endpoints return an **x-road-ui-correlation-id** HTTP header. This header is also logged in `proxy-ui-api.log`, so it
can be used to find the log messages related to a specific API call.

The correlation ID header is returned for all requests, both successful and failed ones.

For example, these log messages are related to an API call with correlation ID `3d5f193102435242`:

```
2019-08-26 13:16:23,611 [https-jsse-nio-4000-exec-10] correlation-id:[3d5f193102435242] DEBUG o.s.s.w.c.HttpSessionSecurityContextRepository - The HttpSession is currently null, and the HttpSessionSecurityContextRepository is prohibited from creating an HttpSession (because the allowSessionCreation property is false) - SecurityContext thus not stored for next request
2019-08-26 13:16:23,611 [https-jsse-nio-4000-exec-10] correlation-id:[3d5f193102435242] WARN  o.s.w.s.m.m.a.ExceptionHandlerExceptionResolver - Resolved [org.niis.xroad.restapi.exceptions.ConflictException: local group with code koodi6 already added]
2019-08-26 13:16:23,611 [https-jsse-nio-4000-exec-10] correlation-id:[3d5f193102435242] DEBUG o.s.s.w.a.ExceptionTranslationFilter - Chain processed normally
```

### 19.4 Validation errors

An error response from the REST API can include validation errors if an unsupported parameter was provided with the request.

Example request and response of adding a new subsystem with illegal characters:
```
POST https://ss1:4000/api/v1/clients

Request body:
{
  "client": {
    "member_class": "COM",
    "member_code": "2/22",
    "subsystem_code": "Subsystem%1"
  },
  "ignore_warnings": false
}

Response body:
{
  "error": {
    "code": "validation_failure",
    "validation_errors": {
      "clientAddDto.client.memberCode": [
        "IdentifierChars"
      ],
      "clientAddDto.client.subsystemCode": [
        "IdentifierChars"
      ]
    }
  },
  "status": 400
}
```

In addition to the validation messages declared in the [Jakarta Validation API](https://jakarta.ee/specifications/bean-validation/), the following validation errors are possible:

| Error              | Explanation                                                                                                                 |
|--------------------|-----------------------------------------------------------------------------------------------------------------------------|
| `NoControlChars`   | The provided string contains [ISO control characters](https://en.wikipedia.org/wiki/Control_character) or zero-width spaces |
| `IdentifierChars`  | The provided string contains a colon `:`, semicolon `;`, forward slash `/`, backslash `\`, percent sign `%`, or a control character |

### 19.5 Warning responses

Error response from the Management API can include additional warnings that you can ignore if seen necessary. The warnings can be ignored by your decision, by executing the same operation with `ignore_warnings` boolean parameter set to `true`. *Always consider the warning before making the decision to ignore it.*

An example case:
1. Client executes a REST request, without `ignore_warnings` parameter, to backend.
2. Backend notices warnings and responds with error message that contains the warnings. Nothing is updated at this point.
3. Client determines if warnings can be ignored.
4. If the warnings can be ignored, client resends the REST request, but with `ignore_warnings` parameter set to `true`.
5. Backend ignores the warnings and executes the operation.

Error response with warnings always contains the error code `warnings_detected`.

Like errors, warnings contain an identifier (code) and possibly some metadata.

Warning example when trying to register a WSDL that produces non-fatal validation warnings:
```json
{
  "status": 400,
  "error": {
    "code": "warnings_detected"
  },
  "warnings": [
    {
      "code": "wsdl_validation_warnings",
      "metadata": [
        "WSDLValidator Error : Summary: Failures: 0, Warnings: 1 <<< WARNING! Operation 'someService' in PortType: {http://test.x-road.global/some-service}someService.servicePortType has no output message"
      ]
    }
  ]
}
```

Note that when you are using the admin UI and you encounter warnings, you will always be provided with a dialog with a **Continue** button in it. When you click **Continue**, the request is sent again but this time warnings will be ignored.

## 20 Migrating to Remote Database Host

Since version `6.22.0` Connector supports using remote databases. In case you have an already running Connector with local database, it is possible to migrate it to use remote database host instead. The instructions for this process are listed below.

1. Shutdown X-Road processes.

    ```bash
    systemctl stop "xroad*"
    ```

2. Dump the local databases to be migrated. You can find the passwords of users `serverconf_admin`, `messagelog_admin` and `opmonitor_admin` in `/etc/xroad.properties`. Also take into account that on a busy system the messagelog database can be quite large and therefore dump and restore can take considerable amount of time and disk space. Notice that the versions of the local PostgreSQL client and remote PostgreSQL server must match.

    ```bash
    pg_dump -F t -h 127.0.0.1 -p 5432 -U serverconf_admin -f serverconf.dat serverconf
    pg_dump -F t -h 127.0.0.1 -p 5432 -U messagelog_admin -f messagelog.dat messagelog
    pg_dump -F t -h 127.0.0.1 -p 5432 -U opmonitor_admin -f op-monitor.dat op-monitor
    ```

3. Shut down and mask local `postgresql` so it won't start when `xroad-proxy` starts.

    ```bash
    systemctl stop postgresql
    systemctl mask postgresql
    ```

4. Connect to the remote database server as the superuser `postgres` and create roles, databases and access permissions as follows.

    **serverconf** (required)
    ```bash
    psql -h <remote-db-url> -p <remote-db-port> -U postgres
    CREATE DATABASE serverconf ENCODING 'UTF8';
    REVOKE ALL ON DATABASE serverconf FROM PUBLIC;
    CREATE ROLE serverconf_admin LOGIN PASSWORD '<serverconf_admin password>';
    GRANT serverconf_admin to <superuser>;
    GRANT CREATE,TEMPORARY,CONNECT ON DATABASE serverconf TO serverconf_admin;
    \c serverconf
    CREATE EXTENSION hstore;
    CREATE SCHEMA serverconf AUTHORIZATION serverconf_admin;
    REVOKE ALL ON SCHEMA public FROM PUBLIC;
    GRANT USAGE ON SCHEMA public to serverconf_admin;
    CREATE ROLE serverconf LOGIN PASSWORD '<serverconf password>';
    GRANT serverconf to <superuser>;
    GRANT TEMPORARY,CONNECT ON DATABASE serverconf TO serverconf;
    GRANT USAGE ON SCHEMA public to serverconf;
    GRANT USAGE ON SCHEMA serverconf TO serverconf;
    GRANT SELECT,UPDATE,INSERT,DELETE ON ALL TABLES IN SCHEMA serverconf TO serverconf;
    GRANT SELECT,UPDATE ON ALL SEQUENCES IN SCHEMA serverconf TO serverconf;
    GRANT EXECUTE ON ALL FUNCTIONS IN SCHEMA serverconf to serverconf;
    ```

    **messagelog** (required)
    ```bash
    psql -h <remote-db-url> -p <remote-db-port> -U postgres
    CREATE DATABASE messagelog ENCODING 'UTF8';
    REVOKE ALL ON DATABASE messagelog FROM PUBLIC;
    CREATE ROLE messagelog_admin LOGIN PASSWORD '<messagelog_admin password>';
    GRANT messagelog_admin to <superuser>;
    GRANT CREATE,TEMPORARY,CONNECT ON DATABASE messagelog TO messagelog_admin;
    \c messagelog
    CREATE SCHEMA messagelog AUTHORIZATION messagelog_admin;
    REVOKE ALL ON SCHEMA public FROM PUBLIC;
    GRANT USAGE ON SCHEMA public to messagelog_admin;
    CREATE ROLE messagelog LOGIN PASSWORD '<messagelog password>';
    GRANT messagelog to <superuser>;
    GRANT TEMPORARY,CONNECT ON DATABASE messagelog TO messagelog;
    GRANT USAGE ON SCHEMA public to messagelog;
    GRANT USAGE ON SCHEMA messagelog TO messagelog;
    GRANT SELECT,UPDATE,INSERT,DELETE ON ALL TABLES IN SCHEMA messagelog TO messagelog;
    GRANT SELECT,UPDATE ON ALL SEQUENCES IN SCHEMA messagelog TO messagelog;
    GRANT EXECUTE ON ALL FUNCTIONS IN SCHEMA messagelog to messagelog;
    ```

    **op-monitor** (optional, required by xroad-opmonitor)

    If operational monitoring is going to be installed, run additionally the following commands. Again, the database and role names can be customized to suit your environment.

    ```bash
    psql -h <remote-db-url> -p <remote-db-port> -U postgres
    CREATE DATABASE "op-monitor" ENCODING 'UTF8';
    REVOKE ALL ON DATABASE "op-monitor" FROM PUBLIC;
    CREATE ROLE opmonitor_admin LOGIN PASSWORD '<opmonitor_admin password>';
    GRANT opmonitor_admin to <superuser>;
    GRANT CREATE,TEMPORARY,CONNECT ON DATABASE "op-monitor" TO opmonitor_admin;
    \c "op-monitor"
    CREATE SCHEMA opmonitor AUTHORIZATION opmonitor_admin;
    REVOKE ALL ON SCHEMA public FROM PUBLIC;
    GRANT USAGE ON SCHEMA public to opmonitor_admin;
    CREATE ROLE opmonitor LOGIN PASSWORD '<opmonitor password>';
    GRANT opmonitor to <superuser>;
    GRANT TEMPORARY,CONNECT ON DATABASE "op-monitor" TO opmonitor;
    GRANT USAGE ON SCHEMA public to opmonitor;
    GRANT USAGE ON SCHEMA opmonitor TO opmonitor;
    GRANT SELECT,UPDATE,INSERT,DELETE ON ALL TABLES IN SCHEMA opmonitor TO opmonitor;
    GRANT SELECT,UPDATE ON ALL SEQUENCES IN SCHEMA opmonitor TO opmonitor;
    GRANT EXECUTE ON ALL FUNCTIONS IN SCHEMA opmonitor to opmonitor;
    ```

5. Restore the database dumps on the remote database host.

    ```bash
    pg_restore -h <remote-db-url> -p <remote-db-port> -U serverconf_admin -O -n serverconf -1 -d serverconf serverconf.dat
    pg_restore -h <remote-db-url> -p <remote-db-port> -U messagelog_admin -O -n messagelog -1 -d messagelog messagelog.dat
    pg_restore -h <remote-db-url> -p <remote-db-port> -U opmonitor_admin -O -n opmonitor -1 -d op-monitor op-monitor.dat
    ```

6. Create properties file `/etc/xroad.properties` containing the superuser password.

    ```bash
    sudo touch /etc/xroad.properties
    sudo chown root:root /etc/xroad.properties
    sudo chmod 600 /etc/xroad.properties
    ```

7. Edit `/etc/xroad.properties`.

    ```properties
    serverconf.database.admin_user = serverconf_admin
    serverconf.database.admin_password = <serverconf_admin password>
    messagelog.database.admin_user = messagelog_admin
    messagelog.database.admin_password = messagelog_admin password>
    op-monitor.database.admin_user = opmonitor_admin
    op-monitor.database.admin_password = <opmonitor_admin password>
    ```

8. Update `/etc/xroad/db.properties` contents with correct database host URLs and passwords.

    ```properties
    xroad.db.serverconf.hibernate.connection.url = jdbc:postgresql://<database host>:<port>/serverconf
    xroad.db.serverconf.hibernate.connection.username = serverconf
    xroad.db.serverconf.hibernate.connection.password = <serverconf password>
    xroad.db.serverconf.hibernate.hikari.dataSource.currentSchema = serverconf,public

    xroad.db.messagelog.hibernate.connection.url = jdbc:postgresql://<database host>:<port>/messagelog
    xroad.db.messagelog.hibernate.connection.username = messagelog
    xroad.db.messagelog.hibernate.connection.password = <messagelog password>
    xroad.db.messagelog.hibernate.hikari.dataSource.currentSchema = messagelog,public

    xroad.db.op-monitor.hibernate.connection.url = jdbc:postgresql://<database host>:<port>/op-monitor
    xroad.db.op-monitor.hibernate.connection.username = opmonitor
    xroad.db.op-monitor.hibernate.connection.password = <opmonitor password>
    xroad.db.op-monitor.hibernate.hikari.dataSource.currentSchema = opmonitor,public
    ```

    The property names are listed in [Annex A of the Connector Installation Guide](ig-ss_x-road_v8_security_server_installation_guide.md#annex-a-security-server-default-database-properties).

9. Start again the X-Road services.

    ```bash
    systemctl start "xroad*"
    ```

## 21 Adding command line arguments

If you need to add command line arguments for the Connector, for example if you wish to increase Java's maximum heap size, you can do it with the properties file `/etc/xroad/services/local.properties`. The file is also included in the backup archive file when taking a backup of the Connector's configuration.

Example of `/etc/xroad/services/local.properties` with modifications that override the default Java memory parameters:

```properties
XROAD_PROXY_PARAMS=-Xms150m -Xmx1024m
```

All possible properties to adjust in this file are:
```
XROAD_AUXILIARY_SERVICE_PARAMS
XROAD_CONFCLIENT_PARAMS
XROAD_DS_CONTROL_PLANE_PARAMS
XROAD_DS_IDENTITY_HUB_PARAMS
XROAD_MESSAGE_LOG_ARCHIVER_PARAMS
XROAD_MONITOR_PARAMS
XROAD_OPMON_PARAMS
XROAD_PROXY_PARAMS
XROAD_PROXY_UI_API_PARAMS
XROAD_SIGNER_CONSOLE_PARAMS
XROAD_SIGNER_PARAMS
```

### 21.1 Updating Proxy Service's memory allocation command line arguments

In case of proxy service, the memory allocation command line arguments can be updated by using  helper script `proxy_memory_helper.sh` located in `/usr/share/xroad/scripts/` directory. The script updates the `XROAD_PROXY_PARAMS` property in `/etc/xroad/services/local.properties` file.

Usage examples:

* Get information about total memory, used memory, current configuration and suggested configuration for proxy service:

    ```bash
    proxy_memory_helper.sh
    #alternatively
    #proxy_memory_helper.sh status
    ```

* Get/Apply recommended memory allocation config based on total memory:

    ```bash
    #Prints the recommended memory allocation configuration
    proxy_memory_helper.sh get-recommended
    #Applies the recommended memory allocation configuration
    proxy_memory_helper.sh apply-recommended
    ```
  
* Get/Apply default memory allocation config based on total memory:

    ```bash
    #Prints the default memory allocation configuration
    proxy_memory_helper.sh get-default
    #Applies the default memory allocation configuration
    proxy_memory_helper.sh apply-default
    ```
    
* Apply custom memory allocation config based on total memory, first value is for initial heap size and second value is for maximum heap size:

    ```bash
    proxy_memory_helper.sh apply 256m 4g
    ```

* All available commands can be listed with:

    ```bash
    proxy_memory_helper.sh help
    ```  

  Value format is the same as for Java's `-Xms` and `-Xmx` options. The script will update the `XROAD_PROXY_PARAMS` property in `/etc/xroad/services/local.properties` file.

  After running the script, the changes will take effect only after restarting the `xroad-proxy` service.

    ```bash
    sudo systemctl restart xroad-proxy
    ```

  Note that only -Xms, -Xmx, -XX:InitialHeapSize and -XX:MaxHeapSize options will be overwritten. Instead, any other options present in the XROAD_PROXY_PARAMS property will be preserved.

## 22 Additional Security Hardening

For the guidelines on security hardening, please refer to [UG-SEC](ug-sec_x_road_security_hardening.md).

## 23 Passing additional parameters to psql

By default any scripts(for example backup/restore) that uses `psql` utility tries to parse `/etc/xroad/db.properties` file for database related configurations like: database name, user, password, host, port. If the file is not found, the script may use default values which will point to local database. When such behaviour doesn't cover the requirements, it is possible to pass additional configurations to `psql` utility using environment variables from file.

First step to pass additional configurations is to create `db_libpq.env` file in `/etc/xroad/` folder if it isn't created yet. It may also require adjustments of access rights to file.

Example of file contents:

```
export PGSSLMODE="verify-full"
export PGSSLCERT="/etc/xroad/ssl/internal.crt"
export PGSSLKEY="/etc/xroad/ssl/internal.key"
export PGSSLROOTCERT="/etc/xroad/ssl/root.crt"
#export PGTARGETSESSIONATTRS="read-write"
```

This example shows how SSL configurations for _psql_ could look like. List of possible environment variables can be found in [Postgres documentation](https://www.postgresql.org/docs/current/libpq-envars.html).

Some of the variables like `PGOPTIONS`, `PGDATABASE`, `PGUSER`, `PGPASSWORD` are already used by scripts(created and initialized with values from `/etc/xroad/db.properties` file) so adding same variables to `db_libpq.env` won't have any effect on script behaviour.

In case it is needed to pass additional flags to internally initialized `PGOPTIONS` variable, then `PGOPTIONS_EXTRA` variable can be used. It will be appended to `PGOPTIONS` variable.

## 24 Configuring ACME

Automated Certificate Management Environment \[[ACME](#Ref_ACME)\] protocol enables automated certificate management of the authentication and signing certificates on the Connector. The Connector supports automating the certificate request process, but the process has to be initiated manually when applying for a certificate for the first time.

The ACME protocol can be used only if the Certification Authority (CA) issuing the certificates supports it and the Dataspace Operator has enabled the use of the protocol on the Registry. Therefore, also the communication between the CA's ACME server and the Connector is disabled by default. In addition, some Participant-specific configuration is required on the Connector.

**Automatic certificate renewal**

Authentication and signing certificates issued by a CA that supports ACME can be automatically renewed. Automatic renewal is enabled by default, but the Connector administrator can turn it off.

The Connector runs an automatic renewal job periodically and tries to renew certificates ready for renewal. If the server supports the ACME ARI extension (\[[ACME-ARI](#Ref_ACME-ARI)\]), the time when a certificate is ready for renewal is determined by the ACME server. Otherwise, the time is defined by the `xroad.proxy-ui-api.acme-renewal-time-before-expiration-date` configuration property. The default value of the property is 14 days, which means that the Connector starts trying to renew a certificate 14 days before it expires. The renewal job configuration can be managed by the `xroad.proxy-ui-api.acme-renewal-*` configuration properties.

In a clustered Connector setup, the automatic certificate renewal job runs only on the primary node. Secondary nodes skip the job to avoid parallel renewal attempts. Renewed certificates and keys reach the secondaries through the regular cluster state replication.

The renewal status of ACME supported certificates can be seen on the **Keys and certificates** view:
* **"N/A"** - certificate is not `REGISTERED` or not issued by ACME supported CA and therefore, it is ignored by the automatic certificate renewal job.
* **"Renewal in progress"** - Renewal has started, but is not yet finished. Once the new certificate is registered and enabled, this certificate can be removed.
* **"Renewal error:"** followed by an error message - indicates that the last renewal attempt has failed, also showing the reason for the failure.
* **"Next planned renewal on"** followed by a date - indicates when the next renewal should happen. Note that this date might change in the future when the information is received from the ACME Server.

When an authentication certificate is automatically renewed using ACME, the authentication certificate registration request is automatically sent to the Registry for approval. In all other situations, the authentication certificate registration request must be sent manually.

The certificate renewal process can be fully automated by enabling automatic certificate activation. In that case, all the steps of the renewal process are automated and email notifications are sent to a defined email address to notify about the success or failure of different phases.

**Automatic certificate activation**

The Connector supports automatic activation of new certificates that have been ordered using ACME. Signing certificates are automatically activated when they're imported to the Connector while authentication certificates are activated once they've been registered on the Registry. By default, automatic activation is disabled. This behaviour is controlled by the `xroad.proxy-ui-api.automatic-activate-auth-certificate` and `xroad.proxy-ui-api.automatic-activate-acme-sign-certificate` configuration properties. Set them as described in Section [10.7](#107-changing-a-system-parameter) and restart the `xroad-proxy-ui-api` service.

**E-mail notifications**

The Connector supports sending email notifications on ACME-related events. Each notification can be turned on and off separately with the `xroad.proxy-ui-api.acme-renewal-success-notification-enabled`, `xroad.proxy-ui-api.acme-renewal-failure-notification-enabled`, `xroad.proxy-ui-api.auth-cert-registered-notification-enabled`, `xroad.proxy-ui-api.cert-auto-activation-notification-enabled` and `xroad.proxy-ui-api.cert-auto-activation-failure-notification-enabled` configuration properties (all enabled by default), set as described in Section [10.7](#107-changing-a-system-parameter). After a change, restart `xroad-proxy-ui-api`. Notifications are sent in the following cases:

* Authentication and signing certificate renewal success and failure.
* Authentication certificate registration success.
* Signing and authentication certificate automatic activation success and failure.

A Participant-specific e-mail address configured in the `xroad.mail-notification` configuration property is used as the recipient. The same email address is also used as a Participant-specific contact information when a certificate is ordered from the ACME Server. Therefore, defining the email address is mandatory even if the email notifications are disabled. If the Participant-specific email address is missing from the `xroad.mail-notification` configuration property, ordering a certificate from the ACME Server will fail.

For the e-mail notifications to work, an external mail server needs to be configured in the `xroad.mail-notification` configuration property, which holds the whole mail server and contact configuration as a single YAML document. The document's properties are:

* **host** - host name used to connect to the mail server.
* **port** - port number used to connect to the mail server.
* **username** - used for authentication to the mail server.
* **password** - used for authentication to the mail server.
* **use-ssl-tls** - if `true`, then full SSL/TLS protocol is used for connection. If `false` or missing, then STARTTLS protocol is used instead.
* **contacts** - contact emails for each Participant, used for notifications and when ordering certificates from the ACME Servers. The key is the Participant ID in the form `<instance_id>:<member_class>:<member_code>` and should be surrounded by quotation marks to allow for `:` (both single and double work). When ordering Authentication Certificates, Connector owner's Participant ID is used.

The **host**, **port**, **username** and **password** properties are mandatory. The mail server configuration status can be viewed in the **Diagnostics** view. If the **Diagnostics** view shows that the configuration is incomplete, it means that at least one of the required properties is missing. Instead, if all the required configuration are in-place, a test email can be sent from the **Diagnostics** view. It's strongly recommended to use the test email feature to validate the mail server's configuration.

`xroad.mail-notification` is not exposed in the Connector admin UI's System Parameters view; set it with `db_property.sh` as described in Section [10.7](#107-changing-a-system-parameter), for example:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set --yes -- xroad.mail-notification "$(cat <<'YAML'
host: mail.example.org
port: 587
username: testuser
password: secret
use-ssl-tls: true
contacts:
  'DEV:COM:222': member1@example.com
YAML
)"
```

The new value takes effect on the next `xroad-proxy-ui-api` restart:

```bash
sudo systemctl restart xroad-proxy-ui-api
```

**Migrating from a pre-version-8 `mail.yml`:** versions of X-Road before 8 configured e-mail notifications in a file at `/etc/xroad/conf.d/mail.yml`. On X-Road 8 this file is no longer read — do not create it. When upgrading, `migration-cli file-to-db` converts an existing `mail.yml` into the `xroad.mail-notification` document described above; see the [Connector upgrade guide](ig-ss_x-road_v8_security_server_upgrade_guide.md#migration-cli-sub-steps) for details.

**Enable connections from the ACME server**

The Connector has a configuration property `xroad.proxy-ui-api.acme-challenge-port-enabled` that defines whether the Connector listens to incoming ACME challenge requests on port 80. The default value for this property is `false`, which means that the Connector does not listen on port 80. Set it as described in Section [10.7](#107-changing-a-system-parameter) and restart the `xroad-proxy-ui-api` service.

**Participant-specific configuration**

Although the main ACME-related configuration is managed on the Registry and distributed to the Connectors over the Global Configuration, in order to use the ACME standard, some Participant-specific configuration has to be set on the Connector side as well. This configuration is the `xroad.acme` configuration property, which holds the external account binding credentials as a single YAML document. The configuration to be added is:

1. Credentials (kid and hmac secret) for external account binding. Some CAs require these for added security. They tie the Participant to an external account on the Certification Authority's side and so need to be acquired externally from the CA.

The ACME account key pair itself is generated automatically by the Connector the first time ACME is used for a given Participant, and is stored in OpenBao together with a rotation timestamp; no keystore or password needs to be configured or managed by the administrator.

**Note:** In addition, the Participant-specific e-mail address must be defined in the `xroad.mail-notification` configuration property. See the E-mail notifications section for more detailed information.

There are currently two ways to let the ACME server know which type of certificate (authentication or signing certificate) to return. The way that should be used depends on the ACME Server and the options it supports. The first one, which sends profile ids for authentication and signing certificates in http header, does not require any certificate type-specific configuration on the Connector side. Instead, the second one uses certificate type-specific external account credentials. For the authentication certificate add a "**auth-**" prefix to the external account binding credentials property names in the `xroad.acme` document. For the signing certificate add the prefix "**sign-**". If you are not sure which configuration option should be used, please contact your Dataspace Operator or CA for assistance.

`xroad.acme` is not exposed in the Connector admin UI's System Parameters view; set it with `db_property.sh` as described in Section [10.7](#107-changing-a-system-parameter), for example:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set --yes -- xroad.acme "$(cat <<'YAML'
eab-credentials:
  certificate-authorities:
    'Example Root CA':
      mac-key-base64-encoded: true
      members:
        'DEV:COM:222':
          auth-kid: key_2
          auth-mac-key: YXV0aGVudGljYXRpb25zZWNyZXRtYWNrZXk=
          sign-kid: key_3
          sign-mac-key: c2VjcmV0X21hY19rZXlfZm9yX3NpZ25pbmc=
YAML
)"
```

The document's properties are:

* **eab-credentials.certificate-authorities** - ACME external account binding credentials grouped by Certification Authority and Participant. The key is the CA's name and should be surrounded by quotation marks to allow spaces.
* **mac-key-base64-encoded** - `true` if the provided `mac-key` values are encoded in base64.
* **members** - the key is the Participant ID in the form `<instance_id>:<member_class>:<member_code>` and should be surrounded by quotation marks to allow for `:` (both single and double work). Each Participant has `kid` and `mac-key` properties, acquired externally from the CA, or the `auth-`/`sign-`-prefixed equivalents described above.

The new value takes effect on the next `xroad-proxy-ui-api` restart:

```bash
sudo systemctl restart xroad-proxy-ui-api
```

**Migrating from a pre-version-8 `acme.yml`:** versions of X-Road before 8 configured Participant-specific ACME settings in a file at `/etc/xroad/conf.d/acme.yml`. On X-Road 8 this file is no longer read — do not create it. When upgrading, the upgrade procedure converts an existing `acme.yml` into the `xroad.acme` document described above and strips the `account-keystore-password` line before the conversion (X-Road 8 has no code path that reads it); see the [Connector upgrade guide](ig-ss_x-road_v8_security_server_upgrade_guide.md#migration-cli-sub-steps) for details.

## 25 Migrating to EC Based Authentication and Signing Certificates

### 25.1 Steps to Enable EC Based Certificates

Since version 7.6.0 Connector supports ECDSA based authentication and signing keys. By default, both authentication and signing keys use the RSA algorithm as in previous versions. The EC algorithm can be enabled separately for authentication and/or signing keys so migration can be done in a gradual way. The instructions on how to start using EC based keys are listed below.

1. Update the configuration to use EC based keys. The key algorithm is set with the `xroad.proxy-ui-api.authentication-key-algorithm` and `xroad.proxy-ui-api.signing-key-algorithm` configuration properties (default `RSA`). Set them to `EC` as described in Section [10.7](#107-changing-a-system-parameter).

2. Restart the `xroad-proxy-ui-api` service to apply the changes.

    ```bash
    sudo systemctl restart xroad-proxy-ui-api
    ```

3. - Follow the instructions in Section [3.1](#31-configuring-the-signing-key-and-certificate-for-the-connector-owner) to create new Signing certificate, which will be using EC algorithm now.
   - Follow the instructions in Section [3.2](#32-configuring-the-authentication-key-and-certificate-for-the-connector) to create new Authentication certificate, which will be using EC algorithm now.

### 25.2 Backwards Compatibility

EC based keys are supported starting from X-Road version 7.6.0 (=> 7.6.0). If a Dataspace contains Connectors prior to version 7.6.0 (< 7.6.0), then:
A Connector prior to version 7.6.0 (< 7.6.0) is able to verify requests signed with EC keys from a Connector version 7.6.0 or later (=> 7.6.0).
If a Connector prior to version 7.6.0 (< 7.6.0) makes a request to a Connector version 7.6.0 or later (=> 7.6.0), which uses EC based authentication certificate, then "TLS handshake failed" error may occur. To fix this without upgrading the older Connector, update the older Connector's `xroad-tls-ciphers` property in `/etc/xroad/conf.d/local.ini` to include an EC compatible TLS cipher, e.g.: `TLS_ECDHE_ECDSA_WITH_AES_256_CBC_SHA384`, please see [UG-SYSPAR](../Manuals/ug-syspar_x-road_v6_system_parameters.md#32-proxy-parameters-proxy) of X-Road 7 for details.

## 26 Managing the Agreement Token Signing Key

When the Connector takes part in data exchange in a dataspace, it signs agreement tokens. An agreement token is a short-lived signed token that a provider Connector issues to a consumer for a contract agreement; the consumer sends it with each data request, and the provider checks it before serving the request. The Connector signs the tokens with an agreement token signing key and verifies them with the signing keys it keeps. The keys are stored in the secret store (OpenBao) of the Connector. The Connector creates the signing key automatically, rotates it automatically when it gets old (see section [26.3](#263-automatic-rotation)) and deletes the old keys that are no longer needed (see section [26.4](#264-key-retention)). The Connector administrator can view the key status and rotate the key at any time, for example if the key may have leaked.

The key status and the rotation are also available in the Management REST API (see chapter [19](#19-management-rest-api)) as the operations `GET /dataspace/agreement-token-key` and `POST /dataspace/agreement-token-key/rotate`.

### 26.1 Viewing the Signing Key Status

To view the status, open the **Keys and certificates** view and select the **Agreement Token Key** tab. The tab is available to the roles [Security Officer](#xroad-security-officer), [System Administrator](#xroad-system-administrator) and [Connector Observer](#xroad-securityserver-observer).

The tab shows the following information:

* **Signing key ID** - the identifier of the key that signs new tokens now.
* **Created** - the time when the key was created. The value is **Unknown** if the key was stored without a creation time.
* **Previous keys retained** - the number of earlier keys that the Connector keeps. Tokens signed with these keys can still be verified.
* A note that a new key is waiting to start signing. The note is shown after a rotation, until the new key starts signing. While the note is shown, the tab reads the status again every 10 seconds, and it stops when the note is gone.

If the Connector has not loaded any signing key yet, the tab shows a message instead, and the signing key cannot be rotated.

### 26.2 Rotating the Signing Key

To rotate the signing key, select **Rotate key** on the **Agreement Token Key** tab and confirm the action. The button is available to the roles [Security Officer](#xroad-security-officer) and [System Administrator](#xroad-system-administrator). The button is disabled while the request is in progress and when the signing key is not available.

The rotation works as follows:

* The Connector generates a new signing key and stores it in the secret store. If the new key cannot be stored, the rotation fails and the current key stays in use.
* The new key starts signing within two key refresh intervals. The key refresh interval is 30 seconds by default, so by default the new key starts signing within 60 seconds. Until then, the current key keeps signing.
* If the Connector has several proxy replicas, every replica of the same Connector switches to the new key within the same time.
* Tokens signed with the previous key stay valid until they expire. By default, a token is valid for 60 seconds, and the verifier accepts it for another 5 seconds after that (the expiry leeway).
* The rotation does not delete the previous key. The Connector keeps it for the key retention period after it stops signing, that is, after the new key starts signing, and then deletes it as described in section [26.4](#264-key-retention).

The rotation is recorded in the audit log as the event **Rotate agreement token signing key** (see \[[SPEC-AL](#Ref_SPEC-AL)\]).

### 26.3 Automatic Rotation

The Connector rotates the signing key by itself when the newest key is older than the maximum key age. The automatic rotation works as the rotation described in section [26.2](#262-rotating-the-signing-key). It runs only when the dataspace protocol is enabled on the Connector.

If the Connector has several proxy replicas, each replica waits for a random time of up to two key refresh intervals before it rotates, and checks again whether the rotation is still needed. Therefore the replicas rarely rotate the key at the same time.

The maximum key age is set with the property `xroad.proxy.agreement-token.max-key-age`. The value is a duration in the ISO 8601 format, for example `P30D` for 30 days. The default value is 30 days. The value `0` disables the automatic rotation. A non-zero value must be longer than the key refresh interval (`xroad.proxy.agreement-token.key-refresh-interval`, 30 seconds by default). Otherwise the proxy does not start.

Set the property as described in Section [10.7](#107-changing-a-system-parameter) and restart the `xroad-proxy` service, e.g.:

```bash
sudo /usr/share/xroad/scripts/db_property.sh set --yes -- xroad.proxy.agreement-token.max-key-age P30D
```

### 26.4 Key Retention

The Connector deletes the previous signing keys that can no longer be needed to verify a valid token. A key is kept for the key retention period after it stops signing, that is, after the next key (the key with the next higher ID) starts signing. After each key refresh, the Connector deletes the keys for which this period has passed. It never deletes the key that signs now or the key with the highest ID. A proxy also deletes a key only after it has itself seen the key stop signing at least the token validity period plus the expiry leeway earlier. The proxy sees a key stop signing in the first key refresh in which the key is no longer the signing key. The proxy keeps this observation in memory only, so after a proxy restart the period starts again and the first deletion waits that much longer. The deletion runs only when the dataspace protocol is enabled on the Connector. Each deleted key is written to the proxy log with its ID.

The key retention period is set with the property `xroad.proxy.agreement-token.key-retention`. The value is a duration in the ISO 8601 format, for example `P1D` for one day. The default value is one day. The value `0` keeps all keys. A non-zero value must be at least 10 times the token validity period (`xroad.proxy.agreement-token.token-ttl`, 60 seconds by default) and at least 3 times the key refresh interval plus the token validity period plus the expiry leeway (`xroad.proxy.agreement-token.expiry-leeway`, 5 seconds by default). Otherwise the proxy does not start, and the proxy log tells which property is wrong.

Set the property as described in Section [10.7](#107-changing-a-system-parameter) and restart the `xroad-proxy` service.

A proxy that cannot reach the secret store keeps signing with the keys it loaded last, but not for longer than a limit. When the last successful key refresh is older than the key retention period minus the key refresh interval, the token validity period and the expiry leeway, the proxy stops issuing agreement tokens, because a token it signed after that time could still be valid when another proxy replica deletes the key. The limit is at least two key refresh intervals, so a proxy that misses one key refresh normally keeps issuing tokens. The proxy still verifies tokens with the keys it has, and data exchange falls back to endpoint-only access without an agreement token. With the default values the limit is 1 day minus 95 seconds. The limit does not apply when the key retention period is `0`. A successful key refresh, or a successful key rotation, lifts the limit again.

The proxy log shows the state of this limit:

* When the proxy first refuses to issue an agreement token, it writes one warning: `Agreement-token signing key material has not been refreshed for <time>, longer than the limit of <limit>; refusing to mint agreement tokens until a refresh succeeds`. The warning is not repeated for each refused token. If no token is requested while the limit is exceeded, neither line is written.
* When the next key refresh succeeds, the proxy writes one info line: `Agreement-token signing key material refreshed; minting agreement tokens again`.

If a key cannot be deleted, the Connector keeps using the key material it has and tries again on the next key refresh. The failure is written to the proxy log as a warning, and the warning is repeated at most once in every 20 key refreshes. The usual cause is that the secret store access policy does not allow deleting the keys (see section [26.5](#265-secret-store-requirements)).

### 26.5 Secret Store Requirements

If the Connector uses a remote secret store (package `xroad-secret-store-remote`), the operator of the remote secret store must give the token of the Connector the following access to the signing keys. The signing keys are stored in the key-value secrets engine (version 1) mounted at `xrd-secret`.

```
path "xrd-secret/agreement-token/signing-keys/*" {
  capabilities = ["read", "list", "create", "update", "delete"]
}
```

Without the `delete` capability the Connector works normally but never deletes the old keys, and it writes the warning described in section [26.4](#264-key-retention).

## 27 Dataspace Publication

In X-Road 8, a Connector sends its identities in the dataspace to the Registry. These are the published values: the DIDs and the DSP base URL of the Connector. They are one DID for each Participant that the Connector serves, the SYSTEM DID of the Connector, and one DSP base URL. The Connector sends them with the management requests *systemDidReg* and *memberDidReg* (see sections [2.12](../Protocols/pr-mserv_x-road_protocol_for_management_services.md#212-systemdidreg---connector-system-did-and-dsp-base-url-registration) and [2.13](../Protocols/pr-mserv_x-road_protocol_for_management_services.md#213-memberdidreg---connector-participant-did-registration) of the management services protocol). The Registry stores the values and puts them in the global configuration, where the other Connectors read them.

In X-Road version 8.0.0, the publication status and the re-identification action are available only in the Management REST API (see chapter [19](#19-management-rest-api) and \[[REST_UI-API](#Ref_REST_UI-API)\]). The Connector user interface has no view for them. The operations are:

* `GET /api/v1/dataspace/provisioning-status` - shows the publication status (see section [27.3](#273-viewing-the-publication-status));
* `POST /api/v1/dataspace/re-identify` - re-identifies the Connector (see section [27.4](#274-re-identification)).

Only the primary node or a standalone node sends the published values. A secondary node does not send them.

### 27.1 Publication States

The Connector keeps a publication state for the SYSTEM values and a publication state for the DID of each Participant that it serves. The SYSTEM DID and the DSP base URL are sent and stored together, so they have one state. The state is one of the following:

| State (REST value) | Meaning                                                                                                 |
|--------------------|---------------------------------------------------------------------------------------------------------|
| Not sent (`NOT_SENT`)   | The value is not sent yet, or the last attempt did not succeed and the Connector will try again. |
| Submitted (`SUBMITTED`) | The Registry accepted and stored the value. The global configuration does not carry it yet.      |
| Published (`PUBLISHED`) | The global configuration carries the value.                                                            |
| Rejected (`REJECTED`)   | The Registry refused the value with a final reason. The Connector does not send it again.  |

The following events move a value between the states:

* A value is sent only when the dataspace is ready (a valid global configuration lists a credential issuer for the Dataspace), the authentication certificate of the Connector is registered and usable, the registered address is known, and the participant is bound and provisioned. The DIDs of the Participants are sent after the SYSTEM values are submitted or published, and only while the Participant context of the Connector owner holds an issued credential.
* Not sent to submitted: the Registry accepts the value and answers that it is stored.
* Not sent to rejected: the Registry answers with a final conflict.
* Not sent stays not sent: the Registry answers with a fixable conflict or with "not resolved", or the request cannot be sent. The Connector sends the value again after a pause. The pause grows after each failed attempt. The reason is in the field `publication_reason` (see section [27.3](#273-viewing-the-publication-status)). The reason codes of the Registry are listed in sections [2.12](../Protocols/pr-mserv_x-road_protocol_for_management_services.md#212-systemdidreg---connector-system-did-and-dsp-base-url-registration) and [2.13](../Protocols/pr-mserv_x-road_protocol_for_management_services.md#213-memberdidreg---connector-participant-did-registration) of the management services protocol.
* Participant DIDs are sent in batches. One send has at most the provisioning batch size of entries, 100 by default. When the Registry refuses a request as too large, the Connector sends the request again at once with half of its entries, until the Registry accepts it or only one entry is left. Later sends start with no more entries than the smallest size that the Registry accepted after a refusal. Only a single entry that the Registry still refuses as too large stays not sent.
* Submitted to published: the global configuration carries the same value.
* Submitted to not sent: the global configuration still carries no value for it after a waiting time. The Connector sends the value again.
* Published to not sent: the global configuration carries no value for it any more. The Connector sends the value again.
* A different or stale value in the global configuration changes no state. The Connector does not send the value again. A different value shows as a mismatch signal (see section [27.2](#272-host-status-and-mismatch-signals)). A stale value does not.
* Rejected stays rejected. A new binding, made by re-identification (see section [27.4](#274-re-identification)), starts as not sent. Re-identification does not retire a binding whose DID host is the registered address, and nothing on the Connector clears the rejected state. Contact the Registry administrator about the conflict.

### 27.2 Host Status and Mismatch Signals

The Connector shows two kinds of signals that tell if the published values are right. The signals only report. They do not change any value.

**Host status** compares the bound DIDs with the registered address of the Connector. A DID contains the host of the address. The host status is one of the following:

| Host status | Meaning                                                                                                                                   |
|-------------|-------------------------------------------------------------------------------------------------------------------------------------------|
| `OK`        | The host of every bound DID, the SYSTEM DID and the Participant DIDs, is the registered address.                                              |
| `DIFFERS`   | The host of at least one bound DID is not the registered address. Re-identification is due (see section [27.4](#274-re-identification)). |
| `UNKNOWN`   | The registered address is not known or cannot be used. Nothing is compared.                                                               |

**Mismatch signals** compare the bound values with the values that the global configuration announces for the Connector. A mismatch is reported only for a value that is submitted or published. The signals are:

* `system_did_mismatch` - the global configuration announces a SYSTEM DID that is not the bound SYSTEM DID;
* `dsp_base_url_mismatch` - the global configuration announces a DSP base URL that is not the DSP base URL that the Connector builds from its registered address and the stored DSP port;
* `globalconf_mismatch` of a Participant context - the global configuration announces a DID for the Participant that is not the bound DID of the Participant. The field is absent for the SYSTEM context.

A stale value does not count as a mismatch. A value is stale when the global configuration announces it for another host than the registered address, for example after an address change. The SYSTEM DID and the DSP base URL are stale together when either of them is announced for another host. All mismatch signals are false while the host status is `UNKNOWN`.

A mismatch means that the Registry holds another value than the Connector has bound. For example, an administrator of the Registry replaced the stored value. Contact the administrator of the Registry to find out which value is correct.

### 27.3 Viewing the Publication Status

**Access rights:** [System Administrator](#xroad-system-administrator), [Connector Observer](#xroad-securityserver-observer)

To view the publication status, call `GET /api/v1/dataspace/provisioning-status`. For example:

```bash
curl --header "Authorization: X-Road-ApiKey token=<api key>" "https://localhost:4000/api/v1/dataspace/provisioning-status" -k
{
  "enabled": true,
  "auth_cert_registered": true,
  "server": {
    "dataspace_ready": true,
    "dsp_base_url": "https://ss1.example.org:8183/api/dsp",
    "publication_state": "PUBLISHED",
    "system_did_mismatch": false,
    "dsp_base_url_mismatch": false,
    "host_status": "OK"
  },
  "participant_contexts": [
    {
      "participant_id": "system",
      "kind": "SYSTEM",
      "context_created": true,
      "credential_status": "ISSUED",
      "identity_status": "OK"
    },
    {
      "participant_id": "DEV:COM:222",
      "kind": "MEMBER",
      "context_created": true,
      "credential_status": "ISSUED",
      "identity_status": "OK",
      "publication_state": "PUBLISHED",
      "globalconf_mismatch": false
    }
  ]
}
```

The status has the following fields for the publication:

| Field                                                | Meaning                                                                                                                                                               |
|------------------------------------------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `server.publication_state`                           | The publication state of the SYSTEM values (see section [27.1](#271-publication-states)).                                                                             |
| `server.publication_reason`                          | The reason for the state, for example the reason of a conflict that the Registry returned. The field is absent when there is no reason.                         |
| `server.dsp_base_url`                                | The DSP base URL that the Connector builds from its registered address and the stored DSP port. The field is absent while the address is not known.              |
| `server.host_status`                                 | The host status (see section [27.2](#272-host-status-and-mismatch-signals)).                                                                                          |
| `server.system_did_mismatch`, `server.dsp_base_url_mismatch` | The mismatch signals of the SYSTEM values (see section [27.2](#272-host-status-and-mismatch-signals)).                                                                |
| `participant_contexts[].kind`                        | `SYSTEM` for the Connector's own context, or `MEMBER` for a Participant context.                                                                                            |
| `participant_contexts[].context_created`             | Whether the participant context exists in the identity hub.                                                                                                                 |
| `participant_contexts[].credential_status`           | The state of the X-Road membership credential:<br/>`ISSUED` - the credential is issued and usable; it stays `ISSUED` while it is renewed.<br/>`PENDING` - a credential request is in progress.<br/>`ABSENT` - no credential request has been made, or the context does not exist yet.<br/>`ERROR` - the last credential request failed.<br/>`UNUSABLE` - the identity hub holds a credential, but it is not usable: its status check failed, it is suspended, not yet valid, or still being issued.<br/>`EXPIRED` and `REVOKED` - the credential exists, but peers refuse it.<br/>`UNKNOWN` - the state cannot be read. |
| `participant_contexts[].identity_status`             | The bound-identity verification state:<br/>`OK` - the context has a binding, and the identity hub does not serve a different DID.<br/>`VERSION_UNSUPPORTED` - the bound DID uses a scheme version this Connector does not support.<br/>`UNBOUND` - the context has no binding yet.<br/>`REJECTED` - the registered address cannot carry a DID, so nothing can be bound.<br/>`DRIFTED` - the identity hub serves a different DID than this Connector intends to publish.<br/>`UNKNOWN` - the state cannot be read. |
| `participant_contexts[].publication_state`           | The publication state of the DID of a Participant context. The field is absent for the SYSTEM context.                                                                     |
| `participant_contexts[].publication_reason`          | The reason for the state of a Participant context. The field is absent for the SYSTEM context.                                                                             |
| `participant_contexts[].globalconf_mismatch`         | The mismatch signal of a Participant context. The field is absent for the SYSTEM context.                                                                                  |

### 27.4 Re-identification

**Access rights:** [System Administrator](#xroad-system-administrator)

Re-identification is needed when the host status is `DIFFERS`. This happens after the registered address of the Connector changed. A DID contains the host of the address, so the old DIDs cannot be used for the new address. In re-identification, the Connector:

1. retires every active binding whose DID host is not the registered address. The Connector stops serving the DID of a retired binding. The credentials of the old DID are not revoked. A binding whose DID cannot be decoded is left as it is;
2. creates new DIDs for the registered address;
3. binds the new DIDs;
4. provisions the participants, that is, creates their contexts and requests their credentials;
5. publishes the new values: it sends the *systemDidReg* and *memberDidReg* requests again. The Registry replaces the stale stored values with the new values, and keeps the old values until then (see section [2.6](../Protocols/pr-mserv_x-road_protocol_for_management_services.md#26-addresschange---connector-address-change) of the management services protocol).

The re-identification action does the first step in one database transaction and starts steps 2 to 4 in the background. The Connector carries out step 5 as described in section [27.1](#271-publication-states). The action sends no request to the Registry. When the new DIDs are bound, the host status is `OK` and the new values start as not sent.

The Connector starts the re-identification by itself after its own address change (see section [10.1](#101-managing-the-connector-address)). It does so only on the primary node or on a standalone node, and only when the global configuration carries the new address before the address change request expires. The request expires after the time set by the configuration property `xroad.proxy-ui-api.management-requests.address-change-expiry` (3 hours by default, see \[[UG-SYSPAR-8](#Ref_UG-SYSPAR-8)\]). After the request has expired, the Connector drops it and does not start the re-identification. It does not repeat an automatic start that failed or was refused. Use the re-identification action when the host status is `DIFFERS` and the Connector has not started it, for example because the address change request expired or because the address was changed in the Registry.

To start the re-identification, call `POST /api/v1/dataspace/re-identify` without a request body. The Connector answers with the HTTP status 204 when it retired the bindings. The action is recorded in the audit log as the event **Re-identify data space participants** (see \[[SPEC-AL](#Ref_SPEC-AL)\]).

The action runs only on the primary node or on a standalone node, because only these nodes run the provisioning of the participants. The Connector refuses the action with the HTTP status 409 and an error code in the response body in the following cases:

| Error code                                  | Meaning                                                                                                                                                                                                                                                          |
|---------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `re_identification_provisioning_inactive`   | The node is a secondary node, or the provisioning of the participants is switched off. Call the action on the primary node.                                                                                                                                       |
| `re_identification_address_unknown`         | The registered address of the Connector is not known or cannot be used as a host.                                                                                                                                                                          |
| `re_identification_cannot_bind`             | The Connector could not bind new DIDs now. New DIDs can be bound only when the dataspace is ready and the authentication certificate is registered.                                                                                                         |
| `re_identification_cannot_mint`             | A new DID cannot be created. The cause is one of the following: the registered address includes a port, the DID would be too long, the registered host is not ASCII or is not a valid host, or a Participant identifier cannot be encoded.                              |
| `re_identification_not_needed`              | No bound DID has a host that differs from the registered address. A DID that cannot be decoded is not re-identified, even when the host status is `DIFFERS`.                                                                                                     |

An example of a refused action:

```
POST https://localhost:4000/api/v1/dataspace/re-identify

Response body:
{
  "error": {
    "code": "re_identification_not_needed"
  },
  "status": 409
}
```
