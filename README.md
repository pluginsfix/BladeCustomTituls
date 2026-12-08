# BladeCustomTituls

Плагин на кастомные титулы для Paper / Purpur / Folia (Java 21).

## Возможности

- Настраиваемые редкости (`rarities`) и титулы (`titles`) в `tituls.yml` с поддержкой HEX-цветов (`&#RRGGBB`).
- Интерактивное GUI-меню `/tituls` с пагинацией, фильтром («Все титулы» / «Только открытые»), снятием титула и кнопкой кастомных титулов.
- Физические бирки титулов (активация по ПКМ).
- Интеграция с **LuckPerms** (автоматическая установка суффикса с настраиваемым приоритетом).
- Интеграция с **PlaceholderAPI**.
- Хранение данных в **SQLite** или **MySQL** (HikariCP).
- Полная поддержка **Folia**.

## Команды и права

| Команда | Описание | Право |
|---|---|---|
| `/tituls` | Открыть меню титулов | `bladecustomtituls.use` |
| Кнопка «Кастомные титулы» в `/tituls` | Создание личного титула через меню и чат | `bladecustomtituls.create` |
| `/titul` | Ссылка на создание кастомного титула | — |
| `/titulsadmin give <игрок> <id>` | Выдать титул игроку | `bladecustomtituls.admin` |
| `/titulsadmin take <игрок> <id>` | Забрать титул у игрока | `bladecustomtituls.admin` |
| `/titulsadmin set <игрок> <id>` | Установить активный титул | `bladecustomtituls.admin` |
| `/titulsadmin clear <игрок>` | Сбросить активный титул | `bladecustomtituls.admin` |
| `/titulsadmin giveitem <игрок> <id>` | Выдать физическую бирку титула | `bladecustomtituls.admin` |
| `/titulsadmin reload` | Перезагрузить конфигурацию | `bladecustomtituls.admin` |

## Плейсхолдеры (PlaceholderAPI)

- `%bladecustomtituls_title%` — текущий активный титул игрока.
- `%bladecustomtituls_tab%` — форматированный титул для таба.
- `%bladecustomtituls_board%` — форматированный титул для скорборда.
- `%bladecustomtituls_count%` — количество открытых титулов у игрока.

## Установка

1. Скачайте готовый `.jar` файл из раздела **Releases**.
2. Поместите его в папку `plugins/` вашего сервера.
3. Перезапустите сервер и настройте `config.yml`, `tituls.yml`, `database.yml` и `messages.yml`.
