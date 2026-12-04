#!/bin/sh
set -e
cd "$(dirname "$0")"
aarch64-linux-gnu-gcc -static -O2 -o scene-ns scene-ns.c
cp scene-ns ../module/bin/scene-ns
chmod 755 ../module/bin/scene-ns
echo "built scene-ns"
