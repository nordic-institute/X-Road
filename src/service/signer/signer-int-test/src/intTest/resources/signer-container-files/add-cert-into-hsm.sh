#!/bin/bash
set -euo pipefail

cd /tmp
openssl genrsa -out token-only-key.pem 2048
openssl req -new -x509 -key token-only-key.pem -out token-only-cert.pem -subj "/CN=example.com" -days 365
openssl x509 -in token-only-cert.pem -outform DER -out token-only-cert.der
pkcs11-tool --module /usr/lib/softhsm/libsofthsm2.so --token x-road-softhsm2 --pin 1234 --write-object token-only-cert.der --type cert --label "tokenOnlyCert" --id "$1"
