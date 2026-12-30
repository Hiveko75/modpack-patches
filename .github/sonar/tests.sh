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

# Test-only Fabric fixtures. Keep these off the production classpath.
mkdir -p "$dir/mock"
for artifact in org/mockito/mockito-core/5.21.0 net/bytebuddy/byte-buddy/1.17.7 \
                net/bytebuddy/byte-buddy-agent/1.17.7 org/objenesis/objenesis/3.3; do
  name=${artifact%/*}
  name=${name##*/}
  curl --proto '=https' --proto-redir '=https' -fsSL --retry 3 \
    "https://repo.maven.apache.org/maven2/$artifact/$name-${artifact##*/}.jar" -o "$dir/mock/$name.jar"
done
sha256sum -c <<'CHECKSUMS'
03db23de742cbca42aa3d6127fdace560fac37b036d931870801f84c288bd286  build/sonar/mock/mockito-core.jar
3575dcb8a98faf943d3c1595c47a16047c4fce8a83ebbb26262f1a2f67546357  build/sonar/mock/byte-buddy.jar
a9ba887dca252ad61b7d5153294f34e6f3bdf4b2736b04373d13615a695fc0ff  build/sonar/mock/byte-buddy-agent.jar
02dfd0b0439a5591e35b708ed2f5474eb0948f53abf74637e959b8e4ef69bfeb  build/sonar/mock/objenesis.jar
CHECKSUMS

for mc in 26.1.2 26.2 26.3 26.4; do
  out="$dir/$mc"
  cp="$dir/junit.jar:$dir/mock/*:$out/main:$(tr ',' ':' < "$out/libraries")"
  sources=(tests/selection/*.java)
  if [[ "$mc" == 26.3 ]]; then
    sources+=(tests/common/*.java tests/mc263/*.java experiments/*-263/*.java)
  elif [[ "$mc" == 26.4 ]]; then
    sources+=(tests/common/*.java tests/mc264/*.java)
  fi
  if [[ "$mc" != 26.1.2 ]]; then
    sources+=(tests/pipelines/*.java)
  fi
  javac -proc:none -cp "$cp" -d "$out/tests" "${sources[@]}"
  # Keep the game stand-ins off the normal classpath. Both JVMs exercise the same production bytecode.
  javac -proc:none -cp "$cp" -d "$out/threads" tests/threads/*.java
  for suite in tests threads; do
    java -ea -Dvf.settings.pollEveryRead=true "-javaagent:$dir/mock/mockito-core.jar" \
      "-javaagent:$dir/agent.jar=destfile=$out/tests.exec,append=true,includes=io.github.hiveko.vanillafinest.fixes.*" \
      -cp "$out/$suite:$cp" org.junit.platform.console.ConsoleLauncher execute \
      --scan-class-path="$out/$suite" --fail-if-no-tests --disable-ansi-colors
  done
  java -jar "$dir/cli.jar" report "$out/tests.exec" --classfiles "$out/main" --xml "$out/jacoco.xml"
done
