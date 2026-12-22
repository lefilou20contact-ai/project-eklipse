#!/bin/sh
# Auto-tests locaux PROJECT: EKLIPSE (sans jeu, sans réseau).
set -eu
cd "$(dirname "$0")/.."
exec python3 tools/autotest.py "$@"
