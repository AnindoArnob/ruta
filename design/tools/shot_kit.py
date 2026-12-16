"""Render kit.html to PNG slices. usage: shot_kit.py BASE OUTDIR [width]"""
import os, sys
from playwright.sync_api import sync_playwright
base, out = sys.argv[1], sys.argv[2]
w = int(sys.argv[3]) if len(sys.argv) > 3 else 920
os.makedirs(out, exist_ok=True)
with sync_playwright() as p:
    b = p.chromium.launch()
    ctx = b.new_context(viewport={'width': w, 'height': 900}, device_scale_factor=1)
    page = ctx.new_page()
    errs = []
    page.on('pageerror', lambda e: errs.append(str(e)))
    page.on('console', lambda m: errs.append(m.text) if m.type == 'error' else None)
    page.goto('file://' + os.path.join(base, 'kit.html'))
    page.evaluate('document.fonts.ready')
    page.wait_for_timeout(600)
    page.evaluate('window.scrollTo(0, document.body.scrollHeight)')
    page.wait_for_timeout(5000)
    page.evaluate('window.scrollTo(0, 0)')
    h = page.evaluate('document.documentElement.scrollHeight')
    print('height', h, 'errors', errs)
    secs = page.evaluate("[...document.querySelectorAll('.ksec')].map(s => [s.id, s.getBoundingClientRect().top + scrollY, s.getBoundingClientRect().height])")
    for sid, top, hh in secs:
        loc = page.locator('#' + sid)
        loc.scroll_into_view_if_needed()
        page.wait_for_timeout(2500 if sid == 'screens' else 150)
        loc.screenshot(path=os.path.join(out, sid + '.png'))
    page.screenshot(path=os.path.join(out, '_top.png'), clip={'x': 0, 'y': 0, 'width': w, 'height': 700}, full_page=True)
    b.close()
