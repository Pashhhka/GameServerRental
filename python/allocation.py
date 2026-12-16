"""Resource allocation; all resource vectors are (vCPU, RAM MiB, disk MiB)."""


def select_host(hosts, required, strategy):
    if strategy not in ('first', 'best', 'worst'):
        raise ValueError('Unknown strategy')
    selected = None
    for host in hosts:
        if not host['active'] or any(a < r for a, r in zip(host['free'], required)):
            continue
        if strategy == 'first':
            return host
        if selected is None or (
            strategy == 'best' and host['free'][1] < selected['free'][1]
        ) or (
            strategy == 'worst' and host['free'][1] > selected['free'][1]
        ):
            selected = host
    return selected


def reserve(host, required):
    if any(r <= 0 or r > a for a, r in zip(host['free'], required)):
        raise ValueError('Invalid reservation')
    host['free'] = [a - r for a, r in zip(host['free'], required)]


def release(host, required):
    updated = [a + r for a, r in zip(host['free'], required)]
    if any(r <= 0 for r in required) or any(a > c for a, c in zip(updated, host['capacity'])):
        raise ValueError('Invalid release')
    host['free'] = updated
