#!/bin/bash
# Rebuild the bundled pixel fonts (res/font/).
#
#   pixel_display.ttf   — MERGED display font:
#                           base : Press Start 2P (Latin), SIL OFL
#                                  https://github.com/google/fonts/tree/main/ofl/pressstart2p
#                           CJK  : Fusion Pixel Font 12px proportional zh_hans, SIL OFL
#                                  https://github.com/TakWolf/fusion-pixel-font
#   pixel_body.ttf      — MERGED body font:
#                           base : VT323 (Latin), SIL OFL
#                                  https://github.com/google/fonts/tree/main/ofl/vt323
#                           CJK  : Fusion Pixel Font 12px proportional zh_hans, SIL OFL
#                                  https://github.com/TakWolf/fusion-pixel-font
#
# Why merged instead of a Compose FontFamily fallback chain?
# Compose treats multiple Font() entries as weight/style variants of ONE face,
# not as a glyph-fallback chain — missing CJK glyphs fall through to the system
# sans and break the pixel look. A single merged typeface resolves every glyph
# deterministically.
#
# Requirements: python3 + fontTools (`pip install fonttools`)
set -euo pipefail

# resolve the output dir BEFORE cd-ing into the temp workdir
OUT="$(cd "$(dirname "$0")/../android/app/src/main/res/font" && pwd)"
WORK=$(mktemp -d)
cd "$WORK"

echo ">> downloading sources..."
curl -sL -o PressStart2P.ttf "https://github.com/google/fonts/raw/main/ofl/pressstart2p/PressStart2P-Regular.ttf"
curl -sL -o VT323.ttf "https://github.com/google/fonts/raw/main/ofl/vt323/VT323-Regular.ttf"
curl -sL -o fusion.zip "https://github.com/TakWolf/fusion-pixel-font/releases/download/2026.11.10/fusion-pixel-font-12px-proportional-ttf-v2026.11.10.zip"
unzip -o -q fusion.zip -d fusion

echo ">> scaling fusion upem 1200 -> 1000 (required by pyftmerge)..."
python3 -m fontTools.ttLib.scaleUpem \
    fusion/fusion-pixel-12px-proportional-zh_hans.ttf 1000 \
    --output-file=fusion_1000.ttf

echo ">> merging VT323 (Latin) + fusion (CJK) into pixel_body.ttf..."
python3 -m fontTools.merge VT323.ttf fusion_1000.ttf \
    --drop-tables=vhea,vmtx,DSIG,GDEF,cvt,fpgm,prep,gasp \
    --output-file=pixel_body.ttf

echo ">> merging Press Start 2P (Latin) + fusion (CJK) into pixel_display.ttf..."
python3 -m fontTools.ttLib.scaleUpem PressStart2P.ttf 1000 --output-file=press_1000.ttf
python3 -m fontTools.merge press_1000.ttf fusion_1000.ttf \
    --drop-tables=vhea,vmtx,DSIG,GDEF,cvt,fpgm,prep,gasp \
    --output-file=pixel_display.ttf

cp pixel_display.ttf "$OUT/pixel_display.ttf"
cp pixel_body.ttf "$OUT/pixel_body.ttf"
echo ">> done -> $OUT"
echo "   (other language variants: fusion-pixel-...-ja/ko/zh_hant.ttf can be"
echo "    merged the same way if non-simplified-CJK coverage is needed)"
