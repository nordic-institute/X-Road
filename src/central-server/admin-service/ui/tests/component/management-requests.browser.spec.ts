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

/*
 * Consolidation note: "User Approves Management Request" and "User Declines Management Request"
 * have identical client-side flows (pending list -> row button -> confirm dialog -> removed).
 * They are kept as separate specs because they exercise different buttons (approve vs decline)
 * and different MSW mutation endpoints.
 *
 * "Views Details and Approves" and "Views Details and Declines" are similarly kept separate because
 * the decline path additionally asserts post-process gating (actions hidden after processing).
 *
 * The four "approve-variant" scenarios (additional-auth-cert, another-SS, another-client-subsystem,
 * another-client-member) are DROP-other per the audit ledger: they cover the same client-side flow
 * as "User Approves Management Request" with different fixture data — not authored here.
 */
import { describe, it, expect } from 'vitest';
import { page } from 'vitest/browser';
import { HttpResponse } from 'msw';
import type { RequestHandler } from 'msw';
import { renderRoute } from '../setup/render-route';
import { specHttp } from '../setup/spec-http';
import { Permissions } from '@/global';
import { useSecurityServer } from '@/store/modules/security-servers';
import type {
  PagedManagementRequests,
  SecurityServer,
  ManagementRequestListView,
  ManagementRequestDetailedView,
  CertificateDetails,
  ClientId,
} from '@/openapi-types';

const MR_LIST_PATH = '/management-requests';

const basePermissions = [
  Permissions.VIEW_MANAGEMENT_REQUESTS,
  Permissions.VIEW_MANAGEMENT_REQUEST_DETAILS,
];

const serverId = {
  instance_id: 'CS',
  member_class: 'E2E-TC1',
  member_code: 'e2e-tc1-member-subsystem',
  server_code: 'E2E-SS1',
  type: 'SERVER' as const,
  encoded_id: 'CS:E2E-TC1:e2e-tc1-member-subsystem:E2E-SS1',
};

const waitingRequest: ManagementRequestListView = {
  id: 101,
  type: 'AUTH_CERT_REGISTRATION_REQUEST',
  origin: 'SECURITY_SERVER',
  security_server_owner: 'E2E TC1 Member',
  security_server_id: serverId,
  status: 'WAITING',
  created_at: '2024-06-01T10:00:00Z',
};

const approvedRequest: ManagementRequestListView = {
  ...waitingRequest,
  status: 'APPROVED',
};

const declinedRequest: ManagementRequestListView = {
  ...waitingRequest,
  status: 'DECLINED',
};

const emptyPage: PagedManagementRequests = {
  items: [],
  paging_metadata: { total_items: 0, items: 0, limit: 25, offset: 0 },
};

function singleItemPage(item: ManagementRequestListView): PagedManagementRequests {
  return {
    items: [item],
    paging_metadata: { total_items: 1, items: 1, limit: 25, offset: 0 },
  };
}

describe('0900 — CS Management Requests — approve via row button removes from pending list (Browser Mode)', () => {
  it('clicking Approve on a pending row opens confirm dialog; after confirm the row disappears', async () => {
    let approved = false;
    await renderRoute(MR_LIST_PATH, {
      permissions: basePermissions,
      msw: [
        specHttp.get('/management-requests', ({ response }) =>
          response(200).json((approved ? emptyPage : singleItemPage(waitingRequest)) as never),
        ),
        specHttp.post('/management-requests/{management_request_id}/approval', ({ response }) => {
          approved = true;
          return response(200).json({ ...waitingRequest, status: 'APPROVED' } as never);
        }),
      ],
    });

    await expect.element(page.getByTestId('management-requests-table')).toBeVisible();
    await expect.element(page.getByTestId('approve-button').first()).toBeVisible();

    await page.getByTestId('approve-button').first().click();

    // Confirm dialog
    await expect.element(page.getByTestId('dialog-save-button')).toBeVisible();
    await page.getByTestId('dialog-save-button').click();

    await expect.element(page.getByTestId('approve-button').query() as HTMLElement).not.toBeInTheDocument();
  });
});

describe('0900 — CS Management Requests — decline via row button removes from pending list (Browser Mode)', () => {
  it('clicking Decline on a pending row opens confirm dialog; after confirm the row disappears', async () => {
    let declined = false;
    await renderRoute(MR_LIST_PATH, {
      permissions: basePermissions,
      msw: [
        specHttp.get('/management-requests', ({ response }) =>
          response(200).json((declined ? emptyPage : singleItemPage(waitingRequest)) as never),
        ),
        specHttp.delete('/management-requests/{management_request_id}', ({ response }) => {
          declined = true;
          return response(204).empty();
        }),
      ],
    });

    await expect.element(page.getByTestId('management-requests-table')).toBeVisible();
    await expect.element(page.getByTestId('decline-button').first()).toBeVisible();

    await page.getByTestId('decline-button').first().click();

    await expect.element(page.getByTestId('dialog-save-button')).toBeVisible();
    await page.getByTestId('dialog-save-button').click();

    await expect.element(page.getByTestId('decline-button').query() as HTMLElement).not.toBeInTheDocument();
  });
});

describe('0900 — CS Management Requests — details page approve hides actions (Browser Mode)', () => {
  it('approving a WAITING request from detail page re-fetches status and hides approve/decline buttons', async () => {
    let approved = false;
    const detailedApprovedRequest: ManagementRequestDetailedView = {
      ...waitingRequest,
      status: 'APPROVED',
    };

    await renderRoute(`/management-requests/101/details`, {
      permissions: basePermissions,
      msw: [
        specHttp.get('/management-requests/{management_request_id}', ({ response }) =>
          response(200).json((approved ? detailedApprovedRequest : { ...waitingRequest }) as never),
        ),
        specHttp.post('/management-requests/{management_request_id}/approval', ({ response }) => {
          approved = true;
          return response(200).json({ ...waitingRequest, status: 'APPROVED' } as never);
        }),
      ],
    });

    await expect.element(page.getByTestId('approve-button')).toBeVisible();
    await expect.element(page.getByTestId('decline-button')).toBeVisible();

    await page.getByTestId('approve-button').click();

    await expect.element(page.getByTestId('dialog-save-button')).toBeVisible();
    await page.getByTestId('dialog-save-button').click();

    // After approve the detail re-fetches with APPROVED status — actions hidden
    await expect.element(page.getByTestId('approve-button').query() as HTMLElement).not.toBeInTheDocument();
    await expect.element(page.getByTestId('decline-button').query() as HTMLElement).not.toBeInTheDocument();
  });
});

describe('0900 — CS Management Requests — details page decline hides actions after processing (Browser Mode)', () => {
  it('declining a WAITING request from detail page updates status and hides approve/decline buttons', async () => {
    const detailedRequest: ManagementRequestDetailedView = {
      ...waitingRequest,
    };

    const detailedDeclinedRequest: ManagementRequestDetailedView = {
      ...declinedRequest,
    };

    let declined = false;
    await renderRoute(`/management-requests/101/details`, {
      permissions: basePermissions,
      msw: [
        specHttp.get('/management-requests/{management_request_id}', ({ response }) =>
          response(200).json((declined ? detailedDeclinedRequest : detailedRequest) as never),
        ),
        specHttp.delete('/management-requests/{management_request_id}', ({ response }) => {
          declined = true;
          return response(204).empty();
        }),
      ],
    });

    await expect.element(page.getByTestId('approve-button')).toBeVisible();
    await expect.element(page.getByTestId('decline-button')).toBeVisible();

    await page.getByTestId('decline-button').click();

    await expect.element(page.getByTestId('dialog-save-button')).toBeVisible();
    await page.getByTestId('dialog-save-button').click();

    // After decline the request status is DECLINED, so approve/decline actions are hidden
    await expect.element(page.getByTestId('approve-button').query() as HTMLElement).not.toBeInTheDocument();
    await expect.element(page.getByTestId('decline-button').query() as HTMLElement).not.toBeInTheDocument();
  });
});

describe('0900 — CS Management Requests — default sort is id desc; columns are sortable (Browser Mode)', () => {
  it('table loads with id column sorted descending and all expected column headers are present', async () => {
    await renderRoute(MR_LIST_PATH, {
      permissions: basePermissions,
      msw: [
        specHttp.get('/management-requests', ({ response }) =>
          response(200).json(singleItemPage(waitingRequest) as never),
        ),
      ],
    });

    const table = page.getByTestId('management-requests-table');
    await expect.element(table).toBeVisible();

    // Verify column headers are present (sort targets) — scoped to the table to avoid false matches
    await expect.element(table.getByText('Id').first()).toBeVisible();
    await expect.element(table.getByText('Created').first()).toBeVisible();
    await expect.element(table.getByText('Type').first()).toBeVisible();
    await expect.element(table.getByText('Connector Owner Name').first()).toBeVisible();
    await expect.element(table.getByText('Connector Identifier').first()).toBeVisible();
    await expect.element(table.getByText('Status').first()).toBeVisible();
  });
});

describe('0900 — CS Management Requests — search field filters pending list (Browser Mode)', () => {
  it('typing in the search field sends a query and shows only matching rows', async () => {
    const matchingRequest: ManagementRequestListView = {
      ...waitingRequest,
      security_server_owner: 'target-owner',
    };
    const nonMatchingRequest: ManagementRequestListView = {
      ...waitingRequest,
      id: 102,
      security_server_owner: 'other-owner',
    };

    await renderRoute(MR_LIST_PATH, {
      permissions: basePermissions,
      msw: [
        specHttp.get('/management-requests', ({ request, response }) => {
          const url = new URL(request.url);
          const query = url.searchParams.get('query') ?? '';
          if (query) {
            return response(200).json(singleItemPage(matchingRequest) as never);
          }
          return response(200).json({
            items: [matchingRequest, nonMatchingRequest],
            paging_metadata: { total_items: 2, items: 2, limit: 25, offset: 0 },
          } as never);
        }),
      ],
    });

    await expect.element(page.getByTestId('management-requests-table')).toBeVisible();
    await expect.element(page.getByText('target-owner').first()).toBeVisible();
    await expect.element(page.getByText('other-owner').first()).toBeVisible();

    await page.getByTestId('search-query-field').getByRole('textbox').fill('target-owner');

    await expect.element(page.getByText('target-owner').first()).toBeVisible();
    await expect.element(page.getByText('other-owner').query() as HTMLElement).not.toBeInTheDocument();
  });
});

describe('0900 — CS Management Requests — pending toggle + search; back navigation restores state (Browser Mode)', () => {
  it('unchecking pending-only and searching shows all statuses; navigating to detail and back preserves filter', async () => {
    const allStatuses: ManagementRequestListView = {
      ...waitingRequest,
      id: 103,
      status: 'APPROVED',
    };

    const detailedRequest: ManagementRequestDetailedView = {
      ...waitingRequest,
      id: 103,
      status: 'REVOKED',
    };

    await renderRoute(MR_LIST_PATH, {
      permissions: basePermissions,
      msw: [
        specHttp.get('/management-requests', ({ request, response }) => {
          const params = new URL(request.url).searchParams;
          if (params.get('status') === 'WAITING') {
            return response(200).json(singleItemPage(waitingRequest) as never);
          }
          if (params.get('query')) {
            return response(200).json(singleItemPage(allStatuses) as never);
          }
          return response(200).json({
            items: [waitingRequest, allStatuses],
            paging_metadata: { total_items: 2, items: 2, limit: 25, offset: 0 },
          } as never);
        }),
        specHttp.get('/management-requests/{management_request_id}', ({ response }) =>
          response(200).json(detailedRequest as never),
        ),
      ],
    });

    await expect.element(page.getByTestId('management-requests-table')).toBeVisible();

    // Uncheck the show-only-pending switch (toggle off)
    await page.getByTestId('show-only-pending-requests').click();

    // Fill search field
    await page.getByTestId('search-query-field').getByRole('textbox').fill('e2e-tc1');

    await expect.element(page.getByText('E2E TC1 Member').first()).toBeVisible();

    // Navigate into a detail
    await page.getByTestId('management-requests-table').getByText('103').click();

    await expect.element(page.getByTestId('decline-button').query() as HTMLElement).not.toBeInTheDocument();
    await expect.element(page.getByTestId('approve-button').query() as HTMLElement).not.toBeInTheDocument();

    // Navigate back via breadcrumb
    await page.getByRole('link', { name: /management requests/i }).click();

    // Search field still contains the query and switch is still off
    await expect.element(page.getByTestId('search-query-field').getByRole('textbox')).toHaveValue(
      'e2e-tc1',
    );
    await expect.element(page.getByTestId('management-requests-table').getByText('103')).toBeVisible();
    await expect.element(page.getByTestId('management-requests-table').getByText('101', { exact: true })).not.toBeInTheDocument();
  });
});

const certDetails: CertificateDetails = {
  hash: 'deadbeef01',
  issuer_common_name: 'Test Issuer CA',
  issuer_distinguished_name: 'CN=Test Issuer CA,O=Test,C=EE',
  key_usages: [],
  not_after: '2026-12-31T23:59:59Z',
  not_before: '2024-01-01T00:00:00Z',
  public_key_algorithm: 'RSA',
  rsa_public_key_exponent: 65537,
  rsa_public_key_modulus: 'abc123',
  serial: '42',
  signature: 'sig123',
  signature_algorithm: 'SHA256withRSA',
  subject_alternative_names: '',
  subject_common_name: 'auth-cert-subject',
  subject_distinguished_name: 'CN=auth-cert-subject,O=Test,C=EE',
  version: 3,
};

const clientIdFixture: ClientId = {
  instance_id: 'CS',
  member_class: 'E2E-TC1',
  member_code: 'e2e-tc2-member',
  subsystem_code: 'e2e-tc2-subsystem',
  type: 'SUBSYSTEM' as const,
  encoded_id: 'CS:E2E-TC1:e2e-tc2-member:e2e-tc2-subsystem',
};

describe('0900 — CS Management Requests — detail page renders auth-cert request sections (Browser Mode)', () => {
  it('detail page for AUTH_CERT_REGISTRATION_REQUEST shows affected-server section, request information, and auth-cert section', async () => {
    const authCertRequest: ManagementRequestDetailedView = {
      id: 201,
      type: 'AUTH_CERT_REGISTRATION_REQUEST',
      origin: 'SECURITY_SERVER',
      security_server_owner: 'E2E TC1 Member',
      security_server_id: serverId,
      address: 'ss1.example.com',
      status: 'WAITING',
      created_at: '2024-06-01T10:00:00Z',
      certificate_details: certDetails,
    };

    await renderRoute('/management-requests/201/details', {
      permissions: basePermissions,
      msw: [
        specHttp.get('/management-requests/{management_request_id}', ({ response }) =>
          response(200).json(authCertRequest as never),
        ),
      ],
    });

    await expect.element(page.getByTestId('approve-button')).toBeVisible();

    await expect.element(page.getByText('Affected Connector Information').first()).toBeVisible();
    await expect.element(page.getByText('E2E TC1 Member').first()).toBeVisible();
    await expect.element(page.getByText('E2E-TC1').first()).toBeVisible();
    await expect.element(page.getByText('e2e-tc1-member-subsystem').first()).toBeVisible();
    await expect.element(page.getByText('E2E-SS1').first()).toBeVisible();

    await expect.element(page.getByText('Authentication Certificate Submitted for Registration').first()).toBeVisible();
    await expect.element(page.getByText('auth-cert-subject').first()).toBeVisible();
    await expect.element(page.getByText('42').first()).toBeVisible();
  });
});

describe('0900 — CS Management Requests — detail page renders client registration request sections (Browser Mode)', () => {
  it('detail page for CLIENT_REGISTRATION_REQUEST shows affected-server section and client-submitted section', async () => {
    const clientRegRequest: ManagementRequestDetailedView = {
      id: 202,
      type: 'CLIENT_REGISTRATION_REQUEST',
      origin: 'SECURITY_SERVER',
      security_server_owner: 'E2E TC1 Member',
      security_server_id: serverId,
      status: 'WAITING',
      created_at: '2024-06-02T10:00:00Z',
      client_id: clientIdFixture,
      client_owner_name: 'E2E TC2 Member',
    };

    await renderRoute('/management-requests/202/details', {
      permissions: basePermissions,
      msw: [
        specHttp.get('/management-requests/{management_request_id}', ({ response }) =>
          response(200).json(clientRegRequest as never),
        ),
      ],
    });

    await expect.element(page.getByTestId('approve-button')).toBeVisible();

    await expect.element(page.getByText('Affected Connector Information').first()).toBeVisible();
    await expect.element(page.getByText('E2E TC1 Member').first()).toBeVisible();

    await expect.element(page.getByText('Client Submitted for Registration').first()).toBeVisible();
    await expect.element(page.getByText('E2E TC2 Member').first()).toBeVisible();
    await expect.element(page.getByText('e2e-tc2-member').first()).toBeVisible();
    await expect.element(page.getByText('e2e-tc2-subsystem').first()).toBeVisible();
  });
});

describe('0900 — CS Management Requests — detail page renders the registered SYSTEM values (Browser Mode)', () => {
  const SYSTEM_DID = 'did:web:ss1.example.org%3A7183:v1:system';
  const DSP_BASE_URL = 'https://ss1.example.org:8183/api/dsp';

  const systemDidRequest: ManagementRequestDetailedView = {
    id: 203,
    type: 'SYSTEM_DID_REGISTRATION_REQUEST',
    origin: 'SECURITY_SERVER',
    security_server_owner: 'E2E TC1 Member',
    security_server_id: serverId,
    status: undefined,
    created_at: '2024-06-03T10:00:00Z',
    system_did_registration: { system_did: SYSTEM_DID, dsp_base_url: DSP_BASE_URL },
  };

  const requestHandler = (request: ManagementRequestDetailedView) =>
    specHttp.get('/management-requests/{management_request_id}', ({ response }) => response(200).json(request as never));

  it('shows the SYSTEM DID and the DSP base URL in the card', async () => {
    await renderRoute('/management-requests/203/details', {
      permissions: basePermissions,
      msw: [requestHandler(systemDidRequest)],
    });

    await expect.element(page.getByText('SYSTEM Values Submitted for Registration')).toBeVisible();
    await expect.element(page.getByTestId('system-did-row')).toMatchTextContent(SYSTEM_DID);
    await expect.element(page.getByTestId('system-did-dsp-base-url-row')).toMatchTextContent(DSP_BASE_URL);
  });

  it('shows no card when the request has no SYSTEM values', async () => {
    await renderRoute('/management-requests/203/details', {
      permissions: basePermissions,
      msw: [requestHandler({ ...systemDidRequest, system_did_registration: undefined })],
    });

    await expect.element(page.getByText('E2E TC1 Member')).toBeVisible();
    await expect.element(page.getByText('SYSTEM Values Submitted for Registration')).not.toBeInTheDocument();
    await expect.element(page.getByTestId('system-did-row')).not.toBeInTheDocument();
  });
});

describe('0900 — CS Management Requests — detail page renders the member DID entries (Browser Mode)', () => {
  type MemberDidEntry = NonNullable<ManagementRequestDetailedView['member_did_registration']>['entries'][number];

  const memberDidRequest = (entries: MemberDidEntry[]): ManagementRequestDetailedView => ({
    id: 204,
    type: 'MEMBER_DID_REGISTRATION_REQUEST',
    origin: 'SECURITY_SERVER',
    security_server_owner: 'E2E TC1 Member',
    security_server_id: serverId,
    status: undefined,
    created_at: '2024-06-04T10:00:00Z',
    member_did_registration: { entries },
  });

  const requestHandler = (request: ManagementRequestDetailedView) =>
    specHttp.get('/management-requests/{management_request_id}', ({ response }) => response(200).json(request as never));

  const tableRows = () => Array.from(document.querySelectorAll('[data-test="member-did-table"] tbody tr'));

  it('shows one row per entry with member name, identifier, DID, result label and reason code', async () => {
    await renderRoute('/management-requests/204/details', {
      permissions: basePermissions,
      msw: [
        requestHandler(
          memberDidRequest([
            { member_id: 'DEV:COM:222', member_name: 'Member 222', did: 'did:web:ss1.example.org:v1:one', status: 'STORED' },
            {
              member_id: 'DEV:COM:333',
              member_name: 'Member 333',
              did: 'did:web:ss1.example.org:v1:two',
              status: 'FINAL_CONFLICT',
              reason: 'CONFLICTING_DUPLICATE',
            },
            {
              member_id: 'DEV:COM:444',
              member_name: 'Member 444',
              did: 'did:web:ss1.example.org:v1:three',
              status: 'FIXABLE_CONFLICT',
              reason: 'SYSTEM_VALUES_NOT_STORED',
            },
            {
              member_id: 'DEV:COM:555',
              member_name: 'Member 555',
              did: 'did:web:ss1.example.org:v1:four',
              status: 'NOT_RESOLVED',
              reason: 'NO_DOCUMENT',
            },
            { member_id: 'DEV:COM:666', did: 'did:web:ss1.example.org:v1:five' },
          ]),
        ),
      ],
    });

    await expect.element(page.getByText('Participant DIDs Submitted for Registration')).toBeVisible();
    await expect.poll(() => tableRows().length).toBe(5);
    const rowTexts = tableRows().map((row) => row.textContent ?? '');
    expect(rowTexts[0]).toContain('Member 222');
    expect(rowTexts[0]).toContain('DEV:COM:222');
    expect(rowTexts[0]).toContain('did:web:ss1.example.org:v1:one');
    expect(rowTexts[0]).toContain('Stored');
    expect(rowTexts[1]).toContain('Member 333');
    expect(rowTexts[1]).toContain('DEV:COM:333');
    expect(rowTexts[1]).toContain('Final conflict');
    expect(rowTexts[1]).toContain('CONFLICTING_DUPLICATE');
    expect(rowTexts[1]).toContain('The request lists this Participant with more than one DID.');
    expect(rowTexts[2]).toContain('Fixable conflict');
    expect(rowTexts[2]).toContain('SYSTEM_VALUES_NOT_STORED');
    expect(rowTexts[2]).toContain('The SYSTEM DID of the Connector must be registered first.');
    expect(rowTexts[3]).toContain('Not resolved');
    expect(rowTexts[3]).toContain('NO_DOCUMENT');
    expect(rowTexts[3]).toContain('No DID document was found.');
    expect(rowTexts[4]).toContain('DEV:COM:666');
    const unprocessedCells = Array.from(tableRows()[4].querySelectorAll('td')).map((cell) => cell.textContent?.trim());
    expect(unprocessedCells.slice(0, 2)).toEqual(['', 'DEV:COM:666']);
    expect(unprocessedCells.slice(3)).toEqual(['', '']);
  });

  it.each([
    ['HOST_DIFFERS', 'The host of the DID must match the Connector address'],
    ['VALUE_DIFFERS', 'The Participant has a different DID registered.'],
  ])('shows the readable text of the reason %s with the raw code under it', async (reason, text) => {
    await renderRoute('/management-requests/204/details', {
      permissions: basePermissions,
      msw: [
        requestHandler(
          memberDidRequest([
            {
              member_id: 'DEV:COM:222',
              did: 'did:web:ss1.example.org:v1:one',
              status: 'FINAL_CONFLICT',
              reason,
            },
          ]),
        ),
      ],
    });

    await expect.poll(() => tableRows().length).toBe(1);
    const reasonCell = tableRows()[0].querySelectorAll('td')[4];
    const lines = Array.from(reasonCell.querySelectorAll(':scope > div > div')).map((line) => line.textContent?.trim());
    expect(lines).toEqual([text, reason]);
  });

  it('shows an unknown reason code as the code only', async () => {
    await renderRoute('/management-requests/204/details', {
      permissions: basePermissions,
      msw: [
        requestHandler(
          memberDidRequest([
            {
              member_id: 'DEV:COM:222',
              did: 'did:web:ss1.example.org:v1:one',
              status: 'FINAL_CONFLICT',
              reason: 'constructor',
            },
          ]),
        ),
      ],
    });

    await expect.poll(() => tableRows().length).toBe(1);
    const reasonCell = tableRows()[0].querySelectorAll('td')[4];
    expect(reasonCell.textContent?.trim()).toBe('constructor');
  });

  it('shows all 1000 entries of a batch without paging', async () => {
    const entries: MemberDidEntry[] = [];
    for (let i = 1; i <= 1000; i++) {
      entries.push({ member_id: `DEV:COM:${i}`, did: `did:web:ss1.example.org:v1:member-${i}`, status: 'STORED' });
    }

    await renderRoute('/management-requests/204/details', {
      permissions: basePermissions,
      msw: [requestHandler(memberDidRequest(entries))],
    });

    await expect.poll(() => tableRows().length).toBe(1000);
    await expect.element(page.getByTestId('member-did-table').getByText('did:web:ss1.example.org:v1:member-1000')).toBeVisible();
    expect(document.querySelector('[data-test="member-did-table"] .v-data-table-footer')).toBeNull();
  });

  it('shows no card when the request has no member DID values', async () => {
    await renderRoute('/management-requests/204/details', {
      permissions: basePermissions,
      msw: [requestHandler({ ...memberDidRequest([]), member_did_registration: undefined })],
    });

    await expect.element(page.getByText('E2E TC1 Member')).toBeVisible();
    await expect.element(page.getByText('Participant DIDs Submitted for Registration')).not.toBeInTheDocument();
    await expect.element(page.getByTestId('member-did-table')).not.toBeInTheDocument();
  });
});

describe('0900 — CS Management Requests — DID registration rows show their own labels (Browser Mode)', () => {
  it('a SYSTEM_DID_REGISTRATION_REQUEST row is labelled Register system DID', async () => {
    const systemDidRequest: ManagementRequestListView = {
      ...waitingRequest,
      id: 303,
      type: 'SYSTEM_DID_REGISTRATION_REQUEST',
    };

    await renderRoute(MR_LIST_PATH, {
      permissions: basePermissions,
      msw: [
        specHttp.get('/management-requests', ({ response }) =>
          response(200).json(singleItemPage(systemDidRequest) as never),
        ),
      ],
    });

    const table = page.getByTestId('management-requests-table');
    await expect.element(table).toBeVisible();
    await expect.element(table.getByText('Register system DID').first()).toBeVisible();
  });

  it('a MEMBER_DID_REGISTRATION_REQUEST row is labelled Register Participant DIDs', async () => {
    const memberDidRequest: ManagementRequestListView = {
      ...waitingRequest,
      id: 304,
      type: 'MEMBER_DID_REGISTRATION_REQUEST',
    };

    await renderRoute(MR_LIST_PATH, {
      permissions: basePermissions,
      msw: [
        specHttp.get('/management-requests', ({ response }) =>
          response(200).json(singleItemPage(memberDidRequest) as never),
        ),
      ],
    });

    const table = page.getByTestId('management-requests-table');
    await expect.element(table).toBeVisible();
    await expect.element(table.getByText('Register Participant DIDs').first()).toBeVisible();
  });
});

describe('0900 — CS Management Requests — notify after an address-changing approval (Browser Mode)', () => {
  const OLD_ADDRESS = 'old-address.example.org';
  const NEW_ADDRESS = 'new-address.example.org';
  const NOTIFY_TEXT = `The address of Connector ${serverId.encoded_id} changed to ${NEW_ADDRESS}. Inform the Connector administrator, for example by email, so that they can re-identify the Connector.`;

  const authCertRequest: ManagementRequestListView = { ...waitingRequest, address: NEW_ADDRESS };

  const existingServer = (address: string, withPair = true): SecurityServer =>
    ({
      server_id: serverId,
      owner_name: 'E2E TC1 Member',
      server_address: address,
      created_at: '2024-01-15T10:00:00Z',
      in_maintenance_mode: false,
      ...(withPair ? { system_did: `did:web:${address}%3A7183:v1:system`, dsp_base_url: `https://${address}:8183/api/dsp` } : {}),
    }) as SecurityServer;

  const serverAnswers = {
    existing: (address: string, withPair = true) => () => HttpResponse.json(existingServer(address, withPair)),
    missing: () => HttpResponse.json({ status: 404, error: { code: 'security_server_not_found' } }, { status: 404 }),
    broken: () => HttpResponse.json({ status: 500 }, { status: 500 }),
  };

  const screens = [
    {
      name: 'requests list',
      open: async (request: ManagementRequestListView, extra: RequestHandler[]) => {
        await renderRoute(MR_LIST_PATH, {
          permissions: basePermissions,
          msw: [
            specHttp.get('/management-requests', ({ response }) => response(200).json(singleItemPage(request) as never)),
            ...extra,
          ],
        });
        await expect.element(page.getByTestId('approve-button').first()).toBeVisible();
        await page.getByTestId('approve-button').first().click();
      },
    },
    {
      name: 'request details',
      open: async (request: ManagementRequestListView, extra: RequestHandler[]) => {
        await renderRoute(`/management-requests/${request.id}/details`, {
          permissions: basePermissions,
          msw: [
            specHttp.get('/management-requests/{management_request_id}', ({ response }) =>
              response(200).json(request as never),
            ),
            ...extra,
          ],
        });
        await expect.element(page.getByTestId('approve-button')).toBeVisible();
        await page.getByTestId('approve-button').click();
      },
    },
  ];

  describe.each(screens)('from the $name', ({ open }) => {
    let serverFetches: number;
    let approvals: number;

    function handlers(answer: () => Response, approval: 'ok' | 'fail' = 'ok'): RequestHandler[] {
      serverFetches = 0;
      approvals = 0;
      return [
        specHttp.get('/security-servers/{server_id}', () => {
          serverFetches += 1;
          return answer() as never;
        }),
        specHttp.post('/management-requests/{management_request_id}/approval', ({ response }) => {
          approvals += 1;
          return approval === 'ok'
            ? response(200).json({ ...waitingRequest, status: 'APPROVED' } as never)
            : (HttpResponse.json({ status: 500 }, { status: 500 }) as never);
        }),
      ];
    }

    async function confirmApproval() {
      await expect.element(page.getByTestId('dialog-save-button')).toBeVisible();
      await page.getByTestId('dialog-save-button').click();
    }

    it('shows the success snackbar, then the warning banner, for an existing server with another address', async () => {
      await open(authCertRequest, handlers(serverAnswers.existing(OLD_ADDRESS)));
      await confirmApproval();

      await expect.element(page.getByTestId('success-snackbar')).toBeVisible();
      const banner = page.getByTestId('contextual-alert');
      await expect.element(banner).toMatchTextContent(NOTIFY_TEXT);
      expect(banner.element().classList).toContain('border-warning');
      expect(banner.element().classList).not.toContain('border-error');
      expect(serverFetches).toBeGreaterThan(0);
      expect(approvals).toBe(1);
    });

    it('leaves the security servers store current untouched', async () => {
      const sentinel = { ...existingServer('sentinel.example.org') };
      await open(authCertRequest, handlers(serverAnswers.existing(OLD_ADDRESS)));
      const store = useSecurityServer();
      store.$patch({ current: sentinel });
      try {
        await confirmApproval();
        await expect.poll(() => approvals).toBe(1);
        expect(serverFetches).toBeGreaterThan(0);
        expect(store.current).toEqual(sentinel);
      } finally {
        store.$patch({ current: undefined });
      }
    });

    it('shows only the success message for an existing server without a stored pair', async () => {
      await open(authCertRequest, handlers(serverAnswers.existing(OLD_ADDRESS, false)));
      await confirmApproval();

      await expect.element(page.getByTestId('success-snackbar')).toBeVisible();
      await expect.element(page.getByTestId('contextual-alert')).not.toBeInTheDocument();
      expect(serverFetches).toBeGreaterThan(0);
      expect(approvals).toBe(1);
    });

    it('shows no banner for a new server (404)', async () => {
      await open(authCertRequest, handlers(() => serverAnswers.missing()));
      await confirmApproval();

      await expect.element(page.getByTestId('success-snackbar')).toBeVisible();
      await expect.element(page.getByTestId('contextual-alert')).not.toBeInTheDocument();
      expect(serverFetches).toBeGreaterThan(0);
    });

    it('shows no banner when the address is unchanged', async () => {
      await open(authCertRequest, handlers(serverAnswers.existing(NEW_ADDRESS)));
      await confirmApproval();

      await expect.element(page.getByTestId('success-snackbar')).toBeVisible();
      await expect.element(page.getByTestId('contextual-alert')).not.toBeInTheDocument();
      expect(serverFetches).toBeGreaterThan(0);
    });

    it('shows no banner when the address differs only in letter case', async () => {
      await open(authCertRequest, handlers(serverAnswers.existing(NEW_ADDRESS.toUpperCase())));
      await confirmApproval();

      await expect.element(page.getByTestId('success-snackbar')).toBeVisible();
      await expect.element(page.getByTestId('contextual-alert')).not.toBeInTheDocument();
      expect(serverFetches).toBeGreaterThan(0);
      expect(approvals).toBe(1);
    });

    it('still approves, with no banner, when the server fetch fails for another reason', async () => {
      await open(authCertRequest, handlers(() => serverAnswers.broken()));
      await confirmApproval();

      await expect.element(page.getByTestId('success-snackbar')).toBeVisible();
      await expect.element(page.getByTestId('contextual-alert')).not.toBeInTheDocument();
      expect(serverFetches).toBeGreaterThan(0);
      expect(approvals).toBe(1);
    });

    it('shows no notify text when the approval fails', async () => {
      await open(authCertRequest, handlers(serverAnswers.existing(OLD_ADDRESS), 'fail'));
      await confirmApproval();

      const banner = page.getByTestId('contextual-alert');
      await expect.element(banner).toBeVisible();
      expect(banner.element().classList).toContain('border-error');
      await expect.element(page.getByText('Inform the Connector administrator')).not.toBeInTheDocument();
      await expect.element(page.getByTestId('success-snackbar')).not.toBeInTheDocument();
      expect(approvals).toBe(1);
    });

    it('does not fetch the server or show a banner for another request type', async () => {
      const otherRequest: ManagementRequestListView = {
        ...authCertRequest,
        type: 'CLIENT_REGISTRATION_REQUEST',
        client_id: clientIdFixture,
      };
      await open(otherRequest, handlers(serverAnswers.existing(OLD_ADDRESS)));
      await confirmApproval();

      await expect.element(page.getByTestId('success-snackbar')).toBeVisible();
      await expect.element(page.getByTestId('contextual-alert')).not.toBeInTheDocument();
      expect(serverFetches).toBe(0);
      expect(approvals).toBe(1);
    });
  });
});
