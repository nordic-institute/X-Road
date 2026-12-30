# X-Road: Message Log Data Model

Version: 1.15
Doc. ID: DM-ML

| Date       | Version | Description                                                  | Author             |
|------------|---------|--------------------------------------------------------------|--------------------|
| 21.08.2015 | 0.1     | Initial version                                              | Mait Märdin        |
| 25.08.2015 | 0.2     | Resolved a few TODOs                                         | Siim Annuk         |
| 10.09.2015 | 0.3     | Added corrections and comments                               | Margus Freudenthal |
| 14.09.2015 | 0.4     | Added more informative text                                  | Siim Annuk         |
| 16.09.2015 | 0.5     | Cleaned up a bit and added some documentation                | Margus Freudenthal |
| 16.09.2015 | 0.6     | PostgreSQL version 9.4 is used now                           | Martin Lind        |
| 16.09.2015 | 0.7     | We still use Postgre SQL 9.3                                 | Martin Lind        |
| 20.09.2015 | 1.0     | Editorial changes made                                       | Imbi Nõgisto       |
| 19.10.2015 | 1.1     | Indexes added                                                | Martin Lind        |
| 16.12.2016 | 1.2     | Described index added to message log                         | Martin Lind        |
| 16.02.2017 | 1.3     | Converted to markdown                                        | Ilkka Seppälä      |
| 16.02.2017 | 1.4     | Added index to logrecord, fixed earlier logrecord index name | Olli Lindgren      |
| 02.03.2018 | 1.5     | Added uniform terms and conditions reference                 | Tatu Repo          |
| 31.01.2019 | 1.6     | REST support                                                 | Jarkko Hyöty       |
| 11.02.2019 | 1.7     | Added xRequestId                                             | Caro Hautamäki     |
| 11.09.2019 | 1.8     | Remove Ubuntu 14.04 support                                  | Jarkko Hyöty       |
| 06.09.2021 | 1.9     | Update data model due to encryption features                 | Ilkka Seppälä      |
| 26.09.2022 | 1.10    | Remove Ubuntu 18.04 support                                  | Andres Rosenthal   |
| 09.01.2025 | 1.11    | Heading level changes for the documentation platform         | Raido Kaju         |
| 21.03.2025 | 1.12    | Syntax and styling                               					  | Pauline Dimmek		 |
| 01.04.2026 | 1.13    | Update minimum PostgreSQL version to 15                      | Egidijus M         |
| 14.12.2026 | 1.14    | Updated terminology: Connector, Registry, Registry Proxy, Participant and Dataspace | Egidijus Milierius |
| 30.12.2026 | 1.15    | Added the MESSAGE_ATTACHMENT entity, which stores SOAP attachments and REST message bodies, and removed the attachment column from LOGRECORD | Petteri Kivimäki   |

## Table of Contents
<!-- vim-markdown-toc GFM -->

- [X-Road: Message Log Data Model](#x-road-message-log-data-model)
- [1. General](#1-general)
  - [1.1 Preamble](#11-preamble)
  - [1.2 Terms and abbreviations](#12-terms-and-abbreviations)
    - [1.3 References](#13-references)
  - [1.4 Database Version](#14-database-version)
  - [1.5 Creating, Backing Up and Restoring the Database](#15-creating-backing-up-and-restoring-the-database)
  - [1.6 Message Logging and Timestamping](#16-message-logging-and-timestamping)
  - [1.7 Entity-Relationship Diagram](#17-entity-relationship-diagram)
- [2. Description of Entities](#2-description-of-entities)
  - [2.1 LOGRECORD](#21-logrecord)
    - [2.1.1 Indexes](#211-indexes)
    - [2.1.2 Attributes](#212-attributes)
  - [2.2 LAST_ARCHIVE_DIGEST](#22-last_archive_digest)
    - [2.2.1 Indexes](#221-indexes)
    - [2.2.2 Attributes](#222-attributes)
  - [2.3 DATABASECHANGELOG](#23-databasechangelog)
    - [2.3.1 Attributes](#231-attributes)
  - [2.4 DATABASECHANGELOGLOCK](#24-databasechangeloglock)
    - [2.4.1 Attributes](#241-attributes)
  - [2.5 MESSAGE_ATTACHMENT](#25-message_attachment)
    - [2.5.1 Indexes](#251-indexes)
    - [2.5.2 Attributes](#252-attributes)

<!-- vim-markdown-toc -->

## 1. General

### 1.1 Preamble

This document describes database model of X-Road message log.

### 1.2 Terms and abbreviations

See X-Road terms and abbreviations documentation \[[TA-TERMS](#Ref_TERMS)\].

### 1.3 References

1. <a id="Ref_TERMS" class="anchor"></a>\[TA-TERMS\] X-Road Terms and Abbreviations. Document ID: [TA-TERMS](../terms_x-road_docs.md).

### 1.4 Database Version

This database assumes PostgreSQL version 15 or later.

### 1.5 Creating, Backing Up and Restoring the Database

This database is integrated into X-Road message log component.

The database, the database user and the data model is created by the component's installer. The database updates are packaged as component updates and are applied when the component is upgraded. From the technical point of view, the database structure is created and updated using Liquibase tool (see http://www.liquibase.org/). The migration scripts can be found both in component source and in file system of the installed component.

The database is used for logging purposes only and does not contain any configuration. Backing-up and restoring the database is not necessary for the functioning of the component.

### 1.6 Message Logging and Timestamping

The input to the message log component consists of a message and its corresponding signature (along with hash chain and hash chain result if the signature is a batch signature). Depending on the security policy, timestamping can be asynchronous (one or more signatures are batch timestamped) or synchronous (to guarantee the timestamp).

The process of logging and asynchronous timestamping consists of the following steps:

1. System verifies that the message and signature can be logged – if the time of last successful timestamping is older than specified by the security policy then no more messages are accepted by the system and the situation should be considered as system failure.
2. System saves the message and signature in the message log. The message body is stored in encrypted format if the parameter `messagelog-encryption-enabled` is enabled.
3. System periodically timestamps messages that have no timestamp. Batch timestamp is created if more than one message is timestamped simultaneously. Regular timestamp is created for single messages.

When timestamping synchronously, the logging call will block until the timestamp is received. The process of synchronous timestamping consists of the following steps:

1. The system saves the message and signature in the message log.
2. System timestamps the message synchronously.

### 1.7 Entity-Relationship Diagram

![Entity-Relationship Diagram](img/messagelog-er.svg)

## 2. Description of Entities

### 2.1 LOGRECORD

Log record can either be a message record or a timestamp record. A message record is created when the system processes an X-Road message. A timestamp record is created when the system timestamps the message records created since the last timestamping. A message record is modified by adding a reference to a timestamp record after it has been timestamped. All the records are modified by changing the archived flag after they have been archived. All the records are eventually deleted after they have been timestamped and archived.

#### 2.1.1 Indexes

| Name                           | Columns                                    | Partial index details  |
| ------------------------------ |:------------------------------------------:| ----------------------:|
| logrecordpk                    | id                                         | N/A                    |
| LOGRECORD_TIMESTAMPRECORD_fkey | timestamprecord                            | N/A                    |
| ix_logrecord_grouping          | memberclass, membercode, subsystemcode, id | WHERE discriminator::text = 'm'::text AND archived = false AND timestamprecord IS NOT NULL |
| ix_not_archived_logrecord      | id                                         | WHERE discriminator::text = 't'::text AND archived = false |
| ix_not_timestamped_logrecord   | id, discriminator, signaturehash           | WHERE discriminator::text = 'm'::text AND signaturehash IS NOT NULL |
| LOGRECORD_TIMESTAMPRECORD_fkey | timestamprecord                            | N/A                    |
| LOGRECORD_TIMESTAMPRECORD_fkey | timestamprecord                            | N/A                    |
| LOGRECORD_TIMESTAMPRECORD_fkey | timestamprecord                            | N/A                    |
| IX_NOT_ARCHIVED_LOGRECORD      | id                                         | where discriminator = 't' and archived = false |
| IX_NOT_TIMESTAMPED_LOGRECORD   | id, discriminator, signaturehash           | where discriminator = 'm' and signaturehash is not null |

#### 2.1.2 Attributes

| Name                 | Type                   | Modifiers  | Description |
| -------------------- |:----------------------:| ----------:| -----------:|
| id [PK]              | bigint                 | NOT NULL   | Primary key |
| discriminator        | character varying(255) | NOT NULL   | Technical attribute, specifying the Java class to which the log record is mapped. The possible values are “m” (MessageRecord) and “t” (TimestampRecord). The corresponding Java classes are located in the ee.ria.xroad.common.messagelog package. |
| time                 | bigint                 |            | The creation time of the log record (number of milliseconds since January 1, 1970, 00:00:00 GMT). |
| archived             | boolean                |            | A flag indicating whether this log record has been archived. |
| queryid              | character varying(255) |            | The id field of the SOAP message header. Only present for message records. |
| message              | text                   |            | The SOAP message body or REST request data. Only present for message records. Created only when encryption is switched off. |
| signature            | text                   |            | The signature of the message. Only present for message records. |
| hashchain            | text                   |            | If the signature is a batch signature, the base-64 encoded hash chain. Only present for message records. |
| hashchainresult      | text                   |            | If the signature is a batch signature, the base-64 encoded hash chain result. Only present for message records. |
| signaturehash        | text                   |            | Hash of the signature of the message. Only present for message records. |
| timestamprecord [FK] | bigint                 |            | Identifies the timestamp record that timestamps this message record. References id attribute of LOGRECORD entity. Only present for message records. |
| timestamphashchain   | text                   |            | If the message record is time-stamped, the base-64 encoded hash chain of the timestamp. Only present for message records. |
| response             | boolean                |            | A flag indicating whether the message in this log record is a response message (as opposed to a request message). Only present for message | timestamp            | text                   |            | Base64-encoded contents of the time stamp.  Only present for timestamp records |
| memberclass          | character varying(255) |            | Participant Class of the client who sent this message. Only present for message records. |
| membercode           | character varying(255) |            | Participant Code of the client who sent this message. Only present for message records. |
| subsystemcode        | character varying(255) |            | Subsystem code of the client who sent this message. Only present for message records. |
| xrequestid           | character varying(255) |            | An optional id which is shared between a request and a response. |
| keyid                | character varying(255) |            | ID of the key used to encrypt/decrypt the message. |
| ciphermessage        | bytea                  |            | The SOAP message body or REST request data in encrypted form. Only present for message records. Created only when encryption is switched on. |

### 2.2 LAST_ARCHIVE_DIGEST

Records the last digest of the archive file. When archiving signatures, the message log links them together using cryptographic hash functions. When creating an archive, the last link is saved in the last_archive_digest table. This makes it possible to continue the hash chain for the next archive file.

The record is created when the first archive file is created. The record is modified every time when an archive file s created. The record is never deleted.

#### 2.2.1 Indexes

| Name                              | Columns                                    | Partial index details  |
| --------------------------------- |:------------------------------------------:| ----------------------:|
| last_archive_digestpk             | id                                         | N/A                    |
| last_archive_digest_groupname_key | groupname                                  | N/A                    |

#### 2.2.2 Attributes

| Name        | Type                   | Modifiers  | Description |
| ----------- |:----------------------:| ----------:| -----------:|
| id [PK]     | bigint                 | NOT NULL   | Primary key |
| digest      | text                   |            | Digest of the last archive file. |
| filename    | character varying(255) |            | The filename of the last archive. |
| groupname   | character varying(255) |            | The name of the archive group. |

### 2.3 DATABASECHANGELOG

Liquibase migration of the database. A record is created when the administrator updates the software package containing this database and the database structure needs to be modified. The record is never modified or deleted. This table has a technical nature and is not managed by X-Road application software.

#### 2.3.1 Attributes

| Name          | Type                     | Modifiers  | Description |
| ------------- |:------------------------:| ----------:| -----------:|
| id            | character varying(255)   | NOT NULL   | The identifier of the migration. |
| author        | character varying(255)   | NOT NULL   | The author of the migration. |
| filename      | character varying(255)   | NOT NULL   | The filename containing the migration script. |
| dateexecuted  | timestamp with time zone | NOT NULL   | The time when the migration was executed. Used with orderexecuted to determine rollback order. |
| orderexecuted | integer                  | NOT NULL   | The order number in which the migration was executed. Used in addition to dateexecuted to ensure order is correct even when the databases datetime supports poor resolution. |
| exectype      | character varying(10)    | NOT NULL   | The type of the execution that was performed. Possible values are EXECUTED, FAILED, SKIPPED, RERAN, and MARK_RAN. |
| md5sum        | character varying(35)    |            | The MD5 hash of the migration script when it was executed. Used on each run to ensure there have been no unexpected changes to the migration script. |
| description   | character varying(255)   |            | Short auto-generated human readable description of the migration. |
| comments      | character varying(255)   |            | The comments of the migration. |
| tag           | character varying(255)   |            | The tag of the migration. |
| liquibase     | character varying(20)    |            | The version of the Liquibase that performed the migration. |
| contexts      | character varying(255)   |            | Context(s) used to execute the changeset. |
| labels        | character varying(255)   |            | Label(s) used to execute the changeset. |
| deployment_id | character varying(10)    |            | Changesets deployed together will have the same unique identifier. |

### 2.4 DATABASECHANGELOGLOCK

Lock used by Liquibase to allow only one migration of the database to run at a time. This table has a technical nature and is not managed by X-Road application software.

#### 2.4.1 Attributes

| Name        | Type                     | Modifiers  | Description |
| ----------- |:------------------------:| ----------:| -----------:|
| id [PK]     | integer                  | NOT NULL   | Primary key. Id of the lock. Currently there is only one lock. |
| locked      | boolean                  | NOT NULL   | Set to "1" if the Liquibase is running against this database. Otherwise set to "0". |
| lockgranted | timestamp with time zone |            | Date and time when the lock was granted. |
| lockedby    | character varying(255)   |            | Human-readable description of who the lock was granted to. |

### 2.5 MESSAGE_ATTACHMENT

Stores the attachments of a SOAP message, or the body of a REST message, that belong to a message record in the LOGRECORD table. A SOAP message has one record for each attachment. A REST message with a body has one record.

The records are created together with the message record when message body logging is enabled for the message and the maximum loggable message body size is greater than zero. In addition, SOAP attachments are stored only if the message has a non-batch signature. If the signature is a batch signature, the attachments are not stored, and the hash chain of the message record contains their digests. REST message bodies are stored regardless of the signature type.

The records are never modified. They are deleted, together with the large objects they refer to, when the message record is deleted.

#### 2.5.1 Indexes

| Name                                              | Columns                     | Partial index details  |
| ------------------------------------------------- |:---------------------------:| ----------------------:|
| message_attachment_pkey                           | id                          | N/A                    |
| message_attachment_logrecord_id_attachment_no_key | logrecord_id, attachment_no | N/A                    |

#### 2.5.2 Attributes

| Name              | Type    | Modifiers  | Description |
| ----------------- |:-------:| ----------:| -----------:|
| id [PK]           | bigint  | NOT NULL   | Primary key |
| logrecord_id [FK] | bigint  | NOT NULL   | Identifies the message record that the attachment belongs to. References id attribute of LOGRECORD entity. |
| attachment_no     | integer | NOT NULL   | The order number of the attachment in the message, starting from 1. Always 1 for a REST message body. |
| attachment        | oid     | NOT NULL   | The SOAP attachment or REST message body (a large binary object). The content is encrypted when message log database encryption is switched on. |
