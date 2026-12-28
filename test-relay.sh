#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p tmp
umask 077
t=$(mktemp -d "$PWD/tmp/relay-XXXXXX")
trap 'if [[ -n "${pid:-}" ]]; then kill "$pid" 2>/dev/null || true; fi; rm -rf "$t"' EXIT
openssl req -new -x509 -newkey rsa:2048 -nodes -keyout "$t/key.pem" -out "$t/crt.pem" -days 1 -subj /CN=localhost -addext subjectAltName=DNS:localhost 2>/dev/null
keytool -importcert -alias test -noprompt -file "$t/crt.pem" -keystore "$t/test.p12" -storepass ephemeral -storetype PKCS12 >/dev/null
python3 server/pijar.py --port 0 --cert "$t/crt.pem" --key "$t/key.pem" > "$t/port" &
pid=$!
for i in {1..100};do [[ ! -s "$t/port" ]] || break;sleep .05;done
java -Djavax.net.ssl.trustStore="$t/test.p12" -Djavax.net.ssl.trustStorePassword=ephemeral -cp tmp/test id.pijar.game.RelayTest "$(cat "$t/port")"
