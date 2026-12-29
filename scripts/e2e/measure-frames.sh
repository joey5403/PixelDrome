#!/bin/bash
# PixelDrome frame-time measurement (M14) — post-startup responsiveness.
#
# Why this exists: M12 measured cold start and found it framework-bound; its
# Finding named frames/jank "the next honest metric". This harness is that
# metric: scripted journeys driven through adb on a REAL device, frame times
# collected from `dumpsys gfxinfo` (the compositor's own accounting — no
# instrumentation, no benchmark theater).
#
# Usage:
#   ./measure-frames.sh [grid|foryou|queue|nowplaying ...]   # default: all
#
# Env:
#   ANDROID_SERIAL  device to drive (required when >1 device is connected)
#   RUNS=N          measurement runs per journey (default 3)
#   PKG=...         package (default com.pixeldrome.player)
#   OUT_DIR=...     raw gfxinfo dumps (default /tmp/pixeldrome-frames)
#
# Prerequisites: app installed and logged in, library reachable; the queue and
# nowplaying journeys expect playback to start (the harness taps RANDOM SONGS'
# ▶ itself — keep at least one song in the library).
#
# Journeys (measured separately, each with its own gfxinfo reset):
#   grid       album grid fling (NEWEST tab, 5 up / 3 down)
#   foryou     FOR YOU strips scroll (5 up / 3 down)
#   queue      queue drag-reorder (4 slow row drags)
#   nowplaying Now Playing: visualizer + synced lyrics, 25s of playing
#
# Numbers per run: total frames, jank %, slow-UI-thread count, p50/p90/p95/p99.
set -u

TAP="$(dirname "$0")/tap.sh"
PKG="${PKG:-com.pixeldrome.player}"
RUNS="${RUNS:-3}"
OUT_DIR="${OUT_DIR:-/tmp/pixeldrome-frames}"
mkdir -p "$OUT_DIR"

ADB=(adb)
[ -n "${ANDROID_SERIAL:-}" ] && ADB=(adb -s "$ANDROID_SERIAL")

# Screen geometry (journeys use relative coordinates — no hardcoded pixels).
SIZE=$("${ADB[@]}" shell wm size | tail -1 | grep -oE '[0-9]+x[0-9]+' | tail -1)
W=${SIZE%x*}; H=${SIZE#*x}

log() { echo "[measure] $*" >&2; }

# Keep the screen awake AND unlocked-ish for the whole session — a dozed or
# keyguarded device fails every step (the keyguard re-engaged mid-run once).
# Screen-off timeout is stretched and restored on exit (dev-device tradeoff).
PREV_TIMEOUT=$("${ADB[@]}" shell settings get system screen_off_timeout | tr -d '\r')
"${ADB[@]}" shell input keyevent KEYCODE_WAKEUP >/dev/null 2>&1
"${ADB[@]}" shell wm dismiss-keyguard >/dev/null 2>&1
"${ADB[@]}" shell svc power stayon true >/dev/null 2>&1
"${ADB[@]}" shell settings put system screen_off_timeout 1800000 >/dev/null 2>&1
trap '"${ADB[@]}" shell svc power stayon false >/dev/null 2>&1; "${ADB[@]}" shell settings put system screen_off_timeout '"${PREV_TIMEOUT:-60000}"' >/dev/null 2>&1' EXIT

# Re-wake before each step: dismissing the keyguard works while it's the
# swipe kind; a PIN keyguard still needs a human, so keep the device awake.
poke() {
  "${ADB[@]}" shell input keyevent KEYCODE_WAKEUP >/dev/null 2>&1
  "${ADB[@]}" shell wm dismiss-keyguard >/dev/null 2>&1
}

# Bring the app up: a fresh install kills the process and the journeys assume
# the library is one tap away.
"${ADB[@]}" shell monkey -p "$PKG" -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
sleep 3

# tap.sh against the bare `adb`; route it at the same device.
tap() { ANDROID_SERIAL="${ANDROID_SERIAL:-}" bash "$TAP" "$@"; }

# Tap the first candidate label that exists (the app speaks EN + 简中).
tap_any() {
  for label in "$@"; do
    if tap "$label" >/dev/null 2>&1; then log "tapped '$label'"; return 0; fi
  done
  log "FAILED to find any of: $*"; return 1
}

fling_up()   { "${ADB[@]}" shell input swipe $((W/2)) $((H*3/4)) $((W/2)) $((H/4)) 280; }
fling_down() { "${ADB[@]}" shell input swipe $((W/2)) $((H/4)) $((W/2)) $((H*3/4)) 280; }
scroll_burst() {
  for _ in 1 2 3 4 5; do fling_up; sleep 0.5; done
  for _ in 1 2 3; do fling_down; sleep 0.5; done
}

# --- journeys ---------------------------------------------------------------

# Media keys move playback without touching the UI — and PAUSING is what makes
# uiautomator dumps reliable on Now Playing: its 500ms timer keeps the a11y
# tree busy, so dumps die with "could not get idle state" while it ticks.
# (Verified: dumps land ~3/10 while playing, reliably while paused.)
pause_media() { "${ADB[@]}" shell input keyevent 127 >/dev/null 2>&1; sleep 1; } # MEDIA_PAUSE
play_media() { "${ADB[@]}" shell input keyevent 126 >/dev/null 2>&1; sleep 1; } # MEDIA_PLAY

# Recover to the library tabs from wherever the previous journey left the app
# (Now Playing / queue / album detail all walk back toward the library).
ensure_library() {
  for _ in 1 2 3; do
    tap_any "推荐" "FOR YOU" >/dev/null 2>&1 && return 0
    "${ADB[@]}" shell input keyevent 4 >/dev/null 2>&1
    sleep 1
  done
  log "could not reach the library tabs"; return 1
}

drive_grid() {
  ensure_library || return 1
  tap_any "最新" "NEWEST" || return 1
  sleep 2; scroll_burst
}

drive_foryou() {
  ensure_library || return 1
  sleep 2; scroll_burst
}

ensure_playing() {
  # The FOR YOU / RANDOM song rows start a queue on tap. (The ▶ glyph node has
  # zero bounds on this device — tap the row's duration text instead.)
  ensure_library || return 1
  tap_any "[0-9]+:[0-9][0-9]" || { log "no song row found — is a song in the library?"; return 1; }
  sleep 3
}

# Open Now Playing via the mini bar's play/pause glyph: the glyph anchors the
# bar geometrically (bottom-right corner of the bar), so navigation needs no
# title matching — immune to commas in titles, to EN/简中, and to metadata
# parsing. The tap lands on the bar's title zone (left of the glyph) — never
# on the glyph itself (that's the play/pause button).
#
# PAUSES first (see pause_media): while the timer ticks, dumps can't verify
# anything on Now Playing. Landing is confirmed by the transport glyphs
# (◀◀/▶▶ — unique to Now Playing; the queue screen's own "队列" title must not
# be mistaken for the button). Leaves playback PAUSED — the caller resumes.
open_now_playing() {
  pause_media
  ensure_library || return 1 # the mini bar lives on the library screens
  python3 - "$W" "$H" "${ADB[@]}" << 'PYEOF'
import re, subprocess, sys, time
w, h = int(sys.argv[1]), int(sys.argv[2])
adb = sys.argv[3:]

def dump():
    for _ in range(12):
        subprocess.run(adb + ['shell', 'input', 'keyevent', 'KEYCODE_WAKEUP'], capture_output=True)
        subprocess.run(adb + ['shell', 'wm', 'dismiss-keyguard'], capture_output=True)
        subprocess.run(adb + ['shell', 'rm', '-f', '/sdcard/win.xml'], capture_output=True)
        r = subprocess.run(adb + ['shell', 'uiautomator', 'dump', '/sdcard/win.xml'], capture_output=True)
        if r.returncode == 0:
            subprocess.run(adb + ['pull', '/sdcard/win.xml', '/tmp/win-np.xml'], capture_output=True)
            try:
                xml = open('/tmp/win-np.xml', encoding='utf-8').read()
                if xml:
                    return xml
            except OSError:
                pass
        time.sleep(1)
    return ''

def texts(xml):
    return [m.group(1) for m in re.finditer(r'text="([^"]+)"', xml)]

for _ in range(3):
    xml = dump()
    if not xml:
        continue
    if any(t in ('◀◀', '▶▶') for t in texts(xml)):
        sys.exit(0)  # already on Now Playing
    for n in re.findall(r'<node[^>]*>', xml):
        t = re.search(r'text="([^"]*)"', n)
        b = re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', n)
        if not t or not b:
            continue
        x1, y1, x2, y2 = map(int, b.groups())
        if t.group(1).strip() in ('❚❚', '▶') and x1 > w // 2 and y1 > h * 4 // 5:
            x, y = w * 28 // 100, (y1 + y2) // 2
            subprocess.run(adb + ['shell', 'input', 'swipe', str(x), str(y), str(x), str(y), '500'])
            time.sleep(1)
            if any(t2 in ('◀◀', '▶▶') for t2 in texts(dump())):
                sys.exit(0)  # landed on Now Playing
            break  # tap dropped — retry from a fresh dump
sys.exit(1)
PYEOF
  local rc=$?
  [ "$rc" = 0 ] || { log "could not open Now Playing"; return 1; }
}

drive_queue() {
  open_now_playing || return 1
  tap_any "队列" "QUEUE" || return 1
  play_media
  sleep 2
  # Slow row drags = drag-reorder gestures (long-press pickup + move).
  local y
  for y in $((H/2)) $((H/2 + 120)) $((H/2 + 240)) $((H/2 - 120)); do
    "${ADB[@]}" shell input swipe $((W/2)) "$y" $((W/2)) $((y - 260)) 1200
    sleep 0.8
  done
}

drive_nowplaying() {
  open_now_playing || return 1
  play_media
  # Cover tap flips to the synced-lyrics panel (cover area = art block near the
  # top; the title zone below it is NOT the toggle). Keep it running while
  # playing — visualizer + lyrics scroll is the playback-path frame case.
  "${ADB[@]}" shell input swipe $((W/2)) $((H*32/100)) $((W/2)) $((H*32/100)) 300
  sleep 25
}

# --- measurement ------------------------------------------------------------
measure() {
  local name=$1 run=$2
  poke
  "${ADB[@]}" shell dumpsys gfxinfo "$PKG" reset >/dev/null 2>&1
  "drive_$name" || { log "journey $name failed — skipping"; return 1; }
  sleep 2
  local raw="$OUT_DIR/$name-$run.txt"
  "${ADB[@]}" shell dumpsys gfxinfo "$PKG" > "$raw"
  # FRAMEDUMP=1 also keeps the per-frame phase breakdown (framestats) —
  # WHERE the time goes: traversal vs draw-record vs RenderThread.
  [ "${FRAMEDUMP:-0}" = 1 ] && "${ADB[@]}" shell dumpsys gfxinfo "$PKG" framestats > "$raw.frames"
  # Summary block the compositor prints itself — no derived math.
  local frames jank slowui p50 p90 p95 p99
  frames=$(sed -n 's/Total frames rendered: *//p' "$raw" | head -1)
  jank=$(sed -n 's/Janky frames: *[0-9]* *(\([0-9.]*\)%.*/\1/p' "$raw" | head -1)
  slowui=$(sed -n 's/Number Slow UI thread: *//p' "$raw" | head -1)
  p50=$(sed -n 's/50th percentile: *//p' "$raw" | head -1)
  p90=$(sed -n 's/90th percentile: *//p' "$raw" | head -1)
  p95=$(sed -n 's/95th percentile: *//p' "$raw" | head -1)
  p99=$(sed -n 's/99th percentile: *//p' "$raw" | head -1)
  [ -z "$frames" ] && { log "no gfxinfo data for $name"; return 1; }
  printf '%-12s %2s %8s %7s %6s %6s %6s %6s %6s\n' \
    "$name" "$run" "$frames" "${jank:-?}" "${slowui:-?}" "${p50:-?}" "${p90:-?}" "${p95:-?}" "${p99:-?}"
}

JOURNEYS=("$@")
[ ${#JOURNEYS[@]} -eq 0 ] && JOURNEYS=(grid foryou queue nowplaying)

log "device: ${ANDROID_SERIAL:-default}, ${W}x${H}, runs=$RUNS, out=$OUT_DIR"
ensure_playing >/dev/null 2>&1 || log "warning: playback not confirmed (grid/foryou still run)"
echo ""
printf '%-12s %2s %8s %7s %6s %6s %6s %6s %6s\n' journey run frames jank% slowui p50 p90 p95 p99
printf '%-12s %2s %8s %7s %6s %6s %6s %6s %6s\n' ------- --- ------- ------- ------ ----- ----- ----- -----
for name in "${JOURNEYS[@]}"; do
  for run in $(seq 1 "$RUNS"); do
    measure "$name" "$run"
  done
done
echo ""
log "raw dumps in $OUT_DIR — p* are ms, jank is the compositor's janky-frame share"
