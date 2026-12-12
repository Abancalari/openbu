#!/usr/bin/python
"""Downloads Bambu's English HMS texts for every printer type listed in PrinterSeries.kt and
writes one {code: text} file per serial prefix to app/src/main/assets/hms/."""

import json, os, re, urllib.request

MAIN = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'app/src/main')
series = open(os.path.join(MAIN, 'java/org/cygnusx1/openbu/data/PrinterSeries.kt')).read()
out_dir = os.path.join(MAIN, 'assets/hms')
os.makedirs(out_dir, exist_ok=True)

for prefix in re.findall(r'"(\w{3})" to PrinterSeries', series):
    request = urllib.request.Request(
        f'https://e.bambulab.com/query.php?lang=en&d={prefix}', headers={'User-Agent': 'Mozilla/5.0'}
    )
    entries = json.load(urllib.request.urlopen(request, timeout=60))['data']['device_hms']['en']
    texts = {entry['ecode'].upper(): entry['intro'] for entry in entries}
    with open(os.path.join(out_dir, f'{prefix}.json'), 'w', encoding='utf-8') as f:
        json.dump(texts, f, ensure_ascii=False, separators=(',', ':'), sort_keys=True)
    print(f"{prefix}: {len(texts)} codes")
