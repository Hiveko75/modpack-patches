#!/usr/bin/env bash
set -euo pipefail
dir=build/sonar
for jar in agent cli; do
  classifier=nodeps
  if [[ $jar == agent ]]; then classifier=runtime; fi
  curl --proto '=https' --proto-redir '=https' -fsSL --retry 3 "https://repo.maven.apache.org/maven2/org/jacoco/org.jacoco.$jar/0.8.14/org.jacoco.$jar-0.8.14-$classifier.jar" -o "$dir/$jar.jar"
done
sha256sum -c <<'CHECKSUMS'
3fb76eea65f81bd9415202bab34b6571728841dff1ab8e6bbe81adc2e299face  build/sonar/agent.jar
811c7f8c6b358c5d68a8973cfa867f6892be7a671b697a4b13c4b447e6daf75c  build/sonar/cli.jar
CHECKSUMS

curl --proto '=https' -fsSL --retry 3 https://repo.maven.apache.org/maven2/org/junit/platform/junit-platform-console-standalone/1.12.2/junit-platform-console-standalone-1.12.2.jar -o "$dir/junit.jar"
echo '329bd10288875a74d04c9ca6b7c9889c265ddf87b21a9ea42a7f7392f391472a  build/sonar/junit.jar' | sha256sum -c -

for mc in 26.3 26.4; do
  out="$dir/$mc"
  cp="$dir/junit.jar:$out/main:$(tr ',' ':' < "$out/libraries")"
  sources=(tests/common/*.java)
  if [[ "$mc" == 26.3 ]]; then
    sources+=(experiments/*-263/*.java)
  else
    sources+=(tests/mc264/*.java)
  fi
  javac -proc:none -cp "$cp" -d "$out/tests" "${sources[@]}"
  java -ea "-javaagent:$dir/agent.jar=destfile=$out/tests.exec,includes=io.github.hiveko.vanillafinest.fixes.*" \
    -cp "$out/tests:$cp" org.junit.platform.console.ConsoleLauncher execute \
    --scan-class-path="$out/tests" --fail-if-no-tests --disable-ansi-colors
  java -jar "$dir/cli.jar" report "$out/tests.exec" --classfiles "$out/main" --xml "$out/jacoco.xml"
done
