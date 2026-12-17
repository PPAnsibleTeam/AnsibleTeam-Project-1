#!/usr/bin/env python3
"""Summarize actual k6 CSV samples and Docker/DB samples; never fill missing data."""
import argparse
from pathlib import Path
import re

import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
import pandas as pd


def samples(path):
    return pd.read_csv(
        path,
        usecols=['metric_name', 'metric_value', 'scenario', 'status'],
        dtype={'metric_name': 'category', 'scenario': 'category', 'status': 'category'},
    )


def series(df, metric, scenario=None):
    x = df[df.metric_name == metric]
    if scenario is not None:
        x = x[x.scenario == scenario]
    return x.metric_value.dropna()


def cpu_samples(path, service):
    df = pd.read_csv(path)
    x = df[df.container.str.contains(f'-{service}-', regex=False, na=False)].copy()
    x['cpu_pct'] = pd.to_numeric(x.cpu_pct.str.rstrip('%'), errors='coerce')
    return x.dropna(subset=['cpu_pct'])


def read_run(path, rate, mode, repeat):
    df = samples(path / 'samples.csv')
    profile = dict(line.strip().split('=', 1) for line in (path / 'profile.txt').read_text().splitlines())
    duration = int(profile['duration_seconds'])
    out = {'rate': rate, 'mode': mode, 'repeat': repeat,
           'source': str(path), 'duration_s': duration,
           'order_target_s': int(profile['order_rate']),
           'report_target_s': int(profile['report_rate'])}
    for scenario in ('history', 'create', 'report'):
        x = series(df, 'http_req_duration', scenario)
        if x.empty:
            raise ValueError(f'{path}: no {scenario} duration samples')
        for percentile, label in ((.5, 'p50'), (.95, 'p95'), (.99, 'p99')):
            out[f'{scenario}_{label}_ms'] = x.quantile(percentile)
        reqs = df[(df.metric_name == 'http_reqs') & (df.scenario == scenario)]
        out[f'{scenario}_req_s'] = len(reqs) / duration
        checks = series(df, 'checks', scenario)
        out[f'{scenario}_check_error_pct'] = (1 - checks.mean()) * 100 if len(checks) else float('nan')
        failed = series(df, 'http_req_failed', scenario)
        out[f'{scenario}_http_error_pct'] = failed.mean() * 100 if len(failed) else float('nan')
        status = reqs.status.value_counts().to_dict()
        out[f'{scenario}_statuses'] = ';'.join(f'{k}:{v}' for k, v in sorted(status.items()) if v > 0)
    all_checks = series(df, 'checks')
    out['error_pct'] = (1 - all_checks.mean()) * 100 if len(all_checks) else float('nan')
    out['dropped_iterations'] = series(df, 'dropped_iterations').sum()
    out['total_req_s'] = sum(out[f'{s}_req_s'] for s in ('history', 'create', 'report'))
    for service, key in (('postgres-master', 'master_cpu_pct'), ('postgres-replica', 'replica_cpu_pct'),
                         ('core', 'core_cpu_pct'), ('haproxy', 'haproxy_cpu_pct')):
        x = cpu_samples(path / 'container-stats.csv', service)
        if x.empty:
            raise ValueError(f'{path}: no {service} CPU samples')
        out[key] = x.cpu_pct.median()
    pg = pd.read_csv(path / 'pg-stats.csv')
    pg['timestamp'] = pd.to_datetime(pg.timestamp, utc=True)
    for service, key in (('postgres-master', 'master'), ('postgres-replica', 'replica')):
        x = pg[pg.server == service].sort_values('timestamp').copy()
        x['xact_commit'] = pd.to_numeric(x.xact_commit, errors='coerce')
        x['connections'] = pd.to_numeric(x.connections, errors='coerce')
        out[f'{key}_tps'] = (x.xact_commit.diff() / x.timestamp.diff().dt.total_seconds()).median()
        out[f'{key}_connections'] = x.connections.median()
    lag = pd.read_csv(path / 'replica-lag.csv')
    out['replica_replay_lag_s'] = pd.to_numeric(lag.replay_lag_seconds, errors='coerce').median()
    return out


def plot_pair(aggregate, key, ylabel, destination):
    fig, ax = plt.subplots(figsize=(7, 4))
    for mode in ('REPLICA', 'MASTER'):
        x = aggregate[aggregate['mode'] == mode].sort_values('rate')
        ax.errorbar(x.rate, x[f'{key}_median'],
                    yerr=[x[f'{key}_median']-x[f'{key}_min'], x[f'{key}_max']-x[f'{key}_median']],
                    marker='o', capsize=3, label=mode)
    ax.set(xlabel='Чтений истории в секунду (задано)', ylabel=ylabel)
    ax.grid(alpha=.3)
    ax.legend()
    fig.tight_layout()
    fig.savefig(destination, dpi=150)
    plt.close(fig)


def plot_cpu(root, center, destination):
    fig, axes = plt.subplots(2, 1, figsize=(9, 6), sharex=True)
    for ax, service in zip(axes, ('postgres-master', 'postgres-replica')):
        for mode in ('REPLICA', 'MASTER'):
            path = root / f'rate-{center}' / f'{mode}-1' / 'container-stats.csv'
            df = cpu_samples(path, service)
            df['timestamp'] = pd.to_datetime(df.timestamp, utc=True)
            t = (df.timestamp - df.timestamp.min()).dt.total_seconds()
            ax.plot(t, df.cpu_pct, label=mode)
        ax.set_ylabel(f'{service} CPU, %')
        ax.grid(alpha=.3)
        ax.legend()
    axes[-1].set_xlabel('Секунды от начала замера')
    fig.tight_layout()
    fig.savefig(destination, dpi=150)
    plt.close(fig)


def plot_throughput_errors(aggregate, destination):
    fig, axes = plt.subplots(2, 1, figsize=(7, 6), sharex=True)
    for ax, key, label in ((axes[0], 'total_req_s', 'Фактические запросы/с'),
                           (axes[1], 'error_pct', 'Ошибки check, %')):
        for mode in ('REPLICA', 'MASTER'):
            x = aggregate[aggregate['mode'] == mode].sort_values('rate')
            ax.plot(x.rate, x[f'{key}_median'], marker='o', label=mode)
        ax.set_ylabel(label)
        ax.grid(alpha=.3)
        ax.legend()
    axes[-1].set_xlabel('Чтений истории в секунду (задано)')
    fig.tight_layout()
    fig.savefig(destination, dpi=150)
    plt.close(fig)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('results', type=Path)
    args = parser.parse_args()
    root = args.results.resolve()
    rows = []
    for rate_dir in sorted(root.glob('rate-*')):
        match = re.fullmatch(r'rate-(\d+)', rate_dir.name)
        if not match:
            continue
        rate = int(match.group(1))
        for mode in ('REPLICA', 'MASTER'):
            for repeat in (1, 2, 3):
                path = rate_dir / f'{mode}-{repeat}'
                if not (path / 'samples.csv').exists():
                    raise FileNotFoundError(f'Missing measured run: {path}')
                rows.append(read_run(path, rate, mode, repeat))
    if not rows:
        raise ValueError('No measured runs found')
    runs = pd.DataFrame(rows)
    runs['source'] = runs['source'].map(lambda source: str(Path(source).relative_to(root)))
    runs.to_csv(root / 'runs.csv', index=False)
    keys = ['history_p95_ms', 'create_p95_ms', 'report_p95_ms', 'error_pct',
            'create_check_error_pct',
            'dropped_iterations', 'master_cpu_pct', 'replica_cpu_pct', 'total_req_s']
    grouped = runs.groupby(['rate', 'mode'], as_index=False)[keys].agg(['median', 'min', 'max'])
    grouped.columns = ['_'.join(filter(None, col)) for col in grouped.columns.to_flat_index()]
    grouped['sources'] = grouped.apply(
        lambda r: '; '.join(runs[(runs.rate == r.rate) & (runs['mode'] == r['mode'])].source), axis=1)
    grouped.to_csv(root / 'comparison.csv', index=False)
    with (root / 'comparison.md').open('w') as f:
        f.write('# Сравнение режимов\n\nМедиана [min–max] по трём повторам. CPU указан в процентах одного ядра Docker.\n\n')
        cols = ['rate', 'mode'] + keys
        f.write('| ' + ' | '.join(cols) + ' | Сырые файлы |\n')
        f.write('|' + '|'.join(['---'] * (len(cols)+1)) + '|\n')
        for _, row in grouped.iterrows():
            cells = [str(int(row.rate)), row['mode']]
            cells += [f"{row[f'{key}_median']:.2f} [{row[f'{key}_min']:.2f}–{row[f'{key}_max']:.2f}]" for key in keys]
            sources = runs[(runs.rate == row.rate) & (runs['mode'] == row['mode'])].source
            links = ', '.join(
                f'[{i+1} k6]({Path(s) / "samples.csv"}), '
                f'[{i+1} CPU]({Path(s) / "container-stats.csv"})'
                for i, s in enumerate(sources))
            f.write('| ' + ' | '.join(cells + [links]) + ' |\n')
    plot_pair(grouped, 'history_p95_ms', 'p95 истории, мс', root / 'history-p95.png')
    plot_pair(grouped, 'create_p95_ms', 'p95 создания заказа, мс', root / 'create-p95.png')
    center = sorted(runs.rate.unique())[len(runs.rate.unique()) // 2]
    plot_cpu(root, center, root / 'cpu-timeline.png')
    plot_throughput_errors(grouped, root / 'throughput-errors.png')
    print(f'Analyzed {len(runs)} runs in {root}')


if __name__ == '__main__':
    main()
