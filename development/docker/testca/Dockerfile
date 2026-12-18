ARG DOCKER_REGISTRY=""
FROM ${DOCKER_REGISTRY}ubuntu:26.04

# Configure package mirror for APT
ARG XROAD_MIRROR_URL
ARG XROAD_MIRROR_USER

RUN --mount=type=bind,from=mirror-scripts,source=configure-mirror-apt.sh,target=/tmp/configure-mirror-apt.sh \
    --mount=type=secret,id=mirror_netrc \
    /bin/bash /tmp/configure-mirror-apt.sh "$XROAD_MIRROR_URL" "$XROAD_MIRROR_USER"

# ACME
ARG A2C_VER=0.42.1
ARG A2C_DEB_RELEASE=2

ENV DEBIAN_FRONTEND=noninteractive
ENV ORGANIZATION_NAME=Test

RUN --mount=type=secret,id=mirror_netrc,target=/etc/apt/auth.conf.d/mirror.conf \
    apt-get -qq update \
  && apt-get -qq install --no-install-recommends  \
    python3 nginx supervisor bash openssl curl python3-pip uwsgi uwsgi-plugin-python3 \
  && apt-get -qq clean

ARG GITHUB_URL=""
RUN --mount=type=secret,id=mirror_netrc \
    CURL_AUTH="" && \
    if [ -n "$GITHUB_URL" ] && [ -s /run/secrets/mirror_netrc ]; then \
      CURL_AUTH="--netrc-file /run/secrets/mirror_netrc"; \
    fi && \
    curl -fsSL $CURL_AUTH -o /tmp/acme2certifier_${A2C_VER}-${A2C_DEB_RELEASE}_all.deb \
      "${GITHUB_URL:-https://github.com/}grindsa/acme2certifier/releases/download/${A2C_VER}/acme2certifier_${A2C_VER}-${A2C_DEB_RELEASE}_all.deb"

RUN --mount=type=secret,id=mirror_netrc,target=/etc/apt/auth.conf.d/mirror.conf \
    apt -y install --no-install-recommends /tmp/acme2certifier_${A2C_VER}-${A2C_DEB_RELEASE}_all.deb \
  && apt-get -qq clean \
  #Setup TEST-CA with TSA and OCSP
  && useradd -m ca -U \
  && useradd -G ca ocsp

COPY build/home /home
COPY build/etc /etc
COPY build/usr /usr

COPY files/init.sh /home/ca/CA/
COPY files/ca.py /home/ca/CA/

RUN chown -R ca:ca /home/ca/CA \
  && find /home/ca/TSA -type f -exec chmod 0664 {} + \
  && find /home/ca/CA -type f -exec chmod 0740 {} + \
  && chmod 0700 /home/ca/CA/init.sh \
  && mkdir -p /var/log/ \
  && touch /var/log/ocsp.log \
  && chown ca:ca /var/log/ocsp.log \
  && chmod 0664 /var/log/ocsp.log \
  && chmod 0754 /home/ca/CA/ca.py \
  && chmod 0754 /home/ca/CA/sign_req.sh

COPY files/ca-entrypoint.sh /root/entrypoint.sh
COPY --chown=root:root files/testca.conf /etc/supervisor/conf.d/testca.conf

RUN sed -i "s/run\/uwsgi\/acme.sock/var\/www\/acme2certifier\/acme.sock/g" /var/www/acme2certifier/examples/nginx/nginx_acme_srv.conf \
    && sed -i "s/80/8887/g" /var/www/acme2certifier/examples/nginx/nginx_acme_srv.conf \
    && cp /var/www/acme2certifier/examples/nginx/nginx_acme_srv.conf /etc/nginx/sites-available/acme_srv.conf \
    && ln -s /etc/nginx/sites-available/acme_srv.conf /etc/nginx/sites-enabled/acme_srv.conf \
    && sed -i "s/\/run\/uwsgi\/acme.sock/acme.sock/g" /var/www/acme2certifier/examples/nginx/acme2certifier.ini \
    && sed -i "s/nginx/www-data/g" /var/www/acme2certifier/examples/nginx/acme2certifier.ini \
    && echo "plugins = python3" >> /var/www/acme2certifier/examples/nginx/acme2certifier.ini \
    && cp /var/www/acme2certifier/examples/nginx/acme2certifier.ini /var/www/acme2certifier \
    && usermod -a -G ca www-data
COPY --chown=www-data:www-data build/acme2certifier/acme_srv.cfg /var/www/acme2certifier/acme_srv/acme_srv.cfg
COPY --chown=www-data:www-data build/acme2certifier/kid_profiles.json /var/www/acme2certifier/examples/eab_handler/kid_profiles.json
COPY --chown=www-data:www-data build/acme2certifier/openssl_ca_handler.py /var/www/acme2certifier/examples/ca_handler/openssl_ca_handler.py
COPY --chown=www-data:www-data build/acme2certifier/renewalinfo.py /var/www/acme2certifier/acme_srv/renewalinfo.py

# Cleanup mirror configuration (restore public mirrors for published image)
RUN --mount=type=bind,from=mirror-scripts,source=cleanup-mirror-apt.sh,target=/tmp/cleanup-mirror-apt.sh \
    /bin/bash /tmp/cleanup-mirror-apt.sh

CMD ["/root/entrypoint.sh"]

EXPOSE 8888 8899
