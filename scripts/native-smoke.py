"""Verify Missing View in a dedicated PICO emulator with the official CLI.

Set MISSING_VIEW_NATIVE_EVIDENCE and MISSING_VIEW_APK for external build/output
locations. PICO_DEVICE defaults to emulator-5554; physical devices are rejected.
"""
import hashlib
import json
import os
from datetime import datetime, timezone
from pathlib import Path
import subprocess
import time

ROOT = Path(__file__).resolve().parents[1]
OUT = Path(os.environ.get('MISSING_VIEW_NATIVE_EVIDENCE', ROOT / 'evidence/native-runtime'))
APK = Path(os.environ.get('MISSING_VIEW_APK', ROOT / 'app/build/outputs/apk/debug/app-debug.apk'))
OUT.mkdir(parents=True, exist_ok=True)
PACKAGE = 'dev.clagradi.missingview'
DEVICE = os.environ.get('PICO_DEVICE', 'emulator-5554')
if not DEVICE.startswith('emulator-'):
    raise ValueError('This check is restricted to emulators.')
steps = []
resume = int(os.environ.get("MISSING_VIEW_RESUME_STEP", "1"))
invocation = 0
action_timeout = os.environ.get("MISSING_VIEW_ACTION_TIMEOUT_MS", "5000")

def cli(*args):
    p = subprocess.run(['pico-cli', *args, '--format', 'json'], capture_output=True, text=True, timeout=50)
    if p.returncode:
        raise RuntimeError(f'{args}: {p.stdout} {p.stderr}')
    result = json.loads(p.stdout)
    if result.get('tool_status') != 'SUCCESS':
        raise RuntimeError(str(result))
    return result

def names(ui):
    return [entry.get('name', '') for entry in ui.get('controls', []) + ui.get('content', [])]

def snapshot():
    r = cli('interact', 'query', '--package', PACKAGE, '-d', DEVICE)
    return r, names(r['data'])

def action(label, expected):
    global invocation
    invocation += 1
    if invocation < resume:
        current = json.loads((OUT / f'{invocation:02d}-state.json').read_text())
        labels = names(current['data'])
        assert all(any(e in n for n in labels) for e in expected), (label, expected, labels)
        steps.append({'action': label, 'expected': expected, 'passed': True, 'reused_receipt': True})
        return
    r = cli('interact', 'act', '--package', PACKAGE, '--text', label, '--action', 'click', '--timeout-ms', action_timeout, '-d', DEVICE)
    assert r['data'].get('performed'), label
    ui = r['data'].get('currentUi')
    current, labels = ({'data': ui}, names(ui)) if ui else snapshot()
    assert all(any(e in n for n in labels) for e in expected), (label, expected, labels)
    i = len(steps) + 1
    (OUT / f'{i:02d}-action.json').write_text(json.dumps(r, indent=2))
    (OUT / f'{i:02d}-state.json').write_text(json.dumps(current, indent=2))
    steps.append({'action': label, 'expected': expected, 'passed': True})

def shot(name):
    if invocation < resume: return
    cli('capture', 'screenshot', '--replace', '--spatial', '--size', '1920x1080', '-d', DEVICE, '--out', str(OUT / name))

deadline = time.monotonic() + 60
while True:
    try:
        _, labels = snapshot()
    except RuntimeError:
        labels = []
    if 'Hidden centre' in labels or 'Try without hints' in labels: break
    if time.monotonic() > deadline: raise RuntimeError('Missing View did not publish its controls within 60 seconds')
    time.sleep(2)

modern = 'Try without hints' in labels
if modern: action('Explore freely', ['Hidden centre'])
action('Hidden centre', ['27 cells', '26 cells', '0 observations recorded'])
shot('whole.png')
action('Open section', ['Whole objects', 'Both show 9 cells', 'cannot choose'])
shot('outer-section.png')
action('Record specimen section', ['9 required', '18 still optional', '1 observation recorded', '27 cells', '26 cells'])
action('Middle', ['9 cells', '8', 'distinguishes'])
shot('middle-section.png')
action('Record specimen section', ['17 required', '9 still optional', '2 observations recorded'])
action('Upper', ['distinguishes'])
action('Record specimen section', ['26 required', '0 still optional', '3 observations recorded', 'One answer remains'])
shot('three-observations.png')
action('Middle · recorded', ['Erase observation'])
action('Erase observation', ['18 required', '9 still optional', '2 observations recorded'])
action('Hidden centre', ['27 cells', '26 cells', '0 observations recorded'])
action('Middle', ['distinguishes'])
action('Spread cells', ['Close cells'])
action('Turn 90°', ['27 cells', '26 cells'])
action('One solution', ['6 required', '0 still optional', 'One answer remains', 'Open section'])
if modern:
    _, unique_labels = snapshot()
    assert any('Same unique shape; no alternative exists.' in n for n in unique_labels)
    assert not any('Current alternative' in n for n in unique_labels)
shot('determined.png')
action('Impossible mark', ['Front cell (1, 2)', 'No valid shape' if modern else 'Conflicting observations', '2 permitted cells'])
shot('inconsistent.png')
action('Hidden centre', ['27 cells', '26 cells'])
action('Play guide', ['Stop guide', 'Live native app'])
action('Stop guide', ['Play guide'])
report = {'passed': True, 'device': DEVICE, 'package': PACKAGE, 'steps': steps,
          'apk_sha256': hashlib.sha256(APK.read_bytes()).hexdigest(),
          'verified_utc': datetime.now(timezone.utc).isoformat(), 'resume_step': resume}
(OUT / 'report.json').write_text(json.dumps(report, indent=2))
print(json.dumps({'passed': True, 'steps': len(steps), 'evidence': str(OUT)}))
