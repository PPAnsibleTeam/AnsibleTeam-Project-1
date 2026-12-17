#!/usr/bin/env python3
"""Render a data-only Markdown report from one completed load-test series."""

import argparse
import csv
import os
from pathlib import Path


def key_values(path):
    return dict(line.split('=', 1) for line in path.read_text().splitlines() if '=' in line)


def rows(path):
    with path.open(newline='') as source:
        return list(csv.DictReader(source))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('results', type=Path)
    parser.add_argument('output', type=Path)
    args = parser.parse_args()
    result = args.results.resolve()
    output = args.output.resolve()
    run_info = key_values(result / 'run-info.txt')
    selection = key_values(result / 'selection.txt')
    measured = rows(result / 'runs.csv')
    comparison = rows(result / 'comparison.csv')
    if not measured or not comparison:
        raise ValueError('The series has no analyzed measurements')

    def link(name):
        return Path(os.path.relpath(result / name, output.parent)).as_posix()

    def spread(row, metric, digits=2):
        median = float(row[f'{metric}_median'])
        low = float(row[f'{metric}_min'])
        high = float(row[f'{metric}_max'])
        return f'{median:.{digits}f} [{low:.{digits}f}–{high:.{digits}f}]'

    profile = key_values(result / measured[0]['source'] / 'profile.txt')
    warmup = key_values(result / measured[0]['source'] / 'warmup' / 'profile.txt')
    lines = [
        f'# Измерения FastOrder: {result.name}',
        '',
        'Сформировано скриптом `load-tests/render-report.py` из CSV этой серии. '
        'Здесь приведены параметры и измерения без интерпретации.',
        '',
        '## Параметры серии',
        '',
        '| Параметр | Значение |',
        '|---|---|',
        f'| Прогонов в сводке | {len(measured)} |',
        f'| Режимы чтения | {", ".join(sorted(set(row["mode"] for row in measured)))} |',
        f'| Ступени чтения, запросов/с | {selection["rates"]} |',
        f'| Создание заказов, запросов/с | {profile["order_rate"]} |',
        f'| Отчёт администратора, запросов/с | {profile["report_rate"]} |',
        f'| Прогрев перед измерением, с | {warmup["duration_seconds"]} |',
        f'| Длительность измерения, с | {profile["duration_seconds"]} |',
        f'| Git HEAD при запуске | `{run_info["commit"]}` |',
        f'| Профиль ресурсов | [Compose override]({link("../../compose.load.override.yaml")}) |',
        '',
        '## Сводка по трём повторам',
        '',
        'В ячейках: медиана [минимум–максимум]. p95 указан в миллисекундах; '
        'Docker CPU% — процент одного ядра. Пропущенная итерация не является HTTP-ответом.',
        '',
        '| Чтений/с | Режим | CPU Master, % | CPU Replica, % | p95 истории, мс | p95 создания, мс | p95 отчёта, мс |',
        '|---:|:---|---:|---:|---:|---:|---:|',
    ]
    ordered = sorted(comparison, key=lambda x: (int(x['rate']), x['mode']))
    for row in ordered:
        values = [
            row['rate'], row['mode'],
            spread(row, 'master_cpu_pct'), spread(row, 'replica_cpu_pct'),
            spread(row, 'history_p95_ms'), spread(row, 'create_p95_ms'),
            spread(row, 'report_p95_ms'),
        ]
        lines.append('| ' + ' | '.join(values) + ' |')
    lines += [
        '',
        '## Скорость и ошибки',
        '',
        '| Чтений/с | Режим | Факт. запросов/с | Ошибки проверок, % | Ошибки создания, % | Пропущено итераций |',
        '|---:|:---|---:|---:|---:|---:|',
    ]
    for row in ordered:
        values = [
            row['rate'], row['mode'], spread(row, 'total_req_s'),
            spread(row, 'error_pct'), spread(row, 'create_check_error_pct'),
            spread(row, 'dropped_iterations', 0),
        ]
        lines.append('| ' + ' | '.join(values) + ' |')
    lines += [
        '',
        '## Графики',
        '',
        f'![p95 истории]({link("history-p95.png")})',
        '',
        f'![p95 создания заказа]({link("create-p95.png")})',
        '',
        f'![CPU Master и Replica]({link("cpu-timeline.png")})',
        '',
        f'![Частота запросов и ошибки]({link("throughput-errors.png")})',
        '',
        '## Исходные данные',
        '',
        f'- [Показатели каждого измерения]({link("runs.csv")})',
        f'- [Сводка для машинной обработки]({link("comparison.csv")})',
        f'- [Таблица со ссылками на сырые файлы]({link("comparison.md")})',
        f'- [Выбор ступеней]({link("selection.txt")})',
        f'- [Сведения о запуске]({link("run-info.txt")})',
        f'- [Сведения о компьютере]({link("host.txt")})',
        '',
    ]
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text('\n'.join(lines))


if __name__ == '__main__':
    main()
