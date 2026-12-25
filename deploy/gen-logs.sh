#!/bin/sh
# Create the server log directory. Spring writes ./logs/app.log after the process starts.
cd "$(dirname "$0")"
set -e
if [ -f ./.env ]; then
  set -a
  . ./.env
  set +a
fi
LOG_DIR="${BLOG_LOG_DIR:-./logs}"
mkdir -p "$LOG_DIR"
LOG_FILE="$LOG_DIR/app.log"
printf '%s\n' "$LOG_FILE" > "$LOG_DIR/LATEST.txt"
echo "===== $(date '+%Y-%m-%dT%H:%M:%S%z') start tech-blog =====" >> "$LOG_FILE"
echo "listen ${SERVER_ADDRESS:-0.0.0.0}:${SERVER_PORT:-8090}"
echo "log ${LOG_FILE}"
exec java -jar tech-blog-server-1.0.0.jar
