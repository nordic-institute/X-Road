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
import { cleanup } from 'vitest-browser-vue';
import { HttpResponse } from 'msw';
import { useAppState } from '@niis/shared-ui';
import { renderRoute } from '../setup/render-route';
import { specHttp } from '../setup/spec-http';
import { worker } from '../setup/browser-setup';
import { useClients } from '@/store/modules/clients';
import { useUser } from '@/store/modules/user';

describe('Session status response that outlives its app (Browser Mode)', () => {
  it('a late { valid: true } from an unmounted app does not hide the session-expired dialog of the current app', async () => {
    const unmountedAppRequestReceived = Promise.withResolvers<void>();
    const unmountedAppResponseHeld = Promise.withResolvers<void>();
    const currentAppSecondResponseHeld = Promise.withResolvers<void>();

    const unmountedApp = await renderRoute('/clients', {
      msw: [
        specHttp.untyped.get('/api/v1/notifications/session-status', async () => {
          unmountedAppRequestReceived.resolve();
          await unmountedAppResponseHeld.promise;
          return HttpResponse.json({ valid: true });
        }),
      ],
    });
    await unmountedAppRequestReceived.promise;
    await expect.poll(() => useClients(unmountedApp.pinia).clients.length).toBeGreaterThan(0);
    cleanup();

    const unmountedAppState = useAppState(unmountedApp.pinia);
    unmountedAppState.setSessionAlive(false);

    const currentApp = await renderRoute('/clients', {
      msw: [
        specHttp.untyped.get('/api/v1/notifications/session-status', () => {
          return HttpResponse.json({ valid: false });
        }),
      ],
    });

    const currentAppState = useAppState(currentApp.pinia);
    await expect.poll(() => currentAppState.sessionAlive).toBe(false);

    worker.use(
      specHttp.untyped.get('/api/v1/notifications/session-status', async () => {
        await currentAppSecondResponseHeld.promise;
        return HttpResponse.json({ valid: false });
      }),
    );
    const secondFetch = useUser(currentApp.pinia).fetchSessionStatus();

    unmountedAppResponseHeld.resolve();
    const lateWriteLanded = () => unmountedAppState.sessionAlive || currentAppState.sessionAlive;
    await expect.poll(lateWriteLanded).toBe(true);
    // A store action makes its own Pinia the active one. This leaves the unmounted app's Pinia active.
    unmountedAppState.setSessionAlive(false);

    currentAppSecondResponseHeld.resolve();
    await secondFetch;

    expect(currentAppState.sessionAlive).toBe(false);
    await expect.element(page.getByTestId('dialog-title')).toBeVisible();
  });
});
