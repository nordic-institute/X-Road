--
--  Copyright (c) 2026 Contributors to the Eclipse Foundation
--
--  This program and the accompanying materials are made available under the
--  terms of the Apache License, Version 2.0 which is available at
--  https://www.apache.org/licenses/LICENSE-2.0
--
--  SPDX-License-Identifier: Apache-2.0
--

-- Transfer process table of the EDC control plane, for the Postgres-backed tests of the SQL stores.

CREATE TABLE IF NOT EXISTS edc_transfer_process
(
    transferprocess_id         VARCHAR           PRIMARY KEY,
    type                       VARCHAR           NOT NULL,
    state                      INTEGER           NOT NULL,
    state_count                INTEGER DEFAULT 0 NOT NULL,
    state_time_stamp           BIGINT,
    created_at                 BIGINT            NOT NULL,
    updated_at                 BIGINT            NOT NULL,
    trace_context              JSON,
    error_detail               VARCHAR,
    private_properties         JSON,
    callback_addresses         JSON,
    pending                    BOOLEAN  DEFAULT FALSE,
    transfer_type              VARCHAR,
    protocol_messages          JSON,
    data_plane_id              VARCHAR,
    correlation_id             VARCHAR,
    counter_party_address      VARCHAR,
    protocol                   VARCHAR,
    asset_id                   VARCHAR,
    contract_id                VARCHAR,
    participant_context_id     VARCHAR NOT NULL,
    dataplane_metadata         JSON,
    data_address_alias         TEXT,
    claims                     JSON,
    data_address_owner         BOOLEAN DEFAULT FALSE,
    leased_by                  VARCHAR,
    leased_at                  BIGINT,
    lease_duration             INTEGER,
    version                    BIGINT  DEFAULT 0 NOT NULL
);

COMMENT ON COLUMN edc_transfer_process.trace_context IS 'Java Map serialized as JSON';
COMMENT ON COLUMN edc_transfer_process.dataplane_metadata IS 'Dataplane Metadata serialized as JSON';
COMMENT ON COLUMN edc_transfer_process.leased_at IS 'posix timestamp of lease';
COMMENT ON COLUMN edc_transfer_process.lease_duration IS 'duration of lease in milliseconds';
COMMENT ON COLUMN edc_transfer_process.version IS 'version of the entity, incremented on every save, used for optimistic locking';

CREATE INDEX IF NOT EXISTS transfer_process_state ON edc_transfer_process (state,state_time_stamp);

CREATE INDEX IF NOT EXISTS transfer_process_participant_context_id_created_at_index
    ON edc_transfer_process (participant_context_id, created_at);

CREATE INDEX IF NOT EXISTS transfer_process_correlation_id_index
    ON edc_transfer_process (correlation_id, participant_context_id);
