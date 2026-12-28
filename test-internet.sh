#!/bin/bash
set -eu
cd "$(dirname "$0")"
mkdir -p tmp/netcheck
java -m jdk.compiler/com.sun.tools.javac.Main -cp lib/qr.jar -d tmp/netcheck src/id/pijar/game/{Room,FieldGame,Daylight,LinkTest,Online,Mqtt,Nearby,WebRelay,Relay,WebTunnel,Focus,Vision,Code,Gun,Arms,Pose,Tracker,Escape,Trail,Deck}.java tests/PublicCheck.java tests/PublicFieldCheck.java tests/PingRun.java tests/CloudCheck.java tests/MatchTest.java
if [ "${1:-}" = "--ping" ]; then
    exec java -cp tmp/netcheck id.pijar.game.PingRun
fi
if [ "${1:-}" = "--field" ]; then
    exec java -cp tmp/netcheck id.pijar.game.PublicFieldCheck
fi
java -cp tmp/netcheck id.pijar.game.PublicCheck "$@"
