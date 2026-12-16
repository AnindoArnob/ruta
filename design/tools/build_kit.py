"""Generate kit.html, the living component gallery of the Ruta design kit.
Every section is written once and rendered twice (light + dark) so the two can never drift.
usage: python3 build_kit.py OUT.html      (OUT sits next to proto.css / proto.js / fonts/)"""
import sys

SECTIONS = []


def section(sid, title, desc, html, spec=''):
    SECTIONS.append((sid, title, desc, html, spec))


# --------------------------------------------------------------------------- colour
section('color', 'Renk', 'Kâğıt, mürekkep, bir tane coral. Coral yalnızca rota, bugün ve birincil eylem içindir; durum rengi değildir.',
        '<div class="sw-list" data-swatches="main"></div>',
        'Kontrast (açık/koyu): ink/paper 15,1 / 15,1 · muted/paper 5,2 / 6,7 · beyaz/coral 4,3 / 3,4 → coral üstündeki metin ≥19px bold olmalı (büyük metin ≥3:1). Küçük coral metin için --coral-text kullan.')

section('map-colors', 'Harita paleti', 'Harita çizimi için ayrı palet (proto.js içindeki PAL_LIGHT / PAL_DARK). Rota rengi her iki temada coral.',
        '<div class="sw-list sw-small" data-swatches="map"></div>')

# --------------------------------------------------------------------------- type
section('type', 'Tipografi', 'İki aile: arayüz ve büyük rakamlar için Instrument Sans, etiket ve veri için JetBrains Mono. Rakamlar her zaman tabular.',
        '''
<div class="ty"><div class="t-hero">8.412<span class="t-suffix">adım</span></div><code>t-hero · IS 700 · 64/58 · −2,6</code></div>
<div class="ty"><div class="t-hero-sm">4,2<span class="t-suffix">km</span></div><code>t-hero-sm · IS 700 · 40/40 · −1,6 (kart içi ana sayı)</code></div>
<div class="ty"><div class="t-title">Geçmiş</div><code>t-title · IS 600 · 28/32 · −0,5</code></div>
<div class="ty"><div class="t-heading">Kişisel rekorlar</div><code>t-heading · IS 600 · 20/24</code></div>
<div class="ty"><div class="t-body">Bugün hedefinin %84’üne ulaştın.</div><code>t-body · IS 400 · 15/22</code></div>
<div class="ty"><div class="t-small muted">14:02 – 14:50</div><code>t-small · IS 400 · 13/18</code></div>
<div class="ty"><div class="t-data-lg">16.408</div><code>t-data-lg · JBM 500 · 40/40</code></div>
<div class="ty"><div class="t-data">11′39″</div><code>t-data · JBM 500 · 18/21</code></div>
<div class="ty"><div class="t-label muted">Kilometre temposu</div><code>t-label · JBM 500 · 11/14 · +0,9 · büyük harf</code></div>
''', '%200 yazı boyutunda gövde metni 2× büyür; taşmamak için hero 60, başlık 40, alt başlık 28 ve etiket en çok 14 px olur. Üçlü metrik kartı alt alta dizilir.')

# --------------------------------------------------------------------------- shape
section('shape', 'Şekil ve yükseklik', 'Altı yarıçap, dört gölge. Başka değer ekleme.',
        '''
<div class="shapes">
  <div><span class="sh" style="border-radius:var(--r-xs)"></span><code>r-xs 4</code></div>
  <div><span class="sh" style="border-radius:var(--r-sm)"></span><code>r-sm 10</code></div>
  <div><span class="sh" style="border-radius:var(--r-md)"></span><code>r-md 14</code></div>
  <div><span class="sh" style="border-radius:var(--r-lg)"></span><code>r-lg 18</code></div>
  <div><span class="sh" style="border-radius:var(--r-xl)"></span><code>r-xl 22</code></div>
  <div><span class="sh" style="border-radius:var(--r-sheet) var(--r-sheet) 0 0"></span><code>r-sheet 28</code></div>
</div>
<div class="shapes shadows">
  <div><span class="sh" style="box-shadow:var(--shadow-card)"></span><code>card</code></div>
  <div><span class="sh" style="box-shadow:var(--shadow-float)"></span><code>float</code></div>
  <div><span class="sh" style="box-shadow:var(--shadow-sheet)"></span><code>sheet</code></div>
  <div><span class="sh coralsh" style="box-shadow:var(--shadow-coral)"></span><code>coral</code></div>
</div>
''', 'Kullanım: kart ve buton r-lg · çip, ikon buton r-md · ikon karosu r-sm · canlı kayıt kontrolleri (64 px) r-xl · harita sheet’i r-sheet · hap/anahtar 999. Tek tek istisnalar DESIGN.md’de listeli.')

# --------------------------------------------------------------------------- buttons
section('buttons', 'Butonlar', 'Ekran başına tek birincil eylem. Coral = başla/bitir. Koyu (ink) = ikincil kesin eylem. Çizgili = üçüncül.',
        '''
<div class="stack-s">
  <button class="btn coral"><span data-icon="play" data-size="18" data-fill="1"></span>Başla</button>
  <button class="btn">Bitti</button>
  <button class="btn line">Vazgeç</button>
</div>
<div class="cta" style="margin-top:14px">
  <button class="modebtn" aria-label="Yürüyüş modu: Yürüyüş"><span data-icon="footsteps" data-size="20"></span><span class="ml">Yürüyüş</span><span class="caret" data-icon="chevdown" data-size="16"></span></button>
  <button class="btn coral"><span data-icon="play" data-size="18" data-fill="1"></span>Başla</button>
</div>
<div class="controls">
  <div class="ctl pause" role="button"><span data-icon="pause" data-size="22"></span><span class="tx"><b>Duraklat</b></span></div>
  <div class="ctl finish" role="button"><span data-icon="stop" data-size="22"></span><span class="tx"><b>Bitir</b></span></div>
</div>
<div class="holdhint t-label muted">Bitirmek için basılı tut</div>
<div class="row" style="gap:10px;margin-top:14px">
  <div class="iconbtn" data-icon="sliders" role="button" aria-label="Ayarlar"></div>
  <div class="iconbtn round" data-icon="locate" role="button" aria-label="Konuma git"></div>
  <div class="sq" data-icon="share" data-size="21" role="button" aria-label="Paylaş"></div>
  <div class="mapbtn2" style="margin-left:0;width:44px;height:44px;background:var(--ink);color:var(--paper);border-radius:var(--r-md);display:flex;align-items:center;justify-content:center" data-icon="map" data-size="20" role="button" aria-label="Harita"></div>
</div>
''', 'Hedef alanı her zaman ≥ 44×44 px. Butonlar 56, canlı kayıt kontrolleri 64 px yüksekliğinde. Basılı durum: scale .97, 90 ms.')

section('controls', 'Seçim kontrolleri', 'Segmentli kontrol (dönem), anahtar (aç/kapat), çip ve durum haplari.',
        '''
<div class="segc"><span role="tab">Hafta</span><span class="on" role="tab">Ay</span><span role="tab">Yıl</span></div>
<div class="row" style="gap:10px;margin-top:16px;flex-wrap:wrap">
  <span class="chip"><span data-icon="footsteps" data-size="14"></span>Yürüyüş</span>
  <span class="gps"><i></i>GPS ±4 m</span>
  <span class="delta"><span data-icon="trendup" data-size="15"></span>+%6</span>
  <span class="streak"><span data-icon="flame" data-size="13"></span>12 gün seri</span>
</div>
<div class="row" style="gap:18px;margin-top:12px">
  <span class="switch" role="switch" aria-checked="true"></span><span class="t-small muted">açık</span>
  <span class="switch off" role="switch" aria-checked="false"></span><span class="t-small muted">kapalı</span>
</div>
''', 'Anahtar hedefi 54×44 (görsel iz 54×32, düğme 24, hareket 22 px). Yeşil yalnızca “iyi/en hızlı/artış” anlamı taşır; kırmızı/coral “hata” rengi olarak kullanılmaz.')

# --------------------------------------------------------------------------- data
section('hero', 'Ana sayı ve hedef cetveli', 'Her ekranda tek büyük sayı. Hedef çubuğu bir cetvel: 51 çentik, her çentik %2, her %10’da uzun çentik. Haritanın ölçek çubuğuyla aynı dil.',
        '''
<div class="t-hero">8.412<span class="t-suffix">adım</span></div>
<div class="ruler" data-ruler="84" style="margin-top:8px"></div>
<div class="goalcap"><span class="left"><b>1.588</b> adım kaldı</span><span class="pct">%84</span></div>
<div class="ruler" data-ruler="42" style="margin-top:22px"></div>
<div class="goalcap"><span class="left"><b>5.800</b> adım kaldı</span><span class="pct">%42</span></div>
<div class="ruler" data-ruler="100" style="margin-top:22px"></div>
<div class="goalcap"><span class="left">Hedef tamam</span><span class="pct">%100</span></div>
''', '%0’da yalnızca soluk çentikler görünür; cetvel hiçbir zaman gizlenmez. Sayı + “N adım kaldı” + yüzde her zaman birlikte.')

section('trio', 'Üçlü metrik kartı', 'Her ekranda ikincil üç ölçü için aynı kart: ikon + mono etiket + mono değer. %200 yazıda alt alta dizilir.',
        '''
<div class="trio">
  <div><div class="k t-label"><span data-icon="route" data-size="13"></span>Mesafe</div><div class="v t-data">6,2<span class="t-unit">km</span></div></div>
  <div><div class="k t-label"><span data-icon="timer" data-size="13"></span>Süre</div><div class="v t-data">72<span class="t-unit">dk</span></div></div>
  <div><div class="k t-label"><span data-icon="gauge" data-size="13"></span>Tempo</div><div class="v t-data">11′39″</div></div>
</div>
''', 'Etiketler tek kelime (Mesafe, Süre, Tempo, Adım, En iyi, Toplam, Hedef) — iki satıra taşan etiket yazma.')

section('week', 'Hafta şeridi', 'Son 7 gün. Koyu sütun = hedef günü, soluk = hedef altı, coral = bugün. Seri çipi başlıkta.',
        '''
<div class="weekhead"><span class="t-label muted">Son 7 gün</span><span class="streak"><span data-icon="flame" data-size="13"></span>12 gün seri</span></div>
<div class="week7">
  <div class="wd goal"><div class="track"><i style="height:28px"></i></div><span>Çar</span></div>
  <div class="wd"><div class="track"><i style="height:23px"></i></div><span>Per</span></div>
  <div class="wd goal"><div class="track"><i style="height:28px"></i></div><span>Cum</span></div>
  <div class="wd goal"><div class="track"><i style="height:28px"></i></div><span>Cmt</span></div>
  <div class="wd goal"><div class="track"><i style="height:28px"></i></div><span>Paz</span></div>
  <div class="wd"><div class="track"><i style="height:21px"></i></div><span>Pzt</span></div>
  <div class="wd today"><div class="track"><i style="height:24px"></i></div><span>Sal</span></div>
</div>
''', 'Veri kuralı: sütun yüksekliği = adım/hedef (28 px = hedef). Aynı gün Geçmiş ve İstatistik ekranlarında aynı renkte olmalı.')

section('pace', 'Tempo çubukları', 'Çubuk uzunluğu HIZ ile orantılı: daha hızlı = daha uzun, en hızlı yeşil. (v4’te tersti.)',
        '''
<div class="splithead"><span class="t-label muted">Kilometre temposu</span><span class="t-label" style="color:var(--green-text)">En hızlı 10′12″</span></div>
<div class="bars">
  <div class="sbar fast"><i style="height:36px"></i></div><div class="sbar"><i style="height:32px"></i></div>
  <div class="sbar"><i style="height:31px"></i></div><div class="sbar"><i style="height:30px"></i></div>
</div>
<div class="splitlabels"><span class="fast">10′12″</span><span>11′30″</span><span>11′57″</span><span>12′15″</span></div>
<div class="splithead" style="margin-top:20px"><span class="t-label muted">Kilometre temposu</span><span class="t-label muted">Km başına</span></div>
<div class="srows">
  <div class="sr best"><span class="n">1</span><span class="tr"><i style="width:100%"></i></span><span class="p">10′12″</span></div>
  <div class="sr"><span class="n">2</span><span class="tr"><i style="width:88.7%"></i></span><span class="p">11′30″</span></div>
  <div class="sr"><span class="n">3</span><span class="tr"><i style="width:85.4%"></i></span><span class="p">11′57″</span></div>
  <div class="sr"><span class="n">4</span><span class="tr"><i style="width:83.3%"></i></span><span class="p">12′15″</span></div>
</div>
<div class="splitnote">Son 0,2 km · 2′18″</div>
''', 'Uzunluk = en hızlı tempo / o tempo. Dikey sürüm canlı kayıtta, yatay sürüm özet ekranında.')

section('charts', 'Grafikler', 'Çubuk grafik, saat dağılımı, mod dağılımı. Hedef çizgisi kesikli; bugün coral; hedef altı soluk.',
        '''
<div class="card block">
  <div class="bhead"><span class="t-label muted">Günlük adım · 15 gün</span><span class="t-label">Hedef 10.000</span></div>
  <div class="chartwrap"><div class="goal"></div>
    <div class="chartbars">
      <i class="under" style="height:50%"></i><i class="under" style="height:60%"></i><i class="under" style="height:56%"></i><i class="under" style="height:34%"></i>
      <i style="height:100%"></i><i class="under" style="height:29%"></i><i class="under" style="height:56%"></i><i class="under" style="height:20%"></i>
      <i style="height:84%"></i><i class="under" style="height:50%"></i><i style="height:68%"></i><i style="height:69%"></i><i style="height:61%"></i><i class="under" style="height:45%"></i><i class="today" style="height:51%"></i>
    </div>
  </div>
  <div class="xlabels"><span style="left:2.79%">1</span><span style="left:29.77%">5</span><span style="left:63.49%">10</span><span style="left:97.21%">15</span></div>
</div>
<div class="card block" style="margin-top:12px">
  <div class="bhead" style="padding-bottom:6px"><span class="t-label muted">Mod dağılımı</span><span class="t-label muted">14 yürüyüş</span></div>
  <div class="moderow"><span class="ic" data-icon="footsteps" data-size="18"></span><span class="nm">Yürüyüş</span><span class="track"><i style="width:71.4%"></i></span><span class="n">10</span></div>
  <div class="moderow"><span class="ic" data-icon="dog" data-size="18"></span><span class="nm">Köpek</span><span class="track"><i style="width:21.4%"></i></span><span class="n">3</span></div>
  <div class="moderow"><span class="ic" data-icon="house" data-size="18"></span><span class="nm">İç mekan</span><span class="track"><i style="width:7.1%"></i></span><span class="n">1</span></div>
</div>
''', 'Grafikte ikinci renk yok: ink + opaklık, bugün = coral, “iyi” = yeşil. Değerler tabular mono.')

section('calendar', 'Takvim ve ısı', 'Üç yoğunluk (l1, l2, l3) + bugün halkası + gelecek günler hayalet etiket. Lejant “az … hedef”.',
        '''
<div class="calhead"><span>P</span><span>S</span><span>Ç</span><span>P</span><span>C</span><span>C</span><span>P</span></div>
<div class="cal">
  <div class="cell l1">4</div><div class="cell l2">5</div><div class="cell l3">6</div><div class="cell l2">7</div><div class="cell today l2">8</div><div class="cell future">9</div><div class="cell future">10</div>
</div>
<div class="calnote"><span></span><span class="legend">az<span></span><i></i><i class="a"></i><i class="b"></i><i class="c"></i><span></span>hedef</span></div>
''', 'Hücre aspect-ratio 1:1, r 11, aralık 5. Gelecek günler kutu çizmez (24 px yükseklik).')

# --------------------------------------------------------------------------- lists
section('lists', 'Liste satırları', 'Ayarlar: iç içe gruplu kartlar, 32 px ikon karosu. Geçmiş: 52 px rota küçük resmi. Rekorlar: karo + etiket + mono değer.',
        '''
<div class="sectionlabel t-label" style="padding-top:0">Yürüyüş</div>
<div class="card" style="overflow:hidden">
  <div class="srow" role="button"><span class="tile" data-icon="target" data-size="17"></span><span class="lbl">Günlük hedef</span><span class="val">10.000</span><span class="chev" data-icon="chev" data-size="16"></span></div>
  <div class="srow" role="switch"><span class="tile" data-icon="zap" data-size="17"></span><span class="lbl">Otomatik kayıt</span><span class="switch"></span></div>
  <div class="srow" role="switch"><span class="tile" data-icon="bellOff" data-size="17"></span><span class="lbl">Sessiz mod</span><span class="switch off"></span></div>
  <div class="srow danger" role="button"><span class="tile" data-icon="trash" data-size="17"></span><span class="lbl">Tüm verileri sil</span><span class="chev" data-icon="chev" data-size="16"></span></div>
</div>
<div class="dayhead"><span class="t-label">Bugün</span><span class="t-label muted">15 Ara</span></div>
<div class="walkrow"><div class="thumb" data-thumb="3" data-flavor="sea"></div><div class="body"><span class="name">Sahil turu</span><span class="meta">14:02 · 48 dk · 4,2 km</span></div><div class="right"><span class="steps">5.680</span><span class="su">adım</span></div><span class="chev" data-icon="chev" data-size="16"></span></div>
<div class="walkrow"><div class="thumb" data-thumb="8" data-flavor="park"></div><div class="body"><span class="name">Akşam yürüyüşü</span><span class="meta">18:20 · 24 dk · 2,0 km</span></div><div class="right"><span class="steps">2.732</span><span class="su">adım</span></div><span class="chev" data-icon="chev" data-size="16"></span></div>
<div class="card" style="overflow:hidden;margin-top:14px">
  <div class="recrow"><span class="tile" data-icon="route" data-size="17"></span><span class="lbl">En uzun yürüyüş<span class="sub">5 Aralık</span></span><span class="v">10,8<span class="t-unit">km</span></span></div>
  <div class="recrow"><span class="tile" data-icon="gauge" data-size="17"></span><span class="lbl">En hızlı km<span class="sub">9 Aralık</span></span><span class="v">9′42″</span></div>
</div>
''', 'Satır ≥ 58 px (geçmiş satırı 72), ayraç ikon sonrasından başlar (sol 56 / 64 px). Tehlikeli eylem = tek coral-soft satır, ayrı gruba değil grubun sonuna.')

section('nav', 'Alt gezinme', 'Üç sekme, aktif olan koyu hap içinde. Etiket her zaman görünür.',
        '''
<nav class="nav" style="border-radius:var(--r-lg);border:1px solid var(--line)">
  <div class="navitem active"><span class="pill"><span data-icon="map" data-size="22"></span></span><span class="lb">Bugün</span></div>
  <div class="navitem"><span class="pill"><span data-icon="clock" data-size="22"></span></span><span class="lb">Geçmiş</span></div>
  <div class="navitem"><span class="pill"><span data-icon="chart" data-size="22"></span></span><span class="lb">İstatistik</span></div>
</nav>
<div class="row" style="gap:12px;margin-top:16px">
  <div class="stampmark" data-icon="flame" data-size="19"></div><div class="stampmark" data-icon="target" data-size="19"></div><div class="stampmark dim" data-icon="route" data-size="19"></div>
  <span class="t-small muted">rozet mührü · kilitli = kesikli</span>
</div>
''', 'Hap 60×32. Sekme sayısı 3–5; daha fazlası için ayrı bir ekran aç.')

# --------------------------------------------------------------------------- map
section('map', 'Harita katmanları', 'Harita üstündeki her şey “cam” (blur + yarı saydam kâğıt): çip, ikon buton, ölçek çubuğu, mühür.',
        '''
<div class="map" style="height:196px;border-radius:var(--r-lg);flex:none;border:1px solid var(--line)">
  <div class="maplabel" style="left:12px;top:12px"><span class="dot"></span><span class="t-label">Kayıt 48:12</span></div>
  <div class="iconbtn" style="position:absolute;right:12px;top:8px" data-icon="locate" role="button" aria-label="Konuma git"></div>
  <div class="stamp" style="left:12px;top:72px"><span data-icon="check" data-size="14"></span>KAYDEDİLDİ 14:50</div>
  <div class="map-scale" style="left:12px;bottom:12px"><span>100 m</span><span class="bar" style="width:33px"></span></div>
  <div class="map-attr" style="bottom:12px;right:12px">© OpenStreetMap</div>
</div>
<div class="sheet" style="margin-top:-12px;border-radius:var(--r-sheet);padding:16px 18px 18px">
  <div class="t-label muted">Sheet</div>
  <div class="t-small muted" style="margin-top:4px">Harita üstüne −28 px biner. Köşe 28, gölge “sheet”. İç boşluk 18/24.</div>
</div>
''', 'Harita zemini paper’dan bir ton koyu (--map-bg). Üstteki gradyan scrim durum çubuğunu okunur tutar.')

# --------------------------------------------------------------------------- build
CSS = """
  html, body { width: auto; height: auto; overflow: auto; }
  body { background: #E4DFD0; color: #151A21; font-family: 'Instrument Sans', sans-serif; }
  .kit { max-width: 880px; margin: 0 auto; padding: 0 20px 80px; }
  .kit-head { padding: 56px 0 28px; }
  .kit-head .eyebrow { font: 500 11px/1 'JetBrains Mono'; letter-spacing: 1.1px; text-transform: uppercase; color: #5E645D; }
  .kit-head h1 { font-weight: 700; font-size: 56px; line-height: 1; letter-spacing: -2.2px; margin: 14px 0 12px; }
  .kit-head p { max-width: 560px; font-size: 16px; line-height: 24px; color: #3b4048; }
  .kit-nav { position: sticky; top: 0; z-index: 50; background: rgba(228,223,208,.92); -webkit-backdrop-filter: blur(10px); backdrop-filter: blur(10px); margin: 0 -20px; padding: 10px 20px; border-bottom: 1px solid #CFC8B3; display: flex; gap: 6px; flex-wrap: wrap; }
  .kit-nav a { font: 500 11px/1 'JetBrains Mono'; letter-spacing: .6px; text-transform: uppercase; color: #151A21; text-decoration: none; padding: 9px 11px; border-radius: 999px; border: 1px solid #C6BEA9; }
  .kit-nav a:hover { background: #151A21; color: #F1EEE4; }
  .ksec { padding-top: 56px; }
  .ksec h2 { font-weight: 600; font-size: 28px; line-height: 32px; letter-spacing: -.5px; }
  .ksec .desc { max-width: 620px; font-size: 15px; line-height: 22px; color: #3b4048; margin-top: 8px; }
  .ksec .spec { max-width: 640px; font: 400 12px/18px 'JetBrains Mono'; color: #5E645D; margin-top: 14px; }
  .pair { display: flex; gap: 20px; flex-wrap: wrap; margin-top: 22px; }
  .stage { width: 393px; max-width: 100%; padding: 24px; border-radius: 28px; border: 1px solid rgba(21,26,33,.12); position: relative; }
  .stage.dark-scope { border-color: rgba(255,255,255,.08); }
  .stage-tag { position: absolute; top: 8px; right: 14px; font: 500 9.5px/1 'JetBrains Mono'; letter-spacing: 1px; text-transform: uppercase; opacity: .5; }
  .stack-s { display: flex; flex-direction: column; gap: 10px; }
  .ty { padding: 10px 0 12px; border-bottom: 1px solid var(--line); }
  .ty:last-child { border-bottom: 0; }
  .ty code, .shapes code { display: block; margin-top: 8px; font: 400 10.5px/14px 'JetBrains Mono'; color: var(--muted); }
  .shapes { display: flex; gap: 12px; flex-wrap: wrap; align-items: flex-end; }
  .shapes + .shapes { margin-top: 22px; }
  .sh { display: block; width: 56px; height: 56px; background: var(--surface); border: 1px solid var(--line-strong); }
  .shadows .sh { border-color: var(--line); background: var(--surface); }
  .shadows .coralsh { background: var(--coral); border-color: transparent; }
  .sw-list { display: grid; grid-template-columns: 1fr; gap: 10px; }
  .sw { display: flex; align-items: center; gap: 10px; min-width: 0; }
  .sw i { width: 34px; height: 34px; border-radius: 10px; flex: 0 0 34px; border: 1px solid var(--line-strong); display: block; }
  .sw b { display: block; font: 500 11px/14px 'JetBrains Mono'; }
  .sw span { display: block; font: 400 10px/13px 'JetBrains Mono'; color: var(--muted); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
  .sw-small { grid-template-columns: 1fr 1fr; }
  .sw-small span { display: none; }
  .sw-small i { width: 24px; height: 24px; flex-basis: 24px; border-radius: 7px; }
  .sw-small b { font-size: 10px; }
  .icons { display: grid; grid-template-columns: repeat(auto-fill, minmax(74px, 1fr)); gap: 6px; margin-top: 22px; }
  .icons div { display: flex; flex-direction: column; align-items: center; gap: 8px; padding: 14px 4px 10px; border-radius: 14px; background: #F1EEE4; color: #151A21; border: 1px solid rgba(21,26,33,.08); }
  .icons span { font: 400 9px/12px 'JetBrains Mono'; color: #5E645D; text-align: center; overflow-wrap: anywhere; }
  .shots { display: flex; gap: 14px; flex-wrap: wrap; margin-top: 22px; }
  .shot { width: 197px; height: 437px; border-radius: 20px; overflow: hidden; border: 1px solid rgba(21,26,33,.12); position: relative; background: #F1EEE4; }
  .shot iframe { width: 393px; height: 873px; border: 0; transform: scale(.5); transform-origin: 0 0; pointer-events: none; }
  .shotf { margin: 0; }
  .shotf figcaption { margin-top: 8px; text-align: center; font: 500 10px/1 'JetBrains Mono'; letter-spacing: .8px; text-transform: uppercase; color: #5E645D; }
  table.lay { border-collapse: collapse; margin-top: 18px; width: 100%; max-width: 640px; font-size: 13px; }
  table.lay td, table.lay th { text-align: left; padding: 8px 10px; border-bottom: 1px solid #CFC8B3; vertical-align: top; }
  table.lay th { font: 500 10.5px/1 'JetBrains Mono'; letter-spacing: .8px; text-transform: uppercase; color: #5E645D; }
  table.lay td:first-child { font: 500 12px/18px 'JetBrains Mono'; white-space: nowrap; }
  .kit-foot { margin-top: 64px; font: 400 12px/18px 'JetBrains Mono'; color: #5E645D; }
"""

LAYOUT_TABLE = """
<table class="lay">
<tr><th>Sabit</th><th>Değer</th><th>Not</th></tr>
<tr><td>Ekran</td><td>393 × 873 dp</td><td>Pixel sınıfı; her ekran bu çerçevede doğrulanır</td></tr>
<tr><td>Sayfa kenar boşluğu</td><td>24</td><td>Harita üstü çipler 16</td></tr>
<tr><td>Sheet binmesi</td><td>−28</td><td>Köşe yarıçapı ile aynı</td></tr>
<tr><td>Kart iç boşluğu</td><td>14–16</td><td>Trio hücreleri 10/14</td></tr>
<tr><td>Dikey ritim</td><td>8 · 12 · 14 · 18 · 24</td><td>Başka değer ekleme</td></tr>
<tr><td>Dokunma hedefi</td><td>≥ 44 × 44</td><td>Görsel daha küçük olabilir, hedef olamaz</td></tr>
<tr><td>Durum çubuğu</td><td>24</td><td>Haritada şeffaf + scrim</td></tr>
<tr><td>Alt gezinme</td><td>72</td><td>64 + 8 güvenli alan</td></tr>
<tr><td>Hareket</td><td>90 / 160–180 / 2400 ms</td><td>basma / geçiş / canlı nokta; reduce-motion’da kapalı</td></tr>
</table>
"""

SWATCH_JS = """
const MAIN = [
  ['--paper','paper','ekran zemini'], ['--surface','surface','kart, sheet içi'], ['--surface-2','surface-2','boş iz, çip, karo'],
  ['--line','line','ince ayraç'], ['--line-strong','line-strong','çerçeve, eksen'], ['--ink','ink','metin, ana buton, dolgu'],
  ['--muted','muted','ikincil metin'], ['--coral','coral','rota · bugün · başla/bitir'], ['--coral-text','coral-text','küçük coral metin'],
  ['--coral-soft','coral-soft','tehlikeli satır zemini'], ['--green','green','en hızlı · iyi'], ['--green-text','green-text','küçük yeşil metin'],
  ['--green-soft','green-soft','GPS / delta zemini'], ['--amber','amber','uyarı değeri'], ['--map-bg','map-bg','harita zemini'],
  ['--heat1','heat1','takvim l1'], ['--heat2','heat2','takvim l2']
];
function fmt(rgb) {
  const m = rgb.match(/[\\d.]+/g).map(Number);
  const h = v => Math.round(v).toString(16).padStart(2, '0');
  const hex = ('#' + h(m[0]) + h(m[1]) + h(m[2])).toUpperCase();
  return m.length > 3 && m[3] < 1 ? hex + ' · ' + Math.round(m[3] * 100) + '%' : hex;
}
document.querySelectorAll('.stage').forEach(function (stage) {
  const main = stage.querySelector('[data-swatches="main"]');
  if (main) MAIN.forEach(function (t) {
    const probe = document.createElement('div'); probe.style.background = 'var(' + t[0] + ')'; stage.appendChild(probe);
    const val = getComputedStyle(probe).backgroundColor; stage.removeChild(probe);
    const d = document.createElement('div'); d.className = 'sw';
    d.innerHTML = '<i style="background:var(' + t[0] + ')"></i><div style="min-width:0"><b>' + t[1] + '</b><span>' + fmt(val) + ' · ' + t[2] + '</span></div>';
    main.appendChild(d);
  });
  const map = stage.querySelector('[data-swatches="map"]');
  if (map) {
    const pal = stage.classList.contains('dark-scope') ? PAL_DARK : PAL_LIGHT;
    Object.keys(pal).forEach(function (k) {
      const d = document.createElement('div'); d.className = 'sw';
      d.innerHTML = '<i style="background:' + pal[k] + '"></i><div style="min-width:0"><b>' + k + '</b><span>' + pal[k].toUpperCase() + '</span></div>';
      map.appendChild(d);
    });
  }
});
const grid = document.getElementById('icongrid');
Object.keys(ICONS).forEach(function (k) {
  const d = document.createElement('div'); d.innerHTML = icon(k, 22) + '<span>' + k + '</span>'; grid.appendChild(d);
});
"""


def build():
    nav = ''.join('<a href="#%s">%s</a>' % (sid, title) for sid, title, *_ in SECTIONS)
    nav += '<a href="#layout">Ölçüler</a><a href="#icons">İkonlar</a><a href="#screens">Ekranlar</a>'
    body = ''
    for sid, title, desc, html, spec in SECTIONS:
        body += '<section class="ksec" id="%s"><h2>%s</h2><p class="desc">%s</p>' % (sid, title, desc)
        body += '<div class="pair"><div class="stage light-scope"><span class="stage-tag">açık</span>%s</div>' % html
        body += '<div class="stage dark-scope"><span class="stage-tag">koyu</span>%s</div></div>' % html
        if spec:
            body += '<p class="spec">%s</p>' % spec
        body += '</section>\n'
    body += '<section class="ksec" id="layout"><h2>Ölçüler</h2><p class="desc">Ekranlar arası tutarlılığı sağlayan sabitler.</p>%s</section>\n' % LAYOUT_TABLE
    body += '<section class="ksec" id="icons"><h2>İkonlar</h2><p class="desc">Lucide (ISC), 24 px viewBox, 2 px çizgi, yuvarlak uç. Boyut 13–22. Yeni ikon gerekirse Lucide’den al; başka set karıştırma.</p><div class="icons" id="icongrid"></div></section>\n'
    shots = ''
    for name, label in [('home', 'Bugün'), ('live', 'Canlı'), ('finish', 'Bitiş'), ('history', 'Geçmiş'), ('stats', 'İstatistik'), ('settings', 'Ayarlar')]:
        shots += '<figure class="shotf"><div class="shot"><iframe src="%s.html" title="%s" tabindex="-1"></iframe></div><figcaption>%s</figcaption></figure>' % (name, label, label)
    shots_dark = shots.replace('.html"', '.html?dark"')
    body += '<section class="ksec" id="screens"><h2>Ekranlar</h2><p class="desc">Altı ekran, canlı. Yeni bir ekran çizerken en yakın akrabasını kopyala.</p><div class="shots">%s</div><div class="shots">%s</div></section>\n' % (shots, shots_dark)

    return """<!doctype html>
<html lang="tr">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Ruta · Tasarım kiti</title>
<link rel="stylesheet" href="proto.css">
<style>%s</style>
</head>
<body>
<div class="kit">
  <header class="kit-head">
    <div class="eyebrow">Ruta tasarım kiti · v5</div>
    <h1>Kâğıt, mürekkep, bir tane coral.</h1>
    <p>Bu sayfa kitin canlı hâlidir: her bileşen gerçek <code>proto.css</code> ile çizilir, açık ve koyu tema yan yana durur. Yeni bir ekran çizerken buradaki bileşenleri kullan, yenisini icat etme. Kurallar için <b>DESIGN.md</b>.</p>
  </header>
  <nav class="kit-nav">%s</nav>
%s
  <p class="kit-foot">Üretim: tools/build_kit.py · bileşen CSS’i proto.css · ikonlar Lucide (ISC) · yazı tipleri Instrument Sans ve JetBrains Mono (OFL).</p>
</div>
<script src="proto.js"></script>
<script>%s</script>
</body>
</html>
""" % (CSS, nav, body, SWATCH_JS)


if __name__ == '__main__':
    out = sys.argv[1]
    open(out, 'w').write(build())
    print('wrote', out)
