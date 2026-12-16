"""Aggregate experiment CSVs and render report figures (no simulator changes)."""
from pathlib import Path
import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
import pandas as pd

ROOT = Path(__file__).resolve().parents[1]
DATA = ROOT / 'results' / 'experiments'
OUT = ROOT / 'results' / 'analytics'
LEVELS = {'low': 'Низкая', 'medium': 'Средняя', 'high': 'Высокая'}
STRATEGIES = {'first': 'First Fit', 'best': 'Best Fit', 'worst': 'Worst Fit'}
RESOURCES = ('cpu', 'ram', 'disk')


def resource_metrics(raw, horizon):
    # At the same time several events may occur: retain the final state.
    states = (raw.drop_duplicates(['host_id', 'time'], keep='last')
                 .sort_values(['host_id', 'time']).copy())
    states['dt'] = (states.groupby('host_id')['time'].shift(-1)
                    .fillna(horizon) - states['time'])
    for key in RESOURCES:
        states[f'area_{key}'] = states[f'reserved_{key}'] * states['dt']
    capacities = states.groupby('host_id')[[f'capacity_{k}' for k in RESOURCES]].first()
    areas = states.groupby('host_id')[[f'area_{k}' for k in RESOURCES]].sum()
    fleet = {k: 100 * areas[f'area_{k}'].sum() / (horizon * capacities[f'capacity_{k}'].sum())
             for k in RESOURCES}
    host_ram = 100 * areas['area_ram'] / (horizon * capacities['capacity_ram'])
    timeline = states.groupby('time')['reserved_ram'].sum().sort_index()
    timeline = timeline.reindex(timeline.index.union(pd.Index([horizon]))).ffill()
    return fleet, host_ram, 100 * timeline / capacities['capacity_ram'].sum()


def save(fig, filename):
    fig.tight_layout()
    fig.savefig(OUT / filename, dpi=220, bbox_inches='tight')
    plt.close(fig)


def bars(summary, column, ylabel, filename):
    data = summary.pivot(index='load', columns='strategy', values=column)
    data = data.reindex(index=list(LEVELS.values()), columns=list(STRATEGIES.values()))
    ax = data.plot.bar(figsize=(7.6, 4.1), rot=0)
    ax.set(xlabel='Интенсивность заявок', ylabel=ylabel)
    ax.grid(axis='y', alpha=.25)
    if column == 'served_pct':
        ax.set_ylim(0, 105)
    save(ax.figure, filename)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    records, host_rows, timelines = [], [], {}
    for level, label in LEVELS.items():
        snapshots = {s: pd.read_csv(DATA / level / f'{s}_resources.csv') for s in STRATEGIES}
        # Common observation interval for all strategies within one workload.
        horizon = max(int(raw['time'].max()) for raw in snapshots.values())
        if horizon <= 0:
            raise ValueError('Observation horizon must be positive')
        for strategy, name in STRATEGIES.items():
            requests = pd.read_csv(DATA / level / f'{strategy}_requests.csv')
            completed = requests['rental_status'].eq('COMPLETED')
            fleet, host_ram, timeline = resource_metrics(snapshots[strategy], horizon)
            records.append(dict(load=label, strategy=name, requests=len(requests),
                                served=int(completed.sum()), served_pct=100 * completed.mean(),
                                rejected=int(requests['status'].eq('REJECTED').sum()),
                                failed=int(requests['rental_status'].eq('FAILED').sum()),
                                mean_wait= requests.loc[completed, 'wait_minutes'].mean(),
                                cpu_pct=fleet['cpu'], ram_pct=fleet['ram'], disk_pct=fleet['disk'],
                                horizon=horizon))
            if level == 'high':
                timelines[name] = timeline
                host_rows.extend(dict(host=f'Узел {host}', strategy=name, ram_pct=value)
                                 for host, value in host_ram.items())
    summary = pd.DataFrame(records)
    summary.to_csv(OUT / 'summary.csv', index=False, float_format='%.2f', encoding='utf-8-sig')
    print(summary.round(2).to_string(index=False))
    bars(summary, 'served_pct', 'Обслуженные заявки, %', 'served.png')
    bars(summary, 'mean_wait', 'Среднее ожидание, мин', 'waiting.png')
    fig, ax = plt.subplots(figsize=(8.2, 4.0))
    for name, values in timelines.items():
        ax.step(values.index, values, where='post', label=name, alpha=.85)
    ax.set(xlabel='Виртуальное время, мин', ylabel='Зарезервированная RAM, %', ylim=(0,105))
    ax.legend(); ax.grid(alpha=.25)
    save(fig, 'ram_timeline.png')
    hosts = pd.DataFrame(host_rows)
    hosts.to_csv(OUT / 'host_ram.csv', index=False, float_format='%.2f', encoding='utf-8-sig')
    ax = hosts.pivot(index='host', columns='strategy', values='ram_pct').reindex(columns=list(STRATEGIES.values())).plot.bar(figsize=(7.6, 4.1), rot=0)
    ax.set(xlabel='Вычислительный узел', ylabel='Среднее резервирование RAM, %', ylim=(0,105))
    ax.grid(axis='y', alpha=.25)
    save(ax.figure, 'host_distribution.png')


if __name__ == '__main__':
    main()
