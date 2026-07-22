# Observability

Документ описывает мониторинг LinkTracker: подключенные метрики, PromQL-запросы для Grafana dashboard и запуск observability-инфраструктуры.

## Инфраструктура

В `docker-compose.yml` добавлены сервисы:

- `prometheus` - собирает метрики pull-моделью;
- `grafana` - отображает dashboard на основе Prometheus datasource.

Конфигурация Prometheus находится в файле:

```text
observability/prometheus/prometheus.yml
```

Dashboard Grafana сохранен в файле:

```text
observability/grafana/dashboards/linktracker-dashboard.json
```

PromQL-запросы также продублированы в файле:

```text
example_pql.txt
```

## Запуск мониторинга

Поднять Prometheus и Grafana:

```shell
docker compose up -d prometheus grafana
```

Поднять инфраструктуру приложения:

```shell
docker compose up -d postgres kafka-1 kafka-2 kafka-3 schema-registry kafka-init valkey-node-1 valkey-node-2 valkey-node-3 valkey-cluster-init
```

Собрать приложения:

```shell
mvnw.cmd -pl scrapper,bot,ai-agent -am package -DskipTests
```

Запустить приложения в отдельных терминалах:

```shell
java -jar scrapper\target\scrapper-0.0.1.jar
```

```shell
java -jar bot\target\bot-0.0.1-exec.jar
```

```shell
java -jar ai-agent\target\ai-agent-0.0.1.jar
```

## URL

Prometheus:

```text
http://localhost:9099
```

Grafana:

```text
http://localhost:3000
```

Grafana credentials:

```text
admin / admin
```

Metrics endpoints:

```text
http://localhost:8081/metrics
http://localhost:8011/metrics
http://localhost:8082/metrics
```

`bot` публикует метрики на отдельном management-порту `8011`.

## Подключение Grafana к Prometheus

В Grafana нужно добавить datasource:

```text
Connections -> Data sources -> Add data source -> Prometheus
```

URL внутри Docker Compose network:

```text
http://prometheus:9090
```

После этого нужно импортировать dashboard JSON из:

```text
observability/grafana/dashboards/linktracker-dashboard.json
```

## Подключенные метрики

### Общие Spring Boot / JVM metrics

Все приложения публикуют стандартные Actuator/Micrometer метрики:

- `http_server_requests_seconds_count` - количество HTTP-запросов;
- `http_server_requests_seconds_sum` - суммарная длительность HTTP-запросов;
- `jvm_memory_used_bytes` - используемая JVM-память;
- `process_resident_memory_bytes` - resident memory процесса;
- `application_started_time_seconds` - время старта приложения.

Общий label:

```text
application
```

Значения:

```text
bot
scrapper
ai-agent
```

### Bot metrics

`telegram_requests_total`

Количество входящих Telegram text updates.

Labels:

- `request_type` - `command` или `message`.

`command_requests_total`

Количество обработанных bot-команд.

Labels:

- `command` - имя команды.

`command_duration_ms`

Histogram длительности обработки bot-операций в миллисекундах.

Prometheus series:

- `command_duration_ms_bucket`
- `command_duration_ms_count`
- `command_duration_ms_sum`

Labels:

- `scope` - тип операции, например `command` или `scrapper_sync_api`;
- `scope_type` - команда или метод Scrapper API.

`sent_notification_total`

Количество отправленных уведомлений пользователям.

### Scrapper metrics

`api_requests_total`

Количество входящих API-запросов к Scrapper.

Labels:

- `source` - источник/endpoint запроса, например `links_get`, `links_post`, `tags_get`.

`links_on_track`

Количество активных ссылок в БД, поставленных на мониторинг.

Labels:

- `tracked_source` - `github.com` или `stackoverflow.com`.

В задании метрика названа `links_on_track_total`, но Micrometer Prometheus registry экспортирует gauge без суффикса `_total`, поэтому фактическое имя в Prometheus: `links_on_track`.

`request_duration_ms`

Histogram длительности операций Scrapper в миллисекундах.

Prometheus series:

- `request_duration_ms_bucket`
- `request_duration_ms_count`
- `request_duration_ms_sum`

Labels:

- `scope` - `database` или `external_source`;
- `scope_type` - объект операции, например `links`, `tags`, `github.com`, `stackoverflow.com`.

## PromQL-запросы dashboard

### Request rate

```promql
sum by (application, method, uri, status) (
  rate(http_server_requests_seconds_count{application=~"$application"}[5m])
)
```

Показывает RPS по приложению, HTTP-методу, URI и статусу.

![Request rate](observability/screenshots/request-rate.png)

### Error rate

```promql
sum by (application, status) (
  rate(http_server_requests_seconds_count{application=~"$application",status=~"5.."}[5m])
)
```

Показывает частоту 5xx-ошибок.

![Error rate](observability/screenshots/error-rate.png)

### HTTP average duration

```promql
sum by (application, uri) (
  rate(http_server_requests_seconds_sum{application=~"$application"}[5m])
)
/
sum by (application, uri) (
  rate(http_server_requests_seconds_count{application=~"$application"}[5m])
)
```

Показывает среднюю длительность HTTP-запросов.

![HTTP average duration](observability/screenshots/http-average-duration.png)

### JVM memory used

```promql
sum by (application, area) (
  jvm_memory_used_bytes{application=~"$application"}
)
```

Показывает используемую JVM-память.

![JVM memory used](observability/screenshots/jvm-memory-used.png)

### Telegram requests per second

```promql
sum by (request_type) (
  rate(telegram_requests_total{application="bot"}[5m])
)
```

Показывает частоту пользовательских сообщений в bot.

![Telegram requests per second](observability/screenshots/telegram-requests-per-second.png)

### Commands per second

```promql
sum by (command) (
  rate(command_requests_total{application="bot"}[5m])
)
```

Показывает частоту обработки bot-команд.

![Commands per second](observability/screenshots/commands-per-second.png)

### Active monitored links

```promql
links_on_track{application="scrapper"}
```

Показывает количество активных отслеживаемых ссылок по источнику.

![Active monitored links](observability/screenshots/active-monitored-links.png)

### Scrape duration p50/p95/p99

```promql
histogram_quantile(
  0.50,
  sum by (scope_type, le) (
    rate(request_duration_ms_bucket{application="scrapper",scope="external_source"}[5m])
  )
)
```

```promql
histogram_quantile(
  0.95,
  sum by (scope_type, le) (
    rate(request_duration_ms_bucket{application="scrapper",scope="external_source"}[5m])
  )
)
```

```promql
histogram_quantile(
  0.99,
  sum by (scope_type, le) (
    rate(request_duration_ms_bucket{application="scrapper",scope="external_source"}[5m])
  )
)
```

Показывает p50, p95 и p99 длительности scrape-операций для GitHub и StackOverflow.

В dashboard легенды заданы явно:

```text
p50 {{scope_type}}
p95 {{scope_type}}
p99 {{scope_type}}
```

![Scrape duration p50/p95/p99](observability/screenshots/scrape-duration-percentiles.png)

### Command duration p50/p95/p99

```promql
histogram_quantile(
  0.50,
  sum by (scope_type, le) (
    rate(command_duration_ms_bucket{application="bot",scope="command"}[5m])
  )
)
```

```promql
histogram_quantile(
  0.95,
  sum by (scope_type, le) (
    rate(command_duration_ms_bucket{application="bot",scope="command"}[5m])
  )
)
```

```promql
histogram_quantile(
  0.99,
  sum by (scope_type, le) (
    rate(command_duration_ms_bucket{application="bot",scope="command"}[5m])
  )
)
```

Показывает p50, p95 и p99 длительности обработки команд в bot.

В dashboard легенды заданы явно:

```text
p50 {{scope_type}}
p95 {{scope_type}}
p99 {{scope_type}}
```

![Command duration p50/p95/p99](observability/screenshots/command-duration-percentiles.png)

### Scrapper API requests

```promql
sum by (source) (
  rate(api_requests_total{application="scrapper"}[5m])
)
```

Показывает частоту API-запросов к Scrapper.

![Scrapper API requests](observability/screenshots/scrapper-api-requests.png)

### Sent notifications

```promql
sum (
  rate(sent_notification_total{application="bot"}[5m])
)
or vector(0)
```

Показывает частоту отправленных уведомлений. `or vector(0)` используется, чтобы панель показывала `0`, если уведомлений еще не было.

![Sent notifications](observability/screenshots/sent-notifications.png)
