#!/bin/bash
# PixelDrome e2e helpers — drive the app on a real device via adb.
#
# Why not plain `input tap`? Two lessons learned the hard way:
#   1. Instant synthetic taps (0ms) are dropped unreliably by some devices
#      (OnePlus A6000 / Android 11 dropped even taps on the system clock).
#      Always use a held touch: `input swipe x y x y 500`.
#   2. Blind coordinates rot (lists scroll). Locate nodes via uiautomator
#      (Compose exposes semantics to accessibility) and tap node centers.
#
# Usage:
#   ./tap.sh "Robot Wars"        # tap first node matching text
#   ./tap.sh --last "Northeast"  # tap LAST match (e.g. the now-playing bar,
#                                #  whose title duplicates the track row)
#
# Requires: adb (device connected), python3.

set -u
MODE=first
if [ "${1:-}" = "--last" ]; then MODE=last; shift; fi
PAT="${1:?usage: tap.sh [--last] <text-pattern>}"

adb shell rm -f /sdcard/win.xml >/dev/null 2>&1
# uiautomator dump fails intermittently ("could not get idle state") and a
# failed dump used to leave the PREVIOUS file behind — served as fresh nodes,
# taps landed on ghosts (this cost an hour once: a "stale mini bar title" that
# was really a stale dump). Delete both ends first, retry, and never accept a
# local file that wasn't just pulled.
DUMP_OK=0
rm -f /tmp/win.xml
for _ in $(seq 1 12); do
  if adb shell uiautomator dump /sdcard/win.xml >/dev/null 2>&1 \
     && adb pull /sdcard/win.xml /tmp/win.xml >/dev/null 2>&1 \
     && [ -s /tmp/win.xml ]; then DUMP_OK=1; break; fi
  sleep 1
done
[ "$DUMP_OK" = 1 ] || { echo "DUMP FAILED"; exit 1; }

MODE="$MODE" python3 - "$PAT" << 'PYEOF'
import os, re, subprocess, sys
pat = sys.argv[1]
xml = open('/tmp/win.xml', encoding='utf-8').read()
nodes = [m.group(0) for m in re.finditer(r'<node[^>]*?>', xml)
         if re.search(f'text="[^"]*{pat}[^"]*"', m.group(0))
         or re.search(f'content-desc="[^"]*{pat}[^"]*"', m.group(0))]
if not nodes:
    print(f"NOT FOUND: {pat}")
    sys.exit(1)
node = nodes[-1] if os.environ.get('MODE') == 'last' else nodes[0]
b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', node)
x1, y1, x2, y2 = map(int, b.groups())
cx, cy = (x1 + x2) // 2, (y1 + y2) // 2
print(f"TAP '{pat}' ({x1},{y1})-({x2},{y2}) -> ({cx},{cy})")
subprocess.run(['adb', 'shell', 'input', 'swipe', str(cx), str(cy), str(cx), str(cy), '500'])
PYEOF
