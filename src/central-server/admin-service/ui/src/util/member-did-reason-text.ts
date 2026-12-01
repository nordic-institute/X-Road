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
import { DID_REFUSAL_TEXT } from '@/util/did-refusal-text';

const MEMBER_DID_REASON_TEXT: Record<string, string> = {
  CONFLICTING_DUPLICATE: 'managementRequestDetails.memberDidReasons.CONFLICTING_DUPLICATE',
  FETCH_FAILURE: 'didResolution.reason.FETCH_FAILURE',
  ID_MISMATCH: 'didResolution.reason.ID_MISMATCH',
  MALFORMED_DID: 'didResolution.reason.MALFORMED_DID',
  NO_DOCUMENT: 'didResolution.reason.NO_DOCUMENT',
  OWNER_CHANGED: 'managementRequestDetails.memberDidReasons.OWNER_CHANGED',
  RESOLVER_UNAVAILABLE: 'managementRequestDetails.memberDidReasons.RESOLVER_UNAVAILABLE',
  SYSTEM_VALUES_NOT_STORED: 'managementRequestDetails.memberDidReasons.SYSTEM_VALUES_NOT_STORED',
  VALUE_DIFFERS: 'managementRequestDetails.memberDidReasons.VALUE_DIFFERS',
};

export function memberDidReasonTextKey(code: string): string | undefined {
  if (Object.hasOwn(DID_REFUSAL_TEXT, code)) {
    return DID_REFUSAL_TEXT[code as keyof typeof DID_REFUSAL_TEXT];
  }
  if (Object.hasOwn(MEMBER_DID_REASON_TEXT, code)) {
    return MEMBER_DID_REASON_TEXT[code];
  }
  return undefined;
}
