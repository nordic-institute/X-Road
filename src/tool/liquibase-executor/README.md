# Liquibase executor

Runs the X-Road Liquibase changelogs from `src/main/resources/liquibase/`. One changelog per database:
`--changelog=<name>` runs `liquibase/<name>-changelog.xml`.

## EDC table changelogs

`ds-control-plane`, `ds-identity-hub` and `ds-issuer-service` create the tables of the EDC (Eclipse Dataspace
Components) SQL stores. Each has a `<name>/000-baseline.xml` with one changeset per EDC `*-schema.sql` file. The
`<comment>` of a changeset names the EDC version, store module and file.

- Liquibase is the only thing that creates or changes these tables. EDC ships its schema as
  `migrations/*/V*.sql` files and creates no tables at runtime. A missing table shows at the first query, not at
  boot.
- The baselines need an empty schema. A dev or test database that EDC filled earlier fails with
  `relation already exists`: recreate it.
- Schema: on a native install it has the name of the changelog by default. For the Issuer Service it is in the
  Central Server database (URL parameter `currentSchema=ds-issuer-service,public`). On Helm it is `public`. On
  Compose it is the runtime role name (for example `ds_control_plane`), except for the Issuer Service, which stays
  on `public`.

## Upgrading EDC

Do this at every change of `edc` in `src/gradle/libs.versions.toml`.

1. **Diff EDC's migration scripts** between the old and the new tag, in the Connector and IdentityHub sources:

   ```
   git diff <old-tag> <new-tag> -- 'migrations/*/V*.sql'
   ```

   - The scripts are per component (`controlplane`, `identityhub`, `issuerservice`). A release that changes a
     schema adds one `V<version>__<description>.sql` file.
   - One-time: RC9 to 1.0.0 has no such diff. Compare the RC9 per-store `*-schema.sql` files
     (`*/src/main/resources/*-schema.sql`) against `migrations/*/V1.0.0__init.sql`.
   - A store that is new on a runtime's classpath needs a changeset for its tables too. The stores are the
     `-store-sql` dependencies of `ds-control-plane-db`, `ds-identity-hub-db` and `ds-issuer-service-application`.
   - The diff does not show data moves: read the EDC release notes for them.
   - Copy the new `migrations/*/V*.sql` DDL again into the test copies. They do not follow EDC changes by
     themselves. The Control Plane and the Identity Hub have copies. The Issuer Service has none:
     - Control Plane: `src/service/ds-control-plane/ds-control-plane-db/src/testFixtures/resources/*-schema.sql`
     - Identity Hub: `src/service/ds-identity-hub/ds-identity-hub-db/src/testFixtures/resources/*-schema.sql`

2. **Write the changesets.** In each affected component, add `ds-<component>/NNN-<description>.xml` and `<include>`
   it in `ds-<component>-changelog.xml` after the previous file.
   - Copy the header and the `changeSet` attributes of `000-baseline.xml` (`author`, `objectQuotingStrategy`).
     Set `logicalFilePath` to the new file's own path.
   - Use typed changes (`createTable`, `addColumn`, `createIndex`, ...), and raw `<sql>` only where no typed
     change fits.
   - An X-Road-owned table that several components use (today `xroad_issuer_data`) goes in a shared folder, like
     `configuration-properties/`: `issuer-data/NNN-<description>.xml` with its own `logicalFilePath`, included
     from each component's changelog.
   - Never edit an applied changeset, including the baseline: Liquibase stores its checksum, so `update` then
     fails on existing databases.
   - Never name a schema: it differs per deployment.
   - A store used by several components (jti validation, participant context, key pairs, ...) changes in the
     directory of each component.
   - An object that EDC does not ship (today one index, `ds-control-plane/001-xroad-additions.xml`) goes in its
     own `NNN-xroad-additions.xml` file. If EDC starts to ship the same object, drop the X-Road one in a new
     changeset.

3. **Compare with EDC.** No test does this yet. On an empty PostgreSQL, build one database with `update` and one
   from EDC's `migrations/*/V*.sql` files at the new tag, then diff their `pg_dump -s` output. Only these may
   differ: objects from `NNN-xroad-additions.xml` files, the shared `xroad_issuer_data` table, and EDC tables of
   stores the runtime does not include (the Control Plane script creates every Control Plane store). Ignore
   `databasechangelog*`, `\restrict` and `\unrestrict` lines, and trailing spaces in `COMMENT ON`. For the Issuer Service, also run it in the schema `ds-issuer-service`: no
   table may land in `public`.

4. **Fix `XRoadContractNegotiationStoreCanaryTest`.** It fails on every EDC change. Follow its Javadoc.

Existing installations get the new changesets at the next `update` run: package configure on native installs, the
init services in Compose, the init Jobs in Helm.
