#!/bin/bash
set -eu
cd "$(dirname "$0")"
mkdir -p tmp/render
cp tests/hud/Test.java tmp/render/
python3 tests/hud/sync.py
sed -e '/import android/d' src/id/pijar/game/Arena.java > tmp/render/Arena.java
sed -e "/import android/d" src/id/pijar/game/Illustration.java >tmp/render/Illustration.java
java -m jdk.compiler/com.sun.tools.javac.Main -cp lib/qr.jar -d tmp/render tmp/render/*.java src/id/pijar/game/{Code,Vision,Gun,Arms,Pose,Handbook,Room,FieldGame,FieldLog,FieldKit,Daylight,LinkTest,Online,Mqtt,Nearby,WebRelay,Relay,WebTunnel,Focus,Tracker,Escape,Trail,Deck}.java
java -Djava.awt.headless=true -cp tmp/render:lib/qr.jar id.pijar.game.Test
