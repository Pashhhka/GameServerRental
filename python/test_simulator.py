import json
import unittest
from pathlib import Path
from allocation import select_host
from simulator import simulate


class SimulationTests(unittest.TestCase):
    def setUp(self):
        self.config = json.loads((Path(__file__).resolve().parents[1] / 'scenarios/example.json').read_text())

    def test_strategies(self):
        hosts = [dict(id=i, active=True, free=[4, ram, 100]) for i, ram in [(1, 8), (2, 6), (3, 12)]]
        for strategy, expected in [('first', 1), ('best', 2), ('worst', 3)]:
            self.assertEqual(select_host(hosts, [2, 4, 10], strategy)['id'], expected)
        self.assertIsNone(select_host(hosts, [5, 4, 10], 'first'))

    def test_fifo_deadline_and_failure(self):
        rows, snapshots = simulate(self.config, 'first')
        by_id = {r['request_id']: r for r in rows}
        self.assertEqual(by_id[4]['reason'], 'TIMEOUT')
        self.assertEqual(by_id[4]['wait_minutes'], 20)
        self.assertEqual(by_id[5]['wait_minutes'], 19)
        self.assertEqual(by_id[6]['rental_status'], 'FAILED')
        for row in snapshots:
            for key in ('cpu', 'ram', 'disk'):
                self.assertGreaterEqual(row['reserved_'+key], 0)
                self.assertLessEqual(row['reserved_'+key], row['capacity_'+key])
        final = {r['host_id']: r for r in snapshots}
        self.assertTrue(all(r['reserved_ram'] == 0 for r in final.values()))

    def test_deadline_before_retry(self):
        self.config['hosts'] = [{'id': 1, 'capacity': [2, 4096, 20480]}]
        self.config['requests'] = [dict(id=1, tariff_id=1, arrival=0, duration=20), dict(id=2, tariff_id=1, arrival=0, duration=1)]
        rows, _ = simulate(self.config, 'first')
        self.assertEqual(rows[1]['reason'], 'TIMEOUT')

    def test_deterministic(self):
        self.assertEqual(simulate(self.config, 'best'), simulate(self.config, 'best'))


if __name__ == '__main__':
    unittest.main()
