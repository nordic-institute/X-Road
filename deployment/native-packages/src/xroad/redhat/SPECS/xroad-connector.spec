%include %{_specdir}/common.inc
# produce .elX dist tag on both centos and redhat
%define dist %(/usr/lib/rpm/redhat/dist.sh)

Name:               xroad-connector
Version:            %{xroad_version}
# release tag, e.g. 0.201508070816.el7 for snapshots and 1.el7 (for final releases)
Release:            %{rel}%{?snapshot}%{?dist}
Summary:            X-Road Connector
BuildArch:          noarch
Group:              Applications/Internet
License:            MIT
Obsoletes:          xroad-securityserver < %{version}-%{release}
Provides:           xroad-securityserver = %{version}-%{release}
Requires:           xroad-proxy = %version-%release
Requires:           xroad-proxy-ui-api = %version-%release
Requires:           xroad-monitor = %version-%release
Requires:           xroad-auxiliary-service = %version-%release
Requires:           xroad-message-log-archiver = %version-%release
Requires:           xroad-ds-control-plane = %version-%release
Requires:           xroad-ds-identity-hub = %version-%release
Conflicts:          xroad-centralserver

%description
This is meta package of X-Road Connector

%clean

%prep

%build

%install

%files

%pre -p /bin/bash
%upgrade_check

%post

%changelog
