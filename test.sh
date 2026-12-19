#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
sources=(tests/StarBonusTest.java app/src/main/java/com/ghostaku/arcade/StarBonus.java app/src/main/java/com/ghostaku/arcade/Games.java tests/GamesTest.java app/src/main/java/com/ghostaku/arcade/FoxTable.java tests/FoxTableTest.java tests/CircuitTest.java app/src/main/java/com/ghostaku/arcade/StarRoute.java tests/StarRouteTest.java)
if [[ -n ${ECJ_JAR:-} ]]; then
  java -jar "$ECJ_JAR" -8 -encoding UTF-8 -d "$out" "${sources[@]}"
else
  javac -encoding UTF-8 -d "$out" "${sources[@]}"
fi
java -cp "$out" com.ghostaku.arcade.GamesTest
java -cp "$out" com.ghostaku.arcade.StarBonusTest
java -cp "$out" com.ghostaku.arcade.FoxTableTest
java -cp "$out" com.ghostaku.arcade.CircuitTest
java -cp "$out" com.ghostaku.arcade.StarRouteTest
