import sys
out = sys.argv[1]

walks = [
  ("Bugün", "15 ARALIK", [("14:02","Sahil turu","4,2 km","48 dk","5.680","sea"),("08:15","Sabah turu","2,0 km","24 dk","2.732","sea")]),
  ("Dün", "14 ARALIK", [("19:40","Köpekle akşam turu","3,4 km","41 dk","4.410","park"),("07:55","İşe yürüyüş","1,8 km","21 dk","2.104","")]),
  ("Pazar", "13 ARALIK", [("18:10","Sahil akşamı","3,6 km","41 dk","4.770","sea")]),
  ("Cumartesi", "12 ARALIK", [("10:20","Cumartesi pazarı","2,4 km","31 dk","3.040","")]),
  ("Cuma", "11 ARALIK", [("19:30","Köpekle akşam turu","1,8 km","26 dk","2.390","park")]),
  ("Perşembe", "10 ARALIK", [("20:05","Kısa akşam turu","1,6 km","19 dk","2.070","sea")]),
  ("Çarşamba", "9 ARALIK", [("07:40","Fener yürüyüşü","6,2 km","65 dk","8.120","sea")]),
  ("Salı", "8 ARALIK", [("08:10","Köpekle sabah turu","1,2 km","17 dk","1.570","park")]),
  ("Pazartesi", "7 ARALIK", [("18:20","Kısa sahil turu","1,4 km","21 dk","1.830","sea")]),
  ("Pazar", "6 ARALIK", [("17:45","İç mekan yürüyüşü","1,0 km","14 dk","1.260","house")]),
  ("Cumartesi", "5 ARALIK", [("11:00","Uzun kıyı yürüyüşü","10,8 km","118 dk","14.010","sea")]),
  ("Cuma", "4 ARALIK", [("19:15","Kısa sahil turu","1,2 km","16 dk","1.550","sea")]),
]

seed = 3
days_html = ""
for label, date, items in walks:
    days_html += f'      <div class="dayhead"><span class="t-label">{label}</span><span class="t-label muted">{date}</span></div>\n'
    for (t, name, km, dk, steps, flavor) in items:
        seed += 1
        if flavor == "house":
            thumb = '<span class="thumb" data-thumb="house"></span>'
        else:
            fl = f' data-flavor="{flavor}"' if flavor else ''
            thumb = f'<span class="thumb" data-thumb="{seed}"{fl}></span>'
        days_html += f'''      <div class="walkrow" role="button">
        {thumb}
        <span class="body"><span class="name">{name}</span><span class="meta">{t} · {km} · {dk}</span></span>
        <span class="right"><span class="steps">{steps}</span><span class="su">adım</span></span>
        <span class="chev" data-icon="chev" data-size="16"></span>
      </div>
'''

# calendar: levels per day
levels = {1:2,2:2,3:2,4:1,5:3,6:1,7:2,8:1,9:3,10:2,11:3,12:3,13:3,14:2,15:2}
cells = '        <div class="cell void"></div>\n'
for d in range(1, 32):
    if d in levels:
        cls = {1:'l1',2:'l2',3:'l3'}[levels[d]]
        if d == 15: cls = 'today ' + cls
    else:
        cls = 'future'
    cells += f'        <div class="cell {cls}">{d}</div>\n'

html = f'''<!doctype html>
<html lang="tr">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=393, initial-scale=1">
<title>Ruta · Geçmiş</title>
<script>(function(q){{var d=document.documentElement;if(q.indexOf("dark")>=0)d.dataset.theme="dark";if(q.indexOf("fs=2")>=0)d.dataset.fs="2";if(q.indexOf("full")>=0)d.dataset.full="1";}})(location.search);</script>
<link rel="stylesheet" href="proto.css">
</head>
<body>
<div class="device">
  <div class="screen">
    <div class="status"><span>14:50</span><span class="right"><span class="sig"><i></i><i></i><i></i><i></i></span><span class="bat"><i></i></span></span></div>

    <div class="pagehead">
      <div class="t-title">Geçmiş</div>
      <div class="monthnav">
        <span class="arr" data-icon="back" data-size="16" role="button" aria-label="Önceki ay"></span>
        <span class="m">ARALIK 2026</span>
        <span class="arr off" data-icon="next" data-size="16" role="button" aria-disabled="true" aria-label="Sonraki ay"></span>
      </div>
    </div>

    <div class="scroll">
    <div class="monthsum card">
      <div><span class="t-hero-sm">42,6</span><span class="unit">km</span></div>
      <div class="col"><div class="t-label muted">Yürüyüş</div><div class="v">14</div></div>
      <div class="col"><div class="t-label muted">Hedef</div><div class="v">5/15</div></div>
      <div class="mapbtn2" data-icon="map" data-size="20" role="button" aria-label="Ayın haritası"></div>
    </div>

    <div class="calwrap">
      <div class="calhead"><span>P</span><span>S</span><span>Ç</span><span>P</span><span>C</span><span>C</span><span>P</span></div>
      <div class="cal">
{cells}      </div>
      <div class="calnote">
        <span class="t-label muted">Adım yoğunluğu</span>
        <span class="legend">az<span></span><i></i><i class="a"></i><i class="b"></i><i class="c"></i><span></span>hedef</span>
      </div>
    </div>

    <div class="days">
{days_html}    </div>
    </div>

    <nav class="nav">
      <div class="navitem"><span class="pill"><span data-icon="map" data-size="22"></span></span><span class="lb">Bugün</span></div>
      <div class="navitem active"><span class="pill"><span data-icon="clock" data-size="22"></span></span><span class="lb">Geçmiş</span></div>
      <div class="navitem"><span class="pill"><span data-icon="chart" data-size="22"></span></span><span class="lb">İstatistik</span></div>
    </nav>
  </div>
</div>
<script src="proto.js"></script>
</body>
</html>
'''
open(out, 'w').write(html)
print('wrote', out, len(html))
