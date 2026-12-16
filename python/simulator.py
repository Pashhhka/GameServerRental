"""Procedural, deterministic, discrete-event rental simulation."""
import heapq
from collections import deque
from decimal import Decimal, ROUND_HALF_UP
from itertools import count
from allocation import select_host, reserve, release

# At equal times: release, expire, arrival, retry. Within a type: insertion order.
PRIORITY = {'FINISH': 0, 'EXPIRE': 1, 'ARRIVAL': 2, 'RETRY': 3}


def simulate(config, strategy):
    if strategy not in ('first', 'best', 'worst'):
        raise ValueError('Unknown strategy')
    interval, max_wait = config['retry_minutes'], config['max_wait_minutes']
    if type(interval) is not int or type(max_wait) is not int or min(interval, max_wait) <= 0:
        raise ValueError('Invalid timing parameters')
    hosts = []
    for h in sorted(config['hosts'], key=lambda h: h['id']):
        capacity = h['capacity']
        if len(capacity) != 3 or any(type(x) is not int or x <= 0 for x in capacity):
            raise ValueError('Invalid host capacity')
        hosts.append(dict(id=h['id'], active=h.get('active', True), capacity=capacity[:], free=capacity[:]))
    if not hosts or len({h['id'] for h in hosts}) != len(hosts):
        raise ValueError('Missing or duplicate hosts')
    tariffs = {t['id']: t for t in config['tariffs']}
    if len(tariffs) != len(config['tariffs']):
        raise ValueError('Duplicate tariffs')
    for t in tariffs.values():
        if len(t['resources']) != 3 or any(type(x) is not int or x <= 0 for x in t['resources']):
            raise ValueError('Invalid tariff resources')
        if not Decimal(str(t['hourly_price'])).is_finite() or Decimal(str(t['hourly_price'])) <= 0:
            raise ValueError('Invalid price')
    requests = {}
    for r in config['requests']:
        if r['id'] in requests or r['tariff_id'] not in tariffs:
            raise ValueError('Duplicate request or unknown tariff')
        if type(r['arrival']) is not int or type(r['duration']) is not int or r['arrival'] < 0 or r['duration'] <= 0:
            raise ValueError('Invalid arrival or duration')
        t = tariffs[r['tariff_id']]
        price = (Decimal(str(t['hourly_price'])) * r['duration'] / 60).quantize(Decimal('0.01'), rounding=ROUND_HALF_UP)
        requests[r['id']] = dict(r, status='CREATED', price=price, processed=None, reason='')

    waiting, events, rentals, servers = deque(), [], {}, {}
    serial = count()
    snapshots = []
    now = 0
    retry_pending = False

    def schedule(time, kind, request_id=None):
        heapq.heappush(events, (time, PRIORITY[kind], next(serial), kind, request_id))

    def reject(r, reason):
        r.update(status='REJECTED', processed=now, reason=reason)

    def clean_head():
        while waiting and requests[waiting[0]]['status'] != 'WAITING':
            waiting.popleft()

    def allocate(r):
        required = tariffs[r['tariff_id']]['resources']
        host = select_host(hosts, required, strategy)
        if host is None:
            return False
        reserve(host, required)
        r.update(status='ACCEPTED', processed=now)
        rid = r['id']
        rentals[rid] = dict(status='PREPARING', host=host, resources=required[:], started=None, ends=None, finished=None)
        servers[rid] = dict(status='DEPLOYING', host_id=host['id'])
        # Infrastructure adapter is simulated; no real container is started.
        if r.get('fail_start', False):
            servers[rid]['status'] = 'FAILED'
            rentals[rid].update(status='FAILED', finished=now)
            r['reason'] = 'START_FAILED'
            release(host, required)
        else:
            servers[rid]['status'] = 'RUNNING'
            rentals[rid].update(status='ACTIVE', started=now, ends=now+r['duration'])
            schedule(now+r['duration'], 'FINISH', rid)
        return True

    def ensure_retry():
        nonlocal retry_pending
        clean_head()
        if waiting and not retry_pending:
            schedule(now + interval, 'RETRY')
            retry_pending = True

    def process_queue():
        clean_head()
        while waiting:
            r = requests[waiting[0]]
            if now >= r['deadline']:
                reject(r, 'TIMEOUT')
            elif not allocate(r):
                break  # strict FIFO: no bypass
            waiting.popleft()
            clean_head()

    def snapshot():
        for h in hosts:
            snapshots.append(dict(time=now, host_id=h['id'], **{
                'reserved_'+key: cap-free for key, cap, free in zip(('cpu','ram','disk'),h['capacity'],h['free'])
            }, **{'capacity_'+key: cap for key, cap in zip(('cpu','ram','disk'),h['capacity'])}))

    for r in sorted(requests.values(), key=lambda r: (r['arrival'], r['id'])):
        schedule(r['arrival'], 'ARRIVAL', r['id'])
    snapshot()
    while events:
        time, _, _, kind, rid = heapq.heappop(events)
        # Ignore obsolete deadline events; they must not extend observation time.
        if kind == 'EXPIRE' and requests[rid]['status'] != 'WAITING':
            continue
        if kind == 'RETRY':
            retry_pending = False
            clean_head()
            if not waiting:
                continue
        now = time
        if kind == 'ARRIVAL':
            r = requests[rid]
            clean_head()
            if not tariffs[r['tariff_id']].get('active', True):
                reject(r, 'INACTIVE_TARIFF')
            elif waiting or not allocate(r):
                r.update(status='WAITING', queued=now, deadline=now+max_wait)
                waiting.append(rid)
                schedule(r['deadline'], 'EXPIRE', rid)
                ensure_retry()
        elif kind == 'EXPIRE':
            reject(requests[rid], 'TIMEOUT')
            clean_head()
        elif kind == 'RETRY':
            process_queue()
            ensure_retry()
        elif kind == 'FINISH':
            rental = rentals[rid]
            servers[rid]['status'] = 'STOPPED'
            release(rental['host'], rental['resources'])
            rental.update(status='COMPLETED', finished=now)
        snapshot()

    rows = []
    for rid, r in requests.items():
        rental = rentals.get(rid)
        rows.append(dict(request_id=rid, arrival=r['arrival'], status=r['status'],
                         rental_status=rental['status'] if rental else '',
                         host_id=rental['host']['id'] if rental else '',
                         wait_minutes=r['processed']-r['arrival'], reason=r['reason'],
                         quoted_price=str(r['price'])))
    return rows, snapshots
