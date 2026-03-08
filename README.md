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

## Как запустить бота?

### 1) Собрать bot

**Windows**

```shell
mvnw.cmd -pl bot -am package -DskipTests
```

**Linux/macOS**

```bash
./mvnw -pl bot -am package -DskipTests
```

### 2) Запустить bot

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

## Проверка вручную в Telegram

1. Откройте Telegram и найдите бота по username, который вы задали в BotFather.
   (если воспользовались моим токеном, введите в строке поиска **linktracker_leguenko_bot**)

2. Нажмите Start.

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

### Прогон только для bot

**Windows**

```shell
mvnw.cmd -pl bot -am test
```

**Linux/macOS**

```bash
./mvnw -pl bot -am test
```

