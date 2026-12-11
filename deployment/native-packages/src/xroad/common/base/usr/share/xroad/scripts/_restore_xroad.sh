#!/bin/bash
# Script for restoring the database and configuration files of the X-Road system.
# The suitability of the backup file for a given server is determined by comparing
# the label of the backup tarball with the expected label constructed based on user
# input.
# This script should be invoked by the wrapper script installed at the server
# that is being backed up.

source /usr/share/xroad/scripts/_backup_restore_common.sh
[ -f /usr/share/xroad/scripts/_openbao.sh ] && source /usr/share/xroad/scripts/_openbao.sh

# XXX Keep the pre-restore database dump named just like the rest of the dumps.
# This allows the user to restore the pre-restore backup just like any other
# backup.
PRE_RESTORE_DATABASE_DUMP_FILENAME=${DATABASE_DUMP_FILENAME}
PRE_RESTORE_OPENBAO_DATABASE_DUMP_FILENAME=${OPENBAO_DATABASE_DUMP_FILENAME}
PRE_RESTORE_TARBALL_FILENAME="/var/lib/xroad/conf_prerestore_backup.tar"

RESTORE_DIR=/var/tmp/xroad/restore
TEMP_GPG_DIR=/var/tmp/xroad/gpgtmp
TEMP_TAR_FILE=${TEMP_GPG_DIR}/decrypted_temporary.tar
TEMP_GPG_STATUS=${TEMP_GPG_DIR}/gpg_status.tar

RESTORE_LOCK_FILENAME="/var/lib/xroad/restore_lock"
RESTORE_IN_PROGRESS_FILENAME="/var/lib/xroad/restore_in_progress"

THIS_FILE="$(pwd)/$0"
XROAD_SERVICES=

acquire_lock () {
    if [ "${FLOCKER}" != "$0" ] ; then
      exec env FLOCKER="$0" flock -n $RESTORE_LOCK_FILENAME "$0" "$@"
    fi
    touch "${RESTORE_IN_PROGRESS_FILENAME}"
}

check_is_correct_tarball () {
  if ! tar tf "${BACKUP_FILENAME}" > /dev/null; then
    die "Invalid tar archive in ${BACKUP_FILENAME}. Aborting restore!"
  fi
}

check_restore_options () {
  if ! tar tf "$BACKUP_FILENAME" var/lib/xroad/dbdump.dat &>/dev/null; then
    echo "The backup archive does not contain database dump. Skipping database restore."
    SKIP_DB_RESTORE=true
  fi

  if ! tar tf "$BACKUP_FILENAME" var/lib/xroad/openbao_dbdump.dat &>/dev/null || ! tar tf "$BACKUP_FILENAME" etc/openbao &>/dev/null; then
    echo "The backup archive does not contain OpenBao database dump or configuration. Skipping OpenBao restore."
    SKIP_OPENBAO_RESTORE=true
  fi
}

decrypt_tarball_if_encrypted () {
    if [[ $ENCRYPTED_BACKUP = true ]] ; then
      rm  -f ${TEMP_TAR_FILE}
      mkdir -p ${TEMP_GPG_DIR}
      GPG_FILENAME=${BACKUP_FILENAME}
      BACKUP_FILENAME=${TEMP_TAR_FILE}
      if [[ $SKIP_SIGNATURE_CHECK = true ]] ; then
        VERIFYARG=("--skip-verify")
      else
        VERIFYARG=("--status-file" "${TEMP_GPG_STATUS}")
      fi

      echo "Exctracting encrypted tarball to ${BACKUP_FILENAME}"
      # gpg --decrypt can also handle files that are only signed!
      if ! gpg --batch --no-tty --homedir /etc/xroad/gpghome --decrypt --output "${BACKUP_FILENAME}" "${VERIFYARG[@]}" "${GPG_FILENAME}" ; then
        die "Decrypting backup archive failed"
      fi
      # GPG happily decrypts encrypted files without signature and there is no way to force errors when file is not signed
      # so we have to parse gpg output to make sure that signature was indeed verified
      if [[ $SKIP_SIGNATURE_CHECK != true ]] ; then
        while IFS=' ' read -r prefix status lineend
        do
          # see gnupg/doc/DETAILS
          if [[ $status = GOODSIG ]] ; then
            SIGNATURE_VERIFY_SUCCESS=true
          fi
        done < $TEMP_GPG_STATUS
        if [[ $SIGNATURE_VERIFY_SUCCESS != true ]] ; then
          die "Could not verify archive signature"
        fi
      fi
    fi
}

check_tarball_label () {
  # Expecting the value has been validated and the error message has been given in
  # wrapper scripts.
  echo "CHECKING THE LABEL OF THE TAR ARCHIVE"
  if [[ $FORCE_RESTORE = true ]] ; then
    # In forced mode, the restore script can be run on blank systems as long as
    # the type of server matches that in the tarball label.
    local existing_label
    existing_label=$(tar tf ${BACKUP_FILENAME} | head -1)
    if [[ ${existing_label} != ${SERVER_TYPE}* ]] ; then
      die "The beginning of the label does not contain the correct server type"
    fi
  else
    if ! tar --test-label --file "${BACKUP_FILENAME}" --label "${TARBALL_LABEL}" ; then
      die "The expected label (${TARBALL_LABEL}) and the actual label of the" \
          "tarball ${BACKUP_FILENAME} do not match. Aborting restore!"
    fi
  fi
  echo "RESTORING CONFIGURATION FROM ${BACKUP_FILENAME}"
}

clear_shared_memory () {
  echo "CLEARING SHARED MEMORY"
  ipcrm -m "$(ipcs -m | grep xroad | awk '{print $2}')" 2>/dev/null || true
  ipcrm -s "$(ipcs -s | grep xroad | awk '{print $2}')" 2>/dev/null || true
}

select_commands () {
  if has_command initctl
  then
    STOP_CMD="initctl stop"
    START_CMD="initctl start"
  elif has_command systemctl
  then
    STOP_CMD="systemctl stop"
    START_CMD="systemctl start"
  else
    die "Cannot control X-Road services (initctl/systemctl not found). Aborting restore"
  fi
}

# supervisord lists a program inside a group only as "<group>:<program>"; map the plain
# backup.d name to that form. systemd and unlisted names keep the plain name.
resolve_service_name () {
  local plain="$1"
  if ! has_command initctl ; then
    echo "${plain}"
    return 0
  fi
  local line name
  while IFS= read -r line; do
    [[ -z "${line}" ]] && continue
    name=$(awk '{print $1}' <<<"${line}")
    if [[ "${name}" == "${plain}" || "${name}" == *":${plain}" ]] ; then
      echo "${name}"
      return 0
    fi
  done < <(initctl status 2>/dev/null)
  echo "${plain}"
}

stop_services () {
  echo "STOPPING REGISTERED SERVICES"
  select_commands
  local resolved_name stop_output
  files=("/etc/xroad/backup.d/"*)
  for ((i=${#files[@]}-1; i>=0; i--)); do
    if  [[ -f ${files[$i]} ]] ; then
      servicename=$(basename "${files[$i]}" | sed 's/.*_//')
      resolved_name=$(resolve_service_name "${servicename}")
      echo "${STOP_CMD}" "${resolved_name}"
      stop_output=$(${STOP_CMD} "${resolved_name}" 2>&1)
      if [[ $? -ne 0 && "${stop_output}" != *"not running"* ]] ; then
        die "Failed to stop ${resolved_name}: ${stop_output}"
      fi
      echo "${stop_output}"
    fi
  done
}

create_pre_restore_backup () {
  echo "CREATING PRE-RESTORE BACKUP"
  # we will run this through eval to get a multi-line list
  local backed_up_files_cmd="find /etc/xroad -not -path '/etc/xroad/postgresql/*' \
    -not -path '/etc/xroad/services/*.conf' -not -path '/etc/xroad/gpghome/*' \
    -not -path '/etc/xroad/secret-store/*' -not -path '/etc/xroad/secret-store-client-token' \
    -not -path '/etc/xroad/autologin' -type f; \
    find /etc/nginx/ -name \"*xroad*\""

  if [ -x "${DATABASE_BACKUP_SCRIPT}" ] ; then
    echo "Creating database dump to ${PRE_RESTORE_DATABASE_DUMP_FILENAME}"
    if ! ${DATABASE_BACKUP_SCRIPT} "${PRE_RESTORE_DATABASE_DUMP_FILENAME}" ; then
      # allow force restore even when schema does not exist
      if [[ $FORCE_RESTORE == true ]] ; then
        echo "Ignoring pre restore db backup errors"
      else
        die "Error occurred while creating pre-restore database backup" \
            "to ${PRE_RESTORE_DATABASE_DUMP_FILENAME}"
      fi
    fi
    backed_up_files_cmd="${backed_up_files_cmd}; echo ${PRE_RESTORE_DATABASE_DUMP_FILENAME}"
  else
    die "Failed to execute database backup script at ${DATABASE_BACKUP_SCRIPT} for" \
        "doing pre-restore backup"
  fi

  if [[ -n ${SKIP_OPENBAO_RESTORE} && ${SKIP_OPENBAO_RESTORE} = true ]] ; then
    echo "SKIPPING OPENBAO PRE RESTORE BACKUP"
  else
    if [[ -d /etc/openbao ]] ; then
      backed_up_files_cmd="${backed_up_files_cmd}; find /etc/openbao -not -path /etc/openbao/unseal-keys -not -path /etc/openbao/root-token -type f"
    fi
    if [ -x "${OPENBAO_DATABASE_BACKUP_SCRIPT}" ] ; then
      echo "Creating OpenBao database dump to ${PRE_RESTORE_OPENBAO_DATABASE_DUMP_FILENAME}"
      if ! $OPENBAO_DATABASE_BACKUP_SCRIPT "$PRE_RESTORE_OPENBAO_DATABASE_DUMP_FILENAME"; then
        if [[ $FORCE_RESTORE == true ]] ; then
          echo "Ignoring pre restore Openbao db backup errors"
        else
          die "Error occurred while creating pre-restore Openbao database backup" \
              "to ${PRE_RESTORE_OPENBAO_DATABASE_DUMP_FILENAME}"
        fi
      fi
      backed_up_files_cmd="${backed_up_files_cmd}; echo ${PRE_RESTORE_OPENBAO_DATABASE_DUMP_FILENAME}"
    else
      die "Failed to execute OpenBao database backup script at ${OPENBAO_DATABASE_BACKUP_SCRIPT} for" \
          "doing pre-restore backup"
    fi
  fi

  CONF_FILE_LIST=$(eval "${backed_up_files_cmd}" | without_mounted_paths)

  echo "Creating pre-restore backup archive to ${PRE_RESTORE_TARBALL_FILENAME}:"
  if ! tar --create -v \
    --label "${TARBALL_LABEL}" --file ${PRE_RESTORE_TARBALL_FILENAME} -T  <(echo "${CONF_FILE_LIST}") ; then
    die "Creating pre-restore backup archive to ${PRE_RESTORE_TARBALL_FILENAME} failed"
  fi
}

without_mounted_paths () {
  awk -v mounts="$(mounts_below_etc_xroad)" '
    BEGIN { n = split(mounts, m, "\n") }
    { for (i = 1; i <= n; i++) if ($0 == m[i] || index($0, m[i] "/") == 1) next; print }'
}

drop_mounted_paths_from_restore_dir () {
  local mount_point
  while IFS= read -r mount_point; do
    echo "Keeping mounted ${mount_point}"
    rm -rf "${RESTORE_DIR:?}${mount_point}"
  done < <(mounts_below_etc_xroad)
}

remove_old_existing_files () {
  if [[ $SKIP_REMOVAL != true ]] ; then
    echo "Removing old existing files"
    if ! echo "$CONF_FILE_LIST" | xargs -I {} rm {} ; then
      die "Failed to remove files before restore"
    fi
  else
    echo "Skipping existing file removal"
  fi
}

setup_tmp_restore_dir() {
  rm -rf ${RESTORE_DIR}
  mkdir -p ${RESTORE_DIR}
}

extract_to_tmp_restore_dir () {
  # Restore to temporary directory and fix permissions before copying
  # etc/xroad is always included in the backup, etc/nginx only when backup is for CS
  tar xfv ${BACKUP_FILENAME} -C ${RESTORE_DIR} --exclude="services/*.conf" --exclude="gpghome/*" etc/xroad || die "Extracting etc/xroad failed"
  drop_mounted_paths_from_restore_dir

  # An archive made before these paths were excluded from backups can still carry them;
  # never let a restore put them back on the server.
  rm -f "${RESTORE_DIR}/etc/xroad/secret-store-client-token" "${RESTORE_DIR}/etc/xroad/autologin"

  if tar -tf ${BACKUP_FILENAME} etc/nginx >/dev/null 2>&1; then
    echo "Extracting tar archive to etc/nginx"
    tar xfv ${BACKUP_FILENAME} -C ${RESTORE_DIR} etc/nginx || die "Extracting etc/nginx failed"
  else
    echo "No etc/nginx in backup"
  fi

  # dbdump is optional
  if [[ $SKIP_DB_RESTORE != true ]] ; then
    tar xfv ${BACKUP_FILENAME} -C ${RESTORE_DIR} var/lib/xroad/dbdump.dat
  fi

  # OpenBao is optional
  if [[ $SKIP_OPENBAO_RESTORE != true ]] ; then
    tar xfv ${BACKUP_FILENAME} -C ${RESTORE_DIR} etc/openbao || die "Extracting etc/openbao failed"
    tar xfv ${BACKUP_FILENAME} -C ${RESTORE_DIR} var/lib/xroad/openbao_dbdump.dat
  fi

  # keep existing db.properties
  if [ -f /etc/xroad/db.properties ]
  then
      mv ${RESTORE_DIR}/etc/xroad/db.properties ${RESTORE_DIR}/etc/xroad/db.properties.restored
      cp /etc/xroad/db.properties ${RESTORE_DIR}/etc/xroad/db.properties
  fi
  # keep existing db_libpq.env
  if [ -f /etc/xroad/db_libpq.env ] && [ -f ${RESTORE_DIR}/etc/xroad/db_libpq.env ]
  then
      mv ${RESTORE_DIR}/etc/xroad/db_libpq.env ${RESTORE_DIR}/etc/xroad/db_libpq.env.restored
      cp /etc/xroad/db_libpq.env ${RESTORE_DIR}/etc/xroad/db_libpq.env
  fi
  # keep existing xroad.properties
  if [ -f /etc/xroad/xroad.properties ]
  then
      cp /etc/xroad/xroad.properties ${RESTORE_DIR}/etc/xroad/xroad.properties
  fi
  chown -R xroad:xroad ${RESTORE_DIR}/*

  if [[ -d "${RESTORE_DIR}/etc/openbao" ]]; then
    chown -R openbao:xroad ${RESTORE_DIR}/etc/openbao

    # keep existing unseal-keys and root token
    if [[ -f /etc/openbao/root-token ]]; then
        cp /etc/openbao/root-token ${RESTORE_DIR}/etc/openbao/root-token
    fi
    if [[ -f /etc/openbao/unseal-keys ]]; then
        cp /etc/openbao/unseal-keys ${RESTORE_DIR}/etc/openbao/unseal-keys
    fi
    if [[ -f /etc/openbao/xroad-openbao.env ]]; then
        mv ${RESTORE_DIR}/etc/openbao/xroad-openbao.env ${RESTORE_DIR}/etc/openbao/xroad-openbao.env.restored
        cp /etc/openbao/xroad-openbao.env ${RESTORE_DIR}/etc/openbao/xroad-openbao.env
    fi

    chown openbao:xroad ${RESTORE_DIR}/etc/openbao/xroad-openbao.env
    chmod 640 ${RESTORE_DIR}/etc/openbao/xroad-openbao.env
  fi

  # reset permissions of all files to fixed, "safe" values
  chmod -R a-x,o=,u=rwX,g-w,g+X "$RESTORE_DIR"
}

restore_configuration_files () {
  echo "RESTORING CONFIGURATION FROM ${BACKUP_FILENAME}"
  echo "Restoring files:"
  # restore files
  Z=""
  if cp --help | grep -q "\-Z"; then
    Z="-Z"
  fi

  cp -v -a ${Z} ${RESTORE_DIR}/etc/xroad -t /etc
  cp -v -r ${Z} ${RESTORE_DIR}/etc/nginx -t /etc
  if [[ $SKIP_DB_RESTORE != true ]] ; then
    cp -v -a ${Z} ${RESTORE_DIR}/var/lib/xroad/dbdump.dat -t /var/lib/xroad/
  fi
}

restore_database () {
  if [[ -n ${SKIP_DB_RESTORE} && ${SKIP_DB_RESTORE} = true ]] ; then
    echo "SKIPPING DB RESTORE AS REQUESTED"
  else
    if [[ -x ${DATABASE_RESTORE_SCRIPT} && -e ${DATABASE_DUMP_FILENAME} ]] ; then
      echo "RESTORING DATABASE FROM ${DATABASE_DUMP_FILENAME}"
      if [[ $FORCE_RESTORE == true ]] ; then
        RESTORE_FLAGS=-F
      fi
      if ! ${DATABASE_RESTORE_SCRIPT} ${RESTORE_FLAGS} "${DATABASE_DUMP_FILENAME}" 1>/dev/null; then
        die "Failed to restore database!"
      fi
    else
      die "Failed to execute database restore script at ${DATABASE_RESTORE_SCRIPT}"
    fi
  fi
}

restore_openbao () {
  if [[ -n ${SKIP_OPENBAO_RESTORE} && ${SKIP_OPENBAO_RESTORE} = true ]] ; then
    echo "SKIPPING OPENBAO RESTORE AS REQUESTED"
  else
    # Restore configuration
    Z=""
    if cp --help | grep -q "\-Z"; then
      Z="-Z"
    fi
    cp -v -a ${Z} ${RESTORE_DIR}/etc/openbao -t /etc

    # Restore database
    cp -v -a ${Z} ${RESTORE_DIR}/var/lib/xroad/openbao_dbdump.dat -t /var/lib/xroad/
    if [[ -x ${OPENBAO_DATABASE_RESTORE_SCRIPT} && -e ${OPENBAO_DATABASE_DUMP_FILENAME} ]] ; then
      echo "RESTORING OPENBAO DATABASE FROM ${OPENBAO_DATABASE_DUMP_FILENAME}"
      if [[ $FORCE_RESTORE == true ]] ; then
        RESTORE_FLAGS=-F
      fi
      if ! ${OPENBAO_DATABASE_RESTORE_SCRIPT} ${RESTORE_FLAGS} "${OPENBAO_DATABASE_DUMP_FILENAME}" 1>/dev/null; then
        die "Failed to restore OpenBao database!"
      fi
    else
      die "Failed to execute database restore script at ${OPENBAO_DATABASE_RESTORE_SCRIPT}"
    fi
  fi
}

remove_tmp_files() {
  rm -f "${RESTORE_IN_PROGRESS_FILENAME}"
  rm -rf "${RESTORE_DIR}"
  rm -rf "${TEMP_GPG_DIR}"
}

restart_services () {
  echo "RESTARTING REGISTERED SERVICES"
  local resolved_name start_failed=false
  for entry in "/etc/xroad/backup.d/"* ; do
    if  [[ -f ${entry} ]] ; then
      servicename=$(basename "$entry" | sed 's/.*_//')
      resolved_name=$(resolve_service_name "${servicename}")
      echo "${START_CMD}" "${resolved_name}"
      if ! ${START_CMD} "${resolved_name}" ; then
        echo "Failed to start ${resolved_name}" >&2
        start_failed=true
      fi

      # Unseal OpenBao after it has been started
      if [[ "$servicename" == "openbao" ]]; then
        BAO_ADDR=${BAO_ADDR:-https://127.0.0.1:8200}
        /usr/share/xroad/scripts/secret-store-unseal.sh
        if is_sealed "$BAO_ADDR"; then sealed_rc=0; else sealed_rc=$?; fi
        if [[ "$sealed_rc" -ne 1 ]]; then
          echo "OpenBao is still sealed or its seal status is unknown after the restore" >&2
          exit 1
        fi

        # The restored OpenBao storage may not know the server's current client token
        # (for example when the token was issued after the backup was taken). Run the
        # secret store setup before any other X-Road service starts, so that none of
        # them can start with an invalid token. Skip it when this restore did not
        # restore the OpenBao storage: the live token already matches it.
        if [[ ${SKIP_OPENBAO_RESTORE} != true ]] ; then
          echo "RUNNING OPENBAO SECRET STORE SETUP"
          if ! systemctl restart xroad-secret-store-local.service; then
            journalctl --no-pager -u xroad-secret-store-local.service -n 50
            echo "OpenBao secret store setup failed; aborting restore before starting the X-Road services" >&2
            exit 1
          fi
        else
          echo "SKIPPING OPENBAO SECRET STORE SETUP"
        fi
      fi
    fi
  done
  if [[ "${start_failed}" == true ]]; then
    exit 1
  fi
}

while getopts ":RFSOt:i:s:n:f:bEN" opt ; do
  case ${opt} in
    R)
      SKIP_REMOVAL=true
      ;;
    F)
      FORCE_RESTORE=true
      ;;
    S)
      SKIP_DB_RESTORE=true
      ;;
    O)
      SKIP_OPENBAO_RESTORE=true
      ;;
    t)
      SERVER_TYPE=$OPTARG
      ;;
    i)
      INSTANCE_ID=$OPTARG
      ;;
    s)
      SECURITY_SERVER_ID=$OPTARG
      ;;
    n)
      CENTRAL_SERVER_HA_NODE_NAME=$OPTARG
      ;;
    f)
      BACKUP_FILENAME=$OPTARG
      ;;
    b)
      USE_BASE_64=true
      ;;
    E)
      ENCRYPTED_BACKUP=true
      ;;
    N)
      SKIP_SIGNATURE_CHECK=true
      ;;
    \?)
      echo "Invalid option $OPTARG -- did you use the correct wrapper script?"
      exit 2
      ;;
    :)
      echo "Option -$OPTARG requires an argument -- did you use the correct wrapper script?"
      exit 2
  esac
done

trap remove_tmp_files EXIT

acquire_lock "$@"
check_server_type
decrypt_tarball_if_encrypted
check_is_correct_tarball
check_restore_options
make_tarball_label
check_tarball_label
clear_shared_memory
stop_services
create_pre_restore_backup
setup_tmp_restore_dir
extract_to_tmp_restore_dir
remove_old_existing_files
restore_configuration_files
restore_database
restore_openbao
restart_services

# vim: ts=2 sw=2 sts=2 et filetype=sh
