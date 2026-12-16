import argparse
import csv
import json
from pathlib import Path
from simulator import simulate


def write_csv(path, rows):
    if rows:
        with path.open('w', encoding='utf-8', newline='') as f:
            writer = csv.DictWriter(f, fieldnames=rows[0].keys())
            writer.writeheader()
            writer.writerows(rows)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('scenario', type=Path)
    parser.add_argument('--output', type=Path, default=Path('results'))
    args = parser.parse_args()
    config = json.loads(args.scenario.read_text(encoding='utf-8'))
    args.output.mkdir(parents=True, exist_ok=True)
    for strategy in ('first', 'best', 'worst'):
        rows, snapshots = simulate(config, strategy)
        write_csv(args.output / f'{strategy}_requests.csv', rows)
        write_csv(args.output / f'{strategy}_resources.csv', snapshots)
        print(strategy, 'completed:', sum(r['rental_status']=='COMPLETED' for r in rows), 'rejected:', sum(r['status']=='REJECTED' for r in rows))


if __name__ == '__main__':
    main()
