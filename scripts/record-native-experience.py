"""Record the observation workflow, including a real emulator controller-ray drag.

Use the verified default app layout with a 1.2 m backward camera offset, a square
emulator viewport and no system launcher over the lab. Only emulators are allowed.
"""
import json
import os
from pathlib import Path
import subprocess
import time

ROOT = Path(__file__).resolve().parents[1]
OUT = Path(os.environ.get('MISSING_VIEW_VIDEO_DIR', ROOT / 'captures/experience'))
DEVICE = os.environ.get('PICO_DEVICE', 'emulator-5554')
PACKAGE = 'dev.clagradi.missingview'
if not DEVICE.startswith('emulator-'):
    raise ValueError('This recorder is restricted to emulators.')
OUT.mkdir(parents=True, exist_ok=True)
events = []

def cli(*args):
    p = subprocess.run(['pico-cli', *args, '--format', 'json'], capture_output=True, text=True, timeout=60)
    if p.returncode: raise RuntimeError(f'{args}: {p.stdout} {p.stderr}')
    r = json.loads(p.stdout)
    if r.get('tool_status') != 'SUCCESS': raise RuntimeError(str(r))
    return r

def save(name, value):
    (OUT / name).write_text(json.dumps(value, indent=2))

def observe(name, expected):
    r = cli('interact', 'query', '--package', PACKAGE, '-d', DEVICE)
    labels = [x.get('name', '') for x in r['data'].get('controls', []) + r['data'].get('content', [])]
    assert all(any(e in n for n in labels) for e in expected), (name, expected, labels)
    save(name + '-state.json', r)
    events.append({'state': name, 'seconds_after_start_receipt': round(time.monotonic() - started, 3)})
    save('events.json', events)

def action(label, name, expected):
    save(name + '-action.json', cli('interact', 'act', '--package', PACKAGE, '--text', label, '--action', 'click', '--timeout-ms', '1000', '-d', DEVICE))
    observe(name, expected)

save('reset.json', cli('interact', 'act', '--package', PACKAGE, '--text', 'Hidden centre', '--action', 'click', '--timeout-ms', '1000', '-d', DEVICE))
recording = cli('capture', 'record', 'start', '-d', DEVICE, '--out', str(OUT / 'missing-view-observation-experience.mp4'), '--aspect', '16:9', '--no-cursor')
save('record-start.json', recording)
session = recording['data']['sessionId']
started = time.monotonic()
try:
    observe('whole', ['27 cells', '26 cells'])
    time.sleep(4)
    action('Open section', 'agreeing-outer-section', ['Both show 9 cells', 'cannot choose'])
    time.sleep(5)
    path = [{'x': .506, 'y': .547 - .039 * i / 16, 'atMs': i * 80} for i in range(17)]
    save('probe-path.json', path)
    save('native-probe-input.json', cli('emulator', 'input', 'drag', str(OUT / 'probe-path.json'), '--source', 'controller', '--hand', 'right'))
    observe('distinguishing-middle', ['Middle plane', 'A shows 9 cells; B shows 8'])
    time.sleep(6)
    action('Spread cells', 'separated-middle', ['Close cells'])
    time.sleep(4)
    action('Record specimen section', 'recorded-centre', ['8 required', '18 still optional'])
    time.sleep(6)
    action('One solution', 'determined-staircase', ['6 required', '0 still optional'])
    time.sleep(6)
    action('Impossible mark', 'impossible-mark', ['Front cell (1, 2)', 'Conflicting observations'])
    time.sleep(6)
finally:
    save('record-stop.json', cli('capture', 'record', 'stop', '--session', session))
print(json.dumps({'video': str(OUT / 'missing-view-observation-experience.mp4'), 'events': events}))
