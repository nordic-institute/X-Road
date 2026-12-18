%include %{_specdir}/common.inc
# do not repack jars
%define __jar_repack %{nil}
# produce .elX dist tag on both centos and redhat
%define dist %(/usr/lib/rpm/redhat/dist.sh)

Name:               xroad-proxy
BuildArch:          noarch
Version:            %{xroad_version}
# release tag, e.g. 0.201508070816.el7 for snapshots and 1.el7 (for final releases)
Release:            %{rel}%{?snapshot}%{?dist}
Summary:            X-Road security server
Group:              Applications/Internet
License:            MIT
BuildRequires:      systemd
Requires(post):     systemd
Requires(post):     /usr/sbin/semanage, /usr/sbin/setsebool
Requires(preun):    systemd
Requires(postun):   systemd
Requires:           net-tools, tar
Requires:           xroad-base = %version-%release, xroad-confclient = %version-%release, xroad-signer = %version-%release, rsyslog
Requires:           xroad-database >= %version-%release, xroad-database <= %version-%{release}.1
Obsoletes:          xroad-addon-messagelog < 8.0.0
Obsoletes:          xroad-addon-metaservices < 8.0.0
Obsoletes:          xroad-addon-proxymonitor < 8.0.0
Obsoletes:          xroad-addon-wsdlvalidator < 8.0.0
Obsoletes:          xroad-addon-opmonitoring < 8.0.0
Conflicts:          xroad-addon-messagelog
Conflicts:          xroad-addon-metaservices
Conflicts:          xroad-addon-proxymonitor
Conflicts:          xroad-addon-wsdlvalidator
Conflicts:          xroad-addon-opmonitoring

%define src %{_topdir}/..

%description
X-Road security server programs and utilities

%prep
rm -rf proxy
cp -a %{srcdir}/common/proxy .

%build

%install
cd proxy
cp -a * %{buildroot}

mkdir -p %{buildroot}%{_unitdir}
mkdir -p %{buildroot}%{_bindir}
mkdir -p %{buildroot}/usr/share/xroad/jlib
mkdir -p %{buildroot}/usr/share/xroad/jlib/proxy
mkdir -p %{buildroot}/usr/share/xroad/scripts
mkdir -p %{buildroot}/etc/xroad
mkdir -p %{buildroot}/etc/xroad/conf.d
mkdir -p %{buildroot}/etc/rsyslog.d
mkdir -p %{buildroot}/etc/pam.d
mkdir -p %{buildroot}/usr/share/xroad/jlib/webapps
mkdir -p %{buildroot}/usr/share/xroad/bin
mkdir -p %{buildroot}/etc/logrotate.d
mkdir -p %{buildroot}/usr/share/doc/%{name}
mkdir -p %{buildroot}/etc/xroad/backup.d

cp -p %{_sourcedir}/proxy/xroad-add-admin-user.sh %{buildroot}/usr/share/xroad/bin/
cp -p %{_sourcedir}/proxy/xroad.pam %{buildroot}/etc/pam.d/xroad
cp -p %{_sourcedir}/proxy/xroad-*.service %{buildroot}%{_unitdir}
cp -p -r %{srcdir}/../../../../src/service/proxy/proxy-application/build/quarkus-app/* %{buildroot}/usr/share/xroad/jlib/proxy
cp -p %{srcdir}/default-configuration/rsyslog.d/* %{buildroot}/etc/rsyslog.d/
cp -p %{srcdir}/ubuntu/generic/xroad-proxy.logrotate %{buildroot}/etc/logrotate.d/xroad-proxy
cp -p %{srcdir}/../../../../src/LICENSE.txt %{buildroot}/usr/share/doc/%{name}/LICENSE.txt
cp -p %{srcdir}/../../../../src/3RD-PARTY-NOTICES.txt %{buildroot}/usr/share/doc/%{name}/3RD-PARTY-NOTICES.txt
cp -p %{srcdir}/../../../../CHANGELOG.md %{buildroot}/usr/share/doc/%{name}/CHANGELOG.md
cp -p %{srcdir}/common/proxy/etc/xroad/backup.d/??_xroad-proxy %{buildroot}/etc/xroad/backup.d/

ln -s /usr/share/xroad/jlib/proxy/quarkus-run.jar %{buildroot}/usr/share/xroad/jlib/proxy.jar
ln -s /usr/share/xroad/bin/xroad-add-admin-user.sh %{buildroot}/usr/bin/xroad-add-admin-user

%clean
rm -rf %{buildroot}

%files
%defattr(0640,xroad,xroad,0751)
%config /etc/xroad/services/proxy.conf

%config(noreplace) %attr(644,root,root) /etc/pam.d/xroad
%attr(0440,xroad,xroad) %config /etc/xroad/backup.d/??_xroad-proxy

%defattr(-,root,root,-)
%attr(644,root,root) %{_unitdir}/xroad-proxy.service

%config %attr(644,root,root) /etc/logrotate.d/xroad-proxy
%config %attr(644,root,root) /etc/rsyslog.d/40-xroad.conf
%config %attr(644,root,root) /etc/rsyslog.d/90-udp.conf
%config %attr(644,root,root) /etc/sudoers.d/xroad-proxy

%attr(550,root,xroad) /usr/share/xroad/bin/xroad-proxy
%attr(540,root,root) /usr/share/xroad/bin/xroad-add-admin-user.sh
%attr(540,root,root) /usr/share/xroad/scripts/setup_serverconf_db.sh
%attr(540,root,root) /usr/share/xroad/scripts/setup_messagelog_db.sh

/usr/bin/xroad-add-admin-user
/usr/share/xroad/db/backup_and_remove_non-member_permissions.sh
/usr/share/xroad/jlib/proxy.jar
/usr/share/xroad/jlib/proxy/
/usr/share/xroad/scripts/proxy_memory_helper.sh
/usr/share/xroad/scripts/read_serverconf_db_properties.sh
%doc /usr/share/doc/%{name}/LICENSE.txt
%doc /usr/share/doc/%{name}/3RD-PARTY-NOTICES.txt
%doc /usr/share/doc/%{name}/CHANGELOG.md

%pre -p /bin/bash
%upgrade_check

mkdir -p %{_localstatedir}/lib/rpm-state/%{name}
if systemctl is-active %{name} &> /dev/null; then
  touch "%{_localstatedir}/lib/rpm-state/%{name}/active"
fi

if [ $1 -gt 1 ] ; then
    # upgrade
    # remove the previous port forwarding rules (if any)
    if [ -e /etc/sysconfig/xroad-proxy ]; then
        source /etc/sysconfig/xroad-proxy
    fi

    rpm -q xroad-proxy --queryformat="%%{version}" &> %{_localstatedir}/lib/rpm-state/%{name}/prev-version
fi

%define execute_init_or_update_resources()                                            \
    echo "Update resources: DB";                                                      \
    rc=0;                                                                             \
    for db_script in setup_serverconf_db.sh setup_messagelog_db.sh; do                \
        "/usr/share/xroad/scripts/$db_script" || rc=$?;                               \
    done;                                                                             \
                                                                                      \
    echo "Update resources: TLS identity";                                            \
    /usr/share/xroad/scripts/write_tls_config.sh setup_default proxy || rc=$?;        \
                                                                                      \
    if [ -x %{_bindir}/systemctl ]; then                                              \
        %{_bindir}/systemctl daemon-reload;                                           \
        %{_bindir}/systemctl try-restart rsyslog.service                              \
    fi;                                                                               \
    exit $rc

%post -p /bin/bash
%systemd_post xroad-proxy.service

if [ $1 -eq 1 ] ; then
    # Initial installation
    if ! grep -qs DISABLE_PORT_REDIRECT /etc/sysconfig/xroad-proxy; then
      cat <<"EOF" >>/etc/sysconfig/xroad-proxy
# Setting DISABLE_PORT_REDIRECT to false enables iptables port redirection (default: disabled)
# DISABLE_PORT_REDIRECT=true
EOF
    fi
fi

if [ $1 -gt 1 ] ; then
    # upgrade
    if [ ! -e /etc/sysconfig/xroad-proxy ]; then
        echo 'DISABLE_PORT_REDIRECT=false' >>/etc/sysconfig/xroad-proxy
    fi
fi

mkdir -p /var/spool/xroad; chown xroad:xroad /var/spool/xroad
mkdir -p /var/cache/xroad; chown xroad:xroad /var/cache/xroad
mkdir -p /etc/xroad/globalconf; chown xroad:xroad /etc/xroad/globalconf

%preun
%systemd_preun xroad-proxy.service

%postun
%systemd_postun_with_restart xroad-proxy.service xroad-confclient.service rsyslog.service

%posttrans -p /bin/bash
%execute_init_or_update_resources

%changelog
