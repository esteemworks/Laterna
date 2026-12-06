"""Renders Laterna's icon set from the SVG sources with headless Chrome.

Run: python render.py  (from this folder). Every size is drawn from the vector, nothing is scaled up.
Outputs: laterna-icon-2048.png and laterna-banner-1920.png here, the app's mipmaps and the start window's lantern in ../res.
The SVGs themselves come from make-svg.py (python make-svg.py, then copy banner-v3.svg, mark-v3.svg, splash-v3.svg over
laterna-banner.svg, laterna-mark.svg, laterna-splash.svg; it writes the adaptive icon's laterna-icon-*.svg in place).
"""
import base64, os, pathlib, subprocess, tempfile

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.normpath(os.path.join(HERE, '..', 'res'))
FONT = os.path.normpath(os.path.join(HERE, '..', '..', 'main', 'res', 'font', 'bricolage_grotesque.ttf'))
CHROME = 'C:/Program Files/Google/Chrome/Application/chrome.exe'

font64 = base64.b64encode(open(FONT, 'rb').read()).decode()
mark = open(os.path.join(HERE, 'laterna-mark.svg'), encoding='utf-8').read()
banner = open(os.path.join(HERE, 'laterna-banner.svg'), encoding='utf-8').read()
splash = open(os.path.join(HERE, 'laterna-splash.svg'), encoding='utf-8').read()


def page(svg, w, h, pad=0.0, opacity=1.0):
    inset = round(min(w, h) * pad)
    return f'''<!doctype html><html><head><meta charset="utf-8"><style>
@font-face {{ font-family: "Bricolage Grotesque"; src: url(data:font/ttf;base64,{font64}); font-weight: 200 800; }}
html, body {{ margin: 0; background: transparent; }}
svg {{ position: absolute; left: {inset}px; top: {inset}px; width: {w - 2 * inset}px; height: {h - 2 * inset}px; opacity: {opacity}; }}
</style></head><body>{svg}</body></html>'''


def shot(html, w, h, out):
    os.makedirs(os.path.dirname(out), exist_ok=True)
    with tempfile.NamedTemporaryFile('w', suffix='.html', delete=False, encoding='utf-8') as f:
        f.write(html)
    try:
        subprocess.run([CHROME, '--headless', '--disable-gpu', '--hide-scrollbars', '--force-device-scale-factor=1',
                        '--default-background-color=00000000', '--virtual-time-budget=2000',
                        f'--window-size={w},{h}', f'--screenshot={out}', pathlib.Path(f.name).as_uri()],
                       check=True, capture_output=True)
    finally:
        os.remove(f.name)
    print(out)


shot(page(mark, 2048, 2048), 2048, 2048, os.path.join(HERE, 'laterna-icon-2048.png'))
shot(page(banner, 1920, 1080), 1920, 1080, os.path.join(HERE, 'laterna-banner-1920.png'))
# Launcher icon with a small margin, as SmartTube's own icons have.
shot(page(mark, 320, 320, pad=0.02), 320, 320, os.path.join(RES, 'mipmap-nodpi', 'app_icon_alt.png'))  # SmartTube's optional second icon
shot(page(mark, 320, 320, pad=0.02), 320, 320, os.path.join(RES, 'mipmap-nodpi', 'app_icon.png'))  # below Android 8
# The adaptive icon's layers (mipmap-anydpi-v26/app_icon.xml), 108 dp at 4x.
for layer, name in (('back', 'background'), ('fore', 'foreground'), ('mono', 'monochrome')):
    svg = open(os.path.join(HERE, f'laterna-icon-{layer}.svg'), encoding='utf-8').read()
    shot(page(svg, 432, 432), 432, 432, os.path.join(RES, 'mipmap-nodpi', f'app_icon_{name}.png'))
shot(page(banner, 640, 360), 640, 360, os.path.join(RES, 'mipmap-nodpi', 'app_banner.png'))
# Logo in the corner of the browse screen.
shot(page(mark, 180, 180, pad=0.0), 180, 180, os.path.join(RES, 'mipmap-nodpi', 'app_logo.png'))
shot(page(mark, 180, 180, pad=0.0), 180, 180, os.path.join(RES, 'mipmap-nodpi', 'app_logo_semi_red.png'))
shot(page(mark, 180, 180, pad=0.0, opacity=0.7), 180, 180, os.path.join(RES, 'mipmap-nodpi', 'app_logo_semi_grey.png'))
# The start window's lantern (drawable/laterna_splash), drawn at 400 for 200 dp.
shot(page(splash, 400, 400), 400, 400, os.path.join(RES, 'drawable-nodpi', 'laterna_splash_lantern.png'))
