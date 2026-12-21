#!/usr/bin/env python3
"""Fixed cuts of Bricolage Grotesque for Android before 8, which draws only a variable font's default cut.

Run in this folder, with fonttools installed; TvHomeGlass.fixedCut picks among them by name (weight-width).
"""
from fontTools.ttLib import TTFont
from fontTools.varLib.instancer import instantiateVariableFont

SOURCE = "../main/assets/fonts/BricolageGrotesque.ttf"
for weight, width in ((500, 100), (600, 100), (700, 100), (800, 100), (600, 75)):
    font = instantiateVariableFont(TTFont(SOURCE), {"wght": weight, "wdth": width, "opsz": 14})
    font.save(f"assets/fonts/Bricolage-{weight}-{width}.ttf")
