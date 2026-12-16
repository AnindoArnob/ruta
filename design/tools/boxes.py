import os, sys, json
from playwright.sync_api import sync_playwright
base, name = sys.argv[1], sys.argv[2]
sels = sys.argv[3:]
with sync_playwright() as p:
    b = p.chromium.launch(); pg = b.new_page(viewport={'width':393,'height':873})
    pg.goto('file://' + os.path.join(base, name + '.html')); pg.evaluate('document.fonts.ready'); pg.wait_for_timeout(300)
    for s in sels:
        r = pg.evaluate("""(s)=>[...document.querySelectorAll(s)].map(e=>{const r=e.getBoundingClientRect();return [Math.round(r.x),Math.round(r.y),Math.round(r.width),Math.round(r.height)]})""", s)
        print(s, r[:6])
    b.close()
