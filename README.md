# REST API Data Aggregator (Этап 1)

Консольное однопоточное Java-приложение для последовательного опроса открытых REST API, приведения ответов к единой модели и сохранения/чтения данных в форматах JSON и CSV.

## Используемые технологии
- Java 21+
- Gradle
- Java HttpClient
- Jackson
- Apache Commons CSV
- SLF4J и Logback

## Используемые API

1. **Open-Meteo** (`openmeteo`) — текущая погода по координатам.
   - Документация: https://open-meteo.com/en/docs
   - Параметр: `latitude;longitude` (например, `59.93;30.31`).
   - Получаемые данные: температура, скорость ветра, код погоды, время.

2. **wttr.in** (`weather`) — текущая погода по названию города.
   - Документация: https://github.com/chubin/wttr.in
   - Параметр: название города (например, `Moscow`).
   - Получаемые данные: температура, описание погоды, влажность.

3. **Frankfurter** (`currency`) — актуальный курс валют.
   - Документация: https://frankfurter.dev/
   - Параметр: `FROM;TO` (например, `USD;EUR`).
   - Получаемые данные: дата, исходная и целевая валюты, курс.

4. **Hipolabs Universities** (`universities`) — поиск университетов по стране.
   - Документация: https://github.com/Hipo/university-domains-list
   - Параметр: название страны (например, `Russia`).
   - Получаемые данные: название университета, страна, сайт.

## Архитектура

- `model.AggregatedRecord` — единая модель записи данных.
- `http.ApiHttpClient` — отправка HTTP GET-запросов и проверка кода ответа.
- `source.ApiSource` — общий интерфейс источника данных.
- `source.OpenMeteoSource`, `WeatherSource`, `CurrencySource`, `UniversitySource` — реализации источников и парсинг JSON.
- `storage.DataStorage`, `WriteMode` — интерфейс хранилища и режимы записи (`OVERWRITE`, `APPEND`).
- `storage.JsonStorage`, `CsvStorage` — сохранение и чтение данных в JSON и CSV.
- `service.AggregatorService` — последовательный опрос источников и сохранение результатов.
- `cli.CommandLineHandler` — разбор аргументов командной строки.
- `config.AppFactory` — создание и связывание зависимостей.

Новые источники добавляются реализацией интерфейса `ApiSource` и регистрацией в `AppFactory` без изменения остального кода.

## Сборка

```bash
./gradlew build
```

## Примеры запуска

Опрос всех четырёх API и сохранение в JSON (перезапись):
```bash
./gradlew run --args="--apis openmeteo,weather,currency,universities --params 59.93;30.31|Moscow|USD;EUR|Russia --format json --mode overwrite"
```

Дозапись новых данных в CSV:
```bash
./gradlew run --args="--apis openmeteo,currency --params 55.75;37.62|EUR;GBP --format csv --mode append"
```

Чтение всех записей из JSON:
```bash
./gradlew run --args="--read --format json"
```

Чтение записей конкретного источника из CSV:
```bash
./gradlew run --args="--read --format csv --source currency"
```

## Параметры командной строки

| Параметр | Описание |
| --- | --- |
| `--apis` | Список API через запятую (`openmeteo,weather,currency,universities`) |
| `--params` | Параметры для каждого API через `\|` в том же порядке |
| `--format` | Формат файла: `json` (по умолчанию) или `csv` |
| `--mode` | Режим записи: `overwrite` (по умолчанию) или `append` |
| `--file` | Путь к файлу (по умолчанию `data/output.json` или `data/output.csv`) |
| `--read` | Режим чтения файла вместо опроса API |
| `--source` | Необязательный фильтр по имени источника при чтении |
