<!--
   The MIT License

   Copyright (c) 2019- Nordic Institute for Interoperability Solutions (NIIS)
   Copyright (c) 2018 Estonian Information System Authority (RIA),
   Nordic Institute for Interoperability Solutions (NIIS), Population Register Centre (VRK)
   Copyright (c) 2015-2017 Estonian Information System Authority (RIA), Population Register Centre (VRK)

   Permission is hereby granted, free of charge, to any person obtaining a copy
   of this software and associated documentation files (the "Software"), to deal
   in the Software without restriction, including without limitation the rights
   to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
   copies of the Software, and to permit persons to whom the Software is
   furnished to do so, subject to the following conditions:

   The above copyright notice and this permission notice shall be included in
   all copies or substantial portions of the Software.

   THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
   IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
   FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
   AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
   LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
   OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
   THE SOFTWARE.
 -->
<template>
  <XrdCard title="managementRequestDetails.systemValuesInformation" :loading>
    <template v-if="canViewSecurityServer" #title-actions>
      <XrdBtn
        data-test="system-did-security-server-button"
        class="mr-4"
        variant="text"
        color="tertiary"
        text="managementRequestDetails.viewSecurityServer"
        @click="toSecurityServer"
      />
    </template>
    <XrdCardTable>
      <XrdCardTableRow data-test="system-did-row" label="securityServers.systemDid">
        <template #value>
          <span class="text-break">{{ managementRequest?.system_did_registration?.system_did }}</span>
        </template>
      </XrdCardTableRow>
      <XrdCardTableRow data-test="system-did-dsp-base-url-row" label="securityServers.dspBaseUrl">
        <template #value>
          <span class="text-break">{{ managementRequest?.system_did_registration?.dsp_base_url }}</span>
        </template>
      </XrdCardTableRow>
    </XrdCardTable>
  </XrdCard>
</template>

<script lang="ts" setup>
import { computed, PropType } from 'vue';
import { useRouter } from 'vue-router';
import { ManagementRequestDetailedView } from '@/openapi-types';
import { Permissions, RouteName } from '@/global';
import { useUser } from '@/store/modules/user';
import { XrdBtn, XrdCard, XrdCardTable, XrdCardTableRow } from '@niis/shared-ui';

const props = defineProps({
  managementRequest: {
    type: Object as PropType<ManagementRequestDetailedView>,
    default: undefined,
  },
  loading: {
    type: Boolean,
    default: false,
  },
});

const router = useRouter();
const user = useUser();

const encodedServerId = computed(() => props.managementRequest?.security_server_id?.encoded_id);
const canViewSecurityServer = computed(() => !!encodedServerId.value && user.hasPermission(Permissions.VIEW_SECURITY_SERVER_DETAILS));

function toSecurityServer() {
  router.push({
    name: RouteName.SecurityServerDetails,
    params: { serverId: encodedServerId.value as string },
  });
}
</script>
