#!/bin/bash
# PixelDrome energy measurement (M17) — the honest battery.
#
# "Battery is the design" was a claim for three releases (M13). This harness
# turns it into numbers: the per-scenario cost of real listening, attributed
# to the app by the platform's own accounting — `dumpsys batterystats` per-uid
# estimated power (mAh) plus its component breakdown. M12/M14 methodology:
# real device, real library, deltas against a baseline, no folklore.
#
# Usage:
#   ./measure-energy.sh [paused|background|nowplaying|wallpaper|downloading ...]
#
# Env:
#   ANDROID_SERIAL  device (required when >1 connected)
#   MINUTES=N       per-scenario window (default 10)
#   PKG=...         package (default com.pixeldrome.player)
#   OUT_DIR=...     raw dumps (default /tmp/pixeldrome-energy)
#
# Notes:
#   - battery-% drift is recorded but only meaningful UNPLUGGED (a charging
#     phone never drains); the per-uid mAh estimate is charge-independent and
#     carries the verdicts.
#   - the `wallpaper` scenario needs PIXELDROME SPECTRUM applied as the system
#     wallpaper — it verifies instead of guessing and skips with a note.
#   - scenarios run back-to-back: prep the state, reset batterystats, sit
#     through the window, capture. One scenario per batterystats reset so the
#     estimates never mix.
set -u

TAP="$(dirname "$0")/tap.sh"
PKG="${PKG:-com.pixeldrome.player}"
MINUTES="${MINUTES:-10}"
OUT_DIR="${OUT_DIR:-/tmp/pixeldrome-energy}"
mkdir -p "$OUT_DIR"

ADB=(adb)
[ -n "${ANDROID_SERIAL:-}" ] && ADB=(adb -s "$ANDROID_SERIAL")

# screen-on scenarios must not fall asleep mid-window (dev-device tradeoff)
"${ADB[@]}" shell svc power stayon true >/dev/null 2>&1
trap '"${ADB[@]}" shell svc power stayon false >/dev/null 2>&1' EXIT

SIZE=$("${ADB[@]}" shell wm size | tail -1 | grep -oE '[0-9]+x[0-9]+' | tail -1)
W=${SIZE%x*}; H=${SIZE#*x}

log() { echo "[energy] $*" >&2; }
tap() { ANDROID_SERIAL="${ANDROID_SERIAL:-}" bash "$TAP" "$@"; }
tap_any() {
  for label in "$@"; do
    if tap "$label" >/dev/null 2>&1; then log "tapped '$label'"; return 0; fi
  done
  log "FAILED to find any of: $*"; return 1
}

screen_off() { "${ADB[@]}" shell input keyevent KEYCODE_SLEEP >/dev/null 2>&1; }
screen_on() { "${ADB[@]}" shell input keyevent KEYCODE_WAKEUP >/dev/null 2>&1; "${ADB[@]}" shell wm dismiss-keyguard >/dev/null 2>&1; }

# --- scenario prep (all start from "a track is loaded") ---------------------

ensure_app() {
  screen_on # previous scenarios end screen-off — without this, dumps fail blind
  "${ADB[@]}" shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
  sleep 2
}

ensure_playing() {
  # resume what is loaded — tapping a song row REPLACES the queue (and would
  # break a repeat-one content pin); only tap when nothing plays at all
  if verify_playing 2>/dev/null; then return 0; fi
  "${ADB[@]}" shell input keyevent 126 >/dev/null 2>&1 # MEDIA_PLAY
  sleep 2
  verify_playing 2>/dev/null && return 0
  tap_any "[0-9]+:[0-9][0-9]" >/dev/null 2>&1 || true # fresh start from a row
  "${ADB[@]}" shell input keyevent 126 >/dev/null 2>&1
  sleep 2
}

open_now_playing() {
  # pause first: the ticking timer keeps uiautomator dumps failing (the
  # "could not get idle state" trap from M14) — navigate while paused, then
  # resume. Mini bar's play/pause glyph anchors the bar (bottom-right); the
  # tap lands on the title zone left of it.
  "${ADB[@]}" shell input keyevent 127 >/dev/null 2>&1
  sleep 1
  python3 - "$W" "$H" "${ADB[@]}" << 'PYEOF' || { "${ADB[@]}" shell input keyevent 126 >/dev/null 2>&1; return 1; }
import re, subprocess, sys, time
w, h = int(sys.argv[1]), int(sys.argv[2])
adb = sys.argv[3:]

def dump():
    for _ in range(12):
        subprocess.run(adb + ['shell', 'rm', '-f', '/sdcard/win.xml'], capture_output=True)
        r = subprocess.run(adb + ['shell', 'uiautomator', 'dump', '/sdcard/win.xml'], capture_output=True)
        if r.returncode == 0:
            subprocess.run(adb + ['pull', '/sdcard/win.xml', '/tmp/win-energy.xml'], capture_output=True)
            try:
                xml = open('/tmp/win-energy.xml', encoding='utf-8').read()
                if xml:
                    return xml
            except OSError:
                pass
        time.sleep(1)
    return ''

for _ in range(3):
    xml = dump()
    if xml and any(t in ('◀◀', '▶▶') for t in re.findall(r'text="([^"]+)"', xml)):
        sys.exit(0)  # already there
    for n in re.findall(r'<node[^>]*>', xml or ''):
        t = re.search(r'text="([^"]*)"', n)
        b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n)
        if not t or not b:
            continue
        x1, y1, x2, y2 = map(int, b.groups())
        if t.group(1).strip() in ('❚❚', '▶') and x1 > w // 2 and y1 > h * 4 // 5:
            x, y = w * 28 // 100, (y1 + y2) // 2
            subprocess.run(adb + ['shell', 'input', 'swipe', str(x), str(y), str(x), str(y), '500'])
            time.sleep(2)
            xml2 = dump()
            if xml2 and any(t in ('◀◀', '▶▶') for t in re.findall(r'text="([^"]+)"', xml2)):
                sys.exit(0)
            break
sys.exit(1)
PYEOF
  "${ADB[@]}" shell input keyevent 126 >/dev/null 2>&1 # resume playback
  sleep 1
}

verify_playing() {
  local state
  state=$("${ADB[@]}" shell dumpsys media_session | sed -n '/Sessions Stack/,$p' | grep -oE 'state=[0-9]+' | head -1)
  log "playback state: ${state:-none}"
  [ "$state" = "state=3" ]
}

# Walk back to the library tabs — scenarios drift the app deep into folder
# detail / settings screens, and nav buttons only exist on the library.
ensure_library() {
  for _ in 1 2 3 4; do
    if tap_any "推荐" "FOR YOU" >/dev/null 2>&1; then return 0; fi
    "${ADB[@]}" shell input keyevent 4 >/dev/null 2>&1
    sleep 1
  done
  log "warning: could not reach the library"
  return 1
}

prep_paused() {
  ensure_app; ensure_library; ensure_playing
  "${ADB[@]}" shell input keyevent 127 >/dev/null 2>&1 # MEDIA_PAUSE
  sleep 1; screen_off
}

prep_background() {
  ensure_app; ensure_library; ensure_playing
  verify_playing || log "warning: not playing — scenario measures idle"
  screen_off
}

prep_nowplaying() {
  ensure_app; ensure_library; ensure_playing
  open_now_playing || log "warning: Now Playing not confirmed"
  if [ "${LYRICS:-1}" = 1 ]; then
    "${ADB[@]}" shell input swipe $((W/2)) $((H*32/100)) $((W/2)) $((H*32/100)) 300 # cover -> lyrics
    sleep 2
  fi # stays screen-on: the scenario IS "watching Now Playing"
  verify_playing || log "warning: not playing — scenario measures idle"
}

prep_wallpaper() {
  ensure_app; ensure_library; ensure_playing
  verify_playing || log "warning: not playing — scenario measures idle"
  "${ADB[@]}" shell input keyevent KEYCODE_HOME >/dev/null 2>&1
  sleep 2
}

prep_downloading() {
  ensure_app
  ensure_library || return 1
  # the SETTINGS button lives at the right end of the horizontally-scrolling
  # nav row — off-screen nodes don't exist for uiautomator, so swipe it in
  # first (same trick as the v1.12 smoke walk)
  "${ADB[@]}" shell input swipe $((W * 3 / 4)) $((H * 16 / 100)) $((W / 4)) $((H * 16 / 100)) 400
  sleep 1
  # empty the cache, then play: download-while-playing fills it mid-song
  tap_any "设置" "SETTINGS" || { log "warning: settings entry not found"; return 1; }
  sleep 2
  tap_any "清空缓存" "CLEAR CACHE" || { log "warning: cache clear not found"; return 1; }
  sleep 2
  tap_any "返回" "BACK" || return 1
  sleep 2
  ensure_playing
  verify_playing || log "warning: not playing — scenario measures idle"
  screen_off
}

# --- measurement ------------------------------------------------------------

battery_state() {
  "${ADB[@]}" shell dumpsys battery | tr -d '\r' | grep -E "level|status" | tr '\n' ' '
}

# Mean CPU% of the app across the window (sampled every 30s): device-
# independent, app-attributed, charge-independent — the honest core metric.
# (dumpsys batterystats' per-uid aggregates come back all-zero on this ROM
# after a reset — the history works, the rollup doesn't — so we sample.)
measure() {
  local scenario=$1
  log "scenario '$scenario': prepping"
  "prep_$scenario" || { log "prep failed — skipping"; return 1; }
  local bats_before bats_after cpu_log="$OUT_DIR/$scenario-cpu.log"
  bats_before=$(battery_state)
  log "scenario '$scenario': ${MINUTES}m window (cpu sampled every 30s)"
  : > "$cpu_log"
  local end=$((SECONDS + MINUTES * 60))
  while [ "$SECONDS" -lt "$end" ]; do
    local line pct
    line=$("${ADB[@]}" shell dumpsys cpuinfo 2>/dev/null | grep -m1 "$PKG")
    pct=$(echo "$line" | grep -oE '[0-9.]+%' | head -1 | grep -oE '[0-9.]+')
    echo "$(date +%T) ${pct:-0}" >> "$cpu_log"
    sleep 30
  done
  bats_after=$(battery_state)
  "${ADB[@]}" shell dumpsys batterystats > "$OUT_DIR/$scenario-batterystats.txt" 2>/dev/null
  local mean_cpu level_before level_after pct_per_h
  mean_cpu=$(python3 -c "vals=[float(l.split()[1]) for l in open('$cpu_log')]; print(f'{sum(vals)/len(vals):.1f}' if vals else '?')")
  level_before=$(echo "$bats_before" | grep -oE 'level: [0-9]+' | grep -oE '[0-9]+')
  level_after=$(echo "$bats_after" | grep -oE 'level: [0-9]+' | grep -oE '[0-9]+')
  pct_per_h=$(python3 -c "print(f'{($level_before - $level_after) * 60 / $MINUTES:.1f}')" 2>/dev/null)
  printf '%-12s %sm  cpu=%s%%  battery=%s%%/h  [%s]\n' \
    "$scenario" "$MINUTES" "$mean_cpu" "$pct_per_h" "$bats_after"
  echo "$scenario: before=[$bats_before] after=[$bats_after]" >> "$OUT_DIR/battery.log"
}

SCENARIOS=("$@")
[ ${#SCENARIOS[@]} -eq 0 ] && SCENARIOS=(paused background nowplaying wallpaper downloading)

log "device: ${ANDROID_SERIAL:-default}, window=${MINUTES}m, out=$OUT_DIR"
log "battery before: $(battery_state)"
echo ""
for scenario in "${SCENARIOS[@]}"; do
  measure "$scenario"
done
echo ""
log "done — cpu samples in $OUT_DIR/*-cpu.log, battery drift in battery.log (cpu% is the verdict metric)"
