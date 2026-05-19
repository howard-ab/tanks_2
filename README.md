# Homework 3: Currency Rate Services with ZooKeeper and Pact

Проект основан на задании `hw_2`:

- `currency-rate-provider` возвращает курс `USDRUB` по синхронному HTTP API.
- `rate-printer` раз в 5 секунд запрашивает курс и печатает его в консоль.
- ZooKeeper используется как service registry.
- Provider-ы автоматически регистрируются в ZooKeeper при старте.
- Printer автоматически узнает instance-ы provider-ов и балансирует запросы round-robin.

Дополнение третьего задания:

- Добавлен Pact consumer contract test для `rate-printer`.
- Добавлен Pact provider verification test для `currency-rate-provider`.
- Добавлен Pact Broker через Docker Compose для хранения контрактов.
- Provider verification при сборке берёт контракты из Pact Broker и проверяет API provider-а по ним.

## Требования

- Java 11+
- Maven
- Docker / Docker Compose

## 1. Запустить ZooKeeper

```bash
docker run --rm --name hw3-zookeeper -p 2181:2181 zookeeper:3.9
```

## 2. Запустить Pact Broker

В отдельном терминале:

```bash
docker compose -f docker-compose.pact.yml up
```

Pact Broker UI будет доступен тут:

```text
http://localhost:9292
```

## 3. Сгенерировать контракт клиента rate-printer

Consumer test запускает `rate-printer` против Pact mock server и создаёт pact-файл в `target/pacts`.

```bash
mvn test -Dtest=RatePrinterPactTest
```

## 4. Опубликовать контракт в Pact Broker

```bash
docker run --rm --network host -v "$PWD/target/pacts:/pacts" pactfoundation/pact-cli:latest publish /pacts --broker-base-url http://localhost:9292 --consumer-app-version 1.0.0 --branch hw_3
```

После публикации контракт должен появиться в UI Pact Broker.

## 5. Проверить provider по контракту из Pact Broker

Эта команда запускает provider verification test. Тест поднимает локальный HTTP provider на порту `18080`, обращается к Pact Broker, забирает контракт `rate-printer -> currency-rate-provider` и проверяет API.

```bash
mvn test -Pprovider-contract -Dtest=CurrencyRateProviderPactVerificationTest
```

## 6. Запуск самого проекта

Первый provider:

```bash
mvn compile exec:java -Dexec.mainClass=com.example.hw2.CurrencyRateProviderApplication -Dexec.args="8080 localhost:2181 localhost /services"
```

Второй provider:

```bash
mvn compile exec:java -Dexec.mainClass=com.example.hw2.CurrencyRateProviderApplication -Dexec.args="8081 localhost:2181 localhost /services"
```

Printer:

```bash
mvn compile exec:java -Dexec.mainClass=com.example.hw2.RatePrinterApplication -Dexec.args="localhost:2181 /services"
```

В выводе printer должно быть видно количество instance-ов и выбранный provider:

```text
2026-05-19 20:45:28 instances=2 selected=localhost:8080 USDRUB rate: 92.24
2026-05-19 20:45:33 instances=2 selected=localhost:8081 USDRUB rate: 91.61
```

## Ручная проверка provider

```bash
curl http://localhost:8080/rates/USDRUB
curl http://localhost:8081/rates/USDRUB
```

Пример ответа:

```json
{"pair":"USDRUB","rate":92.63,"timestamp":"2026-05-19T17:45:18.303605Z"}
```

## Остановка

Java-сервисы и ZooKeeper останавливаются через `Ctrl+C`.

Pact Broker:

```bash
docker compose -f docker-compose.pact.yml down
```
