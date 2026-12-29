"""Summarise a JMeter results file (.jtl, CSV): per request count, average, p90/p95/p99, max, error %, throughput."""
import csv, statistics, sys
from collections import Counter

rows = list(csv.DictReader(open(sys.argv[1], newline='')))
for r in rows:
    r['elapsed'] = int(r['elapsed']); r['timeStamp'] = int(r['timeStamp']); r['ok'] = r['success'] == 'true'
duration_s = (max(r['timeStamp'] for r in rows) + rows[-1]['elapsed'] - min(r['timeStamp'] for r in rows)) / 1000

def pct(values, p):                      # linear interpolation between closest ranks
    q = statistics.quantiles(values, n=100, method='inclusive') if len(values) > 1 else values * 99
    return round(q[p - 1], 2)

labels = list(dict.fromkeys(r['label'] for r in rows))      # keep first-seen order
print(f"{'request':>21}  samples  avg ms   p90   p95    p99  max  error %  req/s")
for label in labels:
    e = [r['elapsed'] for r in rows if r['label'] == label]
    errors = sum(1 for r in rows if r['label'] == label and not r['ok'])
    print(f"{label:>21}  {len(e):7}  {statistics.mean(e):6.1f}  {pct(e, 90):4}  {pct(e, 95):4}  {pct(e, 99):5}  {max(e):3}  "
          f"{100 * errors / len(e):7.1f}  {len(e) / duration_s:5.1f}")
fails = [r for r in rows if not r['ok']]
print(f'total {len(rows)} samples in {duration_s:.1f} s, overall error rate {100 * len(fails) / len(rows):.2f}%')
if fails:
    print('failure messages:', dict(Counter(r['failureMessage'] or r['responseMessage'] for r in fails).most_common(3)))
