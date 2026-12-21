# X-Road: Registry Proxy Architecture
**Technical Specification**

Version: 1.11  
16.12.2026

 Doc. ID: ARC-CP


## Version history

 Date      | Version | Description                                                                                          | Author
 --------- |---------|------------------------------------------------------------------------------------------------------| --------------------
 05.06.2015 | 0.1     | Initial version                                                                                      | Ilja Kromonov
 03.07.2015 | 0.2     | Added deployment diagram                                                                             | Ilja Kromonov
 08.07.2015 | 0.3     | Added configuration distribution workflow description; updated deployment diagram                    | Ilja Kromonov
 09.09.2015 | 0.4     | Updated diagrams, editorial changes, technology matrix                                               | Ilja Kromonov
 16.09.2015 | 1.0     | Editorial changes made                                                                               | Imbi Nõgisto
 24.09.2015 | 1.1     | Reference added                                                                                      | Kristo Heero
 21.10.2015 | 1.2     | SSCD and passwordstore related information added                                                     | Ilja Kromonov
 24.02.2017 | 1.3     | Converted to Github flavoured Markdown, added license text, adjusted tables for better output in PDF | Toomas Mölder
 19.01.2018 | 1.4     | Matrix of technologies moved to ARC-TEC-file and chapters reordered                                  | Antti Luoma 
 02.03.2018 | 1.5     | Moved terms and abbreviations to terms document                                                      | Tatu Repo
 25.08.2021 | 1.6     | Update X-Road references from version 6 to 7                                                         | Caro Hautamäki
 01.06.2023 | 1.7     | Update references                                                                                    | Petteri Kivimäki
 21.03.2025 | 1.8     | Syntax and styling                                                                                   | Pauline Dimmek
 14.12.2026 | 1.9     | Updated terminology: Connector, Registry, Registry Proxy, Participant and Dataspace                  | Egidijus Milierius 
 15.12.2026 | 1.10    | Replaced the Password Store section with the Secret store section                                    | Ričardas Bučiūnas
 16.12.2026 | 1.11    | Rewrote the component, interface and deployment sections for the X-Road 8 component: scheduled job, global configuration versions, admin REST API, data and configuration, management tooling, Kubernetes deployment | Ovidijus Narkevicius

## Table of Contents

<!-- toc -->

- [License](#license)
- [1 Introduction](#1-introduction)
  * [1.1 Overview](#11-overview)
  * [1.2 Terms and Abbreviations](#12-terms-and-abbreviations)
  * [1.3 References](#13-references)
- [2 Component View](#2-component-view)
  * [2.1 Web Server](#21-web-server)
  * [2.2 Configuration Processor](#22-configuration-processor)
  * [2.3 Global Configuration Versions](#23-global-configuration-versions)
  * [2.4 Signer](#24-signer)
  * [2.5 Configuration Client](#25-configuration-client)
  * [2.6 Secret store](#26-secret-store)
  * [2.7 SSCD](#27-sscd)
- [3 Interfaces](#3-interfaces)
  * [3.1 Downloading Configuration](#31-downloading-configuration)
  * [3.2 Admin REST API](#32-admin-rest-api)
- [4 Data and Configuration](#4-data-and-configuration)
- [5 Management Tooling](#5-management-tooling)
- [6 Configuration Distribution Workflow](#6-configuration-distribution-workflow)
- [7 Deployment View](#7-deployment-view)
  * [7.1 Native Package](#71-native-package)
  * [7.2 Kubernetes (Helm Chart)](#72-kubernetes-helm-chart)

<!-- tocstop -->

## License

This document is licensed under the Creative Commons Attribution-ShareAlike 3.0 Unported License. To view a copy of this license, visit http://creativecommons.org/licenses/by-sa/3.0/

## 1 Introduction

This document describes the architecture of the X-Road Registry Proxy. For more information about X-Road and the role of the Registry Proxy see \[[ARC-G](#Ref_ARC-G)\].

This document presents an overview of the components of the Registry Proxy and the interfaces between these components. It is aimed at technical readers who want to acquire an overview of inner workings of the Registry Proxy.


### 1.1 Overview

The Registry Proxy acts as an intermediary between X-Road servers in the matters of global configuration exchange.

The goal of the Registry Proxy is to download an X-Road global configuration from a provided configuration source and further distribute it in a secure way. Optionally, the downloaded global configuration may be modified to suit the requirements of the Registry Proxy owner.

The Registry Proxy can be configured to mediate several named instances, each relaying its own global configuration source. Every instance has its own configuration anchor and signing keys, one of them active at a time.


### 1.2 Terms and Abbreviations

See X-Road terms and abbreviations documentation \[[TA-TERMS](#Ref_TERMS)\].


### 1.3 References

1. <a id="Ref_ARC-G" class="anchor"></a>\[ARC-G\] X-Road Architecture. Document ID: [ARC-G](arc-g_x-road_arhitecture.md).

2. <a id="Ref_PR-GCONF" class="anchor"></a>\[PR-GCONF\] X-Road: Protocol for Downloading Configuration. Document ID: [PR-GCONF](../Protocols/pr-gconf_x-road_protocol_for_downloading_configuration.md).

3. <a id="Ref_PKCS11" class="anchor"></a>\[PKCS11\] Cryptographic Token Interface Standard. RSA Laboratories, PKCS\#11.

4. <a id="Ref_UG-CP" class="anchor"></a>\[UG-CP\] X-Road v7 Registry Proxy Manual. Document ID: [UG-CP](../Manuals/ug-cp_x-road_v6_configuration_proxy_manual.md).

5. <a id="Ref_UG-CP-8" class="anchor"></a>\[UG-CP-8\] X-Road 8 Registry Proxy Manual. Document ID: [UG-CP-8](../Manuals/ug-cp_x-road_v8_configuration_proxy_manual.md).

6. <a id="Ref_ARC-TEC" class="anchor"></a>\[ARC-TEC\] X-Road technologies. Document ID: [ARC-TEC](arc-tec_x-road_technologies.md).

7. <a id="Ref_TERMS" class="anchor"></a>\[TA-TERMS\] X-Road Terms and Abbreviations. Document ID: [TA-TERMS](../terms_x-road_docs.md).

## 2 Component View

[Figure 1](#Ref_Configuration_proxy_component_diagram) shows the main components and interfaces of the X-Road Registry Proxy. The components and the interfaces are described in detail in the following sections.


<a id="Ref_Configuration_proxy_component_diagram" class="anchor"></a>
![](img/arc-cp_configuration_proxy_component_diagram.svg)

Figure 1. Registry Proxy component diagram

Technologies used in the Registry Proxy can be found here: \[[ARC-TEC](#Ref_ARC-TEC)\]

### 2.1 Web Server

The global configuration files the Registry Proxy generates need to be made available to configuration clients. The protocol used for downloading configuration is described in \[[PR-GCONF](#Ref_PR-GCONF)\]. Technically, the configuration consists of a set of files that are shared out using a standard web server (nginx\[[1](#Ref_1)\] web server is used).

In native deployments, nginx serves distribution on HTTP (port 80) and HTTPS (port 443, one-way TLS). Configuration clients prefer HTTPS and fall back to HTTP. The distribution certificate is self-signed at install. The operator replaces it with a CA-issued one (XRDADR-4, XRDADR-8). In Kubernetes deployments, the nginx sidecar serves distribution on plain HTTP only. This is a limit of the in-progress Helm chart.

The configuration processor component prepares and signs the configuration files, then copies them to the web server's output directory. There, they are distributed via standard means. In native deployments nginx runs on the same host as the Registry Proxy. In containerized deployments nginx runs as a sidecar container alongside the Registry Proxy (XRDADR-37). See [Section 3.1](#31-downloading-configuration) for details on configuration distribution.


<a id="Ref_1" class="anchor"></a>
\[1\] See [*http://nginx.org/*](http://nginx.org/) for details.


### 2.2 Configuration Processor

A configuration processor is responsible for initiating the download of global configuration files for the configured Dataspace and preparing them for distribution to configuration clients.

An in-process scheduled job replaces the cron job of earlier versions (XRDADR-21). The Registry Proxy itself is a Quarkus service, and it ticks at an interval set by the `xroad.configuration-proxy.update-interval` property (default 60 seconds). On each tick, it sequentially performs its functions for all configured Registry Proxy instances. For each instance it downloads the source global configuration, builds the configuration directory, signs it and publishes it for distribution.


### 2.3 Global Configuration Versions

The configuration processor relays global configuration versions starting from its own minimum-version setting (`xroad.configuration-proxy.minimum-global-configuration-version`) upward. The setting is validated to the range 1 to 7 and defaults to 2. A value below 2 is raised to 2, because global configuration version 1 is no longer supported. The processor refuses to relay a version below it, and relays every version it recognizes from the minimum up to the current version.

For global configuration versions above 2, the processor re-marshals the main instance's shared parameters and overrides their configuration sources with its own address. Elements added in global configuration version 7 keep their values through this step (XRDADR-44, Proposed, subject to change).

This setting is a Registry Proxy property. It is not the same as the Registry's own minimum-version cut-off for ending X-Road 7 support (XRDADR-47, Proposed, subject to change). The two settings belong to different components and are configured independently.


### 2.4 Signer

The signer component is responsible for managing the keys and certificates used for signing the global configuration. The configuration processor calls the signer over gRPC (XRDADR-9) to create the signature for the configuration.


### 2.5 Configuration Client

The configuration client is responsible for downloading remote global configuration files. The source location of the global configuration is taken from the anchor file that the configuration processor provides when invoking the configuration client. In the Registry Proxy the configuration client is an in-process library call rather than a separate daemon process: the configuration processor invokes it directly.


### 2.6 Secret store

The Secret store holds the keys and secrets of the Registry Proxy, for example the security token PINs. It is an OpenBao instance, installed locally with the Registry Proxy or used as a remote service.

Token PINs live in the Secret store, not on the filesystem. At startup, the signer reads the PINs from the Secret store and logs its own tokens in through its autologin setting (XRDADR-20, XRDADR-34).

The Registry Proxy's own soft-token auto-init only creates and activates a new soft token once, at bootstrap. It does not persist logins. In the Helm chart, the soft-token PIN secret is the operator's input to that signer autologin flow.


### 2.7 SSCD

The SSCD (Secure Signature Creation Device) is an optional hardware component that provides secure cryptographic signature creation capability to the signer.

The SSCD needs to be a PKCS \#11 (see \[[PKCS11](#Ref_PKCS11)\]) compliant hardware device that can be optionally used by the Registry Proxy for signing the generated global configuration files it generates. The use of the interface requires that a PKCS \#11 compliant device driver is installed and configured in the Registry Proxy system. The module configuration itself is a JSON database property on the signer rather than a configuration file.


## 3 Interfaces


### 3.1 Downloading Configuration

Configuration clients download the generated global configuration files from the Registry Proxy over HTTP or HTTPS, preferring HTTPS (see [Section 2.1](#21-web-server)). The protocol used for downloading configuration is described in \[[PR-GCONF](#Ref_PR-GCONF)\]. The Registry Proxy uses this same interface to download global configuration files from a remote configuration source.

The configuration download interface is a synchronous interface that is provided by the Registry Proxy. It is used by configuration clients such as Connectors and other Registry Proxies.

The interface is described in more detail in \[[ARC-G](#Ref_ARC-G)\].

Should the Registry Proxy fail to download the global configuration files from a remote configuration source, no updated configuration directory will be generated for that source's Registry Proxy instance. The old configuration directory remains valid until its validity period expires.


### 3.2 Admin REST API

The Registry Proxy provides an administration REST API for managing its instances. The API supports these operations:

* list the instances;
* show the detail of an instance (signing keys, anchor, validity);
* add, activate and delete a signing key;
* generate the distribution anchor of an instance.

The API is reachable only over HTTPS, on TCP port 4000. Its TLS certificate is provisioned from the OpenBao PKI secrets engine (the `xroad.configuration-proxy.tls.certificate-provisioning.*` properties). No architecture decision record covers this provisioning; it is specific to the Registry Proxy.

Callers authenticate with an API key stored in the database. API keys are issued and revoked with the management CLI tools (see [Section 5](#5-management-tooling)). Requests are rate-limited per client IP address.


## 4 Data and Configuration

The Registry Proxy stores its administration API keys in a PostgreSQL database.

Operator settings are `xroad.configuration-proxy.*` database properties (XRDADR-19, XRDADR-23), not an ini file.

Per-instance state stays on the filesystem: each instance's configuration (including its `conf.ini`), its signing-key certificates and its generated anchor. In the Helm chart this state is held on a persistent volume rather than in the database. This is why the Registry Proxy workload runs a single replica (see [Section 7.2](#72-kubernetes-helm-chart)).


## 5 Management Tooling

The Registry Proxy also ships `confproxy-*` command-line tools. They manage instances, signing keys and API keys from the host:

* create an instance;
* view the configuration of an instance;
* add, activate and delete a signing key;
* generate the anchor of an instance;
* download the configuration of an instance on demand;
* generate, list and revoke API keys.


## 6 Configuration Distribution Workflow

X-Road Registry Proxy periodically downloads the global configuration from configured sources. Each global configuration consists of a number of XML files (see \[[PR-GCONF](#Ref_PR-GCONF)\] for detailed information about configuration structure). The Registry Proxy then redistributes the downloaded configuration files to other configuration clients.

Configuration files are distributed in accordance with the protocol for downloading configuration (see [Section 3.1](#31-downloading-configuration)). MIME messages are generated to represent configuration directories of the global configurations being distributed.

The Registry Proxy can distribute files from as many configuration sources as necessary. For each configuration source a Registry Proxy instance is configured.

The following process is performed for each Registry Proxy instance.

1.  The Registry Proxy's own scheduled job ticks and starts the configuration processor for the given Registry Proxy instance.

2.  Configuration processor component calls the configuration client to download the global configuration files from the configured source.

3.  Configuration processor component generates configuration directory referencing the downloaded files.

4.  Configuration processor component sends a signing request (containing hash of the directory) to the signer component. Signer signs the hash and responds with the signature.

5.  Configuration processor component updates the configuration directory to contain the received signature.

6.  Configuration processor component moves the configuration files to the distribution directory of the web server.

7.  Connectors make HTTP or HTTPS requests and download the configuration, preferring HTTPS.

This process is illustrated in the sequence diagram in [figure 2](#Ref_Configuration_creation_sequence_diagram).


<a id="Ref_Configuration_creation_sequence_diagram" class="anchor"></a>
![](img/arc-cp_configuration_creation_sequence_diagram.svg)

Figure 2. Configuration creation sequence diagram


## 7 Deployment View

[Figure 3](#Ref_Configuration_proxy_deployment_example) shows the two ways to deploy the Registry Proxy: the native package on its own host, and the Helm chart on Kubernetes (in progress). Sections 7.1 and 7.2 describe each one.


<a id="Ref_Configuration_proxy_deployment_example" class="anchor"></a>
![](img/arc-cp_configuration_proxy_deployment_example.svg)

Figure 3. Registry Proxy deployment example


### 7.1 Native Package

The Registry Proxy runs on its own host. Its native package conflicts with the Connector and Registry packages, so none of the three can share a host. The Registry Proxy is distributed as a Debian package only; no RPM package is built for it. The native package has no administration user interface; it is managed through the admin REST API and the `confproxy-*` CLI tools ([Section 5](#5-management-tooling)).

Optionally, an SSCD can be connected to the Registry Proxy host if global configuration signatures are to be provided by a cryptographic hardware device.

For detailed information on installing and configuring the native package, refer to the Registry Proxy manual \[[UG-CP-8](#Ref_UG-CP-8)\].


### 7.2 Kubernetes (Helm Chart)

A Helm chart is available for deploying the Registry Proxy to Kubernetes, the supported container orchestrator (XRDADR-24). The chart is still in progress.

The chart deploys two workloads: a signer workload and a Registry Proxy workload with nginx running as a sidecar container for configuration distribution (XRDADR-37). Both connect to an external PostgreSQL database and an external Secret store (OpenBao). The chart provisions neither.

Per-instance state is file-based ([Section 4](#4-data-and-configuration)). Only the Registry Proxy workload holds a persistent volume for this state; the signer workload has none. The Registry Proxy workload runs a single replica because of that state. More than one replica would need read-write-many volumes and replica-aware locking, which the chart does not provide. This is the reason the containerized deployment currently has no high-availability option. The signer workload also runs a single replica, which is simply the chart's default.

For detailed information on installing and configuring the Helm chart, refer to the [Helm chart README](../../deployment/k8s/charts/registry-proxy/README.md).
