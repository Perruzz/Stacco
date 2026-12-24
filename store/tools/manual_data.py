#!/usr/bin/env python3
"""Two more days for the manuals, made from those of demo_data.py: manual_data.py <data folder>

  manual_done     16 Dec 2026, out at 17:30: 8h 23m worked
  manual_oncall   Saturday 19 Dec, on call: an intervention in the morning, another since 21:02
"""
import json
import sys
from pathlib import Path

folder = Path(sys.argv[1])
working = json.loads((folder / 'fixed_working.json').read_text())

done = json.loads(json.dumps(working))
done['days']['2026-12-16']['exit'] = 17 * 60 + 30
(folder / 'manual_done.json').write_text(json.dumps(done, ensure_ascii=False))

oncall = json.loads(json.dumps(working))
oncall['onCall'] = {'enabled': True}
oncall['days']['2026-12-16']['exit'] = 17 * 60 + 7
oncall['days']['2026-12-12'] = {'onCall': True, 'interventions': [{'id': 1, 'start': 540, 'end': 660, 'startSecond': 0, 'note': ''}]}
oncall['days']['2026-12-17'] = {'entry': 510, 'breakOut': 750, 'breakIn': 780, 'exit': 1020}
oncall['days']['2026-12-19'] = {'onCall': True, 'interventions': [
    {'id': 2, 'start': 600, 'end': 632, 'startSecond': 0, 'note': ''},
    {'id': 3, 'start': 21 * 60 + 2, 'startSecond': 0, 'note': ''},
]}
(folder / 'manual_oncall.json').write_text(json.dumps(oncall, ensure_ascii=False))
