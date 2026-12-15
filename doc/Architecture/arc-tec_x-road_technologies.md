# X-Road technologies

**Technical Specification**

Version: 1.17<br/>
15.12.2026
<!-- 3 pages -->
Doc. ID: ARC-TEC

---

## Version history

| Date       | Version | Description                                            | Author               |
|------------|---------|--------------------------------------------------------|----------------------|
| 02.02.2018 | 1.0     | Initial version                                        | Antti Luoma          |
| 02.03.2018 | 1.1     | Added uniform terms and conditions reference           | Tatu Repo            |
| 17.04.2019 | 1.2     | Added RHEL7, Ubuntu 18.04, systemd and Postgres 10     | Petteri Kivimäki     |
| 11.09.2019 | 1.3     | Remove Ubuntu 14.04 support                            | Jarkko Hyöty         |
| 12.05.2020 | 1.4     | Add link to X-Road core tech radar                     | Petteri Kivimäki     |
| 15.09.2020 | 1.5     | Updated to match Security Server REST API architecture | Janne Mattila        |
| 02.06.2021 | 1.6     | Backup encryption related updates                      | Andres Allkivi       |
| 07.09.2021 | 1.7     | Update technologies                                    | Ilkka Seppälä        |
| 26.09.2022 | 1.8     | Remove Ubuntu 18.04 support                            | Andres Rosenthal     |
| 08.06.2023 | 1.9     | Central Server technologies update                     | Justas Samuolis      |
| 05.10.2023 | 1.10    | Update to Java 17                                      | Justas Samuolis      |
| 04.10.2023 | 1.11    | Remove Akka references                                 | Ričardas Bučiūnas    |
| 20.11.2023 | 1.12    | Update version references                              | Ričardas Bučiūnas    |
| 19.12.2023 | 1.13    | Added RHEL 9                                           | Justas Samuolis      |
| 17.07.2024 | 1.14    | Update to Java 21                                      | Ovidijus Narkevičius |
| 25.02.2026 | 1.15    | Update PostgreSQL to version 15 on RHEL                 | Ričardas Bučiūnas    |
| 14.12.2026 | 1.16    | Updated terminology: Connector, Registry, Registry Proxy, Participant and Dataspace | Egidijus Milierius   |
| 15.12.2026 | 1.17    | Updated technologies and platforms for X-Road 8        | Ričardas Bučiūnas    |
 
## Table of Contents

<!-- toc -->

- [X-Road technologies](#x-road-technologies)
  - [Version history](#version-history)
  - [Table of Contents](#table-of-contents)
  - [License](#license)
  - [1 Introduction](#1-introduction)
    - [1.1 Terms and abbreviations](#11-terms-and-abbreviations)
    - [1.2 References](#12-references)
  - [2 Overview matrix of the X-Road technology](#2-overview-matrix-of-the-x-road-technology)
  - [3 Registry technologies](#3-registry-technologies)
  - [4 Registry Proxy technologies](#4-registry-proxy-technologies)
  - [5 Connector technologies](#5-connector-technologies)
  - [6 Operational monitoring daemon technologies](#6-operational-monitoring-daemon-technologies)

<!-- tocstop -->

## License

This document is licensed under the Creative Commons Attribution-ShareAlike 3.0 Unported License. To view a copy of this license, visit http://creativecommons.org/licenses/by-sa/3.0/

## 1 Introduction

This document describes the general technology composition of X-Road components. To better illustrate the role of main technologies in X-Road, the information is collected in to several technology matrices highlighting the technology relationships between components.   

Besides, the [X-Road Core Tech Radar](https://nordic-institute.github.io/X-Road-tech-radar/) is a list of technologies used in the implementation of the core components of X-Road. 

The tables describe the native packages (DEB and RPM). The Sidecar image runs the same Connector components in one container, on Ubuntu 26.04, with PostgreSQL 18 and OpenBao inside. The Kubernetes deployment is not described yet, because it is not released in 8.0.

The tables give major versions only. The exact versions are in the backend dependency catalog (`src/gradle/libs.versions.toml`) and in the frontend `package.json` (`src/package.json`).

## 1.1 Terms and abbreviations

See X-Road terms and abbreviations documentation \[[TA-TERMS](#Ref_TERMS)\].


## 1.2 References

1. <a name="ARC-CP"></a>**ARC-CP** -- X-Road: Registry Proxy Architecture. Document ID: [ARC-CP](../Architecture/arc-cp_x-road_configuration_proxy_architecture.md).  
2. <a name="ARC-CS"></a>**ARC-CS** -- X-Road: Registry Architecture. Document ID: [ARC-CS](../Architecture/arc-cs_x-road_central_server_architecture.md).  
3. <a name="ARC-SS"></a>**ARC-SS** -- X-Road: Connector Architecture. Document ID: [ARC-SS](../Architecture/arc-ss_x-road_security_server_architecture.md).
4. <a name="ARC-OPMOND"></a>**ARC-OPMOND** -- X-Road: Operational Monitoring Daemon Architecture. Document ID: [ARC-OPMOND](../OperationalMonitoring/Architecture/arc-opmond_x-road_operational_monitoring_daemon_architecture_Y-1096-1.md).
5. <a name="ARC-G"></a>**ARC-G** --  X-Road Architecture. Document ID: [ARC-G](../Architecture/arc-g_x-road_arhitecture.md).   
1. <a name="Ref_TERMS" class="anchor"></a>**TA-TERMS** -- X-Road Terms and Abbreviations. Document ID: [TA-TERMS](../terms_x-road_docs.md).


## 2 Overview matrix of the X-Road technology

[Table 1](#Ref_Technology_matrix_of_the_X_Road) presents the list of technologies used in the X-Road and mapping between the technologies and X-Road components.

<a id="Ref_Technology_matrix_of_the_X_Road" class="anchor"></a>
Table 1. Technology matrix of the X-Road

| **Technology**                        | **Connector** | **Registry** | **Registry Proxy** | **Operational Monitoring Daemon** |
|---------------------------------------|:-------------:|:------------:|:------------------:|:---------------------------------:|
| Java 25                               |       X       |      X       |         X          |                 X                 |
| Quarkus 3                             |       X       |      X       |         X          |                 X                 |
| Logback                               |       X       |      X       |                    |                                   |
| JBoss Log Manager                     |       X       |      X       |         X          |                 X                 |
| gRPC                                  |       X       |      X       |         X          |                 X                 |
| Jetty 12                              | X\[[3](#Ref_T1_3)\] | X\[[4](#Ref_T1_4)\] |                    |                                   |
| EDC 1.0                               |       X       |      X       |                    |                                   |
| Ubuntu 24.04                          |       X       |      X       |         X          |                 X                 |
| Ubuntu 26.04                          |       X       |      X       |         X          |                 X                 |
| Red Hat Enterprise Linux 9 (RHEL 9)   |       X       |              |                    |                 X                 |
| Red Hat Enterprise Linux 10 (RHEL 10) |       X       |              |                    |                 X                 |
| PostgreSQL 15+\[[5](#Ref_T1_5)\]      |       X       |      X       |         X          |                 X                 |
| nginx\[[6](#Ref_T1_6)\]               |               |      X       |         X          |                                   |
| PAM                                   |       X       |      X       |                    |                                   |
| Liquibase 5                           |       X       |      X       |         X          |                 X                 |
| systemd                               |       X       |      X       |         X          |                 X                 |
| PKCS \#11\[[2](#Ref_T1_2)\]           |       X       |      X       |         X          |                                   |
| Dropwizard Metrics 4                  |       X       |              |                    |                 X                 |
| Spring Boot 4                         |       X       |      X       |                    |                                   |
| Vue.js 3                              |       X       |      X       |                    |                                   |
| pnpm 10                               |       X       |      X       |                    |                                   |
| Node 22                               |       X       |      X       |                    |                                   |
| Typescript                            |       X       |      X       |                    |                                   |
| OpenAPI 3                             |       X       |      X       |                    |                                   |
| Embedded Tomcat 11                    |       X       |      X       |                    |                                   |
| GNU Privacy Guard                     |       X       |      X       |                    |                                   |
| OpenBao                               |       X       |      X       |         X          |                                   |

See [[ARC-G]](#ARC-G) for general X-Road architecture details.

<a id="Ref_T1_2" class="anchor"></a>
\[2\] The use of hardware cryptographic devices requires that a PKCS \#11 driver is installed and configured in the system.

<a id="Ref_T1_3" class="anchor"></a>
\[3\] Connector uses embedded Jetty for clientproxy, serverproxy and OCSP responder, and the Control plane and Identity Hub use it through EDC.

<a id="Ref_T1_4" class="anchor"></a>
\[4\] Registry uses embedded Jetty for management service and registration service, and the Issuer Service uses it through EDC.

<a id="Ref_T1_5" class="anchor"></a>
\[5\] Minimum supported PostgreSQL version is 15. Ubuntu 24.04 ships version 16 and Ubuntu 26.04 ships version 18. RHEL 9 needs the `postgresql:16` module stream. RHEL 10 ships version 16. User may also use an external PostgreSQL server.

<a id="Ref_T1_6" class="anchor"></a>
\[6\] On the Registry, nginx serves the global configuration files and forwards ACME challenges. It is not in front of the management service and the registration service. These services handle TLS themselves.

## 3 Registry technologies

[Table 2](#Ref_Technology_matrix_of_the_central_server) presents the list of technologies used in the Registry and the mapping between technologies and Registry components.

<a id="Ref_Technology_matrix_of_the_central_server" class="anchor"></a>
Table 2. Technology matrix of the Registry

| **Technology**                   | **Signer** | **Management/Registration Service** | **Issuer Service** | **Secret store** | **Web Server** | **Database** | **User Interface** | **Rest API** | **Backend Scripts** | **Configuration Client** |
|----------------------------------|:----------:|:-----------------------------------:|:------------------:|:----------------:|:--------------:|:------------:|:------------------:|:------------:|:-------------------:|:------------------------:|
| Java 25                          |     X      |                  X                  |         X          |                  |                |              |                    |      X       |                     |            X             |
| Quarkus 3                        |     X      |                                     |         X          |                  |                |              |                    |              |                     |            X             |
| Logback                          |            |                  X                  |                    |                  |                |              |                    |      X       |                     |                          |
| JBoss Log Manager                |     X      |                                     |         X          |                  |                |              |                    |              |                     |            X             |
| gRPC                             |     X      |                                     |         X          |                  |                |              |                    |      X       |                     |            X             |
| Embedded Jetty 12                |            |                  X                  |         X          |                  |                |              |                    |              |                     |                          |
| Embedded Tomcat 11               |            |                                     |                    |                  |                |              |                    |      X       |                     |                          |
| Spring Boot 4                    |            |                  X                  |                    |                  |                |              |                    |      X       |                     |                          |
| EDC 1.0                          |            |                                     |         X          |                  |                |              |                    |              |                     |                          |
| Vue.js 3                         |            |                                     |                    |                  |                |              |         X          |              |                     |                          |
| pnpm 10                          |            |                                     |                    |                  |                |              |         X          |              |                     |                          |
| Node 22                          |            |                                     |                    |                  |                |              |         X          |              |                     |                          |
| Typescript                       |            |                                     |                    |                  |                |              |         X          |              |                     |                          |
| OpenAPI 3                        |            |                  X                  |                    |                  |                |              |         X          |      X       |                     |                          |
| PostgreSQL 15+\[[3](#Ref_T2_3)\] |     X      |                                     |         X          |                  |                |      X       |                    |      X       |          X          |                          |
| nginx\[[4](#Ref_T2_4)\]          |            |                                     |                    |                  |       X        |              |                    |              |                     |                          |
| OpenBao                          |            |                                     |                    |        X         |                |              |                    |              |                     |                          |
| PAM                              |            |                                     |                    |                  |                |              |                    |      X       |                     |                          |
| Liquibase 5                      |            |                                     |         X          |                  |                |      X       |                    |              |                     |                          |
| systemd                          |     X      |                  X                  |         X          |                  |                |              |                    |      X       |                     |            X             |
| PKCS \#11\[[2](#Ref_T2_2)\]      |     X      |                                     |                    |                  |                |              |                    |              |                     |                          |
| GNU Privacy Guard                |            |                                     |                    |                  |                |              |                    |              |          X          |                          |

<a id="Ref_T2_2" class="anchor"></a>
\[2\] The use of hardware cryptographic devices requires that a PKCS \#11 driver is installed and configured in the system.

<a id="Ref_T2_3" class="anchor"></a>
\[3\] Minimum supported PostgreSQL version is 15. Ubuntu 24.04 ships version 16 and Ubuntu 26.04 ships version 18. User may also use an external PostgreSQL server.

<a id="Ref_T2_4" class="anchor"></a>
\[4\] On the Registry, nginx serves the global configuration files and forwards ACME challenges. It is not in front of the management service and the registration service. These services handle TLS themselves.

See [[ARC-CS]](#ARC-CS) for the Registry details.

## 4 Registry Proxy technologies

[Table 3](#Ref_Technology_matrix_of_the_configuration) presents the list of technologies used in the Registry Proxy and the mapping between technologies and Registry Proxy components.

<a id="Ref_Technology_matrix_of_the_configuration" class="anchor"></a>
Table 3. Technology matrix of the Registry Proxy

| **Technology**                   | **Web Server** | **Configuration Processor** | **Signer** | **Configuration Client** | **Secret store** |
|----------------------------------|:--------------:|:---------------------------:|:----------:|:------------------------:|:----------------:|
| Java 25                          |                |              X              |     X      |            X             |                  |
| Quarkus 3                        |                |              X              |     X      |            X             |                  |
| JBoss Log Manager                |                |              X              |     X      |            X             |                  |
| gRPC                             |                |              X              |     X      |            X             |                  |
| PostgreSQL 15+\[[3](#Ref_T3_3)\] |                |              X              |     X      |                          |                  |
| Liquibase 5                      |                |              X              |     X      |                          |                  |
| OpenBao                          |                |                             |            |                          |        X         |
| nginx                            |       X        |                             |            |                          |                  |
| systemd                          |       X        |              X              |     X      |            X             |                  |
| PKCS \#11\[[2](#Ref_T3_2)\]      |                |                             |     X      |                          |                  |

<a id="Ref_T3_2" class="anchor"></a>
\[2\] The use of hardware cryptographic devices requires that a PKCS \#11 driver is installed and configured in the system.

<a id="Ref_T3_3" class="anchor"></a>
\[3\] Minimum supported PostgreSQL version is 15. Ubuntu 24.04 ships version 16 and Ubuntu 26.04 ships version 18. User may also use an external PostgreSQL server.

See [[ARC-CP]](#ARC-CP) for the Registry Proxy details.

## 5 Connector technologies

[Table 4](#Ref_Technology_matrix_of_the_security_server) presents the list of technologies used in the Connector and the mapping between technologies and Connector components.

<a id="Ref_Technology_matrix_of_the_security_server" class="anchor"></a>
Table 4. Technology matrix of the Connector

| **Technology**                   | **Signer** | **Proxy** | **Message Log** | **Metadata Services** | **Database** | **Configuration Client** | **User Interface frontend** | **REST API** | **Monitor** | **Environmental Monitoring Service** | **Operational Monitoring Buffer** | **Operational Monitoring Services** | **Control plane** | **Identity Hub** | **Auxiliary service** | **Message Log Archiver** | **Secret store** |
|----------------------------------|:----------:|:---------:|:---------------:|:---------------------:|:------------:|:------------------------:|:---------------------------:|:------------:|:-----------:|:------------------------------------:|:---------------------------------:|:-----------------------------------:|:-----------------:|:----------------:|:---------------------:|:------------------------:|:----------------:|
| Java 25                          |     X      |     X     |        X        |           X           |              |            X             |                             |      X       |      X      |                  X                   |                 X                 |                  X                  |         X         |        X         |           X           |            X             |                  |
| Quarkus 3                        |     X      |     X     |        X        |           X           |              |            X             |                             |              |      X      |                  X                   |                 X                 |                  X                  |         X         |        X         |           X           |            X             |                  |
| Logback                          |            |           |                 |                       |              |                          |                             |      X       |             |                                      |                                   |                                     |                   |                  |                       |                          |                  |
| JBoss Log Manager                |     X      |     X     |        X        |           X           |              |            X             |                             |              |      X      |                  X                   |                 X                 |                  X                  |         X         |        X         |           X           |            X             |                  |
| gRPC                             |     X      |     X     |        X        |                       |              |            X             |                             |      X       |      X      |                  X                   |                 X                 |                                     |         X         |        X         |           X           |                          |                  |
| Embedded Jetty 12                |            |     X     |                 |                       |              |                          |                             |              |             |                                      |                                   |                                     |         X         |        X         |                       |                          |                  |
| EDC 1.0                          |            |           |                 |                       |              |                          |                             |              |             |                                      |                                   |                                     |         X         |        X         |                       |                          |                  |
| Javascript                       |            |           |                 |                       |              |                          |              X              |              |             |                                      |                                   |                                     |                   |                  |                       |                          |                  |
| PostgreSQL 15+\[[3](#Ref_T4_3)\] |     X      |     X     |        X        |                       |      X       |            X             |                             |      X       |             |                                      |                                   |                                     |         X         |        X         |           X           |            X             |                  |
| PAM                              |            |           |                 |                       |              |                          |                             |      X       |             |                                      |                                   |                                     |                   |                  |                       |                          |                  |
| Liquibase 5                      |            |           |                 |                       |      X       |                          |                             |              |             |                                      |                                   |                                     |         X         |        X         |                       |                          |                  |
| systemd                          |     X      |     X     |                 |                       |              |            X             |                             |      X       |      X      |                                      |                                   |                                     |         X         |        X         |           X           |                          |                  |
| PKCS \#11\[[2](#Ref_T4_2)\]      |     X      |           |                 |                       |              |                          |                             |              |             |                                      |                                   |                                     |                   |                  |                       |                          |                  |
| Dropwizard Metrics 4             |            |           |                 |                       |              |                          |                             |              |      X      |                                      |                                   |                                     |                   |                  |                       |                          |                  |
| Spring Boot 4                    |            |           |                 |                       |              |                          |                             |      X       |             |                                      |                                   |                                     |                   |                  |                       |                          |                  |
| Vue.js 3                         |            |           |                 |                       |              |                          |              X              |              |             |                                      |                                   |                                     |                   |                  |                       |                          |                  |
| pnpm 10                          |            |           |                 |                       |              |                          |              X              |              |             |                                      |                                   |                                     |                   |                  |                       |                          |                  |
| Node 22                          |            |           |                 |                       |              |                          |              X              |              |             |                                      |                                   |                                     |                   |                  |                       |                          |                  |
| Typescript                       |            |           |                 |                       |              |                          |              X              |              |             |                                      |                                   |                                     |                   |                  |                       |                          |                  |
| OpenAPI 3                        |            |           |                 |                       |              |                          |              X              |      X       |             |                                      |                                   |                                     |                   |                  |                       |                          |                  |
| Embedded Tomcat 11               |            |           |                 |                       |              |                          |                             |      X       |             |                                      |                                   |                                     |                   |                  |                       |                          |                  |
| GNU Privacy Guard                |            |           |                 |                       |              |                          |                             |      X       |             |                                      |                                   |                                     |                   |                  |           X           |                          |                  |
| OpenBao                          |            |           |                 |                       |              |                          |                             |              |             |                                      |                                   |                                     |                   |                  |                       |                          |        X         |

<a id="Ref_T4_2" class="anchor"></a>
\[2\] The use of hardware cryptographic devices requires that a PKCS \#11 driver is installed and configured in the system.

<a id="Ref_T4_3" class="anchor"></a>
\[3\] Minimum supported PostgreSQL version is 15. Ubuntu 24.04 ships version 16 and Ubuntu 26.04 ships version 18. RHEL 9 needs the `postgresql:16` module stream. RHEL 10 ships version 16. User may also use an external PostgreSQL server.

See [[ARC-SS]](#ARC-SS) for the Connector details.

## 6 Operational monitoring daemon technologies

[Table 5](#Ref_Technology_matrix_of_the_operational_monitoring_daemon) presents the list of the technologies used in the operational monitoring daemon and the mapping between technologies and monitoring daemon components. 
Note: OP-monitoring daemon is an additional component of the X-Road.

<a id="Ref_Technology_matrix_of_the_operational_monitoring_daemon" class="anchor"></a>
Table 5. Technology matrix of the operational monitoring daemon

| Technology                       | Op. Mon.<br/>Daemon Main | Op. Mon.<br/>Database | Op. Mon.<br/>Service |
|----------------------------------|:------------------------:|:---------------------:|:--------------------:|
| Java 25                          |            X             |           X           |          X           |
| Quarkus 3                        |            X             |           X           |          X           |
| JBoss Log Manager                |            X             |           X           |          X           |
| gRPC                             |            X             |           X           |                      |
| PostgreSQL 15+\[[1](#Ref_T5_1)\] |            X             |           X           |                      |
| Liquibase 5                      |            X             |           X           |                      |
| Dropwizard Metrics 4             |            X             |           X           |                      |
| systemd                          |            X             |                       |                      |

<a id="Ref_T5_1" class="anchor"></a>
\[1\] Minimum supported PostgreSQL version is 15. Ubuntu 24.04 ships version 16 and Ubuntu 26.04 ships version 18. RHEL 9 needs the `postgresql:16` module stream. RHEL 10 ships version 16. User may also use an external PostgreSQL server.


See [[ARC-OPMOND]](#ARC-OPMOND) for the operational monitoring daemon details.
