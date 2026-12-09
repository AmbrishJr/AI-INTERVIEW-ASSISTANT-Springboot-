#!/usr/bin/env bash
# Starts the Spring Boot backend with a Java 17+ runtime, even when the
# shell's default `java` is older. Avoids the confusing class-version error.
set -euo pipefail
cd "$(dirname "$0")/.."

supported_java() {
  local java_bin="$1"
  [ -x "$java_bin" ] || return 1
  local version major
  version="$("$java_bin" -version 2>&1 | awk -F'"' '/version/ {print $2; exit}')"
  major="${version%%.*}"
  # Old "1.8" style versions.
  if [ "$major" = "1" ]; then
    major="$(printf '%s' "$version" | cut -d. -f2)"
  fi
  [ -n "$major" ] && [ "$major" -ge 17 ] 2>/dev/null
}

if [ -n "${JAVA_HOME:-}" ] && supported_java "$JAVA_HOME/bin/java"; then
  :
elif command -v java >/dev/null 2>&1 && supported_java "$(command -v java)"; then
  # The default java on PATH is fine; let Maven use it.
  unset JAVA_HOME
else
  found=""
  candidates=(
    "/opt/homebrew/opt/openjdk@17"
    "/usr/local/opt/openjdk@17"
    "/opt/homebrew/opt/openjdk@21"
    "/usr/local/opt/openjdk@21"
    "$(/usr/libexec/java_home -v 17 2>/dev/null || true)"
    "$(/usr/libexec/java_home -v 21 2>/dev/null || true)"
  )
  for candidate in "${candidates[@]}"; do
    if [ -n "$candidate" ] && supported_java "$candidate/bin/java"; then
      export JAVA_HOME="$candidate"
      found=1
      break
    fi
  done
  if [ -z "$found" ]; then
    echo "Java 17+ not found. Install it (e.g. brew install openjdk@17) or set JAVA_HOME." >&2
    exit 1
  fi
fi

if [ -n "${JAVA_HOME:-}" ]; then
  echo "Using JAVA_HOME=$JAVA_HOME"
else
  echo "Using default java: $(command -v java)"
fi
exec ./mvnw spring-boot:run "$@"
