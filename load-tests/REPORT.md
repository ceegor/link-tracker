# Отчет о нагрузочном тестировании

## Цель тестирования

Цель тестирования - сравнить производительность Scrapper API для `GET /links` с кэшированием в Valkey и без него.

Тестовая нагрузка соответствует рекомендациям из задания:

- примерно 100 отслеживаемых ссылок на пользователя;
- 1000 пользователей;
- примерно 100000 ссылок в PostgreSQL;
- смешанная нагрузка на `GET /links`, `POST /links` и `DELETE /links`;
- соотношение операций чтения и записи близко к `100:1`.

## Окружение

Локальная машина, Docker Desktop, Scrapper запущен из jar-файла.

Инфраструктура:

- PostgreSQL: Docker Compose service `postgres`;
- Valkey Cluster: 3 ноды Docker Compose:
  - `valkey-node-1`;
  - `valkey-node-2`;
  - `valkey-node-3`;
- инструмент нагрузочного тестирования: Docker image `grafana/k6:0.54.0`.

Scrapper запускался с выключенным scheduler, чтобы внешние проверки GitHub/StackOverflow не влияли на результаты:

```cmd
set "APP_SCHEDULER_ENABLED=false"
set "APP_BOT_TRANSPORT=HTTP"
java -jar scrapper\target\scrapper-0.0.1.jar
```

Для запуска без кэша:

```cmd
set "LINKS_CACHE_ENABLED=false"
```

Для запуска с кэшем:

```cmd
set "LINKS_CACHE_ENABLED=true"
```

## Тестовые данные

База данных была заполнена следующим набором данных:

- 1000 чатов;
- 100000 ссылок;
- 100000 подписок;
- 100 ссылок на каждый чат.

Скрипт заполнения:

```cmd
docker cp load-tests\sql\seed-100k-links.sql link-tracker-postgres:/tmp/seed-100k-links.sql
docker exec -i link-tracker-postgres psql -U postgres -d link_tracker -f /tmp/seed-100k-links.sql
```

Проверка:

```cmd
docker exec -i link-tracker-postgres psql -U postgres -d link_tracker -c "select count(*) from links;"
docker exec -i link-tracker-postgres psql -U postgres -d link_tracker -c "select count(*) from subscriptions;"
```

## Сценарий k6

Файл сценария:

```text
load-tests/k6/links-cache.js
```

Команда запуска:

```cmd
docker run --rm -i grafana/k6:0.54.0 run --summary-trend-stats "avg,min,med,p(50),p(90),p(95),p(99),max" -e BASE_URL=http://host.docker.internal:8081 -e VUS=16 -e DURATION=5m -e USERS=1000 - < load-tests\k6\links-cache.js
```

Профиль нагрузки:

- ramp up: 1 минута;
- основной этап: 5 минут;
- ramp down: 30 секунд;
- максимальное количество VU: 16;
- каждая итерация выполняет:
  - 100 запросов `GET /links`;
  - 1 запрос `POST /links`;
  - 1 запрос `DELETE /links`.

## Результаты

| Режим | RPS | Avg | P50 | P90 | P95 | P99 | Failed |
|---|---:|---:|---:|---:|---:|---:|---:|
| Без кэша | 688.13/s | 2.68 ms | 1.99 ms | 3.12 ms | 4.33 ms | 8.62 ms | 0.02% |
| С кэшем Valkey | 781.39/s | 3.86 ms | 2.63 ms | 4.47 ms | 6.11 ms | 11.21 ms | 0.01% |

## Анализ

Кэширование в Valkey увеличило пропускную способность с `688.13 req/s` до `781.39 req/s`, то есть примерно на `13.5%`.

При этом latency в локальном тесте выросла:

- среднее время ответа увеличилось с `2.68 ms` до `3.86 ms`;
- P95 увеличился с `4.33 ms` до `6.11 ms`;
- P99 увеличился с `8.62 ms` до `11.21 ms`.

Наиболее вероятные причины:

- тест выполнялся локально через Docker Desktop и проброс портов;
- каждая итерация выполняет `POST /links` и `DELETE /links`, поэтому записи в кэше часто инвалидируются;
- у каждого чата около 100 ссылок, поэтому PostgreSQL очень быстро обрабатывает запрос;
- Valkey добавляет дополнительный сетевой переход и накладные расходы на JSON-сериализацию и десериализацию.

## Вывод

Кэш Valkey увеличил общую пропускную способность на смешанной нагрузке, но в текущем локальном окружении не уменьшил latency.

Ожидается, что кэш будет полезнее в условиях, где:

- один и тот же чат часто выполняет повторные `GET /links` без частых изменений списка ссылок;
- ответ содержит больше отслеживаемых ссылок;
- PostgreSQL находится под более высокой конкурентной нагрузкой;
- Valkey расположен ближе к приложению в production-like окружении.
