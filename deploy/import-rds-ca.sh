#!/usr/bin/env bash
set -euo pipefail
# Creates a Java truststore from the current official AWS RDS CA bundle.
output=${1:-/etc/campusiq/rds-truststore.p12}
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
curl --fail --silent --show-error --location https://truststore.pki.rds.amazonaws.com/global/global-bundle.pem -o "$work/bundle.pem"
python3 - "$work" <<'PY'
import pathlib,sys
root=pathlib.Path(sys.argv[1]); text=(root/'bundle.pem').read_text()
blocks=text.split('-----END CERTIFICATE-----')
for i,block in enumerate(blocks):
    if '-----BEGIN CERTIFICATE-----' in block:
        (root/f'ca-{i}.pem').write_text(block.strip()+'\n-----END CERTIFICATE-----\n')
PY
for cert in "$work"/ca-*.pem; do
    keytool -importcert -noprompt -alias "$(basename "$cert" .pem)" -file "$cert" -keystore "$work/rds.p12" -storetype PKCS12 -storepass changeit >/dev/null
done
install -m 0644 "$work/rds.p12" "$output"
