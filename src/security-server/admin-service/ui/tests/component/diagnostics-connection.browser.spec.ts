/*
 * The MIT License
 *
 * Copyright (c) 2019- Nordic Institute for Interoperability Solutions (NIIS)
 * Copyright (c) 2018 Estonian Information System Authority (RIA),
 * Nordic Institute for Interoperability Solutions (NIIS), Population Register Centre (VRK)
 * Copyright (c) 2015-2017 Estonian Information System Authority (RIA), Population Register Centre (VRK)
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */

import { describe, it, expect } from 'vitest';
import { page } from 'vitest/browser';
import { renderRoute } from '../setup/render-route';
import { specHttp, validateBody } from '../setup/spec-http';
import { Permissions, RouteName } from '@/global';
import type { Client, XRoadInstance, SecurityServer, GlobalConfConnectionStatus, ConnectionStatus } from '@/openapi-types';

// ── AJV schemas ───────────────────────────────────────────────────────────────

const xRoadInstanceSchema = {
  type: 'object',
  required: ['identifier', 'local'],
  properties: {
    identifier: { type: 'string' },
    local: { type: 'boolean' },
  },
};

const clientSchema = {
  type: 'object',
  required: ['member_class', 'member_code'],
  properties: {
    id: { type: 'string' },
    instance_id: { type: 'string' },
    member_name: { type: 'string' },
    member_class: { type: 'string' },
    member_code: { type: 'string' },
    subsystem_code: { type: 'string' },
    owner: { type: 'boolean' },
    has_valid_local_sign_cert: { type: 'boolean' },
    connection_type: { type: 'string', enum: ['HTTP', 'HTTPS', 'HTTPS_NO_AUTH'] },
    status: {
      type: 'string',
      enum: ['REGISTERED', 'SAVED', 'GLOBAL_ERROR', 'REGISTRATION_IN_PROGRESS', 'DELETION_IN_PROGRESS'],
    },
  },
};

const securityServerSchema = {
  type: 'object',
  required: ['id'],
  properties: {
    id: { type: 'string' },
    instance_id: { type: 'string' },
    member_class: { type: 'string' },
    member_code: { type: 'string' },
    server_code: { type: 'string' },
    server_address: { type: 'string' },
  },
};

const connectionStatusSchema = {
  type: 'object',
  required: ['status_class', 'error'],
  properties: {
    status_class: { type: 'string', enum: ['OK', 'WAITING', 'FAIL'] },
    error: {
      type: 'object',
      required: ['code'],
      properties: {
        code: { type: 'string' },
        metadata: { type: 'array', items: { type: 'string' } },
      },
    },
  },
};

const globalConfConnectionStatusSchema = {
  type: 'object',
  required: ['download_url', 'connection_status'],
  properties: {
    download_url: { type: 'string' },
    connection_status: connectionStatusSchema,
  },
};

// ── Fixtures ──────────────────────────────────────────────────────────────────

const xRoadInstancesFixture: XRoadInstance[] = [
  { identifier: 'DEV', local: true },
];

const localClientsFixture: Client[] = [
  {
    id: 'DEV:COM:1234',
    instance_id: 'DEV',
    member_name: 'Test member',
    member_class: 'COM',
    member_code: '1234',
    owner: true,
    has_valid_local_sign_cert: true,
    connection_type: 'HTTPS',
    status: 'REGISTERED',
  },
  {
    id: 'DEV:COM:1234:TestSubs',
    instance_id: 'DEV',
    member_name: 'Test member',
    member_class: 'COM',
    member_code: '1234',
    subsystem_code: 'TestSubs',
    owner: false,
    has_valid_local_sign_cert: true,
    connection_type: 'HTTPS',
    status: 'REGISTERED',
  },
];

const subsystemsFixture: Client[] = [
  {
    id: 'DEV:COM:1234:MANAGEMENT',
    instance_id: 'DEV',
    member_name: 'Test member',
    member_class: 'COM',
    member_code: '1234',
    subsystem_code: 'MANAGEMENT',
    owner: false,
    has_valid_local_sign_cert: false,
    connection_type: 'HTTPS',
    status: 'REGISTERED',
  },
];

const securityServersFixture: SecurityServer[] = [
  {
    id: 'DEV:COM:1234:SS0',
    instance_id: 'DEV',
    member_class: 'COM',
    member_code: '1234',
    server_code: 'SS0',
  },
];

const failedConnectionStatusFixture: ConnectionStatus = {
  status_class: 'FAIL',
  error: { code: 'server.connection.failed' },
};

const globalConfStatusesFixture: GlobalConfConnectionStatus[] = [
  {
    download_url: 'http://cs:80/internalconf',
    connection_status: failedConnectionStatusFixture,
  },
  {
    download_url: 'https://cs:443/internalconf',
    connection_status: failedConnectionStatusFixture,
  },
];

// ── AJV validation ────────────────────────────────────────────────────────────

validateBody({ type: 'array', items: xRoadInstanceSchema }, xRoadInstancesFixture);
validateBody({ type: 'array', items: clientSchema }, localClientsFixture);
validateBody({ type: 'array', items: clientSchema }, subsystemsFixture);
validateBody({ type: 'array', items: securityServerSchema }, securityServersFixture);
validateBody(connectionStatusSchema, failedConnectionStatusFixture);
validateBody({ type: 'array', items: globalConfConnectionStatusSchema }, globalConfStatusesFixture);

// ── Permissions ───────────────────────────────────────────────────────────────

const diagnosticsPermissions = [Permissions.DIAGNOSTICS];
const connectionTestPermissions = [Permissions.DIAGNOSTICS, Permissions.DIAGNOSTICS_CONNECTION_TEST];

// ── Base handlers for ConnectionContainer mount ───────────────────────────────

function baseHandlers() {
  return [
    specHttp.get('/xroad-instances', ({ response }) => response(200).json(xRoadInstancesFixture)),
    specHttp.get('/clients', ({ request, response }) => {
      const url = new URL(request.url);
      if (url.searchParams.get('show_members') === 'false') {
        return response(200).json(subsystemsFixture);
      }
      return response(200).json(localClientsFixture);
    }),
    specHttp.get('/diagnostics/auth-cert-req-status', ({ response }) =>
      response(200).json(failedConnectionStatusFixture),
    ),
    specHttp.get('/diagnostics/global-conf-status', ({ response }) =>
      response(200).json(globalConfStatusesFixture),
    ),
  ];
}

// ─────────────────────────────────────────────────────────────────────────────

describe('Diagnostics connection — Central Server Test buttons always enabled (Browser Mode)', () => {
  it('global conf test button and auth cert test button are enabled on page load', async () => {
    await renderRoute('/diagnostics/connection', {
      permissions: diagnosticsPermissions,
      msw: baseHandlers(),
    });

    await expect.element(page.getByTestId('central-server-global-conf-test-button')).toBeVisible();
    await expect
      .element(page.getByTestId('central-server-global-conf-test-button'))
      .not.toBeDisabled();

    await expect.element(page.getByTestId('central-server-auth-cert-test-button')).toBeVisible();
    await expect
      .element(page.getByTestId('central-server-auth-cert-test-button'))
      .not.toBeDisabled();
  });
});

describe('Diagnostics connection — Other-SS Test button gating (Browser Mode)', () => {
  it('Other-SS Test button is disabled until client, protocol and server are selected', async () => {
    await renderRoute('/diagnostics/connection', {
      permissions: connectionTestPermissions,
      msw: [
        ...baseHandlers(),
        specHttp.get('/clients/{id}/security-servers', ({ response }) =>
          response(200).json(securityServersFixture),
        ),
      ],
    });

    await expect.element(page.getByTestId('other-security-server-test-button')).toBeVisible();
    await expect.element(page.getByTestId('other-security-server-test-button')).toBeDisabled();

    await page.getByTestId('other-security-server-client-id').click();
    await expect.element(page.getByRole('option', { name: 'DEV:COM:1234:TestSubs' })).toBeVisible();
    await page.getByRole('option', { name: 'DEV:COM:1234:TestSubs' }).click();
    await expect.element(page.getByTestId('other-security-server-test-button')).toBeDisabled();

    await page.getByTestId('other-security-server-rest-radio-button').getByRole('radio').click();
    await expect.element(page.getByTestId('other-security-server-test-button')).toBeDisabled();

    await page.getByTestId('other-security-server-target-client-id').click();
    await expect.element(page.getByRole('option', { name: 'DEV:COM:1234:MANAGEMENT' })).toBeVisible();
    await page.getByRole('option', { name: 'DEV:COM:1234:MANAGEMENT' }).click();

    await expect.element(page.getByTestId('other-security-server-test-button')).not.toBeDisabled();
  });
});

describe('Diagnostics connection — target instance prefilling (Browser Mode)', () => {
  it('target instance v-select is prefilled with the local instance identifier', async () => {
    await renderRoute('/diagnostics/connection', {
      permissions: connectionTestPermissions,
      msw: baseHandlers(),
    });

    const instanceSelect = page.getByTestId('other-security-server-target-instance');
    await expect.element(instanceSelect).toBeVisible();

    await expect.element(instanceSelect.getByText('DEV')).toBeVisible();
  });
});

describe('Diagnostics connection — target server auto-prefill on single result (Browser Mode)', () => {
  it('security server field is auto-filled when fetchSecurityServers returns exactly one result', async () => {
    await renderRoute('/diagnostics/connection', {
      permissions: connectionTestPermissions,
      msw: [
        ...baseHandlers(),
        specHttp.get('/clients/{id}/security-servers', ({ response }) =>
          response(200).json(securityServersFixture),
        ),
      ],
    });

    await expect.element(page.getByTestId('other-security-server-target-client-id')).toBeVisible();

    await page.getByTestId('other-security-server-target-client-id').click();
    await expect.element(page.getByRole('option', { name: 'DEV:COM:1234:MANAGEMENT' })).toBeVisible();
    await page.getByRole('option', { name: 'DEV:COM:1234:MANAGEMENT' }).click();

    const serverCombo = page.getByTestId('other-security-server-id');
    await expect.element(serverCombo.getByText('SS0')).toBeVisible();
  });
});

const serviceResponseErrorStatusFixture: ConnectionStatus = {
  status_class: 'FAIL',
  error: { code: 'service_response_error', metadata: ['404'] },
};

validateBody(connectionStatusSchema, serviceResponseErrorStatusFixture);

describe('Diagnostics connection — connection test permission (Browser Mode)', () => {
  function handlersWithOtherServerStatus(onTest: () => void, status: ConnectionStatus = failedConnectionStatusFixture) {
    const managementProviders = subsystemsFixture.map((c) => ({ ...c, is_management_services_provider: true }));
    return [
      specHttp.get('/clients', ({ request, response }) => {
        const url = new URL(request.url);
        if (url.searchParams.get('show_members') === 'false') {
          return response(200).json(managementProviders);
        }
        return response(200).json(localClientsFixture);
      }),
      ...baseHandlers(),
      specHttp.get('/clients/{id}/security-servers', ({ response }) =>
        response(200).json(securityServersFixture),
      ),
      specHttp.get('/diagnostics/other-security-server-status', ({ response }) => {
        onTest();
        return response(200).json(status);
      }),
    ];
  }

  async function fillOtherSecurityServerForm() {
    await page.getByTestId('other-security-server-client-id').click();
    await page.getByRole('option', { name: 'DEV:COM:1234:TestSubs' }).click();
    await page.getByTestId('other-security-server-rest-radio-button').getByRole('radio').click();
    await page.getByTestId('other-security-server-target-client-id').click();
    await page.getByRole('option', { name: 'DEV:COM:1234:MANAGEMENT' }).click();
    // SS0 is shown once per card when both cards have a selected Security Server
    await expect.poll(() => page.getByText('SS0').elements().length).toBe(2);
  }

  async function waitUntilLoaded(fetched: () => boolean) {
    await expect.poll(fetched).toBe(true);
    await expect.poll(() => document.querySelector('.v-skeleton-loader')).toBeNull();
  }

  // Replays the requests a mounted management card makes before its status request, several times over,
  // so a card that mounted when the page finished loading has sent that status request by the time this returns.
  async function waitForCardMountChain() {
    for (let round = 0; round < 5; round++) {
      const providers: Client[] = await (await fetch('/api/v1/clients?show_members=false')).json();
      await fetch(`/api/v1/clients/${encodeURIComponent(providers[0].id!)}/security-servers`);
    }
  }

  it('without the connection test permission neither test card is rendered, no test request is sent and the Central Server cards stay visible', async () => {
    let testCalls = 0;
    let clientsFetched = false;
    const handlers = handlersWithOtherServerStatus(() => testCalls++);
    await renderRoute('/diagnostics/connection', {
      permissions: diagnosticsPermissions,
      msw: [
        specHttp.get('/clients', () => {
          clientsFetched = true;
        }),
        ...handlers,
      ],
    });

    await waitUntilLoaded(() => clientsFetched);
    await waitForCardMountChain();

    await expect.element(page.getByTestId('diagnostics-connection-testing-tab-button')).toBeVisible();
    await expect.element(page.getByTestId('central-server-global-conf-test-button')).not.toBeDisabled();
    await expect.element(page.getByTestId('central-server-auth-cert-test-button')).not.toBeDisabled();
    expect(page.getByTestId('other-security-server-test-button').elements()).toHaveLength(0);
    expect(page.getByTestId('management-server-test-button').elements()).toHaveLength(0);
    expect(testCalls).toBe(0);
  });

  it('with the connection test permission both test cards render with enabled test controls', async () => {
    let testCalls = 0;
    await renderRoute('/diagnostics/connection', {
      permissions: connectionTestPermissions,
      msw: handlersWithOtherServerStatus(() => testCalls++),
    });

    await expect.element(page.getByTestId('other-security-server-test-button')).toBeDisabled();

    await fillOtherSecurityServerForm();
    await expect.element(page.getByTestId('management-server-test-button')).not.toBeDisabled();
    await expect.element(page.getByTestId('other-security-server-test-button')).not.toBeDisabled();
    await expect.poll(() => testCalls).toBeGreaterThan(0);
  });

  it('shows the English text for a service_response_error result with its HTTP status', async () => {
    await renderRoute('/diagnostics/connection', {
      permissions: connectionTestPermissions,
      msw: handlersWithOtherServerStatus(() => {}, serviceResponseErrorStatusFixture),
    });

    await fillOtherSecurityServerForm();
    await page.getByTestId('other-security-server-test-button').click();

    await expect
      .element(page.getByTestId('other-security-server-status-message'))
      .toHaveTextContent('Service returned an error response, HTTP status - 404');
    await expect
      .element(page.getByTestId('management-server-status-message'))
      .toHaveTextContent('Service returned an error response, HTTP status - 404');
  });
});

describe('Diagnostics connection — secondary node Observer and System Administrator (Browser Mode)', () => {
  const secondaryObserverSystemAdministratorPermissions = [
    Permissions.VIEW_CLIENTS,
    Permissions.VIEW_CLIENT_DETAILS,
    Permissions.VIEW_CLIENT_LOCAL_GROUPS,
    Permissions.VIEW_CLIENT_SERVICES,
    Permissions.VIEW_SERVICE_ACL,
    Permissions.VIEW_ENDPOINT_ACL,
    Permissions.VIEW_CLIENT_ACL_SUBJECTS,
    Permissions.VIEW_ACL_SUBJECT_OPEN_SERVICES,
    Permissions.VIEW_CLIENT_INTERNAL_CERTS,
    Permissions.VIEW_CLIENT_INTERNAL_CERT_DETAILS,
    Permissions.VIEW_CLIENT_INTERNAL_CONNECTION_TYPE,
    Permissions.VIEW_KEYS,
    Permissions.VIEW_API_KEYS,
    Permissions.VIEW_ADMIN_USERS,
    Permissions.VIEW_SYS_PARAMS,
    Permissions.VIEW_ANCHOR,
    Permissions.VIEW_TSPS,
    Permissions.VIEW_INTERNAL_TLS_CERT,
    Permissions.VIEW_EXTERNAL_RPC_CA,
    Permissions.VIEW_OP_MONITOR_CA,
    Permissions.VIEW_DS_TLS_CERT,
    Permissions.VIEW_APPROVED_CERTIFICATE_AUTHORITIES,
    Permissions.VIEW_AGREEMENT_TOKEN_KEY,
    Permissions.DIAGNOSTICS,
    Permissions.DIAGNOSTICS_CONNECTION_TEST,
  ];

  it('opens the connection route and renders both test cards', async () => {
    const { router } = await renderRoute('/diagnostics/connection', {
      permissions: secondaryObserverSystemAdministratorPermissions,
      msw: baseHandlers(),
    });

    await expect.element(page.getByTestId('other-security-server-test-button')).toBeVisible();
    await expect.element(page.getByTestId('management-server-test-button')).toBeVisible();
    expect(router.currentRoute.value.name).toBe(RouteName.DiagnosticsConnection);
  });
});
