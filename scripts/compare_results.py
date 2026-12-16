"""Compare the existing Python and Java CSV exports for a shared scenario."""
import csv
from pathlib import Path

root = Path(__file__).resolve().parents[1] / 'results'
for strategy in ('first', 'best', 'worst'):
    for kind in ('requests', 'resources'):
        filename = f'{strategy}_{kind}.csv'
        with (root / 'python' / filename).open(encoding='utf-8', newline='') as p, \
             (root / 'java' / filename).open(encoding='utf-8', newline='') as j:
            if list(csv.reader(p)) != list(csv.reader(j)):
                raise SystemExit(f'Mismatch: {filename}')
        print(f'OK: {filename}')
