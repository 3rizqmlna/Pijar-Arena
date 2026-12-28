#!/bin/bash
set -eu
cd "$(dirname "$0")"
mkdir -p tmp
cert=$(mktemp -d "$PWD/tmp/test-XXXXXX")
trap 'rm -f "$cert/local.p12"; rmdir "$cert"' EXIT
keytool -genkeypair -alias local -keyalg RSA -keysize 2048 -dname CN=localhost -ext SAN=dns:localhost -validity 2 -keystore "$cert/local.p12" -storepass localtest -storetype PKCS12 >/dev/null
java -Djavax.net.ssl.keyStore="$cert/local.p12" -Djavax.net.ssl.keyStorePassword=localtest -Djavax.net.ssl.trustStore="$cert/local.p12" -Djavax.net.ssl.trustStorePassword=localtest -cp tmp/test id.pijar.game.OnlineTest
java -Djavax.net.ssl.keyStore="$cert/local.p12" -Djavax.net.ssl.keyStorePassword=localtest -Djavax.net.ssl.trustStore="$cert/local.p12" -Djavax.net.ssl.trustStorePassword=localtest -cp tmp/test id.pijar.game.HybridTest
