#!/bin/bash
# Logs the app into a server via UI injection, field by field.
# Finds fields by the focused attribute (this device drops ~half of raw taps;
# typing into a not-actually-focused field silently pollutes the last one).
#
# Usage: ./login-demo.sh <url> <username> <password> [button-text]
set -u
URL=${1:?url} USER=${2:?user} PASS=${3:?pass} BTN=${4:-开始游戏}

python3 - "$URL" "$USER" "$PASS" << 'PYEOF'
import os, re, subprocess, sys, time

def dump():
    # uiautomator dump fails intermittently ("could not get idle state") and a
    # failed dump leaves the PREVIOUS file behind — stale nodes = taps on
    # ghosts. Delete both ends first, retry, and never accept a local file that
    # wasn't just pulled.
    for _ in range(12):
        subprocess.run(['adb','shell','rm','-f','/sdcard/win.xml'], capture_output=True)
        r = subprocess.run(['adb','shell','uiautomator','dump','/sdcard/win.xml'], capture_output=True)
        if r.returncode == 0:
            if os.path.exists('/tmp/win.xml'):
                os.remove('/tmp/win.xml')
            subprocess.run(['adb','pull','/sdcard/win.xml','/tmp/win.xml'], capture_output=True)
            if os.path.exists('/tmp/win.xml') and os.path.getsize('/tmp/win.xml') > 0:
                return open('/tmp/win.xml', encoding='utf-8').read()
        time.sleep(1)
    raise SystemExit('DUMP FAILED')

def nodes(xml):
    out = []
    for m in re.finditer(r'<node[^>]*?>', xml):
        n = m.group(0)
        b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n)
        f = re.search(r'focused="(true|false)"', n)
        t = re.search(r'text="([^"]*)"', n)
        if b:
            out.append((list(map(int, b.groups())), f.group(1) if f else 'false', t.group(1) if t else ''))
    return out

def focus_field(label, value):
    xml = dump()
    lb = next((b for b, f, t in nodes(xml) if t == label), None)
    if not lb:
        print("label not found:", label); return False
    for cx, cy in [(500, lb[3]+60), (500, lb[3]+40), (500, lb[3]+80), (200, lb[3]+60)]:
        subprocess.run(['adb','shell','input','swipe',str(cx),str(cy),str(cx),str(cy),'400'])
        time.sleep(0.6)
        for b, f, t in nodes(dump()):
            if f == 'true' and lb[3]-5 <= b[1] <= lb[3]+130:
                subprocess.run(['adb','shell','input','text',value])
                time.sleep(0.5)
                return True
    return False

for label, value in zip(["服务器地址", "用户名", "密码"], sys.argv[1:4]):
    if not focus_field(label, value):
        print("FAILED to focus", label); sys.exit(1)
    print("typed", label)
subprocess.run(['adb','shell','input','keyevent','4'])  # hide keyboard
PYEOF
sleep 1
bash "$(dirname "$0")/tap.sh" "$BTN"
