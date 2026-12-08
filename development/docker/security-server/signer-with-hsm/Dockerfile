ARG BASE_SIGNER_IMAGE

FROM ${BASE_SIGNER_IMAGE}

USER root

ARG XROAD_MIRROR_URL
ARG XROAD_MIRROR_USER

RUN --mount=type=bind,from=mirror-scripts,source=configure-mirror-apt.sh,target=/tmp/configure-mirror-apt.sh \
    --mount=type=secret,id=mirror_netrc \
    /bin/bash /tmp/configure-mirror-apt.sh "$XROAD_MIRROR_URL" "$XROAD_MIRROR_USER"

RUN --mount=type=secret,id=mirror_netrc,target=/etc/apt/auth.conf.d/mirror.conf \
    apt-get -qq update \
  && apt-get -qq install --no-install-recommends curl softhsm2 opensc sudo postgresql-client \
  && apt-get -qq clean \
  && rm -rf /var/lib/apt/lists/*

RUN --mount=type=bind,from=mirror-scripts,source=cleanup-mirror-apt.sh,target=/tmp/cleanup-mirror-apt.sh \
    /bin/bash /tmp/cleanup-mirror-apt.sh

RUN mkdir -p /var/lib/softhsm/tokens/ && \
    adduser xroad softhsm

USER xroad
RUN softhsm2-util --init-token --slot 0 --label 'x-road-softhsm2' --so-pin 1234 --pin 'Secret1234'

USER root
RUN mkdir -p /etc/xroad

RUN chown -R xroad:softhsm /var/lib/softhsm/tokens && \
    chown -R xroad:xroad /etc/xroad

COPY entrypoint-with-hsm.sh /usr/local/bin/entrypoint.sh
VOLUME ["/var/lib/softhsm/tokens", "/etc/xroad"]

ENTRYPOINT ["/usr/local/bin/entrypoint.sh"]