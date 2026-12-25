#!/bin/sh
cd "$(dirname "$0")"
set -e
set -a
. ./.env
set +a
exec ./gen-logs.sh
