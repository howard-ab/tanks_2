# Homework 1: Currency Rate Services

Проект содержит два Java-сервиса:

- `currency-rate-provider` - синхронный HTTP RPC сервер, который возвращает курс `USDRUB`.
- `rate-printer` - клиент, который раз в 5 секунд запрашивает курс у provider и печатает его в консоль.

Курс основан на базовом значении `92.50` и на каждый запрос получает случайное отклонение, поэтому значение не является константой.

## Требования

- Java 11+

## Запуск без Maven

Скомпилировать проект:

```bash
mkdir -p out
javac -d out $(find src/main/java -name '*.java')
```

В первом терминале запустить provider:

```bash
java -cp out com.example.hw1.CurrencyRateProviderApplication
```

Во втором терминале запустить printer:

```bash
java -cp out com.example.hw1.RatePrinterApplication
```

Provider по умолчанию слушает порт `8080`.
Printer по умолчанию ходит на `http://localhost:8080/rates/USDRUB`.

## Дополнительные команды

Запустить provider на другом порту:

```bash
java -cp out com.example.hw1.CurrencyRateProviderApplication 8090
```

Запустить printer с другим URL provider:

```bash
java -cp out com.example.hw1.RatePrinterApplication http://localhost:8090/rates/USDRUB
```

Проверить provider вручную:

```bash
curl http://localhost:8080/rates/USDRUB
```
