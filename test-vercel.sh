#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
umask 077
mkdir -p tmp
t=$(mktemp -d "$PWD/tmp/cloud-XXXXXX")
trap 'if [[ -n "${pid:-}" ]];then kill "$pid" 2>/dev/null||true;fi;if [[ -n "${cache:-}" ]];then kill "$cache" 2>/dev/null||true;fi;rm -rf "$t"' EXIT
openssl req -new -x509 -newkey rsa:2048 -nodes -keyout "$t/key.pem" -out "$t/crt.pem" -days 1 -subj /CN=localhost -addext subjectAltName=DNS:localhost 2>/dev/null
keytool -importcert -alias test -noprompt -file "$t/crt.pem" -keystore "$t/test.p12" -storepass ephemeral -storetype PKCS12 >/dev/null
port=$(python3 -c 'import socket;s=socket.socket();s.bind(("127.0.0.1",0));print(s.getsockname()[1])')
redis-server --bind 127.0.0.1 --port "$port" --save '' --appendonly no --dir "$t" > "$t/redis.log" &
cache=$!
export REDIS_URL="redis://127.0.0.1:$port"
PIJAR_KEY=$(openssl rand -hex 16)
export PIJAR_KEY
unset VERCEL
node server/vercel/test/gateway.js "$t" > "$t/port" &
pid=$!
for i in {1..100};do [[ ! -s "$t/port" ]] || break;sleep .05;done
test -s "$t/port"
for test in CloudCheck PublicFieldCheck;do
 java -Dpijar.test.log=true -Djavax.net.ssl.trustStore="$t/test.p12" -Djavax.net.ssl.trustStorePassword=ephemeral -cp "${TEST_CP:-tmp/test}" "id.pijar.game.$test" "$(cat "$t/port")"
done
(cd server/vercel; npm test)
