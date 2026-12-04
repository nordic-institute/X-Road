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

import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup } from 'vitest-browser-vue';
import { HttpResponse } from 'msw';
import { POLL_SESSION_TIMEOUT, useAppState } from '@niis/shared-ui';
import { renderRoute } from '../setup/render-route';
import { specHttp } from '../setup/spec-http';
import { worker } from '../setup/browser-setup';
import { useClients } from '@/store/modules/clients';

const SESSION_STATUS_PATH = '/api/v1/notifications/session-status';
const ALERTS_PATH = '/api/v1/notifications/alerts';
const REAL_WAIT_FOR_LATE_REQUESTS_MS = 200;

describe('Session poll of an unmounted layout (Browser Mode)', () => {
  let sessionStatusRequests: number;
  let alertsRequests: number;

  const countRequests = ({ request }: { request: Request }) => {
    const { pathname } = new URL(request.url);
    if (pathname === SESSION_STATUS_PATH) {
      sessionStatusRequests++;
    } else if (pathname === ALERTS_PATH) {
      alertsRequests++;
    }
  };

  beforeEach(() => {
    sessionStatusRequests = 0;
    alertsRequests = 0;
    worker.events.on('request:start', countRequests);
  });

  afterEach(() => {
    worker.events.removeListener('request:start', countRequests);
    vi.useRealTimers();
  });

  const settleRealTime = () => new Promise<void>((resolve) => setTimeout(resolve, REAL_WAIT_FOR_LATE_REQUESTS_MS));

  it('a session-status answer that arrives after the unmount sends no alerts request and arms no new poll', async () => {
    const firstRequestReceived = Promise.withResolvers<void>();
    const firstResponseHeld = Promise.withResolvers<void>();

    const { pinia } = await renderRoute('/clients', {
      msw: [
        specHttp.untyped.get(SESSION_STATUS_PATH, async () => {
          firstRequestReceived.resolve();
          await firstResponseHeld.promise;
          return HttpResponse.json({ valid: true });
        }),
      ],
    });
    await firstRequestReceived.promise;
    await expect.poll(() => useClients(pinia).clients.length).toBeGreaterThan(0);
    cleanup();

    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] });
    const appState = useAppState(pinia);
    appState.setSessionAlive(false);
    firstResponseHeld.resolve();
    await expect.poll(() => appState.sessionAlive).toBe(true);

    await vi.advanceTimersByTimeAsync(POLL_SESSION_TIMEOUT + 1);
    vi.useRealTimers();
    await settleRealTime();

    expect(sessionStatusRequests).toBe(1);
    expect(alertsRequests).toBe(0);
  });

  it('a poll timer armed before the unmount never fires', async () => {
    vi.useFakeTimers({ toFake: ['setTimeout', 'clearTimeout'] });
    await renderRoute('/clients', {
      msw: [specHttp.untyped.get(SESSION_STATUS_PATH, () => HttpResponse.json({ valid: true }))],
    });
    await expect.poll(() => alertsRequests).toBe(1);
    expect(sessionStatusRequests).toBe(1);
    cleanup();

    await vi.advanceTimersByTimeAsync(POLL_SESSION_TIMEOUT + 1);
    vi.useRealTimers();
    await settleRealTime();

    expect(sessionStatusRequests).toBe(1);
  });
});
