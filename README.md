# Многопоточный агрегатор данных из REST API (Этап 2)

Курсовая работа по дисциплине «Объектно-ориентированное программирование».  
**Этап 2**: Spring Boot приложение для параллельного периодического опроса открытых REST API, приведения ответов к единой модели, потокобезопасного сохранения в файлы (JSON и CSV) и управления через собственный REST API.

---

## Используемые технологии

- **Java 21+** (`java.net.http.HttpClient`, `java.nio.file`, `record`, `ScheduledExecutorService`)
- **Spring Boot 3.4.5** (REST API, Dependency Injection, `@ConfigurationProperties`)
- **Gradle** (система сборки)
- **Jackson** (парсинг JSON-ответов, сериализация и десериализация)
- **Apache Commons CSV** (чтение и запись CSV-файлов)
- **SLF4J + Logback** (логирование в консоль и в файл с точностью до миллисекунд)
- **JUnit 5, Mockito, MockMvc, Awaitility** (модульное, веб- и многопоточное тестирование)
- **JaCoCo** (контроль покрытия кода тестами по строкам ≥ 70%)

---

## Выбранные API

В проекте используются четыре открытых REST API, не требующих ключей авторизации:

1. **Open-Meteo** (`openmeteo`) — текущая погода по координатам.
   - Документация: https://open-meteo.com/en/docs
   - Формат параметра: `latitude;longitude` (например, `59.93;30.31`).
   - Извлекаемые данные: температура, скорость ветра, код погоды, время измерения.

2. **wttr.in** (`weather`) — текущая погода по названию города.
   - Документация: https://github.com/chubin/wttr.in
   - Формат параметра: название города (например, `Moscow`).
   - Извлекаемые данные: температура (`temp_C`), описание погоды (`weatherDesc`), влажность (`humidity`).

3. **Frankfurter** (`currency`) — актуальные курсы валют.
   - Документация: https://frankfurter.dev/
   - Формат параметра: `FROM;TO` (например, `USD;EUR`).
   - Извлекаемые данные: дата, исходная и целевая валюты, курс обмена.

4. **Hipolabs Universities** (`universities`) — поиск университетов по стране.
   - Документация: https://github.com/Hipo/university-domains-list
   - Формат параметра: название страны (например, `Germany`).
   - Извлекаемые данные: название университета, страна, ссылка на сайт.

Все API принимают query-параметры и возвращают JSON-ответы с вложенными объектами или массивами.

---

## Архитектура проекта

Код разделён на независимые слои ответственности:

- `config` — `AppConfig` (объявление Spring-бинов `HttpClient` и `ScheduledExecutorService` с корректным завершением при остановке контекста) и `PollingProperties` (привязка настроек из `application.yml`).
- `http` — `ApiHttpClient` (отправка HTTP GET-запросов, таймауты, проверка статус-кодов 2xx).
- `source` — интерфейс `ApiSource` и 4 Spring-компонента (`OpenMeteoSource`, `WeatherSource`, `CurrencySource`, `UniversitySource`), инкапсулирующие валидацию параметров, формирование URL и маппинг JSON.
- `model` — неизменяемая единая модель записи `AggregatedRecord`.
- `storage` — интерфейс `DataStorage`, перечисление `WriteMode` (`OVERWRITE`, `APPEND`) и потокобезопасные (`synchronized`) реализации `JsonStorage` и `CsvStorage`.
- `scheduler` — `PollingScheduler` (управление пулом потоков, запуск задач через `scheduleWithFixedDelay`, остановка задач и корректное завершение в `@PreDestroy`).
- `service` — `AggregatorService` (оркестрация опроса, изоляция ошибок отдельных запросов, выбор хранилища и чтение данных).
- `controller` — тонкие REST-контроллеры `PollingController` и `DataController` (без бизнес-логики и прямых HTTP-вызовов).
- `dto` — модели запросов и ответов REST API (`StartPollingRequest`, `PollingStatusResponse`).
- `exception` — `PollingAlreadyRunningException` и глобальный обработчик `GlobalExceptionHandler` (`@RestControllerAdvice`).

### Ключевые особенности реализации
- **Расширяемость (OCP):** новый источник добавляется созданием одного класса с `@Component` и `implements ApiSource` — Spring автоматически внедрит его в `AggregatorService`.
- **Ограничение параллелизма и интервала:** пул `ScheduledExecutorService` ограничен `max-concurrent-tasks` потоками, а `scheduleWithFixedDelay` гарантирует повторный запуск задачи не раньше, чем через `interval-seconds` после её завершения.
- **Отказоустойчивость:** сетевые ошибки, таймауты, прерывания и ошибки валидации параметров перехватываются на уровне отдельной задачи и не останавливают остальные потоки.
- **Потокобезопасность:** методы чтения и записи в `JsonStorage` и `CsvStorage` синхронизированы (`synchronized`).

---

## Конфигурация

Настройки по умолчанию задаются в `src/main/resources/application.yml`:

```yaml
server:
  port: 8080

polling:
  max-concurrent-tasks: 2
  interval-seconds: 10
  format: json
  mode: append
  file-path: data/output.json
  sources:
    openmeteo:
      - "59.93;30.31"
      - "55.75;37.62"
    weather:
      - "Moscow"
      - "Berlin"
    currency:
      - "USD;EUR"
      - "EUR;GBP"
    universities:
      - "Germany"
      - "France"
```

---

## Сборка, тестирование и запуск

### Сборка проекта
```bash
./gradlew compileJava
```

### Запуск тестов и проверка покрытия JaCoCo (≥ 70%)
```bash
./gradlew clean check
```
Сборка автоматически падает, если покрытие по строкам ниже 70%.  
HTML-отчёт JaCoCo генерируется по пути: `build/reports/jacoco/test/html/index.html`.

### Запуск Spring Boot приложения
```bash
./gradlew bootRun
```

---

## REST API

### 1. Запуск опроса
`POST /polling/start`

Тело запроса необязательно. Если тело не передано или часть полей отсутствует, используются значения по умолчанию из `application.yml`. Если для источника передан свой список параметров, он заменяет список из конфигурации.

Запуск с настройками по умолчанию:
```bash
curl -X POST http://localhost:8080/polling/start
```

Запуск с переопределением параметров:
```bash
curl -X POST http://localhost:8080/polling/start \
  -H "Content-Type: application/json" \
  -d '{
    "format": "csv",
    "mode": "overwrite",
    "sources": {
      "openmeteo": ["59.93;30.31"],
      "currency": ["USD;EUR"]
    }
  }'
```

Ответы:
- `200 OK` — `{"status": "started"}`
- `409 Conflict` — `{"error": "Опрос уже запущен"}`
- `400 Bad Request` — `{"error": "..."}` (неизвестный источник, пустой список параметров, неверный формат или режим записи)

### 2. Остановка опроса
`POST /polling/stop`

Отменяет запланированные задачи и останавливает опрос.
```bash
curl -X POST http://localhost:8080/polling/stop
```

Ответ:
- `200 OK` — `{"status": "stopped"}`

### 3. Статус опроса
`GET /polling/status`

Возвращает состояние планировщика, активные источники и параметры `maxConcurrentTasks` (`n`) и `intervalSeconds` (`t`).
```bash
curl http://localhost:8080/polling/status
```

Пример ответа:
```json
{
  "running": true,
  "activeSources": {
    "openmeteo": ["59.93;30.31", "55.75;37.62"],
    "weather": ["Moscow", "Berlin"]
  },
  "maxConcurrentTasks": 2,
  "intervalSeconds": 10
}
```

### 4. Просмотр собранных данных
`GET /data` (с опциональным фильтром `?source=<name>`)

Все записи:
```bash
curl http://localhost:8080/data
```

Фильтрация по конкретному источнику:
```bash
curl "http://localhost:8080/data?source=openmeteo"
```

---

## Формат хранимых данных

Все ответы приводятся к единой модели `AggregatedRecord`:

```json
[
  {
    "sourceName": "openmeteo",
    "requestParams": "59.93;30.31",
    "fetchedAt": "2026-11-29T21:14:18.301836Z",
    "payload": {
      "temperature": -1.0,
      "windspeed": 12.6,
      "weathercode": 3,
      "time": "2026-11-29T21:00"
    }
  },
  {
    "sourceName": "currency",
    "requestParams": "USD;EUR",
    "fetchedAt": "2026-11-29T21:14:20.387768Z",
    "payload": {
      "date": "2026-11-27",
      "from": "USD",
      "to": "EUR",
      "rate": 0.91266
    }
  }
]
```

В формате CSV данные сохраняются с заголовками `source,params,fetchedAt,payload`, где колонка `payload` содержит экранированный JSON-объект.

---

## Логирование

События начала и завершения каждого опроса записываются в консоль и в файл `logs/polling.log` с точностью до миллисекунд:

```text
00:14:16.932 [START] openmeteo params=59.93;30.31
00:14:18.319 [END] openmeteo params=59.93;30.31 OK
00:14:20.989 [END] universities params=Germany INTERRUPTED
```