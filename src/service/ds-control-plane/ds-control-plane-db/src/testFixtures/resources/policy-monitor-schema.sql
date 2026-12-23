--
--  Copyright (c) 2026 Contributors to the Eclipse Foundation
--
--  This program and the accompanying materials are made available under the
--  terms of the Apache License, Version 2.0 which is available at
--  https://www.apache.org/licenses/LICENSE-2.0
--
--  SPDX-License-Identifier: Apache-2.0
--

-- Policy monitor table of the EDC control plane, for the Postgres-backed tests of the SQL stores.

CREATE TABLE IF NOT EXISTS edc_policy_monitor
(
    entry_id             VARCHAR NOT NULL PRIMARY KEY,
    state                INTEGER NOT NULL            ,
    created_at           BIGINT  NOT NULL            ,
    updated_at           BIGINT  NOT NULL            ,
    state_count          INTEGER DEFAULT 0 NOT NULL,
    state_time_stamp     BIGINT,
    trace_context        JSON,
    error_detail         VARCHAR,
    properties           JSON,
    contract_id          VARCHAR,
    leased_by            VARCHAR,
    leased_at            BIGINT,
    lease_duration       INTEGER
);

COMMENT ON COLUMN edc_policy_monitor.leased_at IS 'posix timestamp of lease';
COMMENT ON COLUMN edc_policy_monitor.lease_duration IS 'duration of lease in milliseconds';

CREATE INDEX IF NOT EXISTS policy_monitor_state ON edc_policy_monitor (state,state_time_stamp);
