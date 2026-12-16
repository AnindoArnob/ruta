"""Ruta design audit: contrast, tap targets (>=44px), tiny text, horizontal overflow.
usage: python3 audit.py BASE_DIR [page ...]   (pages: home live finish history stats settings)
Runs every page in light, dark and 200% font scale."""
import json, os, sys
from playwright.sync_api import sync_playwright

INTERACTIVE = ('button,a,[role="button"],[role="tab"],[role="switch"],.switch,.tool,.navitem,.srow,.iconbtn,'
               '.sq,.modebtn,.nbtn,.mbtn,.titlebtn,.walkrow,.segc > *,.controls .pill,.badges,.mapbtn2,.back,.arr')
JS = r"""
(INTERACTIVE) => {
const parse = c => { if (!c || c === 'none' || c === 'transparent') return [0,0,0,0];
  const m = c.match(/rgba?\(([^)]+)\)/); if (!m) return [0,0,0,0];
  const p = m[1].split(',').map(x => parseFloat(x)); return [p[0],p[1],p[2],p.length>3?p[3]:1]; };
const lum = c => { const f = v => { v/=255; return v<=0.03928 ? v/12.92 : Math.pow((v+0.055)/1.055,2.4); }; return 0.2126*f(c[0])+0.7152*f(c[1])+0.0722*f(c[2]); };
const ratio = (a,b) => { const l1=lum(a), l2=lum(b); return (Math.max(l1,l2)+0.05)/(Math.min(l1,l2)+0.05); };
const over = (t,b) => { const a=t[3]; return [t[0]*a+b[0]*(1-a), t[1]*a+b[1]*(1-a), t[2]*a+b[2]*(1-a), 1]; };
const bgOf = el => { let cur = el, acc = null;
  while (cur && cur !== document.documentElement) { const p = parse(getComputedStyle(cur).backgroundColor);
    if (p[3] > 0) { if (p[3] >= 1) return acc ? over(acc,p) : p; acc = acc ? over(acc,p) : p; } cur = cur.parentElement; }
  return acc ? over(acc,[255,255,255,1]) : [255,255,255,1]; };
const text = [], targets = [], overflow = [];
for (const el of document.querySelectorAll('body *')) {
  const r = el.getBoundingClientRect(); if (r.width < 1 || r.height < 1) continue;
  const cs = getComputedStyle(el); if (cs.visibility === 'hidden' || cs.display === 'none') continue;
  if (el.closest('.map') && !el.closest('.maplabel,.iconbtn,.stamp,.map-scale,.map-attr')) continue; // map artwork is decorative
  const own = [...el.childNodes].filter(n => n.nodeType === 3 && n.textContent.trim()).map(n => n.textContent.trim()).join(' ');
  if (own) {
    const fg = parse(cs.color), bg = bgOf(el), cr = ratio(over(fg,bg), bg);
    const fs = parseFloat(cs.fontSize), fw = parseInt(cs.fontWeight) || 400;
    const need = (fs >= 24 || (fs >= 18.66 && fw >= 700)) ? 3 : 4.5;
    const muted = parseFloat(cs.opacity) < 1;
    text.push({cls: String(el.className), t: own.slice(0,30), fs, cr: +cr.toFixed(2), need, muted});
  }
  if (r.right > 393.5 && !el.closest('.scroll,.fbody,svg')) overflow.push({cls: String(el.className), right: +r.right.toFixed(1)});
}
for (const el of document.querySelectorAll(INTERACTIVE)) {
  const r = el.getBoundingClientRect(); if (r.width < 1 || r.height < 1) continue;
  if (el.closest('.navitem') && !el.matches('.navitem')) continue;
  targets.push({cls: String(el.className).slice(0,30), label: (el.getAttribute('aria-label') || el.textContent || '').trim().slice(0,24), w: +r.width.toFixed(0), h: +r.height.toFixed(0)});
}
return {text, targets, overflow, docW: document.documentElement.scrollWidth};
}
"""

def main():
    base = sys.argv[1]
    pages = sys.argv[2:] or ['home', 'live', 'finish', 'history', 'stats', 'settings']
    total = 0
    with sync_playwright() as p:
        b = p.chromium.launch()
        for name in pages:
            for mode, q in (('light', ''), ('dark', '?dark'), ('fs2', '?fs=2')):
                ctx = b.new_context(viewport={'width': 393, 'height': 873}, device_scale_factor=1)
                pg = ctx.new_page()
                pg.goto('file://' + os.path.join(base, name + '.html') + q)
                pg.evaluate('document.fonts.ready'); pg.wait_for_timeout(250)
                d = pg.evaluate(JS, INTERACTIVE)
                low = [x for x in d['text'] if x['cr'] < x['need'] and not x['muted']]
                tiny = [x for x in d['text'] if x['fs'] < 10]
                small = [t for t in d['targets'] if min(t['w'], t['h']) < 44]
                issues = len(low) + len(small) + len(d['overflow']) + (1 if d['docW'] > 393 else 0)
                total += issues
                print(f"{name:9s}{mode:6s} text={len(d['text']):3d} lowContrast={len(low)} tiny<10px={len(tiny)} smallTargets={len(small)} overflow={len(d['overflow'])} docW={d['docW']}")
                for x in low[:5]: print('   contrast', x['cr'], 'need', x['need'], x['cls'], repr(x['t']))
                for t in small[:5]: print('   target', f"{t['w']}x{t['h']}", t['cls'], repr(t['label']))
                for o in d['overflow'][:4]: print('   overflow', o)
                ctx.close()
        b.close()
    print('TOTAL ISSUES', total)

main()
