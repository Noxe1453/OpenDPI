#!/usr/bin/env bash
set -e
DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(dirname "$DIR")"
mkdir -p "$DIR/bin"
gcc -O2 -s -std=gnu11 \
  "$ROOT/app/src/main/cpp/byedpi/main.c" \
  "$ROOT/app/src/main/cpp/byedpi/proxy.c" \
  "$ROOT/app/src/main/cpp/byedpi/extend.c" \
  "$ROOT/app/src/main/cpp/byedpi/desync.c" \
  "$ROOT/app/src/main/cpp/byedpi/packets.c" \
  "$ROOT/app/src/main/cpp/byedpi/conev.c" \
  "$ROOT/app/src/main/cpp/byedpi/mpool.c" \
  -o "$DIR/bin/ciadpi" -lpthread
echo "Built $DIR/bin/ciadpi"
