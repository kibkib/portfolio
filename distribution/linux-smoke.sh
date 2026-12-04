#!/usr/bin/env bash
set -euo pipefail

bundle=$(realpath "$1")
results=$(realpath -m "$2")
mkdir -p "$results"
cd "$bundle"
sha256sum --check SHA256SUMS.txt > "$results/checksums.log"
shopt -s nullglob
archives=(PortfolioPerformanceCustom-*-linux-gtk-x86_64.tar.gz)
[[ ${#archives[@]} -eq 1 ]]
archive=${archives[0]}
release=${archive#PortfolioPerformanceCustom-}
release=${release%-linux-gtk-x86_64.tar.gz}
[[ $release =~ ^kibkib-v[0-9]+\.[0-9]+\.[0-9]+-r[0-9]+$ ]]
root=$(mktemp -d)
pid=
cleanup() {
    if [[ -n $pid ]]; then
        kill "$pid" 2>/dev/null || true
        wait "$pid" 2>/dev/null || true
    fi
    rm -rf -- "$root"
}
trap cleanup EXIT

workspace="$HOME/.PortfolioPerformanceCustom/workspace"
[[ ! -e $workspace ]]
tar -xzf "$archive" -C "$root"
cd "$root/portfolio-custom"
java=plugins/name.abuchen.zulu.jre.linux.x86_64_21.0.5/jre/bin/java
[[ -x $java && -x PortfolioPerformanceCustom ]]
"$java" -version > "$results/java.log" 2>&1
grep -Fq '21.0.5' "$results/java.log"
./PortfolioPerformanceCustom > "$results/application.log" 2>&1 &
pid=$!
for (( attempt=0; attempt<60; attempt++ )); do
    kill -0 "$pid"
    while read -r window; do
        title=$(xdotool getwindowname "$window" 2>/dev/null || true)
        if [[ $title == *'Portfolio Performance Custom'* && $title == *"$release"* && -f $workspace/.metadata/.lock ]]; then
            printf 'Release: %s\nWindow: %s\nWorkspace lock: %s\n' "$release" "$title" "$workspace/.metadata/.lock" > "$results/passed.txt"
            exit 0
        fi
    done < <(xdotool search --onlyvisible --name 'Portfolio Performance Custom' 2>/dev/null || true)
    sleep 1
done
echo 'No visible Custom window with the release and the default workspace lock' >&2
exit 1
