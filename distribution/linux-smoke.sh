#!/usr/bin/env bash
# Run in an isolated Linux desktop account/VM, using a public portfolio copy.
set -euo pipefail
if [[ $(uname -s) != Linux || $(uname -m) != x86_64 ]]; then
  echo 'Linux x86_64 is required; this is not a Windows/Git Bash runtime test.' >&2
  exit 2
fi
archive=$(realpath "${1:?Usage: linux-smoke.sh archive.tar.gz SHA256SUMS.txt}")
sums=$(realpath "${2:?SHA256SUMS.txt is required}")
(cd "$(dirname "$archive")" && sha256sum --check "$sums" --ignore-missing)
testdir=$(mktemp -d "${TMPDIR:-/tmp}/pp-custom-linux.XXXXXXXX")
echo "Test directory: $testdir (retained for evidence; no original portfolio is opened)"
tar -xzf "$archive" -C "$testdir" --no-same-owner
app="$testdir/portfolio-custom"
java="$app/plugins/name.abuchen.zulu.jre.linux.x86_64_21.0.5/jre/bin/java"
test -x "$app/PortfolioPerformanceCustom"
test -x "$java"
"$java" -version 2>&1 | tee "$testdir/java-version.txt"
ldd "$app/PortfolioPerformanceCustom" | tee "$testdir/launcher-libraries.txt"
if grep -q 'not found' "$testdir/launcher-libraries.txt"; then exit 3; fi
if [[ -z ${DISPLAY:-} && -z ${WAYLAND_DISPLAY:-} ]]; then
  echo 'No desktop session: static checks only, GUI runtime NOT qualified.' >&2
  exit 4
fi
echo 'Expected default workspace: ~/.PortfolioPerformanceCustom/workspace'
echo 'Verify title, Welcome, About, disabled official updater and a public test copy.'
echo 'A running process alone is not proof of GUI qualification; complete LINUX-VALIDATION.md.'
"$app/PortfolioPerformanceCustom" -nosplash -nl en 2>&1 | tee "$testdir/application.log"
