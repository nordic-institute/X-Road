#!/bin/bash

if [[ -v XROAD_IGNORE_DATABASE_SETUP ]]; then
  echo >&2 "XROAD_IGNORE_DATABASE_SETUP set, ignoring database setup"
  exit 0
fi

source /usr/share/xroad/scripts/_setup_db.sh

default_host=$(get_default_db_host "$1" 'xroad.db.ds-control-plane.hibernate.connection.url')

setup_database "ds-control-plane" "ds-control-plane" "$default_host"

db_properties=/etc/xroad/db.properties
url_key="xroad.db.ds-control-plane.hibernate.connection.url"
url=$(get_prop "$db_properties" "$url_key" '')
if [[ ! -w "$db_properties" ]]; then
    echo >&2 "$db_properties is not writable, skipping currentSchema setup"
elif [[ -n "$url" && "$url" != *currentSchema=* ]]; then
    schema=$(get_prop "$db_properties" "xroad.db.ds-control-plane.hibernate.hikari.dataSource.currentSchema" 'ds-control-plane')
    schema="${schema%%,*}"
    separator="$([[ "$url" == *"?"* ]] && echo "&" || echo "?")"
    crudini --set "$db_properties" '' "$url_key" "${url}${separator}currentSchema=${schema}"
fi
