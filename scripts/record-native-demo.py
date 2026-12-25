"""Capture the real six-step observation guide with the official PICO recorder.

Run only after selecting the dedicated emulator and sourcing its isolated env.sh.
The output is raw emulator footage; this script does not render or synthesize video.
"""
import json
import os
from pathlib import Path
import subprocess
import time

ROOT = Path(__file__).resolve().parents[1]
OUT = Path(os.environ.get('MISSING_VIEW_VIDEO_DIR', ROOT / 'captures'))
OUT.mkdir(parents=True, exist_ok=True)
PACKAGE = 'dev.clagradi.missingview'
DEVICE = os.environ.get('PICO_DEVICE', 'emulator-5554')
if not DEVICE.startswith('emulator-'):
    raise ValueError('This recorder is restricted to emulators.')

def cli(*args, timeout=60):
    p = subprocess.run(['pico-cli', *args, '--format', 'json'], capture_output=True, text=True, timeout=timeout)
    if p.returncode:
        raise RuntimeError(f'{args}: {p.stdout} {p.stderr}')
    r = json.loads(p.stdout)
    if r.get('tool_status') != 'SUCCESS':
        raise RuntimeError(str(r))
    return r

def save(name, value):
    (OUT / name).write_text(json.dumps(value, indent=2))

save('reset.json', cli('interact', 'act', '--package', PACKAGE, '--text', 'Hidden centre', '--action', 'click', '--timeout-ms', '1000', '-d', DEVICE))
save('whole-screenshot.json', cli('capture', 'screenshot', '--replace', '--spatial', '--size', '1920x1080', '-d', DEVICE, '--out', str(OUT / 'whole.png')))
recording = cli('capture', 'record', 'start', '-d', DEVICE, '--out', str(OUT / 'missing-view-native-demo.mp4'), '--aspect', '16:9', '--no-cursor')
save('record-start.json', recording)
session = recording['data']['sessionId']
try:
    save('start-demo.json', cli('interact', 'act', '--package', PACKAGE, '--text', 'Play guide', '--action', 'click', '--timeout-ms', '1000', '-d', DEVICE))
    time.sleep(50)
finally:
    save('record-stop.json', cli('capture', 'record', 'stop', '--session', session))
save('final-state.json', cli('interact', 'query', '--package', PACKAGE, '-d', DEVICE))
print(json.dumps({'video': str(OUT / 'missing-view-native-demo.mp4'), 'evidence': str(OUT)}))
