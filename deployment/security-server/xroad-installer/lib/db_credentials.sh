#!/bin/bash

# Credential file of a shared Security Server database. The first node of a cluster exports it,
# a node that joins reads it. One KEY=value line per key below, no other line.
#
# Expects lib/common.sh to be sourced.

DB_CREDENTIAL_DATABASES=(serverconf ds-control-plane ds-identity-hub)
DB_CREDENTIAL_DB_PROPERTIES="/etc/xroad/db.properties"

# Prints the properties file that holds the database administrator credentials, the one the setup scripts use.
db_credential_root_properties() {
  if [[ -f /etc/xroad/xroad.properties ]]; then
    echo /etc/xroad/xroad.properties
  else
    echo /etc/xroad.properties
  fi
}

# Prints one line per credential: the key of the credential file, the properties file (db or root) and the property.
# The keys of one database are <DATABASE>_URL, _USER, _PASSWORD, _SCHEMA, _ADMIN_USER and _ADMIN_PASSWORD,
# with the database name in upper case and hyphens replaced by underscores.
db_credential_table() {
  local database label prefix
  for database in "${DB_CREDENTIAL_DATABASES[@]}"; do
    label="${database^^}"
    label="${label//-/_}"
    prefix="xroad.db.${database}.hibernate"
    printf '%s %s %s\n' \
      "${label}_URL" db "${prefix}.connection.url" \
      "${label}_USER" db "${prefix}.connection.username" \
      "${label}_PASSWORD" db "${prefix}.connection.password" \
      "${label}_SCHEMA" db "${prefix}.hikari.dataSource.currentSchema" \
      "${label}_ADMIN_USER" root "${database}.database.admin_user" \
      "${label}_ADMIN_PASSWORD" root "${database}.database.admin_password"
  done
}

# Reads a credential file into the associative array DB_CREDENTIALS, key to value.
# Treats the file as untrusted input: it is never sourced, and a line is data. The file must be a regular file,
# owned by root, with mode 600, and hold each expected key once, with a value, and no other line.
# Returns 1 and logs the reason when it does not. The log never holds a value or a line of the file.
# Args: file.
read_db_credential_file() {
  local file="$1"
  local line key value owner mode line_number=0 invalid=false
  local -A expected=()
  local -r line_pattern='^([A-Z0-9_]+)=(.+)$'

  declare -gA DB_CREDENTIALS=()

  if [[ ! -e "$file" ]]; then
    log_error "Credential file $file not found"
    return 1
  fi
  if [[ -L "$file" || ! -f "$file" ]]; then
    log_error "Credential file $file must be a regular file, not a link or another file type"
    return 1
  fi
  read -r owner mode < <(stat -c '%u %a' -- "$file")
  if [[ "$owner" != 0 ]]; then
    log_error "Credential file $file must be owned by root"
    return 1
  fi
  if [[ "$mode" != 600 ]]; then
    log_error "Credential file $file must have mode 600"
    return 1
  fi

  while read -r key _; do
    expected["$key"]=1
  done < <(db_credential_table)

  while IFS= read -r line || [[ -n "$line" ]]; do
    line_number=$((line_number + 1))
    if [[ ! "$line" =~ $line_pattern ]]; then
      log_error "Credential file $file: line $line_number is not a KEY=value line"
      invalid=true
    else
      key="${BASH_REMATCH[1]}"
      value="${BASH_REMATCH[2]}"
      if [[ -z "${expected[$key]+set}" ]]; then
        log_error "Credential file $file: line $line_number has a key that is not one of the credential keys"
        invalid=true
      elif [[ -v "DB_CREDENTIALS[$key]" ]]; then
        log_error "Credential file $file: the key $key appears twice"
        invalid=true
      elif crudini_get_alters_value "$value"; then
        log_error "Credential file $file: crudini would read the value of $key back changed, because it has a line break, starts or ends with whitespace, or has whitespace before a semicolon"
        invalid=true
      else
        DB_CREDENTIALS["$key"]="$value"
      fi
    fi
  done <"$file"

  for key in "${!expected[@]}"; do
    if [[ ! -v "DB_CREDENTIALS[$key]" ]]; then
      log_error "Credential file $file: the key $key is missing"
      invalid=true
    fi
  done

  if [[ "$invalid" == true ]]; then
    DB_CREDENTIALS=()
    return 1
  fi
}
