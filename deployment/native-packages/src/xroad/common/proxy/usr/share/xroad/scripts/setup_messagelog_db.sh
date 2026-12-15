#!/bin/bash
if [[ -v XROAD_IGNORE_DATABASE_SETUP ]]; then
  echo >&2 "XROAD_IGNORE_DATABASE_SETUP set, ignoring database setup"
  exit 0
fi

source /usr/share/xroad/scripts/_setup_db.sh

# The message log database host is the first argument (Debian family) or XROAD_MESSAGELOG_DB_HOST_PORT (RPM).
# Without an answer, the message log follows the host of the serverconf database. A stored message log URL
# in db.properties wins over both.
answer="${1:-${XROAD_MESSAGELOG_DB_HOST_PORT:-}}"
if [[ -n "$answer" ]]; then
  default_host="$answer"
else
  serverconf_url=$(get_prop '/etc/xroad/db.properties' 'xroad.db.serverconf.hibernate.connection.url' '')
  default_host=$(resolve_db_host "$serverconf_url" "")
fi

setup_database "messagelog" "messagelog" "$default_host"
