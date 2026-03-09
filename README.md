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

- `TELEGRAM_TOKEN` - обязателен для запуска бота.
- `GITHUB_TOKEN` - желателен для стабильной проверки GitHub.
- `STACKOVERFLOW_KEY` и `STACKOVERFLOW_ACCESS_KEY` - нужны для StackOverflow API.
- `SCRAPPER_BASE_URL` и `BOT_BASE_URL` - адреса сервисов друг для друга.

Для локальной демонстрации можно оставить пустым токен `GITHUB_TOKEN`.

## Как запустить?

### 1) Собрать bot и scrapper

**Windows**

```shell
mvnw.cmd -pl bot,scrapper -am package -DskipTests
```

**Linux/macOS**

```bash
./mvnw -pl bot,scrapper -am package -DskipTests
```

### 2) Запуск в двух терминалах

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
java -jar bot\target\bot-0.0.1.jar
```

**Linux/macOS**

```bash
java -jar bot/target/bot-0.0.1.jar
```

Если имя jar отличается - используйте то, которое выводится командой `dir/ls`

**Windows**

```shell
dir bot\target\*.jar
```

**Linux/macOS**

```bash
ls -1 bot/target/*.jar
```

- Bot по умолчанию работает на `8080`
- Scrapper по умолчанию работает на `8081`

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
