#!/bin/sh
set -eu
cd "$(dirname "$0")/.."
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
src=src/main/java/ru/containmentprotocol
javac --release 17 -d "$out" "$src"/expedition/FacilityProfile.java "$src"/facility/FacilityPlan.java "$src"/facility/Suite.java "$src"/facility/Building.java "$src"/facility/Assembly.java tools/FacilityCheck.java tools/ExportFacility.java
if [ "$#" = 2 ]; then
    java -cp "$out" ExportFacility "$@"
else
    java -Xmx512m -cp "$out" FacilityCheck
fi
