%include %{_specdir}/common.inc
# produce .elX dist tag on both centos and redhat
%define dist %(/usr/lib/rpm/redhat/dist.sh)

Name:               xroad-secret-store-local
BuildArch:          noarch
Version:            %{xroad_version}
# release tag, e.g. 0.201508070816.el7 for snapshots and 1.el7 (for final releases)
Release:            %{rel}%{?snapshot}%{?dist}
Summary:            Meta-package for local secret store dependencies
Group:              Applications/Internet
License:            MIT
Requires:           jq, openbao >= 2.7.0
Requires:           xroad-database >= %version-%release, xroad-database <= %version-%{release}.1
Conflicts:          xroad-secret-store-remote

%description
Installs OpenBao locally and automatically provisions it to align with X-Road

%clean
rm -rf %{buildroot}

%prep

%build

%install
mkdir -p %{buildroot}%{_unitdir}/openbao.service.d
mkdir -p %{buildroot}/usr/share/doc/%{name}
mkdir -p %{buildroot}/usr/share/xroad/scripts/
mkdir -p %{buildroot}/usr/share/xroad/openbao/
mkdir -p %{buildroot}/etc/xroad/services/
mkdir -p %{buildroot}/etc/xroad/backup.d

cp -p %{_sourcedir}/secret-store-local/xroad-secret-store-local.service %{buildroot}%{_unitdir}
cp -p %{srcdir}/common/secret-store-local/usr/lib/systemd/system/openbao.service.d/xroad.conf %{buildroot}%{_unitdir}/openbao.service.d/
cp -p %{srcdir}/common/secret-store-local/etc/xroad/services/secret-store-local.conf %{buildroot}/etc/xroad/services/
cp -p %{srcdir}/common/secret-store-local/etc/xroad/backup.d/??_openbao %{buildroot}/etc/xroad/backup.d/
cp -p %{srcdir}/common/secret-store-local/usr/share/xroad/scripts/* %{buildroot}/usr/share/xroad/scripts/
cp -p %{srcdir}/common/secret-store-local/usr/share/xroad/openbao/xroad-openbao.hcl %{buildroot}/usr/share/xroad/openbao/
cp -p %{srcdir}/../../../../src/LICENSE.txt %{buildroot}/usr/share/doc/%{name}/LICENSE.txt
cp -p %{srcdir}/../../../../src/3RD-PARTY-NOTICES.txt %{buildroot}/usr/share/doc/%{name}/3RD-PARTY-NOTICES.txt

%files
%defattr(0640,xroad,xroad,0751)
%attr(0440,xroad,xroad) %config /etc/xroad/backup.d/??_openbao
%attr(644,root,root) %{_unitdir}/xroad-secret-store-local.service
%dir %attr(755,root,root) %{_unitdir}/openbao.service.d
%attr(644,root,root) %{_unitdir}/openbao.service.d/xroad.conf
%config /etc/xroad/services/secret-store-local.conf
%attr(554,root,xroad) /usr/share/xroad/scripts/secret-store-generate-tls-certificate.sh
%attr(554,root,xroad) /usr/share/xroad/scripts/secret-store-install-tls-trust.sh
%attr(554,root,xroad) /usr/share/xroad/scripts/_openbao.sh
%attr(554,root,xroad) /usr/share/xroad/scripts/_openbao_env.sh
%attr(554,root,xroad) /usr/share/xroad/scripts/secret-store-init.sh
%attr(554,root,xroad) /usr/share/xroad/scripts/secret-store-unseal.sh
%attr(755,root,root) /usr/share/xroad/scripts/secret-store-server.sh
%attr(554,root,xroad) /usr/share/xroad/scripts/secret-store-init-db.sh
%attr(554,root,xroad) /usr/share/xroad/scripts/secret-store-cluster-config.sh
%attr(554,root,xroad) /usr/share/xroad/scripts/backup_openbao_db.sh
%attr(554,root,xroad) /usr/share/xroad/scripts/restore_openbao_db.sh
%dir %attr(755,root,root) /usr/share/xroad/openbao
%attr(644,root,root) /usr/share/xroad/openbao/xroad-openbao.hcl
%doc /usr/share/doc/%{name}/LICENSE.txt
%doc /usr/share/doc/%{name}/3RD-PARTY-NOTICES.txt

%pre

%upgrade_check


%post
systemctl daemon-reload

if [ $1 -eq 1 ]; then  # $1 == 1 means fresh install, $1 == 2 means upgrade
    if ! /usr/share/xroad/scripts/secret-store-init-db.sh; then
        echo "OpenBao database setup failed, OpenBao is not configured or started. Fix the error above, then run:"
        echo "  /usr/share/xroad/scripts/secret-store-init-db.sh"
        echo "  /usr/share/xroad/scripts/secret-store-cluster-config.sh"
        echo "  systemctl enable --now openbao.service xroad-secret-store-local.service"
        exit 1
    fi

    /usr/share/xroad/scripts/secret-store-cluster-config.sh

    # Enable and start service
    if ! systemctl enable openbao.service; then
        echo "Failed to enable OpenBao service"
        exit 1
    fi

    if ! systemctl restart openbao.service; then
        echo "Failed to restart OpenBao service"
        exit 1
    fi

    echo "Initializing OpenBao.."
    systemctl enable xroad-secret-store-local.service
    systemctl start xroad-secret-store-local.service
else
    echo "Upgrade detected, skipping initialization; rerunning the OpenBao setup"
    systemctl restart xroad-secret-store-local.service ||
        echo "OpenBao setup failed, see: systemctl status xroad-secret-store-local.service"
fi

%postun
systemctl daemon-reload || :
if [ $1 -eq 0 ]; then
    rm -f /etc/xroad-secret-store/node.hcl
    rmdir --ignore-fail-on-non-empty /etc/xroad-secret-store || :
fi
