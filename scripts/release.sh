#!/bin/sh
set -eu

APP_VERSION="${APP_VERSION:-1.0.0}"
docker build --build-arg APP_VERSION="$APP_VERSION" -t "currency-rate-services:$APP_VERSION" .
