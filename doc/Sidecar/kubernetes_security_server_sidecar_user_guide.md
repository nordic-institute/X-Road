# Kubernetes Security Server Sidecar User Guide <!-- omit in toc -->

Version: 1.18  
Doc. ID: UG-K-SS-SIDECAR

## Version history <!-- omit in toc -->

| Date       | Version | Description                                                   | Author                    |
|------------|---------|---------------------------------------------------------------|---------------------------|
| 05.01.2021 | 1.0     | Initial version                                               | Alberto Fernandez Lorenzo |
| 08.03.2021 | 1.1     | Add Horizontal Pod Autoscaler                                 | Alberto Fernandez Lorenzo |
| 11.03.2021 | 1.2     | Add setup examples                                            | Alberto Fernandez Lorenzo |
| 15.03.2021 | 1.3     | Add IP address options                                        | Alberto Fernandez Lorenzo |
| 22.03.2021 | 1.4     | Add Load Balancer setup example                               | Alberto Fernandez Lorenzo |
| 16.11.2021 | 1.5     | Update documentation for Sidecar 7.0                          | Jarkko Hyöty              |
| 11.10.2022 | 1.6     | Minor documentation updates regarding upgrade process         | Monika Liutkute           |
| 06.07.2023 | 1.7     | Sidecar repo migration                                        | Eneli Reimets             |
| 10.08.2023 | 1.8     | Typo error fixes in yml scripts                               | Eneli Reimets             |
| 02.04.2024 | 1.9     | Add Azure Kubernetes Service (AKS) references                 | Madis Loitmaa             |
| 13.05.2024 | 1.10    | Add additional upgrade details for Sidecar 7.5                | Ovidijus Narkevicius      |
| 10.07.2024 | 1.11    | Fix incorrect section numbering                               | Petteri Kivimäki          |
| 02.10.2024 | 1.12    | Add example of set up the volume for backups                  | Eneli Reimets             |
| 23.12.2024 | 1.13    | Minor documentation updates                                   | Eneli Reimets             |
| 21.03.2025 | 1.14    | Syntax and styling                                            | Pauline Dimmek            |
| 01.09.2025 | 1.15    | Added link to "Enabling ACME Support" from Sidecar user guide | Mikk-Erik Bachmann        |
| 14.10.2025 | 1.16    | Documented multiple token support for autologin               | Raido Kaju                |
| 09.09.2026 | 1.17    | Remove the retired slim image                                 | Ričardas Bučiūnas         |
| 10.12.2026 | 1.18    | Describe cluster mode and its migration from a 7.8.3 balancer cluster, the ACME primary-only note, the dataspace ports on the LoadBalancer Service, including the Security Token Service port, and the 5 GiB minimum memory | Marc David                |

## License

This document is licensed under the Creative Commons Attribution-ShareAlike 4.0 International License.
To view a copy of this license, visit <https://creativecommons.org/licenses/by-sa/4.0/>

## Table of Contents

<!-- vim-markdown-toc GFM -->

- [License](#license)
- [Table of Contents](#table-of-contents)
- [1 Introduction](#1-introduction)
  - [1.1 Target Audience](#11-target-audience)
- [2 Deployment Options](#2-deployment-options)
  - [2.1 Single Pod Deployment with internal database](#21-single-pod-deployment-with-internal-database)
  - [2.2 Single Pod Deployment with external database](#22-single-pod-deployment-with-external-database)
  - [2.3 Multiple Pods using a Load Balancer](#23-multiple-pods-using-a-load-balancer)
- [3 X-Road Security Server Sidecar images for Kubernetes](#3-x-road-security-server-sidecar-images-for-kubernetes)
- [4 Installation](#4-installation)
  - [4.1 Minimum resource requirements](#41-minimum-resource-requirements)
  - [4.2 Prerequisites to Installation](#42-prerequisites-to-installation)
  - [4.3 Network configuration](#43-network-configuration)
  - [4.4 Reference Data](#44-reference-data)
  - [4.5 Installation Instructions](#45-installation-instructions)
    - [4.5.1 Namespaces](#451-namespaces)
    - [4.5.2 Single Pod deployment](#452-single-pod-deployment)
    - [4.5.3 Kubernetes Volumes](#453-kubernetes-volumes)
    - [4.5.4 Kubernetes Secrets](#454-kubernetes-secrets)
      - [Store keys in Secrets](#store-keys-in-secrets)
      - [Secrets for environmental variables](#secrets-for-environmental-variables)
      - [Consume secrets](#consume-secrets)
    - [4.5.5 Kubernetes readiness, liveness and startup probes](#455-kubernetes-readiness-liveness-and-startup-probes)
      - [Startup and liveness probe](#startup-and-liveness-probe)
      - [Readiness probe](#readiness-probe)
    - [4.5.6 Multiple Pods using a Load Balancer deployment](#456-multiple-pods-using-a-load-balancer-deployment)
      - [Prerequisites](#prerequisites)
      - [Primary Pod installation](#primary-pod-installation)
      - [Secondary Pods installation](#secondary-pods-installation)
    - [4.5.7 Load Balancer address options](#457-load-balancer-address-options)
- [5 Backup and Restore](#5-backup-and-restore)
- [6 Monitoring](#6-monitoring)
- [7 Version update](#7-version-update)
  - [7.1 Upgrading from 6.26.0 to 7.0.0](#71-upgrading-from-6260-to-700)
  - [7.2 Upgrading from version 7.4.2 to 7.5.x with local database](#72-upgrading-from-version-742-to-75x-with-local-database)
  - [7.3 Migrating a 7.8.3 balancer cluster to a sidecar cluster](#73-migrating-a-783-balancer-cluster-to-a-sidecar-cluster)
- [8 Message log archives](#8-message-log-archives)
- [9 Automatic scaling of the secondary pods](#9-automatic-scaling-of-the-secondary-pods)
- [10 Load Balancer setup example](#10-load-balancer-setup-example)

<!-- vim-markdown-toc -->

## 1 Introduction

### 1.1 Target Audience

This User Guide is meant for X-Road Security Server system administrators responsible for installing and using X-Road Security Server Sidecar in Amazon Elastic Kubernetes Service (Amazon EKS) or Azure Kubernetes Service (AKS) environment.

The document is intended for readers with at least a moderate knowledge of Linux server management, computer networks, Docker, Kubernetes, Amazon EKS, Azure AKS and X-Road.

## 2 Deployment Options

### 2.1 Single Pod Deployment with internal database

The simplest deployment option is to use a single Pod that runs a Security Server Sidecar container with a local database running inside the container.

It's recommended to use this deployment only for testing or developing environments since it does not allow scaling of Nodes or Pods.

### 2.2 Single Pod Deployment with external database

This deployment is the same as the previous deployment except that it uses an external database.

You can find more information about [using an external database on the Security Server Sidecar](security_server_sidecar_user_guide.md#25-using-an-external-database).

### 2.3 Multiple Pods using a Load Balancer

This option enables scaling the number of Nodes and Pods on the cluster, running a single Security Server Sidecar image with the role set by the `XROAD_NODE_TYPE` environment variable (`primary` or `secondary`). The option includes the following resources:

* *Primary Pod*: Manages the Security Server configuration, message log archiving, and backups. This Pod will be unique per deployment.
* *Secondary Pods*: Process messages, synchronize configuration from the Primary Pod.
* *Headless service*: This will refer to the Primary Pod and will be used so that the Secondary Pods can connect to the Primary.
* *Load Balancer*: Redirects traffic from external Security Servers to the Secondary Pods.
* *ACME Service*: A `ClusterIP` Service on port 80, routed to the Primary Pod only, for the ACME HTTP-01 challenge.
* *External database*: PostgreSQL instance that contains the Security Server configuration, message log, and operational monitoring database.
* *External secret store*: An OpenBao instance that stores the TLS material, token PINs and encryption keys the cluster needs. See [2.10 Secret Store](security_server_sidecar_user_guide.md#210-secret-store) of the Security Server Sidecar User Guide.

![Load balancer deployment](img/ig-load_balancer_deploy.svg)

## 3 X-Road Security Server Sidecar images for Kubernetes

All of the X-Road Security Server Sidecar images described in the [Security Server user guide](security_server_sidecar_user_guide.md#11-x-road-security-server-sidecar-images) are suitable to be used for a Kubernetes deployment, including the cluster deployment described in [2.3 Multiple Pods using a Load Balancer](#23-multiple-pods-using-a-load-balancer). There are no separate primary or secondary images: the same image runs either role, selected at start with the `XROAD_NODE_TYPE` environment variable.

## 4 Installation

### 4.1 Minimum resource requirements

The resource requirements depend on the messaging workload, a minimum is 5 GiB of memory and 2 CPUs.

### 4.2 Prerequisites to Installation

In this guide, the `kubectl` command line utility is used. It is expected, that `kubectl` is configured to connect to existing Kubernetes cluster. For the details of setting up Kubernetes cluster and connecting to it with `kubectl`, see:
* [Getting started with Amazon EKS](https://docs.aws.amazon.com/eks/latest/userguide/getting-started.html)
* [Azure Kubernetes Service (AKS)](https://learn.microsoft.com/en-us/azure/aks/)
* [kubectl reference](https://kubernetes.io/docs/reference/kubectl/)

### 4.3 Network configuration

The table below lists the required connections between different components.

| Connection | Source                      | Target                      | Target Ports     | Protocol | Note                                                                                                                                              |
|------------|-----------------------------|-----------------------------|------------------|----------|---------------------------------------------------------------------------------------------------------------------------------------------------|
| Inbound    | Other Security Servers      | Sidecar                     | 5500, 5577       | tcp      |                                                                                                                                                   |
| Inbound    | Other Security Servers      | Sidecar                     | 7183, 8183, 7185 | tcp      |                                                                                                                                                   |
| Inbound    | Consumer Information System | Sidecar                     | 8080, 8443       | tcp      | From "internal" network                                                                                                                           |
| Inbound    | Admin                       | Sidecar                     | 4000             | https    | From "internal" network                                                                                                                           |
| Inbound    | ACME Server                 | Sidecar                     | 80 / other       | http     | For more info see "Enabling ACME Support" in [Security Server Sidecar User Guide](security_server_sidecar_user_guide.md#31-enabling-acme-support) |
| Outbound   | Sidecar                     | Central Server              | 80, 443, 4001    | http(s)  |                                                                                                                                                   |
| Outbound   | Sidecar                     | OCSP Service                | 80 / 443 / other | http(s)  |                                                                                                                                                   |
| Outbound   | Sidecar                     | Timestamping Service        | 80 / 443 / other | http(s)  |                                                                                                                                                   |
| Outbound   | Sidecar                     | Other Security Server(s)    | 5500, 5577       | tcp      |                                                                                                                                                   |
| Outbound   | Sidecar                     | Sidecar (itself)            | 7184             | tcp      | Through its own public hostname; in a cluster this is the LoadBalancer Service's host name                                                        |
| Outbound   | Sidecar                     | Producer Information System | 80, 443, other   | http(s)  | To "internal" network                                                                                                                             |
| Outbound   | Sidecar                     | ACME Server                 | 80 / 443         | http(s)  |                                                                                                                                                   |
| Outbound   | Sidecar                     | Mail server                 | 587              | tcp      |                                                                                                                                                   |
| Inbound    | Sidecar (secondary)         | Sidecar (primary)           | 22               | ssh      | Configuration synchronization                                                                                                                     |

### 4.4 Reference Data

This is an extension of the Security Server Sidecar [Reference Data](security_server_sidecar_user_guide.md#22-reference-data)

| **Ref** | **Value**               | **Explanation**                                                                                                                                                                                                      |
|---------|-------------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| 3.1     | \<namespace name>       | Name of the Kubernetes namespace for provisioning the set of Kubernetes objects inside the cluster.                                                                                                                  |
| 3.2     | \<pod name>             | Unique name that identifies a Pod inside a Cluster namespace. If the Pod belongs to a deployment object a unique alphanumeric code will be concatenated to distinguish it from the other pods inside the deployment. |
| 3.3     | \<pod label>            | Label that identifies a set of objects. This is used, for example, so that a Load Balancer can know to which Pods it has to redirect.                                                                                |
| 3.4     | \<pvc name>             | Unique name that identifies the PersistentVolumeClaim inside a Cluster namespace.                                                                                                                                    |
| 3.5     | \<container name>       | Name of the image container deployed in a Kubernetes pod.                                                                                                                                                            |
| 3.6     | \<manifest volume name> | Unique name that identifies a volume inside a manifest.                                                                                                                                                              |
| 3.7     | \<secret name>          | Unique name that identifies a secret inside a Cluster namespace.                                                                                                                                                     |
| 3.8     | \<service name>         | Unique name that identifies a Kubernetes Service object                                                                                                                                                              |
| 3.9     | \<number replicas>      | Number of Pod replicas to be deployed.                                                                                                                                                                               |
| 3.10    | \<service selector>     | Name that identifies a Load Balancer with the Pods.                                                                                                                                                                  |
| 3.11    | \<primary DNS>          | DNS of the service that identifies the Primary Pod composed by \<service name>.\<namespace name>.svc.cluster.local .                                                                                                 |
| 3.12    | \<cluster name>         | Name of the Kubernetes cluster.                                                                                                                                                                                         |
| 3.13    | \<cluster region>       | Region where the Amazon EKS cluster is deployed.                                                                                                                                                                        |

### 4.5 Installation Instructions

#### 4.5.1 Namespaces

It's recommended to use namespaces in a Kubernetes deployment since namespaces will allow you to organize the resources of a shared cluster better. The use of a namespace for the Security Server Sidecar resources is optional. If no namespace is created, they will be included in the "default" namespace.

Create a new namespace by running (**Reference Data: 3.1**):

```bash
kubectl create namespace <namespace name>
```

#### 4.5.2 Single Pod deployment

For installing the scenario described in [2.1 Single Pod Deployment with internal database](#21-single-pod-deployment-with-internal-database) it is possible to use the following `yaml` manifest (**Reference Data: 3.1, 3.2, 3.5, 1.4, 1.5, 1.6, 1.10**):

```yaml
apiVersion: v1
kind: Pod
metadata:
  name: <pod-name>
  namespace: <namespace name>
spec:
  containers:
  - name: <container name>
    image: niis/xroad-security-server-sidecar:<image tag>
    imagePullPolicy: "Always"
    env:
    - name: XROAD_SIGNER_AUTOLOGIN_ENABLED
      value: "true"
    - name: XROAD_SIGNER_AUTOLOGIN_TOKENS__0__PIN
      value: "<token pin>"
    - name: XROAD_ADMIN_USER
      value: "<admin user>"
    - name: XROAD_ADMIN_PASSWORD
      value: "<admin password>"
    - name: XROAD_DB_HOST
      value: "127.0.0.1"
    - name: XROAD_LOG_LEVEL
      value: "<xroad log level>"
    ports:
    - containerPort: 8443
    - containerPort: 4000
    - containerPort: 5500
    - containerPort: 5577
```

Any of the Security Server Sidecar images described in the [Security Server Sidecar user guide](security_server_sidecar_user_guide.md#11-x-road-security-server-sidecar-images) can be used as image tag.
Optionally, you can use an external database by adding the following environment variables of the deployment (**Reference Data: 1.7, 1.8, 1.9, 1.11**):

```yaml
    - name: XROAD_DB_HOST
      value: "<database host>"
    - name: XROAD_DB_PORT
      value: "<database port>"
    - name: XROAD_DB_PWD
      value: "<xroad db password>"
    - name: XROAD_DATABASE_NAME
      value: "<database name>"
```

Once the deployment is ready save it on a file and run:

```bash
kubectl apply -f /path/to/manifest-file-name.yaml
```

Check that the Pod is deployed by running (**Reference Data: 3.1**):

```bash
kubectl get pods -n <namespace name>
```

Get the Pod information by running (**Reference Data: 3.1, 3.2**):

```bash
kubectl describe pod -n <namespace name> <pod name>
```

Get a shell to the container running in the Pod by running (**Reference Data: 3.1, 3.2**):

```bash
kubectl exec -it -n <namespace name> <pod name> -- bash
```

Delete the Pod by running:

```bash
kubectl delete -f /path/to/manifest-file-name.yaml
```

#### 4.5.3 Kubernetes Volumes

Kubernetes has multiple types of persistent volumes. For the purposes of this guide, [AWS EBS](https://github.com/kubernetes-sigs/aws-ebs-csi-driver) or [Azure Disk](https://github.com/kubernetes-sigs/azuredisk-csi-driver) storage driver with dynamic provisioning is assumed. For more information see:
- [Kubernetes storage documentation](https://kubernetes.io/docs/concepts/storage/volumes/#volume-types)
- [Amazon EKS Storage](https://docs.aws.amazon.com/eks/latest/userguide/storage.html)
- [AKS Storage](https://learn.microsoft.com/en-us/azure/aks/concepts-storage#volumes)

It is recommended to configure persistent volumes for the files in the following locations:

| Mount point                 | Description                                                                        |
|-----------------------------|------------------------------------------------------------------------------------|
| /etc/xroad                  | X-Road configuration                                                               |
| /var/lib/xroad              | Backups and messagelog archives                                                    |
| /var/lib/postgresql/16/main | Local database files (not applicable to load balancer or external DB configuration |

#### 4.5.4 Kubernetes Secrets

[Kubernetes Secrets](https://kubernetes.io/docs/concepts/configuration/secret/) allows you to store and manage sensitive information.

For example the following configuration could be stored as a Kubernetes secret:

* SSH keys for the load balancer configuration synchronization
* Sensitive Sidecar environment variables:
  * Software token PIN code:
    * `XROAD_SIGNER_AUTOLOGIN_TOKENS__0__PIN`
    * `XROAD_SIGNER_AUTOLOGIN_TOKENS__1__PIN` (in case of multiple tokens, and so on)
  * Security server GUI admin user:
    * `XROAD_ADMIN_USER`
    * `XROAD_ADMIN_PASSWORD`
  * Database master password (required if the Sidecar initializes the database):
    * `XROAD_DB_PWD`

##### Store keys in Secrets

For the [2.3 Multiple Pods using a Load Balancer](#23-multiple-pods-using-a-load-balancer) scenario you need to create a Kubernetes secret, this secret will store the SSH keys used by the Secondary Pods to synchronize the configuration with the Primary Pod.

If you don't have an SSH key you can create one by running:

```bash
ssh-keygen -f /path/to/.ssh/id_rsa
```

Then create a Kubernetes Secret for storing the SSH keys by running (**Reference Data: 3.1, 3.7**):

```bash
kubectl create secret generic <secret name> --from-file=private-key=/path/to/.ssh/id_rsa --from-file=public-key=/path/to/.ssh/id_rsa.pub --namespace=<namespace name>
```

##### Secrets for environmental variables

This example shows how to create a secret for the Security Server Sidecar environment variables with sensitive data.

1. Create a manifest file called for example 'secret-env-variables.yaml' and fill it with the desired values of the environment variables ( **Reference Data: 1.4, 1.5, 1.6, 1.7, 1.8, 1.9, 1.10, 3.1**):

    ```yaml
    apiVersion: v1
    kind: Secret
    metadata:
      name: secret-sidecar-variables
      namespace: <namespace_name>
    type: Opaque
    stringData:
      XROAD_SIGNER_AUTOLOGIN_ENABLED: "true"
      XROAD_SIGNER_AUTOLOGIN_TOKENS__0__PIN: "<token pin>"
      XROAD_ADMIN_USER: "<admin user>"
      XROAD_ADMIN_PASSWORD: "<admin password>"
      XROAD_DB_PWD: "<database password>"
    ```

2. Apply the manifest:

    ```bash
    kubectl apply -f secret-env-variables.yaml
    ```

##### Consume secrets

The Secrets that store keys can be consumed in a similar way to volumes. To do this, you will have to include the Secret in the definition of volumes within the Pod deployment manifest, select the key and assign permissions to it, then mount the volume in a folder on the container (**Reference Data: 3.6, 3.7**):

```yaml
[...]
volumes:
- name: <manifest volume name>
  secret:
    secretName: <secret name>
    items:
    - key: public-key
      path: id_rsa.pub
      mode: 0644
[...]
  volumeMounts:
  - name: <manifest volume name>
    mountPath: "/etc/.ssh/"
[...]
```

For consuming the Secrets for environmental variables, modify the deployment Pod definition in each container that needs to consume the secret. The key from the Secret becomes the environment variable name in the Pod:

```yaml
[...]
containers:
- name: security-server-sidecar
  image: niis/xroad-security-server-sidecar:<image tag>
  imagePullPolicy: "Always"
  envFrom:
  - secretRef:
    name: secret-sidecar-variables
[...]
```

#### 4.5.5 Kubernetes readiness, liveness and startup probes

See [Kubernetes documentation](https://kubernetes.io/docs/tasks/configure-pod-container/configure-liveness-readiness-startup-probes/) for details.

##### Startup and liveness probe

The Security Server health check interface's `/q/health/live` endpoint, port 5588, can be used for checking that the server is alive. Since the startup can take some time, it is recommended to also use a startup probe.

```yaml
  startupProbe:
    httpGet:
      path: /q/health/live
      port: 5588
    periodSeconds: 10
    failureThreshold: 30

  livenessProbe:
    httpGet:
      path: /q/health/live
      port: 5588
    periodSeconds: 10
    timeoutSeconds: 6
    failureThreshold: 5
```

##### Readiness probe

Readiness probe on the Security Server health check interface's `/q/health/ready` endpoint, port 5588, is useful for clustered Security Server secondary containers.

```yaml
  readinessProbe:
    httpGet:
      path: /q/health/ready
      port: 5588
    periodSeconds: 10
    timeoutSeconds: 6
    successThreshold: 1
    failureThreshold: 1
```

#### 4.5.6 Multiple Pods using a Load Balancer deployment

##### Prerequisites

* An external database is reachable from every node (**Reference Data: 1.7, 1.8, 1.9, 1.11**); the embedded database cannot be shared between the nodes of a cluster.
* An external secret store (OpenBao) is reachable from every node. See [2.10 Secret Store](security_server_sidecar_user_guide.md#210-secret-store) of the Security Server Sidecar User Guide for the connection variables (`XROAD_SECRET_STORE_HOST`, `_PORT`, `_SCHEME`, `_TOKEN`), the TLS trust variables for a store signed by a private certificate authority, and what the store must contain.
* Set the same autologin PIN (`XROAD_SIGNER_AUTOLOGIN_TOKENS__0__PIN`, and so on) on every node: the secret store keeps each node's PIN under its own path, but every node unlocks the same signer token, so the PIN value must match.
* A Persistent Volume Claim is bound to a Persistent Volume to store the Primary Pod configuration [4.5.3 Kubernetes Volumes](#453-Kubernetes-volumes).
* A Kubernetes Secret with an SSH key pair is stored [4.5.4 Kubernetes Secrets](#454-Kubernetes-secrets). The Secondary Pods use it to sync `db.properties` from the Primary Pod over SSH.
* The external database's `max_connections` must be larger than the sum of the connections of all nodes. 

##### Primary Pod installation

An example of how to install the Primary Pod is shown in the manifest below (**Reference Data: 3.1, 3.3, 3.4, 3.5, 3.6, 3.7, 3.8, 3.10, 1.4, 1.5, 1.6, 1.10**):

```yaml
apiVersion: v1
kind: Service
metadata:
  name: <service name>
  namespace: <namespace name>
spec:
  clusterIP: None
  publishNotReadyAddresses: true
  selector:
    run: <service selector>
    role: primary
---
apiVersion: v1
kind: Pod
metadata:
  name: <pod name>
  namespace: <namespace name>
  labels:
    run: <service selector>
    role: primary
spec:
  volumes:
  - name: <manifest volume name>
    persistentVolumeClaim:
      claimName: <pvc name>
  - name: <manifest volume name_2>
    secret:
      secretName: <secret name>
      items:
      - key: public-key
        path: id_rsa.pub
        mode: 0644
  containers:
  - name: <container name>
    image: niis/xroad-security-server-sidecar:<image tag>
    imagePullPolicy: "Always"
    volumeMounts:
    - name: <manifest volume name>
      mountPath: /etc/xroad/
    - name: <manifest volume name_2>
      mountPath: "/etc/.ssh/"
    env:
    - name: XROAD_NODE_TYPE
      value: "primary"
    - name: XROAD_SIGNER_AUTOLOGIN_ENABLED
      value: "true"
    - name: XROAD_SIGNER_AUTOLOGIN_TOKENS__0__PIN
      value: "<token pin>"
    - name: XROAD_ADMIN_USER
      value: "<admin user>"
    - name: XROAD_ADMIN_PASSWORD
      value: "<admin password>"
    - name: XROAD_LOG_LEVEL
      value: "<xroad log level>"
    - name: XROAD_DB_HOST
      value: "<database host>"
    - name: XROAD_DB_PORT
      value: "<database port>"
    - name: XROAD_DB_PWD
      value: "<xroad db password>"
    - name: XROAD_DATABASE_NAME
      value: "<database name>"
    - name: XROAD_SECRET_STORE_HOST
      value: "<secret store host>"
    - name: XROAD_SECRET_STORE_PORT
      value: "<secret store port>"
    - name: XROAD_SECRET_STORE_SCHEME
      value: "<secret store scheme>"
    - name: XROAD_SECRET_STORE_TOKEN
      value: "<secret store token>"
    startupProbe:
      httpGet:
        path: /q/health/live
        port: 5588
      periodSeconds: 10
      failureThreshold: 30
    livenessProbe:
      httpGet:
        path: /q/health/live
        port: 5588
      periodSeconds: 10
      timeoutSeconds: 6
      failureThreshold: 5
    ports:
    - containerPort: 4000
    - containerPort: 5588
    - containerPort: 22
```

The manifest has two Kubernetes objects:

* A Headless Service, this service is used so that the Secondary Pods can connect to the Primary one via SSH using a fixed Kubernetes cluster DNS name. It sets `publishNotReadyAddresses: true`, because the Secondary Pods and the operator must still reach the Primary Pod over this name while it is not yet Ready.
* A Pod running the Security Server Sidecar image with `XROAD_NODE_TYPE=primary` (there is no separate Primary image, see [3 X-Road Security Server Sidecar images for Kubernetes](#3-x-road-security-server-sidecar-images-for-Kubernetes)).
The Pod defines two volumes: one bound to the Persistent Volume Claim from the [Prerequisites](#prerequisites) for the `/etc/xroad` configuration, and one to store the secret public key described in [4.5.4 Kubernetes Secrets](#454-Kubernetes-secrets).

A separate Service on port 80, selecting only the Primary Pod (`role: primary`), answers the ACME HTTP-01 challenge at `/.well-known/acme-challenge/*`: the challenge must reach the node that enrolls the certificate, the Primary Pod. This Service is a `ClusterIP`; exposing it to an external ACME certificate authority (for example through an Ingress, a separate `LoadBalancer` Service, or a cloud load balancer's own port-80 listener) is the operator's task. Only the Primary Pod orders and renews ACME certificates: the automatic renewal job does not run on the Secondary Pods, and the challenge files are not synchronized to them, so the ACME challenge must not be routed to a Secondary Pod.

The Security Server answers the challenge on this port only when the database setting `xroad.proxy-ui-api.acme-challenge-port-enabled` is `true` (default `false`, read once at boot). Set it with a [first-boot hook](security_server_sidecar_user_guide.md#212-first-boot-hook-scripts) mounted on the Primary Pod, for example:

```bash
#!/bin/bash
set -euo pipefail
/usr/share/xroad/scripts/db_property.sh set xroad.proxy-ui-api.acme-challenge-port-enabled true --yes
```

Mount the script from a ConfigMap into `/etc/xroad/entrypoint.d/` on the Primary Pod and set `defaultMode: 0755` on the volume: the first-boot hook runner skips a file that is not executable, and a ConfigMap volume mount is not executable by default.

```yaml
volumes:
  - name: first-boot-hooks
    configMap:
      name: <configmap name>
      defaultMode: 0755
```

Once the Primary Pod is deployed, you need to configure it (complete initial configuration, create the certificates, register in the Central Server) following the [User Guide](security_server_sidecar_user_guide.md#3-initial-configuration).

Once the configuration is completed, verify the installation by running a healthcheck to the Pod running the Security Server Sidecar container from the internal network and check that the result is OK:

```bash
curl -i <private pod ip>:5588/q/health/ready
```

##### Secondary Pods installation

An example of how to install the Secondary Pod is shown in the manifest below (**Reference Data: 3.1, 3.2, 3.4, 3.5, 3.6, 3.7, 3.8, 3.9, 3.10, 3.11, 1.4, 1.5, 1.6, 1.10**). The example uses Kubernetes Service with `LoadBalancer` type (https://kubernetes.io/docs/concepts/services-networking/service/#loadbalancer). Cloud providers may require additional deployment and configuration for `LoadBalancer` Service type. For more details see:
-  [AWS Load Balancer Controller](https://docs.aws.amazon.com/eks/latest/userguide/aws-load-balancer-controller.html)
-  [Use a public standard load balancer in Azure Kubernetes Service (AKS)](https://learn.microsoft.com/en-us/azure/aks/load-balancer-standard)

```yaml
apiVersion: v1
kind: Service
metadata:
  name: <service name>
  namespace: <namespace name>
spec:
  type: LoadBalancer
  selector:
    run: <service selector>
    role: secondary
  ports:
  - port: 5500
    targetPort: 5500
    protocol: TCP
    name: xroad-message-transport
  - port: 5577
    targetPort: 5577
    protocol: TCP
    name: xroad-ocsp
  - port: 7183
    targetPort: 7183
    protocol: TCP
    name: xroad-did
  - port: 7184
    targetPort: 7184
    protocol: TCP
    name: xroad-sts
  - port: 8183
    targetPort: 8183
    protocol: TCP
    name: xroad-dsp
  - port: 7185
    targetPort: 7185
    protocol: TCP
    name: xroad-creds
---
apiVersion: v1
kind: Service
metadata:
  name: <service name>-consumer
  namespace: <namespace name>
spec:
  selector:
    run: <service selector>
    role: secondary
  ports:
  - port: 8443
    targetPort: 8443
    protocol: TCP
    name: xroad-message-protocol
---
apiVersion: apps/v1
kind: Deployment
metadata:
  name: <pod name>
  namespace: <namespace name>
spec:
  selector:
    matchLabels:
      run: <service selector>
      role: secondary
  replicas: <number replicas>
  template:
    metadata:
      labels:
        run: <service selector>
        role: secondary
    spec:
      volumes:
      - name: <manifest volume name>
        secret:
          secretName: <secret name>
          items:
          - key: private-key
            path: id_rsa
            mode: 0644
          - key: public-key
            path: id_rsa.pub
            mode: 0644
      containers:
      - name: <container name>
        image: niis/xroad-security-server-sidecar:<image tag>
        imagePullPolicy: "Always"
        volumeMounts:
        - name: <manifest volume name>
          mountPath: "/etc/.ssh/"
        env:
        - name: XROAD_NODE_TYPE
          value: "secondary"
        - name: XROAD_SIGNER_AUTOLOGIN_ENABLED
          value: "true"
        - name: XROAD_SIGNER_AUTOLOGIN_TOKENS__0__PIN
          value: "<token pin>"
        - name: XROAD_ADMIN_USER
          value: "<admin user>"
        - name: XROAD_ADMIN_PASSWORD
          value: "<admin password>"
        - name: XROAD_LOG_LEVEL
          value: "<xroad log level>"
        - name: XROAD_DB_HOST
          value: "<database host>"
        - name: XROAD_SECRET_STORE_HOST
          value: "<secret store host>"
        - name: XROAD_SECRET_STORE_PORT
          value: "<secret store port>"
        - name: XROAD_SECRET_STORE_SCHEME
          value: "<secret store scheme>"
        - name: XROAD_SECRET_STORE_TOKEN
          value: "<secret store token>"
        - name: XROAD_PRIMARY_DNS
          value: "<primary DNS>"
        startupProbe:
          httpGet:
            path: /q/health/live
            port: 5588
          periodSeconds: 10
          failureThreshold: 30
        readinessProbe:
          httpGet:
            path: /q/health/ready
            port: 5588
          periodSeconds: 10
          timeoutSeconds: 6
          successThreshold: 1
          failureThreshold: 1
        livenessProbe:
          httpGet:
            path: /q/health/live
            port: 5588
          periodSeconds: 10
          timeoutSeconds: 6
          failureThreshold: 5
        ports:
        - containerPort: 5500
        - containerPort: 5577
        - containerPort: 5588
```

The manifest has three Kubernetes objects:

* A `LoadBalancer` type Service which will be in charge of redirecting the traffic to the Secondary Pods. It has the required ports "5500" and "5577" for receiving messages from other Security Servers, and the dataspace ports "7183", "7184", "8183" and "7185" for DID documents, the Security Token Service, Dataspace Protocol messages and the Credentials API.
* An internal Service for the consumer information systems that proxies requests to the Secondary Pods.
* A Deployment for the Secondary Pods, running the Security Server Sidecar image with `XROAD_NODE_TYPE=secondary` (there is no separate Secondary image, see [3 X-Road Security Server Sidecar images for Kubernetes](#3-x-road-security-server-sidecar-images-for-Kubernetes)).

A Secondary Pod's admin UI is read-only; make configuration changes on the Primary Pod.

The pods have a secrets volume for the public and private SSH keys which are required for the synchronization of `db.properties` with the Primary Pod via SSH. Each container's `XROAD_PRIMARY_DNS` points to the Primary Pod's headless Service. Start the Primary Pod first: a Secondary Pod started before the Primary Pod is reachable exits with an error, and the Pod's restart policy retries it until the Primary answers.

The secondary pods also have a readiness probe, this test will run a healthcheck every 10 seconds. As long as the healthcheck result is not positive, the Pod status will remain in "NotReady" and will not be included in the Load Balancer Service.

A `LoadBalancer` Service sends message traffic and dataspace traffic to the Secondary Pods only (ports 5500, 5577, 7183, 7184, 8183 and 7185); the Primary Pod is not behind it. TLS passes through to the Pods unterminated.

The cluster's decentralized identifiers (DIDs) and its Dataspace Protocol address use the Load Balancer Service's host name, so the dataspace ports must reach the Secondary Pods through this Service, the same way the messaging ports do. This includes the Security Token Service port (7184): with no `xroad.proxy-ui-api.dataspace.identity-hub-url` override, each Pod reaches it through the Service's host name. See the port table in [2.2 Reference Data](../Manuals/ig-ss_x-road_v8_security_server_installation_guide.md#22-reference-data) of the Security Server Installation Guide for what each dataspace port serves.

Behind a TCP-level load balancer, keep `xroad.proxy.server.support-clients-pooled-connections` at its default, `false`: a pooled client connection stays bound to whichever Secondary Pod accepted it, and the load balancer does not move an already-open connection when that Pod is scaled down or starts failing its health check. The FI country profile sets this setting to `true` (it also sets `xroad.proxy-ui-api.acme-challenge-port-enabled` to `true`, so an FI Primary Pod needs no first-boot hook for the ACME port). FI operators running a cluster behind a load balancer must override the pooled-connections setting back to `false`, for example with a first-boot hook:

```bash
#!/bin/bash
set -euo pipefail
/usr/share/xroad/scripts/db_property.sh set xroad.proxy.server.support-clients-pooled-connections false --yes
```

A database setting takes precedence over the country profile.

Message log archive files are written on the Primary Pod only; a Secondary Pod does not archive. Either use `xroad.message-log-archiver.archive-transfer-command` to transfer the archives off the Primary Pod, or mount a volume at `/var/lib/xroad` on the Primary Pod, so the archives stay on a volume that follows the Primary Pod across restarts.

After the manifest is deployed, you can scale the secondary pods by running (**Reference Data: 3.1, 3.9**):

```bash
kubectl scale -n <namespace name> --replicas=<number replicas> deployment/<pod name>
```

The Secondary Pods synchronize `db.properties` at initialization and through a cron job that runs every minute; once synchronized, they process messages independently of the Primary Pod. This means that if the Primary Pod crashes, the cron job that synchronizes the configuration fails but the Secondary Pods continue to process the messages.

#### 4.5.7 Load Balancer address options

In the described scenario [2.3 Multiple Pods using a Load Balancer](#23-multiple-pods-using-a-load-balancer) the messages will be sent to the Security Server Secondary Pods through the Load Balancer, which passes TLS through to the Pods at the TCP/SNI level. Therefore, the address of the Load Balancer needs to be provided as the Security Server address when registering the Security Server to the X-Road instance. As the global configuration supports only one address for a Security Server, but a load balancer typically has multiple, a DNS name needs to be used. There are multiple ways of implementing a stable DNS name for the load balancer:

* Deploy the Load Balancer Service separately and create a CNAME (or alias) DNS record for the load balancer.
* Use cloud provider specific annotations for Load Balancer Service to specify IP address and DNS name
  * [AWS load balancer controller annotations](https://kubernetes-sigs.github.io/aws-load-balancer-controller/v2.7/guide/ingress/annotations/)
  * [Azure AKS LoadBalancer annotations](https://cloud-provider-azure.sigs.k8s.io/topics/loadbalancer/#loadbalancer-annotations)
* Automate DNS record assignment, e.g. by using [Kubernetes External DNS](https://github.com/kubernetes-sigs/external-dns/).

## 5 Backup and Restore

The backup system of the Security Servers described in the [User Guide](../Manuals/ug-ss_x-road_6_security_server_user_guide.md#13-back-up-and-restore) is also valid for the installation using Kubernetes. If your Kubernetes deployment uses volumes to store the configuration, you can additionally back up each volume using e.g. volume snapshots.

An example of how to set up the volume for backups in the manifest:

```yaml
[...]
  volumes:
    - name: <backup volume name>
      persistentVolumeClaim:
        claimName: <pvc name>
  containers:
    - name: <container name>
      image: niis/xroad-security-server-sidecar:<image tag>
      imagePullPolicy: "Always"
      volumeMounts:
        - name: <backup volume name>
          mountPath: "/var/lib/xroad"
[...]
```

## 6 Monitoring

**Amazon CloudWatch** monitors the Amazon Web Services (AWS) resources and the applications that run on AWS in real time. CloudWatch can be used to collect and track metrics, which are variables that can be uses to measure resources and applications. For more information about CloudWatch check the [Amazon CloudWatch documentation](https://docs.aws.amazon.com/cloudwatch/index.html).

**CloudWatch container insights** is a tool available for Amazon EKS that can be used to collect, aggregate, and summarize metrics and logs from containerized applications and microservices. See [Setting up Container Insights on Amazon EKS and Kubernetes](https://docs.aws.amazon.com/AmazonCloudWatch/latest/monitoring/deploy-container-insights-EKS.html) for more details.

**Azure Monitor** is a monitoring solution for cloud and on-premises environments. See [AKS documentation](https://learn.microsoft.com/en-us/azure/aks/monitor-aks) for details on integration with Azure Monitor.

**Fluentd** is an open-source data collector that can be set up on Kubernetes nodes to tail container log files, filter and transform the log data, and deliver it to the Elasticsearch cluster, where it will be indexed and stored. See [Fluentd documentation](https://docs.fluentd.org/container-deployment/kubernetes) for details.

## 7 Version update

Upgrading to a new Sidecar container image is supported, provided that:

* The new container image has the same or subsequent minor version of the X-Road Security Server.
  As an exception, upgrading from 6.26.0 to 7.0.x is supported despite the major version change.
* A volume is used for `/etc/xroad`.
* An external database is used (or a volume is mapped to `/var/lib/postgresql/16/main`).
* The `xroad.properties` file with `serverconf.database.admin_user` etc. credentials is either mapped to `/etc/xroad.properties` or present in `/etc/xroad/xroad.properties`.
* The same variant (ee, fi, ...) is used for the new container.
* If remote database is used, then upgrade it up to PostgreSQL 16 version when upgrading to 7.5.x.

To update the version of the Security Server Sidecar, re-deploy the Pod with a newer version of the Sidecar container image. In case of the scenario [2.3 Multiple Pods using a Load Balancer](#23-multiple-pods-using-a-load-balancer), it is possible to do a rolling upgrade if there are no changes to the database schema. In the case of database schema changes, one needs to take the cluster off-line (scale the secondary replica set to zero), upgrade the primary, and then upgrade (and scale up) the secondaries.

### 7.1 Upgrading from 6.26.0 to 7.0.0

Upgrading from 6.26.0 to 7.0.0 is supported, if the above prerequisites are met. However, due to a problem in 6.26.0 installer scripts, 
it is necessary to verify that the `/etc/xroad.properties` file containing database admin credentials that are needed during schema migrations  
has been correctly populated (see [IG-SS, Annex D](../Manuals/ig-ss_x-road_v6_security_server_installation_guide.md#annex-d-create-database-structure-manually) 
for details describing expected file content and manual creation instructions).
Backups are not compatible between 6.26.0 and 7.0.0, so upgrading using a backup is not possible.

In addition, unless `/etc/xroad.properties` is mounted as secrets file, copy it into the `/etc/xroad` volume before upgrading to 7.0.0:
```
kubectl exec -n <namespace> <sidecar-pod-name> -- cp /etc/xroad.properties /etc/xroad/
```

### 7.2 Upgrading from version 7.4.2 to 7.5.x with local database

Upgrading from 7.4.2 to 7.5.x is supported, if the above prerequisites are met.
However, due to different versions of PostgreSQL (current 16, previously 12), it isn't straightforward to upgrade using the same database volume.

Safest way to upgrade is to create a new database volume and restore X-Road instance from a backup. More information about backup and restore flows can be [User Guide](../Manuals/ug-ss_x-road_6_security_server_user_guide.md#13-back-up-and-restore)

**Note:** Version 7.0.0 introduces changes to the database schemas, so a rolling upgrade in a load balancer scenario is not possible.

### 7.3 Migrating a 7.8.3 balancer cluster to a sidecar cluster

Migrating a running 7.8.3 balancer cluster — a Primary Pod, Secondary Pods and a Load Balancer Service, as in [2.3 Multiple Pods using a Load Balancer](#23-multiple-pods-using-a-load-balancer) — to the X-Road 8 cluster mode of [4.5.6 Multiple Pods using a Load Balancer deployment](#456-multiple-pods-using-a-load-balancer-deployment) follows the same migration mode as a single node, documented in [4.3 Upgrading from version 7.8.3 to 8.0.0](security_server_sidecar_user_guide.md#43-upgrading-from-version-783-to-800) of the Security Server Sidecar User Guide. Only the Primary Pod is migrated. The Secondary Pods are not migrated one by one: they start fresh in cluster mode once the Primary Pod is back, and get their configuration through the `db.properties` sync described in [Secondary Pods installation](#secondary-pods-installation). The Load Balancer Service keeps its 7.8.3 name and selector, so no step below recreates it or moves traffic to a different Service.

1. Drain the Load Balancer Service and scale the Secondary Pods to 0, so no node processes messages while the Primary Pod is migrated:

    ```bash
    kubectl scale -n <namespace name> --replicas=0 deployment/<secondary pod name>
    ```

2. Prepare the external OpenBao as in [2.10 Secret Store](security_server_sidecar_user_guide.md#210-secret-store) of the Security Server Sidecar User Guide: the mounts, the `xrd-internal` role, the policy and the token. The 7.8.3 cluster has no secret store of its own, so this step sets one up; it does not migrate existing OpenBao data.

3. Back up the external database, as in step 1 of [Running the migration with an external database](security_server_sidecar_user_guide.md#running-the-migration-with-an-external-database) of the Security Server Sidecar User Guide. The backup is the way back to the 7.8.3 cluster if the migration fails.

4. Migrate the Primary Pod with migration mode:

    1. Delete the 7.8.3 Primary Pod. Deleting a Pod does not delete its Persistent Volume Claim.
    2. Start from the manifest in [Primary Pod installation](#primary-pod-installation) with the 8.0.0 image. It already has `XROAD_NODE_TYPE=primary`, `XROAD_DB_HOST` and the `/etc/.ssh/` public key mount that the Secondary Pods need.
    3. Add `XROAD_MIGRATION_MODE=true` and the OpenBao connection variables from step 2.
    4. Add the variables and volume mounts of [Migrating with an external database](security_server_sidecar_user_guide.md#migrating-with-an-external-database) of the Security Server Sidecar User Guide. Mount the untouched 7.8.3 configuration Persistent Volume Claim read-only at `/mnt/migration-source/etc/xroad`, and a new Persistent Volume Claim at `/etc/xroad`.
    5. Remove the `startupProbe`, or increase its `failureThreshold`, for the migration run. The migration can take longer than the probe allows. If the kubelet restarts the container during the migration, the migration stops because `/etc/xroad` is not empty, and you must roll back. Put the probe back after the migration.
    6. Apply the manifest.

5. Verify the Primary Pod as in [Checking the migration result](security_server_sidecar_user_guide.md#checking-the-migration-result) of the Security Server Sidecar User Guide: follow its log until `MIGRATION RESULT: SUCCESS`, then check the health endpoint:

    ```bash
    curl -i <primary pod ip>:5588/q/health/ready
    ```

    and that the admin user interface shows the clients, certificates and global configuration of the 7.8.3 cluster.

6. Start fresh cluster-mode Secondary Pods, as in [Secondary Pods installation](#secondary-pods-installation): a Secondary Pod is not migrated and exits with an error if started with `XROAD_MIGRATION_MODE=true`, so apply the 8.0.0 Secondary Pod manifest on empty volumes and scale it up.

    ```bash
    kubectl scale -n <namespace name> --replicas=<number replicas> deployment/<secondary pod name>
    ```

**Rollback**: if the migration fails, or step 5's verification does not pass, delete the 8.0.0 Primary Pod, apply the 7.8.3 Primary Pod manifest again on its untouched Persistent Volume Claim, restore the external database from the backup of step 3 — see [Rolling back a migration with an external database](security_server_sidecar_user_guide.md#rolling-back-a-migration-with-an-external-database) of the Security Server Sidecar User Guide — and scale the 7.8.3 Secondary Pods back up. Remove the new Persistent Volume Claim created for step 4 before retrying the migration.

## 8 Message log archives

**Note:** Does not apply to secondary Pods.

As described in the [Security Server Sidecar User Guide](security_server_sidecar_user_guide.md#29-message-log-archives) it is recommended to use a persistent volume for the message log archives. Note that in the load balancer setup, only the primary node performs archiving.

## 9 Automatic scaling of the secondary pods

It is possible to automatically scale the Sidecar Secondary Pods using e.g. [Kubernetes Horizontal Pod Autoscaler](https://kubernetes.io/docs/tasks/run-application/horizontal-pod-autoscale/), which issues the same scale operation shown in [Secondary Pods installation](#secondary-pods-installation). A scaling policy should take into account that the Sidecar container is relatively heavyweight, and start-up and warm-up (achieving full performance) takes some time. Overall, scaling is a complex topic and out of the scope of this guide.

## 10 Load Balancer setup example

The [load_balancer_setup manifest template](files/load_balancer_setup.yaml) contains all the necessary Kubernetes objects to set up the cluster deployment scenario in [2.3 Multiple Pods using a Load Balancer](#23-multiple-pods-using-a-load-balancer): a Primary `Deployment` with its `PersistentVolumeClaim`, a scalable Secondary `Deployment`, the SSH key pair `Secret`, a headless Service for the Primary Pod, a TCP `LoadBalancer` Service in front of the Secondary Pods, and a `ClusterIP` Service on port 80 in front of the Primary Pod for the ACME HTTP-01 challenge. The namespace where the objects are deployed is named `sidecar`. PostgreSQL and the external secret store (OpenBao) are referenced by host and are not deployed by this manifest.

1. Download the file and search for the following variables and replace them with your desired values:

    * \<public key base64> Public key encoded in base64 (`base64 -w0 path/to/id_rsa.pub`).
    * \<private key base64> Private key encoded in base64 (`base64 -w0 path/to/id_rsa`).
    * \<token pin> (**Reference Data: 1.4**)
    * \<admin user> (**Reference Data: 1.5**)
    * \<admin password> (**Reference Data: 1.6**)
    * \<database host> (**Reference Data: 1.7**)
    * \<database port> (**Reference Data: 1.8**)
    * \<database password> (**Reference Data: 1.9**)
    * \<xroad log level> (**Reference Data: 1.10**)
    * \<xroad database name> (**Reference Data: 1.11**)
    * \<secret store host>, \<secret store port>, \<secret store scheme>, \<secret store token>: the external secret store's connection variables, see [2.10 Secret Store](security_server_sidecar_user_guide.md#210-secret-store) of the Security Server Sidecar User Guide.
    * \<version>: the same image tag for both the Primary and the Secondary containers.

    The manifest does not set `xroad.proxy-ui-api.acme-challenge-port-enabled`, so the port 80 Service answers no challenge until you set it, as described in [Primary Pod installation](#primary-pod-installation). The port 80 Service is a `ClusterIP`; exposing it to an external ACME certificate authority is the operator's task.

2. Once the values are replaced, apply the manifest file:
    ```bash
    kubectl apply -f load_balancer_setup.yaml
    ```

3. Verify that the PersistentVolumeClaim is deployed and bound:
    ```bash
    kubectl get pvc -n sidecar

    NAME                 STATUS   VOLUME                                     CAPACITY   ACCESS MODES   STORAGECLASS   AGE
    pvc-config-sidecar   Bound    pvc-2420bb12-08cf-4d1b-82fc-976a0e4dd838   2Gi        RWO            gp2            5m18s
    ```

4. Verify that the secrets are deployed:
    ```bash
    kubectl get secrets -n sidecar

    NAME                       TYPE                                  DATA   AGE
    secret-sidecar-variables   Opaque                                13     6m27s
    secret-ssh-keys            Opaque                                2      6m28s
    ```

5. Verify that the services are created:
    ```bash
    kubectl get services -n sidecar

    NAME                                       TYPE           CLUSTER-IP       EXTERNAL-IP                 PORT(S)                                                                                      AGE
    balancer-security-server-sidecar           LoadBalancer   10.100.217.185   abc.....elb.amazonaws.com   5500:31086/TCP,5577:30502/TCP,7183:31183/TCP,7184:31184/TCP,8183:30183/TCP,7185:30185/TCP    7m37s
    service-security-server-sidecar-acme       ClusterIP      10.100.217.186   <none>                      80/TCP                                                                                       7m37s
    service-security-server-sidecar-primary    ClusterIP      None             <none>                      <none>                                                                                       7m37s
    ```

6. Verify that the Primary and Secondary Pods are deployed. A Secondary Pod started before the Primary Pod is reachable exits with an error and restarts (`CrashLoopBackOff`) until the Primary answers; once the Primary is reachable and configured, a Secondary Pod reaches the "Running" state within a few restarts.
    ```bash
    kubectl get pods -n sidecar

    NAME                                                 READY   STATUS    RESTARTS   AGE
    security-server-sidecar-primary-6f8d9c7b56-wq2rt     1/1     Running   0          8m35s
    security-server-sidecar-secondary-7c844c6b5f-ntkx4   1/1     Running   0          8m34s
    security-server-sidecar-secondary-7c844c6b5f-p9qjv   1/1     Running   0          8m34s
    ```

7. Delete all the objects by running:
    ```bash
    kubectl delete -f load_balancer_setup.yaml
    ```
