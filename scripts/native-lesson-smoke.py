"""Exercise the prediction lesson through received PICO emulator UI state.

Requires PICO_DEVICE=emulator-* and MISSING_VIEW_NATIVE_EVIDENCE outside the repo.
No physical-device fallback is allowed.
"""
import hashlib
import json
import os
import subprocess
import time
from pathlib import Path

DEVICE = os.environ.get('PICO_DEVICE', 'emulator-5554')
if not DEVICE.startswith('emulator-'):
    raise ValueError('This check is restricted to emulators.')
OUT = Path(os.environ['MISSING_VIEW_NATIVE_EVIDENCE'])
OUT.mkdir(parents=True, exist_ok=True)
PACKAGE = 'dev.clagradi.missingview'
steps = []
resume = int(os.environ.get('MISSING_VIEW_RESUME_STEP', '1'))
invocation = 0

def cli(*args):
    p = subprocess.run(['pico-cli', *args, '--format', 'json'], capture_output=True, text=True, timeout=50)
    if p.returncode:
        raise RuntimeError(p.stdout + p.stderr)
    result = json.loads(p.stdout)
    if result.get('tool_status') != 'SUCCESS':
        raise RuntimeError(str(result))
    return result

def labels(ui):
    return '\n'.join(x.get('name', '') for x in ui.get('controls', []) + ui.get('content', []))

def query():
    return cli('interact', 'query', '--package', PACKAGE, '-d', DEVICE)

def action(text, expected=(), absent=()):
    global invocation
    invocation += 1
    if invocation < resume:
        state = json.loads((OUT / f'{invocation:02d}-state.json').read_text())
        received = labels(state['data'])
        assert all(x in received for x in expected) and all(x not in received for x in absent)
        steps.append({'action': text, 'expected': expected, 'absent': absent, 'passed': True, 'reused_receipt': True})
        return state
    result = cli('interact', 'act', '--package', PACKAGE, '--text', text, '--action', 'click', '--timeout-ms', os.environ.get('MISSING_VIEW_ACTION_TIMEOUT_MS', '5000'), '-d', DEVICE)
    assert result['data'].get('performed'), text
    current = result['data'].get('currentUi')
    state = {'data': current} if current else query()
    received = labels(state['data'])
    assert all(x in received for x in expected), (text, expected, received)
    assert all(x not in received for x in absent), (text, absent, received)
    index = len(steps) + 1
    (OUT / f'{index:02d}-action.json').write_text(json.dumps(result, indent=2))
    (OUT / f'{index:02d}-state.json').write_text(json.dumps(state, indent=2))
    steps.append({'action': text, 'expected': expected, 'absent': absent, 'passed': True})
    return state

def shot(name):
    if invocation < resume:
        return
    cli('capture', 'screenshot', '--replace', '--spatial', '--size', '1920x1080', '-d', DEVICE, '--out', str(OUT / name))

for _ in range(25):
    try:
        initial = query()
        if 'Try without hints' in labels(initial['data']):
            break
    except RuntimeError:
        pass
    time.sleep(2)
else:
    raise RuntimeError('Prediction lesson did not expose its controls')

for index in range(1, 4):
    action(f'Case 0{index}', ['One shape', 'Several shapes', 'No shape'], ['27 cells', '26 cells', 'One answer remains', 'Front cell (1, 2)', 'permitted cells'])
shot('01-blind.png')
action('Case 01')
action('Several shapes', ['Correct. Several shapes', 'A / 27 cells', 'B / 26 cells', 'Test this plane'], ['A has 9 cells', 'B has 8 cells'])
action('Test this plane', ['Same: both have 9 cells', 'Both survive'])
action('Middle', ['Its section stays hidden until you test'], ['Different: A has 9 cells'])
shot('02-plan-hidden.png')
action('Test this plane', ['Different: A has 9 cells, B has 8.'])
shot('03-tested-middle.png')
action('Record specimen section', ['A / 27 cells', 'B / 26 cells', 'REJECTED', 'SURVIVES', 'Does that prove one shape?'], ['18 optional', '8 required', 'C / 25 cells', 'Review rejected A', 'Show valid C'])
shot('04-reassess.png')
action('One shape', ['Not quite. Several shapes', 'C / 25 cells', 'B / 26 cells', 'VALID', '8 required', '18 optional', 'Recorded Y=2: B 8 / C 8'])
action('Middle · recorded', ['Recorded Y=2: B 8 / C 8'])
shot('05-bc-measured.png')
action('Review rejected A', ['A / 27 cells', 'B / 26 cells', 'REJECTED', 'Show valid C'])
action('Show valid C', ['C / 25 cells', 'B / 26 cells', 'VALID', 'B occupied; C empty'])
action('Front ray', ['ray along Z'])
action('Right ray', ['ray along X'])
action('Top ray', ['ray along Y'])
shot('05-ray-and-outcome.png')
action('Case 02')
action('One shape', ['Correct. One shape', 'One answer remains'], ['Test this plane'])
action('Case 03')
action('No shape', ['Correct. No shape', 'No valid shape', 'No solution; required/optional counts do not apply.'], ['2 optional'])
action('Front ray', ['marked, but every position excluded: contradiction.'])
shot('06-impossible-ray.png')
action('Explore freely', ['Hidden centre', 'Play guide'])
report = {'passed': True, 'device': DEVICE, 'steps': steps,
          'apk_sha256': hashlib.sha256(Path(os.environ['MISSING_VIEW_APK']).read_bytes()).hexdigest(),
          'human_learning_measured': False, 'resume_step': resume}
(OUT / 'report.json').write_text(json.dumps(report, indent=2))
print(json.dumps({'passed': True, 'steps': len(steps), 'apk_sha256': report['apk_sha256']}))
