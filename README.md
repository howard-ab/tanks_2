# Homework 5: 12-Factor Improvements

Проект основан на `hw_4` без merge и сохраняет предыдущую функциональность:

- `currency-rate-provider` возвращает курс `USDRUB`.
- `rate-printer` запрашивает provider через ZooKeeper service discovery.
- Pact tests, Actuator/Micrometer, Prometheus и Grafana остаются в проекте.

В этой ветке доделаны пункты из анализа 12-factor-app:

- V. Build, release, run: разделены стадии сборки, релиза и выполнения.
- IX. Disposability: добавлено корректное завершение provider-а с ожиданием активных запросов.
- X. Dev/prod parity: dev и prod запускаются одним Docker image, отличаются только env-файлами.
- XI. Logs: приложение пишет логи в stdout/stderr, без файловых логов.

## Требования

- Java 11+
- Maven
- Docker / Docker Compose

## V. Build, Release, Run

Build: собрать Java-артефакт.

```bash
./scripts/build.sh
```

Release: собрать immutable Docker image с версией.

```bash
APP_VERSION=1.0.0 ./scripts/release.sh
```

Run dev: запустить dev-окружение из того же image.

```bash
APP_VERSION=1.0.0 docker compose --env-file .env.dev -f docker-compose.dev.yml up
```

Run prod-like: запустить production-like окружение из того же image.

```bash
APP_VERSION=1.0.0 docker compose --env-file .env.prod -f docker-compose.prod.yml up -d
```

Тот же запуск через helper scripts:

```bash
APP_VERSION=1.0.0 ./scripts/run-dev.sh
APP_VERSION=1.0.0 ./scripts/run-prod.sh
```

## IX. Disposability

Provider при `SIGTERM`:

- перестает принимать новые rate-запросы;
- ждёт завершения активных запросов до `SHUTDOWN_TIMEOUT_SECONDS`;
- удаляет ephemeral registration из ZooKeeper;
- закрывает ZooKeeper client и Actuator context.

Проверка:

```bash
docker compose --env-file .env.dev -f docker-compose.dev.yml stop service1
```

В логах должно быть:

```text
Shutdown requested. Stop accepting new requests...
Active requests drained=true
Shutdown completed
```

## X. Dev/Prod Parity

Dev и prod используют один image:

```text
currency-rate-services:${APP_VERSION}
```

Разница только в env-файлах:

```text
.env.dev
.env.prod
```

Основные переменные:

```text
APP_VERSION
ZK_CONNECT_STRING
ZK_BASE_PATH
SERVICE_HOST
POLL_INTERVAL_SECONDS
SHUTDOWN_TIMEOUT_SECONDS
```

Provider-specific переменные в compose:

```text
APP_ROLE=provider
HTTP_PORT
MANAGEMENT_PORT
SERVICE_LABEL
```

Client-specific переменные:

```text
APP_ROLE=client
MANAGEMENT_PORT
SERVICE_LABEL
```

## XI. Logs

Логи пишутся в stdout/stderr. Docker читает их стандартным способом:

```bash
docker compose --env-file .env.dev -f docker-compose.dev.yml logs -f service1
docker compose --env-file .env.dev -f docker-compose.dev.yml logs -f client
```

В логах есть:

- версия приложения при старте;
- входящий запрос и ответ на provider-е;
- исходящий запрос и ответ на client-е;
- события graceful shutdown.

## Запуск с observability из hw_4

Observability stack:

```bash
docker compose -f docker-compose.observability.yml up
```

Grafana:

```text
http://localhost:3000
admin / admin
Dashboard: Homework / HW4 Services JVM and Currency Metrics
```

Actuator endpoints при compose-запуске:

```text
service1: http://localhost:18080/actuator/prometheus
service2: http://localhost:18081/actuator/prometheus
client:   http://localhost:18082/actuator/prometheus
```

## Локальный запуск без Docker image

Для совместимости старые команды с Maven тоже работают:

```bash
mvn compile exec:java -Dexec.mainClass=com.example.hw2.CurrencyRateProviderApplication -Dexec.args="8080 localhost:2181 localhost /services service1 18080"
```

```bash
mvn compile exec:java -Dexec.mainClass=com.example.hw2.CurrencyRateProviderApplication -Dexec.args="8081 localhost:2181 localhost /services service2 18081"
```

```bash
mvn compile exec:java -Dexec.mainClass=com.example.hw2.RatePrinterApplication -Dexec.args="localhost:2181 /services 18082 client"
```

## Остановка

Dev:

```bash
docker compose --env-file .env.dev -f docker-compose.dev.yml down
```

Prod-like:

```bash
docker compose --env-file .env.prod -f docker-compose.prod.yml down
```
