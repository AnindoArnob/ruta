"""Render prototype pages to PNG. usage: shot.py BASE OUT SCALE name[~dark][~fs2][~full] ..."""
import os, sys
from playwright.sync_api import sync_playwright

base, out, scale = sys.argv[1], sys.argv[2], float(sys.argv[3])
items = sys.argv[4:]
os.makedirs(out, exist_ok=True)
with sync_playwright() as p:
    b = p.chromium.launch()
    for it in items:
        parts = it.split('~')
        name, mods = parts[0], parts[1:]
        q, suf = [], ''
        if 'dark' in mods: q.append('dark'); suf += '-dark'
        if 'fs2' in mods: q.append('fs=2'); suf += '-fs2'
        if 'full' in mods: q.append('full'); suf += '-full'
        ctx = b.new_context(viewport={'width': 393, 'height': 873}, device_scale_factor=scale)
        page = ctx.new_page()
        errs = []
        page.on('pageerror', lambda e: errs.append(str(e)))
        page.on('console', lambda m: errs.append(m.text) if m.type == 'error' else None)
        url = 'file://' + os.path.join(base, name + '.html') + ('?' + '&'.join(q) if q else '')
        page.goto(url)
        page.evaluate('document.fonts.ready')
        page.wait_for_timeout(350)
        path = os.path.join(out, name + suf + '.png')
        page.screenshot(path=path, full_page=('full' in mods))
        print(path, ('ERR: ' + '; '.join(errs)) if errs else '')
        ctx.close()
    b.close()
