#!/usr/bin/env bash
# Starts the Spring Boot backend with a JDK 21 runtime, even when the shell's
# default `java` is older. Avoids the confusing UnsupportedClassVersionError.
set -euo pipefail
cd "$(dirname "$0")/.."

if [ -z "${JAVA_HOME:-}" ]; then
  candidates=(
    "/opt/homebrew/opt/openjdk@21"
    "/usr/local/opt/openjdk@21"
    "$(/usr/libexec/java_home -v 21 2>/dev/null || true)"
  )
  for candidate in "${candidates[@]}"; do
    if [ -n "$candidate" ] && [ -x "$candidate/bin/java" ]; then
      export JAVA_HOME="$candidate"
      break
    fi
  done
fi

if [ -z "${JAVA_HOME:-}" ] || [ ! -x "$JAVA_HOME/bin/java" ]; then
  echo "Java 21 not found. Install it (e.g. brew install openjdk@21) or set JAVA_HOME." >&2
  exit 1
fi

echo "Using JAVA_HOME=$JAVA_HOME"
exec ./mvnw spring-boot:run "$@"
