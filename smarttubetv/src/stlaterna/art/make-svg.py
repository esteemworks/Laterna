"""Laterna banner and symbol, v3: after the cross-check (hill town of the app, lantern as a barrel, the play sign under
the paper's ribs, far lanterns hanging from their cord, a calmer wordmark, faint grain)."""
import os

HERE = os.path.dirname(os.path.abspath(__file__))


def lamp(play_opacity, blur):
    """One paper lantern hanging at 0,0, 134 units long, the play sign as a shadow under its ribs."""
    flt = ' filter="url(#soft)"' if blur else ''
    return f'''<rect x="-23" y="0" width="46" height="11" rx="3.5" fill="#2a1424"/>
      <path d="M-22 8 C-54 14 -56 102 -22 108 L22 108 C56 102 54 14 22 8 Z" fill="url(#paper)"/>
      <path d="M-12 42 Q-12 34 -5 38 L20 53 Q26 57 20 61 L-5 76 Q-12 80 -12 72 Z" fill="#7a1733" fill-opacity="{play_opacity}"{flt}/>
      <g fill="none" stroke="#b83a55" stroke-opacity="0.45" stroke-width="2">
        <path d="M-40 24 Q0 31 40 24"/>
        <path d="M-47 46 Q0 54 47 46"/>
        <path d="M-47 70 Q0 78 47 70"/>
        <path d="M-40 92 Q0 99 40 92"/>
        <path d="M0 8 V108"/>
        <path d="M-12 8 Q-44 58 -12 108"/>
        <path d="M12 8 Q44 58 12 108"/>
      </g>
      <rect x="-23" y="105" width="46" height="11" rx="3.5" fill="#2a1424"/>
      <path d="M-1.6 116 h3.2 l1.4 14 h-6z" fill="#2a1424"/>'''


def small_lamp():
    """A far lantern: paper, caps, no ribs (they would only smear)."""
    return '''<rect x="-23" y="0" width="46" height="11" rx="3.5" fill="#2a1424"/>
      <path d="M-22 8 C-54 14 -56 102 -22 108 L22 108 C56 102 54 14 22 8 Z" fill="url(#paperFar)"/>
      <rect x="-23" y="105" width="46" height="11" rx="3.5" fill="#2a1424"/>'''


def quad(p0, p1, p2, x):
    """y on a quadratic curve at x (x rising along it)."""
    lo, hi = 0.0, 1.0
    for _ in range(60):
        t = (lo + hi) / 2
        xt = (1 - t) ** 2 * p0[0] + 2 * t * (1 - t) * p1[0] + t * t * p2[0]
        if xt < x:
            lo = t
        else:
            hi = t
    return (1 - t) ** 2 * p0[1] + 2 * t * (1 - t) * p1[1] + t * t * p2[1]


DEFS = '''<linearGradient id="sky" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#120d1f"/>
      <stop offset="0.55" stop-color="#25142c"/>
      <stop offset="1" stop-color="#43182f"/>
    </linearGradient>
    <radialGradient id="paper" cx="0.5" cy="0.55" r="0.62">
      <stop offset="0" stop-color="#fff4e6"/>
      <stop offset="0.3" stop-color="#ffc2a8"/>
      <stop offset="0.66" stop-color="#f2657a"/>
      <stop offset="1" stop-color="#a8263f"/>
    </radialGradient>
    <radialGradient id="paperFar" cx="0.5" cy="0.55" r="0.62">
      <stop offset="0" stop-color="#ffd2c2"/>
      <stop offset="0.5" stop-color="#e45a72"/>
      <stop offset="1" stop-color="#7d1d38"/>
    </radialGradient>
    <radialGradient id="glowSmall" cx="0.5" cy="0.5" r="0.5">
      <stop offset="0" stop-color="#ff8f8a" stop-opacity="0.34"/>
      <stop offset="1" stop-color="#ff8f8a" stop-opacity="0"/>
    </radialGradient>
    <filter id="soft" x="-20%" y="-20%" width="140%" height="140%"><feGaussianBlur stdDeviation="1.2"/></filter>
    <filter id="grain" x="0" y="0" width="100%" height="100%">
      <feTurbulence type="fractalNoise" baseFrequency="0.9" numOctaves="2" seed="7" result="n"/>
      <feColorMatrix type="saturate" values="0"/>
    </filter>'''


def window(x, y):
    return f'<path d="M{x} {y + 7} v-4 a2.2 2.2 0 0 1 4.4 0 v4 z"/>'


def banner():
    stars = [(352, 38, 1.1, .55), (430, 22, .9, .4), (505, 120, 1.0, .35), (590, 140, .9, .3), (300, 64, .8, .35),
             (46, 30, 1.0, .4), (96, 18, .8, .3), (250, 140, .8, .25), (612, 14, .9, .35)]
    far0, far1, far2 = (372, -8), (500, 96), (660, 36)
    far = []
    for x, s, o in ((430, .13, .8), (500, .125, .75), (570, .12, .7), (628, .11, .62)):
        y = quad(far0, far1, far2, x)
        far.append(f'''<circle cx="{x}" cy="{y + 6 + 58 * s:.1f}" r="{140 * s:.1f}" fill="url(#glowSmall)"/>
    <path d="M{x} {y:.1f} V{y + 6:.1f}" stroke="#5a2a45" stroke-width="1"/>
    <g transform="translate({x} {y + 6:.1f}) scale({s})" opacity="{o}">{small_lamp()}</g>''')
    near_x = 174
    near_y = quad((-20, 40), (208, 181), (300, -10), near_x)
    windows = ''.join(window(x, y) for x, y in ((80, 296), (226, 304), (410, 318), (556, 288), (300, 318)))
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 640 360">
  <!-- Laterna TV banner, v3: the app's night and hill town, a festoon of paper lanterns, the near one lit with the play
       sign as a shadow under its ribs; the wordmark in Bricolage Grotesque 800 (render.py embeds the font). -->
  <defs>
    {DEFS}
    <radialGradient id="halo" gradientUnits="userSpaceOnUse" cx="{near_x}" cy="188" r="170">
      <stop offset="0" stop-color="#ff9a8a" stop-opacity="0.42"/>
      <stop offset="0.4" stop-color="#ff6f7d" stop-opacity="0.14"/>
      <stop offset="1" stop-color="#ff6f7d" stop-opacity="0"/>
    </radialGradient>
  </defs>
  <rect width="640" height="360" fill="url(#sky)"/>
  <g fill="#fff">{''.join(f'<circle cx="{x}" cy="{y}" r="{r}" opacity="{o}"/>' for x, y, r, o in stars)}</g>

  <!-- the far festoon -->
  <path d="M{far0[0]} {far0[1]} Q{far1[0]} {far1[1]} {far2[0]} {far2[1]}" fill="none" stroke="#5a2a45" stroke-width="1.2"/>
  {''.join(far)}

  <!-- the hill town: a farther, lighter ridge, then the near one with its dome, roofs and tower -->
  <path d="M0 292 Q150 262 320 290 T640 282 V360 H0 Z" fill="#2a1430"/>
  <g fill="#2a1430">
    <path d="M372 330 V286 h26 v-14 l13 -10 l13 10 V330z"/>
    <path d="M470 330 V266 l11 -8 l11 8 V330z"/>
  </g>
  <g fill="#1a0e1c">
    <path d="M0 304 Q150 280 330 318 T640 326 V360 H0 Z"/>
    <path d="M62 300 v-14 h46 v20z"/>
    <path d="M64 286 a21 21 0 0 1 42 0z"/>
    <path d="M84 266 h2 v-8 h-2z"/>
    <path d="M150 300 v-12 l18 -14 l18 14 v16z"/>
    <path d="M206 312 v-14 l16 -12 l16 12 v16z"/>
    <path d="M286 322 v-10 l14 -11 l14 11 v12z"/>
    <path d="M396 330 v-16 l18 -13 l18 13 v18z"/>
    <path d="M470 330 v-10 l15 -11 l15 11 v12z"/>
    <path d="M548 330 V268 h24 V330z"/>
    <path d="M548 268 L560 244 L572 268z"/>
  </g>
  <g fill="#f4c9d1" opacity="0.7">{windows}</g>

  <!-- the near festoon and the lit lantern -->
  <rect width="640" height="360" fill="url(#halo)"/>
  <path d="M-20 40 Q208 181 300 -10" fill="none" stroke="#6b3150" stroke-width="2"/>
  <path d="M{near_x} {near_y:.1f} V124" stroke="#6b3150" stroke-width="2"/>
  <g transform="translate({near_x} 122) scale(1.02)">
      {lamp(0.62, True)}
  </g>

  <text x="268" y="210" fill="#fbeef0" font-family="Bricolage Grotesque" font-weight="800" font-size="80" letter-spacing="-2">Laterna</text>
  <rect width="640" height="360" filter="url(#grain)" opacity="0.045"/>
</svg>
'''


def mark(tile=True):
    clip_open = '<g clip-path="url(#tile)">' if tile else '<g>'
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 200">
  <!-- Laterna's symbol, v3: the banner's lit lantern on its night, the play sign as a shadow under its ribs. -->
  <defs>
    {DEFS}
    <radialGradient id="halo" gradientUnits="userSpaceOnUse" cx="100" cy="104" r="96">
      <stop offset="0" stop-color="#ff9a8a" stop-opacity="0.5"/>
      <stop offset="0.45" stop-color="#ff6f7d" stop-opacity="0.16"/>
      <stop offset="1" stop-color="#ff6f7d" stop-opacity="0"/>
    </radialGradient>
    <clipPath id="tile"><rect width="200" height="200" rx="44"/></clipPath>
  </defs>
  {clip_open}
    <rect width="200" height="200" fill="url(#sky)"/>
    <rect width="200" height="200" fill="url(#halo)"/>
    <g fill="#fff">
      <circle cx="34" cy="34" r="1.3" opacity="0.5"/>
      <circle cx="164" cy="30" r="1.1" opacity="0.45"/>
      <circle cx="174" cy="80" r="1" opacity="0.35"/>
    </g>
    <path d="M-10 22 Q100 66 210 22" fill="none" stroke="#6b3150" stroke-width="3"/>
    <path d="M100 44 V52" stroke="#6b3150" stroke-width="3"/>
    <g transform="translate(100 50) scale(0.86)">
      {lamp(0.85, False)}
    </g>
    <rect width="200" height="200" filter="url(#grain)" opacity="0.04"/>
  </g>
</svg>
'''


def splash():
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 200">
  <!-- Laterna's splash: the lit lantern and its halo alone, on the window's night. -->
  <defs>
    {DEFS}
    <radialGradient id="halo" gradientUnits="userSpaceOnUse" cx="100" cy="106" r="100">
      <stop offset="0" stop-color="#ff9a8a" stop-opacity="0.5"/>
      <stop offset="0.45" stop-color="#ff6f7d" stop-opacity="0.16"/>
      <stop offset="1" stop-color="#ff6f7d" stop-opacity="0"/>
    </radialGradient>
  </defs>
  <circle cx="100" cy="106" r="100" fill="url(#halo)"/>
  <path d="M100 30 V52" stroke="#6b3150" stroke-width="2.4"/>
  <g transform="translate(100 50) scale(0.86)">
    {lamp(0.7, False)}
  </g>
</svg>
'''


# The adaptive launcher icon. Its canvas is 108 dp, drawn here as 200 units: launchers show the middle 72 dp (133 units)
# in their own mask (Google TV a circle), the foreground stays inside the safe circle of 66 dp (122 units across).
LAMP_SCALE = 0.72  # 94 units from cap to tassel
LAMP_TOP = 53


def icon_back():
    """Full bleed: the night, the halo, three stars and the cord. Nothing transparent, so no mask edge can show white."""
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 200">
  <!-- Laterna adaptive icon, background layer: the symbol's night without its tile, bleeding to every edge. -->
  <defs>
    {DEFS}
    <radialGradient id="halo" gradientUnits="userSpaceOnUse" cx="100" cy="104" r="78">
      <stop offset="0" stop-color="#ff9a8a" stop-opacity="0.5"/>
      <stop offset="0.45" stop-color="#ff6f7d" stop-opacity="0.16"/>
      <stop offset="1" stop-color="#ff6f7d" stop-opacity="0"/>
    </radialGradient>
  </defs>
  <rect width="200" height="200" fill="url(#sky)"/>
  <rect width="200" height="200" fill="url(#halo)"/>
  <g fill="#fff">
    <circle cx="62" cy="60" r="1.1" opacity="0.5"/>
    <circle cx="144" cy="56" r="1" opacity="0.45"/>
    <circle cx="152" cy="92" r="0.9" opacity="0.35"/>
  </g>
  <path d="M-10 30 Q100 62 210 30" fill="none" stroke="#6b3150" stroke-width="2.6"/>
  <rect width="200" height="200" filter="url(#grain)" opacity="0.04"/>
</svg>
'''


def icon_fore():
    """The lit lantern and its hanger, inside the safe circle."""
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 200">
  <!-- Laterna adaptive icon, foreground layer: the lit lantern, the play sign as a shadow under its ribs. -->
  <defs>
    {DEFS}
  </defs>
  <path d="M100 45 V{LAMP_TOP + 2}" stroke="#6b3150" stroke-width="2.6"/>
  <g transform="translate(100 {LAMP_TOP}) scale({LAMP_SCALE})">
    {lamp(0.85, False)}
  </g>
</svg>
'''


def icon_mono():
    """Themed icons: the lantern as one shape, the play sign cut out of it."""
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 200">
  <!-- Laterna adaptive icon, monochrome layer: only the alpha counts. -->
  <defs>
    <mask id="cut" maskUnits="userSpaceOnUse" x="-80" y="-20" width="160" height="180">
      <rect x="-80" y="-20" width="160" height="180" fill="#fff"/>
      <path d="M-12 42 Q-12 34 -5 38 L20 53 Q26 57 20 61 L-5 76 Q-12 80 -12 72 Z" fill="#000"/>
    </mask>
  </defs>
  <path d="M100 45 V{LAMP_TOP + 2}" stroke="#fff" stroke-width="2.6"/>
  <g transform="translate(100 {LAMP_TOP}) scale({LAMP_SCALE})" fill="#fff" mask="url(#cut)">
    <rect x="-23" y="0" width="46" height="11" rx="3.5"/>
    <path d="M-22 13 C-54 19 -56 97 -22 103 L22 103 C56 97 54 19 22 13 Z"/>
    <rect x="-23" y="105" width="46" height="11" rx="3.5"/>
    <path d="M-1.6 116 h3.2 l1.4 14 h-6z"/>
  </g>
</svg>
'''


for name, text in (('banner-v3.svg', banner()), ('mark-v3.svg', mark()), ('splash-v3.svg', splash()),
                   ('laterna-icon-back.svg', icon_back()), ('laterna-icon-fore.svg', icon_fore()),
                   ('laterna-icon-mono.svg', icon_mono())):
    open(os.path.join(HERE, name), 'w', encoding='utf-8').write(text)
    print(name)
