# LinkTracker

LinkTracker – Telegram-бот, который отслеживает изменения на веб-страницах и оперативно информирует пользователя о них.

# Инструкция по запуску бота

## Как получить Telegram токен? (2 варианта)

### Вариант A: создать свой токен через BotFather

1. В Telegram найти бота **@BotFather**
2. Выполнить команду `/newbot`
3. Указать:
   - название бота (любое)
   - username бота (обязательно заканчивается на `bot`, например `linktracker_bot`)
4. BotFather выдаст токен вида `123456789:AA...` — это и есть `TELEGRAM_TOKEN`.

### Вариант B: использовать мой готовый токен

**Токен не хранится в репозитории.**
Поэтому вставляю его сюда: 8377901618:AAG5KhqEdZv4mcC36SRxrWnYIflVnMfC7jY

---

## Настройка конфигурации (.env)

В корне репозитория (рядом с parent `pom.xml`) создайте файл `.env` и вставьте в него
либо свой созданный токен, либо мой:

```properties
TELEGRAM_TOKEN=ТЕЛЕГРАМ_ТОКЕН
```

Для scrapper нужно так же добавить:

```properties
GITHUB_TOKEN=ГИТХАБ_ТОКЕН
STACKOVERFLOW_KEY=СТЕКОВЕРФЛОУ_КЛЮЧ
STACKOVERFLOW_ACCESS_KEY=СТЕКОВЕРФЛОУ_ТОКЕН_ДОСТУПА
```

А так же для взаимодействия сервисов необходимо добавить:

```properties
SCRAPPER_BASE_URL=http://localhost:8081
BOT_BASE_URL=http://localhost:8080
```

Так же в `.env` необходимо добавить:

```properties
SCRAPPER_DB_URL=jdbc:postgresql://localhost:55432/link_tracker
SCRAPPER_DB_USERNAME=postgres
SCRAPPER_DB_PASSWORD=postgres
```

- `TELEGRAM_TOKEN` - обязателен для запуска бота.
- `GITHUB_TOKEN` - желателен для стабильной проверки GitHub.
- `STACKOVERFLOW_KEY` и `STACKOVERFLOW_ACCESS_KEY` - нужны для StackOverflow API.
- `SCRAPPER_BASE_URL` и `BOT_BASE_URL` - адреса сервисов друг для друга.
- `SCRAPPER_DB_URL`, `SCRAPPER_DB_USERNAME`, `SCRAPPER_DB_PASSWORD` - подключение scrapper к PostgreSQL

Для локальной демонстрации можно оставить пустым токен `GITHUB_TOKEN`.

## Как запустить?

### 1) Поднять PostgreSQL

**Windows/Linux/macOS**

```shell
docker compose up -d postgres
```

или

```shell
docker compose up -d
```

Проверить, что контейнер поднялся:

```shell
docker ps
```

Ожидается контейнер `link-tracker-postgres`.

### 2) Собрать bot и scrapper

**Windows**

```shell
mvnw.cmd -pl bot,scrapper -am package -DskipTests
```

**Linux/macOS**

```bash
./mvnw -pl bot,scrapper -am package -DskipTests
```

### 3) Запуск в двух терминалах

### Сначала scrapper

**Из корня репозитория:**

**Windows**

```shell
java -jar scrapper\target\scrapper-0.0.1.jar
```

**Linux/macOS**

```bash
java -jar scrapper/target/scrapper-0.0.1.jar
```

### Потом bot

**Из корня репозитория:**

**Windows**

```shell
java -jar bot\target\bot-0.0.1-exec.jar
```

**Linux/macOS**

```bash
java -jar bot/target/bot-0.0.1.jar
```

Если имя jar отличается - используйте то, которое выводится командой `dir/ls`

**Windows**

```shell
dir bot\target\*.jar
dir scrapper\target\*.jar
```

**Linux/macOS**

```bash
ls -1 bot/target/*.jar
ls -1 scrapper/target/*.jar
```

- Bot по умолчанию работает на `8080`
- Scrapper по умолчанию работает на `8081`
- PostgreSQL по умолчанию на `55432`

## Docker-образы приложений

Перед сборкой Docker-образов нужно собрать jar-файлы приложений:

**Windows**

```shell
mvnw.cmd -pl scrapper,bot,ai-agent -am package -DskipTests
```

**Linux/macOS**

```bash
./mvnw -pl scrapper,bot,ai-agent -am package -DskipTests
```

Сборка Docker-образов из корня репозитория:

```shell
docker build -f docker/scrapper.Dockerfile -t link-tracker-scrapper:hw10 .
docker build -f docker/bot.Dockerfile -t link-tracker-bot:hw10 .
docker build -f docker/ai-agent.Dockerfile -t link-tracker-ai-agent:hw10 .
```

Проверка собранных образов:

```shell
docker images | findstr link-tracker
```

Пример публикации образов в Docker Registry:

```shell
docker tag link-tracker-scrapper:hw10 <registry>/link-tracker-scrapper:hw10
docker tag link-tracker-bot:hw10 <registry>/link-tracker-bot:hw10
docker tag link-tracker-ai-agent:hw10 <registry>/link-tracker-ai-agent:hw10

docker push <registry>/link-tracker-scrapper:hw10
docker push <registry>/link-tracker-bot:hw10
docker push <registry>/link-tracker-ai-agent:hw10
```

`<registry>` - адрес Docker Registry, например Docker Hub или GitLab Container Registry.

## Проверка вручную в Telegram

1. Откройте Telegram и найдите бота по username, который вы задали в BotFather.
   (если воспользовались моим токеном, введите в строке поиска **linktracker_leguenko_bot**)

2. Нажмите Start.

3. Выполните /track.

4. Отправьте ссылку на GitHub-репозиторий.

5. При желании укажите теги и фильтры, либо /skip.

6. Подождите, пока scheduler запомнит текущее состояние ссылки.

7. Сделайте новый commit/push в репозиторий.

8. Дождитесь уведомления от бота.

### Команды docker для проверки данных в PostgreSQL

```shell
docker exec -it link-tracker-postgres psql -U postgres -d link_tracker -c "select id, created_at from chats order by created_at desc;"
docker exec -it link-tracker-postgres psql -U postgres -d link_tracker -c "select * from links;"
docker exec -it link-tracker-postgres psql -U postgres -d link_tracker -c "select * from subscriptions;"
docker exec -it link-tracker-postgres psql -U postgres -d link_tracker -c "select * from tags;"
docker exec -it link-tracker-postgres psql -U postgres -d link_tracker -c "select * from filters;"
```

## Тесты

### Прогон тестов

**Windows**

```shell
mvnw.cmd clean verify
```

**Linux/macOS**

```bash
./mvnw clean verify
```

### Локально с бонусными тестами

```shell
mvnw.cmd -Pcontainers -pl scrapper -am verify
```

**Для бонусных тестов с Testcontainers должен быть запущен Docker Desktop**

## Остановка приложения

Остановить `bot` и `scrapper` можно обычным `Ctrl+C`.

Остановить PostgreSQL:

```shell
docker compose down
```

Если нужно удалить данные БД вместе с volume:

```shell
docker compose down -v
```

## Valkey и кэширование

Scrapper использует Valkey для кэширования ответа `GET /links`.
Для `GET /links` используется двухуровневое кэширование:

1. локальный client-side cache в памяти Scrapper.
2. server-side cache в Valkey.

При первом обращении Scrapper читает данные из БД и сохраняет JSON-ответ в Valkey и локальный JVM-кэш.
При повторном обращении того же `Tg-Chat-Id` ответ сначала берётся из локального client-side cache.
Если локальная запись отсутствует, Scrapper обращается к Valkey, а затем при промахе - к БД.

Для согласованности локального кэша используется Valkey `CLIENT TRACKING` в режиме `BCAST`
с префиксом ключей `links::`. При изменении ключа в Valkey Scrapper получает invalidation push-событие
и удаляет соответствующую запись из локального client-side cache.

Ключ кэша строится по значению заголовка `Tg-Chat-Id`, например:

```text
links::1
```

Значение хранится как JSON тела ответа `GET /links`.
Кэш инвалидируется при добавлении, удалении и изменении тегов отслеживаемых ссылок.

### Запуск инфраструктуры с Valkey

Поднять PostgreSQL, Kafka и Valkey Cluster:

```shell
docker compose up -d postgres kafka-1 kafka-2 kafka-3 schema-registry kafka-init valkey-node-1 valkey-node-2 valkey-node-3 valkey-cluster-init
```

Проверить состояние Valkey Cluster:

```shell
docker logs link-tracker-valkey-init
docker run --rm valkey/valkey:8.0-alpine valkey-cli -h host.docker.internal -c -p 7001 cluster info
```

В выводе должно быть:

```text
cluster_state:ok
```

### Настройки кэша

Кэширование `GET /links` настраивается переменными окружения:

```properties
LINKS_CACHE_ENABLED=true
LINKS_CACHE_TTL=5m
LINKS_CLIENT_SIDE_CACHE_ENABLED=true
LINKS_CLIENT_SIDE_CACHE_MAX_ENTRIES=10000
VALKEY_CLUSTER_NODES=localhost:7001,localhost:7002,localhost:7003
VALKEY_CLUSTER_MAX_REDIRECTS=3
VALKEY_CONNECT_TIMEOUT=3s
VALKEY_TIMEOUT=3s
```

Для запуска Scrapper с обычным транспортом `KAFKA` и включенным scheduler достаточно не переопределять
`APP_BOT_TRANSPORT` и `APP_SCHEDULER_ENABLED`:

```shell
java -jar scrapper\target\scrapper-0.0.1.jar
```

Для ручной проверки кэша scheduler можно временно отключить:

```shell
set "APP_SCHEDULER_ENABLED=false"
set "APP_BOT_TRANSPORT=HTTP"
java -jar scrapper\target\scrapper-0.0.1.jar
```

### Ручная проверка кэша

```shell
curl.exe -X POST "http://localhost:8081/tg-chat/1"
curl.exe -X POST "http://localhost:8081/links" -H "Content-Type: application/json" -H "Tg-Chat-Id: 1" -d "{""link"":""https://github.com/spring-projects/spring-framework"",""tags"":[""work""],""filters"":[]}"
curl.exe "http://localhost:8081/links" -H "Tg-Chat-Id: 1"
docker run --rm valkey/valkey:8.0-alpine valkey-cli -h host.docker.internal -c -p 7001 get "links::1"
docker run --rm valkey/valkey:8.0-alpine valkey-cli -h host.docker.internal -c -p 7001 ttl "links::1"
```

После удаления ссылки ключ должен исчезнуть из Valkey:

```shell
curl.exe -X DELETE "http://localhost:8081/links" -H "Content-Type: application/json" -H "Tg-Chat-Id: 1" -d "{""link"":""https://github.com/spring-projects/spring-framework""}"
docker run --rm valkey/valkey:8.0-alpine valkey-cli -h host.docker.internal -c -p 7001 get "links::1"
```

Локальный client-side cache можно отключить отдельно, оставив кэширование Valkey:

```shell
set "LINKS_CLIENT_SIDE_CACHE_ENABLED=false"
```

## Нагрузочное тестирование

Для нагрузочного тестирования используется k6.

Seed для 100000 ссылок:

```shell
docker cp load-tests\sql\seed-100k-links.sql link-tracker-postgres:/tmp/seed-100k-links.sql
docker exec -i link-tracker-postgres psql -U postgres -d link_tracker -f /tmp/seed-100k-links.sql
```

Проверка количества данных:

```shell
docker exec -i link-tracker-postgres psql -U postgres -d link_tracker -c "select count(*) from links;"
docker exec -i link-tracker-postgres psql -U postgres -d link_tracker -c "select count(*) from subscriptions;"
```

Запуск k6:

```shell
docker run --rm -i grafana/k6:0.54.0 run --summary-trend-stats "avg,min,med,p(50),p(90),p(95),p(99),max" -e BASE_URL=http://host.docker.internal:8081 -e VUS=16 -e DURATION=5m -e USERS=1000 - < load-tests\k6\links-cache.js
```

Отчет о результатах нагрузочного тестирования находится в файле
[`load-tests/REPORT.md`](load-tests/REPORT.md).

