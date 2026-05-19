# Homework 2: Currency Rate Services with ZooKeeper

Проект продолжает первое задание:

- `currency-rate-provider` возвращает курс `USDRUB` по синхронному HTTP API.
- `rate-printer` раз в 5 секунд запрашивает курс и печатает его в консоль.

Дополнение второго задания:

- ZooKeeper используется как service registry.
- Каждый provider автоматически регистрируется в ZooKeeper при старте.
- Printer автоматически узнает список provider instance-ов из ZooKeeper.
- Printer печатает количество найденных instance-ов и делает round-robin балансировку между ними.

## Требования

- Java 11+
- Maven
- Docker для быстрого запуска ZooKeeper

## 1. Запустить ZooKeeper

```bash
docker run --rm --name hw2-zookeeper -p 2181:2181 zookeeper:3.9
```

## 2. Запустить первый provider

Во втором терминале:

```bash
mvn compile exec:java -Dexec.mainClass=com.example.hw2.CurrencyRateProviderApplication -Dexec.args="8080 localhost:2181 localhost /services"
```

Аргументы provider:

```text
<http-port> <zk-connect-string> <host-for-consumers> <zk-base-path>
```

## 3. Запустить второй provider

В третьем терминале:

```bash
mvn compile exec:java -Dexec.mainClass=com.example.hw2.CurrencyRateProviderApplication -Dexec.args="8081 localhost:2181 localhost /services"
```

Можно запустить больше provider-ов, меняя только порт.

## 4. Запустить rate-printer

В четвертом терминале:

```bash
mvn compile exec:java -Dexec.mainClass=com.example.hw2.RatePrinterApplication -Dexec.args="localhost:2181 /services"
```

Аргументы printer:

```text
<zk-connect-string> <zk-base-path>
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

Ответ:

```json
{"pair":"USDRUB","rate":92.63,"timestamp":"2026-05-19T17:45:18.303605Z"}
```

## Остановка

Все Java-сервисы останавливаются через `Ctrl+C`.

ZooKeeper остановится после `Ctrl+C` в терминале, где запущен Docker container.
