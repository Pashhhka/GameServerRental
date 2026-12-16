"""Run fixed synthetic workloads with all three strategies using existing simulator."""
import csv
import json
import random
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / 'python'))
from simulator import simulate

STRATEGIES = ('first', 'best', 'worst')
LEVELS = {'low': 12, 'medium': 5, 'high': 2}
SEED = 42


def make_scenario(interval):
    rng = random.Random(SEED)
    return {
        'retry_minutes': 5, 'max_wait_minutes': 20,
        'hosts': [
            {'id': 1, 'capacity': [8, 16384, 204800]},
            {'id': 2, 'capacity': [4, 8192, 102400]},
            {'id': 3, 'capacity': [12, 24576, 307200]},
        ],
        'tariffs': [
            {'id': 1, 'game': 'Minecraft', 'resources': [2, 4096, 20480], 'hourly_price': 5},
            {'id': 2, 'game': 'Rust', 'resources': [4, 12288, 51200], 'hourly_price': 15},
            {'id': 3, 'game': 'Generic', 'resources': [4, 6144, 40960], 'hourly_price': 8},
        ],
        'requests': [
            {'id': i + 1, 'tariff_id': rng.choice([1, 2, 3]),
             'arrival': i * interval, 'duration': rng.choice([15, 30, 45, 60])}
            for i in range(120)
        ],
    }


def write_csv(path, rows):
    with path.open('w', encoding='utf-8', newline='') as file:
        writer = csv.DictWriter(file, fieldnames=list(rows[0]))
        writer.writeheader()
        writer.writerows(rows)


def main():
    for level, interval in LEVELS.items():
        scenario = make_scenario(interval)
        source = ROOT / 'scenarios' / 'experiments' / f'{level}.json'
        source.parent.mkdir(parents=True, exist_ok=True)
        source.write_text(json.dumps(scenario, indent=2) + '\n', encoding='utf-8')
        output = ROOT / 'results' / 'experiments' / level
        output.mkdir(parents=True, exist_ok=True)
        for strategy in STRATEGIES:
            requests, resources = simulate(scenario, strategy)
            write_csv(output / f'{strategy}_requests.csv', requests)
            write_csv(output / f'{strategy}_resources.csv', resources)
            print(f'{level:6} {strategy:5}: {sum(r["rental_status"] == "COMPLETED" for r in requests)}/{len(requests)} completed')


if __name__ == '__main__':
    main()
