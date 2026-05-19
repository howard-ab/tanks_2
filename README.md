# Homework 4: Observability for Currency Rate Services

Проект основан на `hw_3`:

- `currency-rate-provider` возвращает курс `USDRUB`.
- `rate-printer` раз в 5 секунд запрашивает provider.
- ZooKeeper используется как service registry.
- Pact consumer/provider tests остаются в проекте.

Дополнение четвертого задания:

- Подключены Spring Boot Actuator и Micrometer.
- Каждый Java-сервис поднимает `/actuator/prometheus` на отдельном management-порту.
- Добавлены JVM metrics для `client`, `service1`, `service2`.
- Добавлены бизнес-метрики provider-а:
  - количество запросов в секунду с разбивкой по клиентам;
  - количество 500-х ошибок;
  - время обработки запроса: average, median, percentile.
- Добавлены логи:
  - на provider-е логируется входящий запрос и ответ;
  - на client-е логируется исходящий запрос и ответ;
  - при старте логируется версия приложения.
- Добавлен Docker Compose для ZooKeeper, Prometheus и Grafana.
- Добавлен Grafana dashboard с основными JVM и сервисными метриками.

## Требования

- Java 11+
- Maven
- Docker / Docker Compose

## 1. Запустить observability stack

```bash
docker compose -f docker-compose.observability.yml up
```

Будут доступны:

```text
ZooKeeper:  localhost:2181
Prometheus: http://localhost:9090
Grafana:    http://localhost:3000
```

Логин Grafana:

```text
admin / admin
```

Dashboard уже provisioned:

```text
Homework / HW4 Services JVM and Currency Metrics
```

## 2. Запустить provider service1

В отдельном терминале:

```bash
mvn compile exec:java -Dexec.mainClass=com.example.hw2.CurrencyRateProviderApplication -Dexec.args="8080 localhost:2181 localhost /services service1 18080"
```

Порты:

```text
business API: http://localhost:8080/rates/USDRUB
metrics:      http://localhost:18080/actuator/prometheus
```

## 3. Запустить provider service2

В отдельном терминале:

```bash
mvn compile exec:java -Dexec.mainClass=com.example.hw2.CurrencyRateProviderApplication -Dexec.args="8081 localhost:2181 localhost /services service2 18081"
```

Порты:

```text
business API: http://localhost:8081/rates/USDRUB
metrics:      http://localhost:18081/actuator/prometheus
```

## 4. Запустить client

В отдельном терминале:

```bash
mvn compile exec:java -Dexec.mainClass=com.example.hw2.RatePrinterApplication -Dexec.args="localhost:2181 /services 18082 client"
```

Порты:

```text
metrics: http://localhost:18082/actuator/prometheus
```

В консоли client должно быть видно балансировку:

```text
2026-05-19 20:45:28 instances=2 selected=localhost:8080 USDRUB rate: 92.24
2026-05-19 20:45:33 instances=2 selected=localhost:8081 USDRUB rate: 91.61
```

## 5. Проверить метрики вручную

```bash
curl http://localhost:18080/actuator/prometheus
curl http://localhost:18081/actuator/prometheus
curl http://localhost:18082/actuator/prometheus
```

Полезные метрики:

```text
jvm_memory_used_bytes
jvm_threads_live_threads
currency_provider_requests_total
currency_provider_500_errors_total
currency_provider_request_duration_seconds
currency_client_requests_total
currency_client_request_duration_seconds
```

## 6. Pact из hw_3

Сгенерировать consumer pact:

```bash
mvn test -Dtest=RatePrinterPactTest
```

Запустить Pact Broker:

```bash
docker compose -f docker-compose.pact.yml up
```

Опубликовать контракт:

```bash
docker run --rm --network host -v "$PWD/target/pacts:/pacts" pactfoundation/pact-cli:latest publish /pacts --broker-base-url http://localhost:9292 --consumer-app-version 1.0.0 --branch hw_4
```

Проверить provider по контракту:

```bash
mvn test -Pprovider-contract -Dtest=CurrencyRateProviderPactVerificationTest
```

## Остановка

Java-сервисы останавливаются через `Ctrl+C`.

Observability stack:

```bash
docker compose -f docker-compose.observability.yml down
```

Pact Broker:

```bash
docker compose -f docker-compose.pact.yml down
```
