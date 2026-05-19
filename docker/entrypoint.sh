#!/bin/sh
set -eu

CLASSPATH="/app/classes:/app/dependency/*"

case "${APP_ROLE:-provider}" in
  provider)
    exec java ${JAVA_OPTS:-} -cp "$CLASSPATH" com.example.hw2.CurrencyRateProviderApplication
    ;;
  client)
    exec java ${JAVA_OPTS:-} -cp "$CLASSPATH" com.example.hw2.RatePrinterApplication
    ;;
  *)
    echo "Unknown APP_ROLE=${APP_ROLE}. Use provider or client." >&2
    exit 2
    ;;
esac
