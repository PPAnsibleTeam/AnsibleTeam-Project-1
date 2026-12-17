#!/usr/bin/env python3
"""Collect one completed load-test series into a Markdown report: data only."""

import argparse
import csv
import math
import os
from pathlib import Path


def key_values(path):
    return dict(line.split('=', 1) for line in path.read_text().splitlines() if '=' in line)


def rows(path):
    with path.open(newline='') as source:
        return list(csv.DictReader(source))


def number(value, digits=2):
    value = float(value) if value else math.nan
    return f'{value:.{digits}f}' if math.isfinite(value) else '—'


def spread(row, metric, digits=2):
    median, low, high = (number(row[f'{metric}_{part}'], digits) for part in ('median', 'min', 'max'))
    return f'{median} [{low}–{high}]'


def percentiles(row, scenario):
    return ' / '.join(number(row[f'{scenario}_{p}_ms'], 1) for p in ('p50', 'p95', 'p99'))


def table(columns, body):
    """columns: (title, function of a row) pairs."""
    lines = ['| ' + ' | '.join(title for title, _ in columns) + ' |', '|' + '---|' * len(columns)]
    lines += ['| ' + ' | '.join(cell(row) for _, cell in columns) + ' |' for row in body]
    return lines + ['']


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('results', type=Path)
    parser.add_argument('output', type=Path)
    args = parser.parse_args()
    result = args.results.resolve()
    output = args.output.resolve()
    run_info = key_values(result / 'run-info.txt')
    selection = key_values(result / 'selection.txt')
    runs = rows(result / 'runs.csv')
    comparison = rows(result / 'comparison.csv')
    if not runs or not comparison:
        raise ValueError('The series has no analyzed measurements')
    runs.sort(key=lambda r: (int(r['rate']), r['mode'], int(r['repeat'])))
    comparison.sort(key=lambda r: (int(r['rate']), r['mode']))
    profile = key_values(result / runs[0]['source'] / 'profile.txt')
    warmup = key_values(result / runs[0]['source'] / 'warmup' / 'profile.txt')

    def link(name):
        return Path(os.path.relpath(result / name, output.parent)).as_posix()

    group = [('Чтений/с', lambda r: r['rate']), ('Режим', lambda r: r['mode'])]
    run = group + [('Повтор', lambda r: f'[{r["repeat"]}]({link(r["source"])})')]

    lines = [f'# Нагрузочный тест {result.name}', '', '## Параметры', '']
    lines += table([('Параметр', lambda r: r[0]), ('Значение', lambda r: r[1])], [
        ('Коммит', f'`{run_info["commit"]}`'),
        ('Замеров', str(len(runs))),
        ('Чтение истории, запросов/с', selection['rates'].replace(',', ', ')),
        ('Создание заказов, запросов/с', profile['order_rate']),
        ('Отчёт администратора, запросов/с', profile['report_rate']),
        ('Прогрев, с', warmup['duration_seconds']),
        ('Замер, с', profile['duration_seconds']),
    ])

    lines += ['## Сводка', '', 'Медиана [минимум–максимум] по повторам. CPU: 100% = одно ядро.', '']
    lines += table(group + [
        ('p95 истории, мс', lambda r: spread(r, 'history_p95_ms')),
        ('p95 создания, мс', lambda r: spread(r, 'create_p95_ms')),
        ('p95 отчёта, мс', lambda r: spread(r, 'report_p95_ms')),
        ('CPU Master, %', lambda r: spread(r, 'master_cpu_pct')),
        ('CPU Replica, %', lambda r: spread(r, 'replica_cpu_pct')),
    ], comparison)
    lines += table(group + [
        ('Выполнено запросов/с', lambda r: spread(r, 'total_req_s')),
        ('Ошибки, %', lambda r: spread(r, 'error_pct')),
        ('Ошибки создания, %', lambda r: spread(r, 'create_check_error_pct')),
        ('Не запущено итераций', lambda r: spread(r, 'dropped_iterations', 0)),
    ], comparison)

    lines += ['## Все замеры', '', 'Номер повтора ведёт в папку с исходными данными.', '',
              '### Запросы', '', 'Время ответа: p50 / p95 / p99, мс.', '']
    lines += table(run + [
        ('История', lambda r: percentiles(r, 'history')),
        ('Создание', lambda r: percentiles(r, 'create')),
        ('Отчёт', lambda r: percentiles(r, 'report')),
        ('Запросов/с', lambda r: number(r['total_req_s'])),
        ('Ошибки, %', lambda r: number(r['error_pct'])),
        ('Не запущено итераций', lambda r: number(r['dropped_iterations'], 0)),
    ], runs)
    lines += ['### Стенд', '', 'Медианы за время замера. TPS — транзакций в секунду.', '']
    lines += table(run + [
        ('CPU Master, %', lambda r: number(r['master_cpu_pct'])),
        ('CPU Replica, %', lambda r: number(r['replica_cpu_pct'])),
        ('CPU Go API, %', lambda r: number(r['core_cpu_pct'])),
        ('CPU HAProxy, %', lambda r: number(r['haproxy_cpu_pct'])),
        ('TPS Master', lambda r: number(r['master_tps'], 1)),
        ('TPS Replica', lambda r: number(r['replica_tps'], 1)),
        ('Соединений Master', lambda r: number(r['master_connections'], 0)),
        ('Соединений Replica', lambda r: number(r['replica_connections'], 0)),
        ('Отставание Replica, с', lambda r: number(r['replica_replay_lag_s'], 3)),
    ], runs)

    lines += ['## Графики', '']
    for title, name in (('p95 истории', 'history-p95.png'), ('p95 создания заказа', 'create-p95.png'),
                        ('CPU Master и Replica', 'cpu-timeline.png'),
                        ('Запросы/с и ошибки', 'throughput-errors.png')):
        lines += [f'![{title}]({link(name)})', '']
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_text('\n'.join(lines))


if __name__ == '__main__':
    main()
