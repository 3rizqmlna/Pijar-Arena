#!/bin/bash
set -eu
cd "$(dirname "$0")"
mkdir -p tmp/test
java -m jdk.compiler/com.sun.tools.javac.Main -cp lib/qr.jar -d tmp/test src/id/pijar/game/{Handbook,Room,FieldGame,FieldLog,FieldKit,Daylight,LinkTest,Online,Mqtt,Nearby,WebRelay,Relay,WebTunnel,Focus,Vision,Code,Gun,Arms,Pose,Tracker,Escape,Trail,Deck}.java tests/*.java
java -cp tmp/test:lib/qr.jar id.pijar.game.DetectorTest
java -cp tmp/test id.pijar.game.FieldLogTest
java -cp tmp/test id.pijar.game.FieldKitTest
java -cp tmp/test id.pijar.game.TrackerTest
java -cp tmp/test id.pijar.game.FocusTest
java -cp tmp/test id.pijar.game.DayTest
java -cp tmp/test id.pijar.game.ShirtTest
java -cp tmp/test id.pijar.game.PriorityTest
java -cp tmp/test id.pijar.game.Field122Test
java -cp tmp/test id.pijar.game.EffectsTest
java -cp tmp/test id.pijar.game.ZoneTest
java -cp tmp/test id.pijar.game.GroundTest
java -cp tmp/test id.pijar.game.MoveTest
java -cp tmp/test id.pijar.game.TenTest
java -cp tmp/test id.pijar.game.ElevenTest
java -cp tmp/test id.pijar.game.TwelveTest
java -cp tmp/test id.pijar.game.ThirteenTest
java -cp tmp/test id.pijar.game.LocalFieldTest
python3 tests/verify_activity.py
java -m jdk.compiler/com.sun.tools.javac.Main -cp tmp/test -d tmp/test tmp/MainActivity.java
java -cp tmp/test id.pijar.game.MainActivity
bash test-online.sh
bash test-relay.sh
java -cp tmp/test id.pijar.game.AutoTest
java -cp tmp/test id.pijar.game.AnimationTest
java -cp tmp/test id.pijar.game.ModeTest
java -cp tmp/test id.pijar.game.BalanceTest
java -cp tmp/test id.pijar.game.AbilityTest
java -cp tmp/test id.pijar.game.ItemTest
java -cp tmp/test id.pijar.game.MatchTest
java -cp tmp/test id.pijar.game.LoadoutTest
