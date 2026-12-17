# Нагрузочные тесты

Сравнивают два режима работы Go API с базой:

- `MASTER` — чтения и записи идут на Master;
- `REPLICA` — чтения идут на Replica, записи на Master.

## Запуск

Нужны Docker с Compose, Python 3 и `.env` в корне проекта с `POSTGRES_PASSWORD`, `MIGRATOR_PASSWORD`, `BOT_PASSWORD`, `REPLICATOR_PASSWORD`.

Основной проект перед запуском остановите (`docker compose down`): он занимает те же порты 15432 и 15433.

Команды выполняются из корня проекта:

```bash
# Проверка, что всё работает: около 2 минут, без отчёта
load-tests/scripts/run-series.sh --smoke

# Полная серия с отчётом: около 2 часов
load-tests/scripts/run-series.sh --full

# Сколько замеров полной серии готово (первые минуты идёт подбор частот, замеров ещё нет)
load-tests/scripts/status.sh load-tests/results/<серия>

# Продолжить прерванную полную серию (если в её папке уже есть selection.txt)
load-tests/scripts/run-series.sh --resume load-tests/results/<серия>
```

Если времени мало, сократите прогрев и замер. Так серия займёт около часа, но p95 и p99 будут менее точными:

```bash
WARMUP_DURATION_SEC=30 RUN_DURATION_SEC=60 load-tests/scripts/run-series.sh --full
```

Полная серия — это 18 замеров: 3 частоты чтения × 2 режима × 3 повтора. Для каждого замера создаётся чистый стенд, после замера он удаляется. Данные основного проекта не затрагиваются.

## Результаты

Каждый запуск создаёт папку `load-tests/results/<дата и время UTC>/`. Начинайте с `report.md`.

| Файл | Что внутри | Откуда |
|---|---|---|
| `report.md` | Все цифры и графики серии, без выводов | `render-report.py` |
| `runs.csv` | Одна строка на каждый замер | `analyze.py` |
| `comparison.csv` | Медиана, минимум и максимум по трём повторам | `analyze.py` |
| `*.png` | Графики для отчёта | `analyze.py` |
| `selection.txt` | Выбранные частоты чтения | `run-series.sh` |
| `run-info.txt`, `host.txt` | Коммит, версия Docker, параметры компьютера | `run-series.sh` |
| `analysis.log`, `analysis-image.txt` | Вывод `analyze.py` и ID его Docker-образа | `run-series.sh` |
| `pilot/` | Проверка `smoke/`, подбор частот `rate-*/` и его итог `cpu-vs-rate.csv` | `run-series.sh` |
| `rate-<частота>/<режим>-<повтор>/` | Исходные данные одного замера | см. ниже |

После `--smoke` есть только `pilot/`, `run-info.txt` и `host.txt`.

В Git попадают только `report.md`, `runs.csv`, `comparison.csv` и графики. Остальное игнорируется и хранится локально, поэтому ссылки из отчёта на папки замеров работают только там, где шёл тест.

Внутри папки замера:

| Файл | Что внутри | Откуда |
|---|---|---|
| `samples.csv`, `summary.json` | Все запросы и итог k6 | k6 |
| `k6.log`, `k6-exit-code.txt` | Вывод k6 и код завершения, 0 — успех | k6 |
| `container-stats.csv` | CPU и память контейнеров | `collect-metrics.sh` |
| `pg-stats.csv`, `replica-lag.csv` | Транзакции, соединения, отставание Replica | `collect-metrics.sh` |
| `haproxy/` | Статистика HAProxy | `collect-metrics.sh` |
| `profile.txt` | Заданная нагрузка | `run-series.sh` |
| `warmup/` | Прогрев, в отчёт не входит | k6 |
| `health.json`, `pg-settings.txt` | Ответ `/health` и настройки репликации | `run-series.sh` |
| `start.log`, `seed.log`, `compose.log`, `cleanup.log` | Запуск стенда, заполнение базы, логи контейнеров, удаление стенда | `run-series.sh` |

**Если тест упал**, причина в последнем по времени логе: `start.log`, `seed.log` или `k6.log`.

## Файлы в `load-tests/`

Вручную запускаются только `run-series.sh` и `status.sh`.

| Файл | Зачем нужен |
|---|---|
| `scripts/run-series.sh` | Главный скрипт, вызывает остальные |
| `scripts/status.sh` | Показывает, сколько замеров готово |
| `scripts/seed-load-data.sh` | Заполняет базу: 10 000 пользователей, 500 000 заказов |
| `scripts/collect-metrics.sh` | Собирает показатели стенда во время замера |
| `scripts/background-watch.sh` | Необязательный: следит за серией и продолжает её после сбоя. Аргументы: папка серии и PID `run-series.sh` |
| `k6/scenario.js` | Какие запросы отправляет k6 |
| `analyze.py` | Считает показатели и строит графики |
| `render-report.py` | Собирает `report.md` |
| `Dockerfile.analysis` | Образ с библиотеками для `analyze.py` |
| `compose.load.override.yaml` | Лимиты контейнеров и выбор режима чтения |
| `haproxy.cfg` | Настройки HAProxy со страницей статистики |
| `dump/` | Схема базы, её сохраняет миграция при запуске стенда. Тестам не нужна, в Git не попадает |
