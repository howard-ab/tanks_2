#!/bin/sh
set -eu

docker compose --env-file .env.dev -f docker-compose.dev.yml up
