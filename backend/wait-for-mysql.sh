#!/bin/sh
set -e

echo "Waiting for MySQL to be ready..."

MAX_RETRIES=30
RETRY_INTERVAL=3
RETRY_COUNT=0

while [ $RETRY_COUNT -lt $MAX_RETRIES ]; do
  if nc -z mysql 3306 2>/dev/null; then
    echo "MySQL port is open, starting application..."
    break
  fi

  RETRY_COUNT=$((RETRY_COUNT + 1))
  echo "MySQL not ready yet, retrying in ${RETRY_INTERVAL}s... ($RETRY_COUNT/$MAX_RETRIES)"
  sleep $RETRY_INTERVAL
done

if [ $RETRY_COUNT -eq $MAX_RETRIES ]; then
  echo "ERROR: MySQL did not become ready in time"
  exit 1
fi

exec java -jar app.jar
