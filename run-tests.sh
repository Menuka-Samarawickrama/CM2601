#!/bin/sh
set -eu
cd "$(dirname "$0")"
build=$(mktemp -d)
trap 'rm -rf "$build"' EXIT
junit=lib/junit-platform-console-standalone-1.11.4.jar
java -m jdk.compiler/com.sun.tools.javac.Main -cp "$junit" -d "$build" src/rescue/*.java src/rescue/models/*.java src/rescue/managers/*.java src/rescue/exceptions/*.java test/rescue/*.java
java -jar "$junit" execute --class-path "$build" --scan-class-path --fail-if-no-tests
