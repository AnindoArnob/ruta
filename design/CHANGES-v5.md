# v4 → v5: ne değişti, neden

Yön aynı kaldı: kâğıt, mürekkep, coral, mono veri, tek büyük sayı. Sevdiğin hava bozulmadı; cilalandı ve tutarlı hâle getirildi.

## Görünüm

| Değişiklik | Neden |
|---|---|
| Tek şekil ölçeği (köşe yarıçapı 4/10/14/18/22/28) | Her yerde farklı köşe yerine tek sistem. |
| Kartlar (`surface`) + yumuşak gölge | Kare paneller yerine Dribbble tarzı derinlik, ama sessiz. |
| Haritanın üstüne binen 28 px yuvarlak sheet | Harita sayfa olur, rakamlar onun üstünde durur. |
| Tek hero rakam stili (Instrument Sans 700, 64) | Her ekranda aynı büyük sayı dili. |
| Hedef çubuğu → 51 çentikli cetvel | Haritanın ölçek çubuğuyla aynı dil; Ruta'ya özgü. |
| Üçlü metrik kartı (ikon + etiket + değer) | Üç ikincil ölçü her ekranda aynı yerde, aynı biçimde. |
| Bugün: mod çipi + coral "Başla" | Mod seçimi ve ana eylem tek satırda. |
| Segmentli kontrol (Hafta/Ay/Yıl) | Tam genişlikte, 44 px dokunma alanı, seçili dönem koyu dolgu. |
| Alt gezinmede koyu hap | Aktif sekme tek bakışta okunur. |
| Geçmiş: rota küçük resimleri | Her yürüyüşün şekli görünür. |
| Ayarlar: gruplu kartlar + ikon karoları | Düz liste yerine okunabilir gruplar. |
| Haritada cam çipler (blur) | Haritanın üstünde okunur, rotayı örtmez. |
| Koyu tema yeniden eşlendi | Tersine çevirme değil; yüzeyler, gölgeler, coral ve yeşil ayrı ayarlandı. |

## Mantık düzeltmeleri

- **Hafta şeridi** artık Geçmiş ve İstatistik ile aynı günleri hedef sayıyor (Çar 9, Cum 11, Cmt 12, Paz 13; Per 82%, Pzt 74%, bugün 84%).
- **Seri** hafta başlığına taşındı ("12 gün seri" = art arda kayıtlı yürüyüşü olan gün; 14 yürüyüşlük listeyle tutarlı).
- **Tempo çubukları ters çalışıyordu**: hızlı kısa görünüyordu. Şimdi çubuk uzunluğu hızla orantılı, en hızlı yeşil.
- **Bitiş ekranı** Canlı ekranının yapısını yansıtıyor (hero mesafe + Adım/Süre/Tempo).
- **"1.588 adım kaldı"** cetvelin altına eklendi; sayı + kalan + yüzde birlikte.
- **Geçmiş satırlarından yer adları çıkarıldı**: satır yoğundu, küçük resim ve saat yeterli.
- **"Bitirmek için basılı tut"** coral butonun içinden çıkarıldı (küçük metin coral üstünde kontrast geçmiyordu); butonun altında.
- Gelecek günler takvimde kutusuz hayalet etiket.
- %200 yazıda üçlü metrik kartı artık tüm ekranlarda alt alta diziliyor (taşma yok).
- Kart sayıları kendi içinde doğrulandı: 8.412 = 5.680 + 2.732; 6,2 km = 4,2 + 2,0; 72 dk = 48 + 24; 42,6 km ay toplamı = yürüyüşlerin toplamı.

## Erişilebilirlik

Otomatik denetim (`tools/audit.py`): 6 ekran × açık / koyu / %200 yazı → **0 sorun** (kontrast, 44 px dokunma alanı, 10 px altı yazı, taşma).
Bu turda düzeltilenler: yeşil metin için ayrı `green-text` rengi; "Bitir" 19 px kalın; geçmişte "ADIM" 10 px; açık temadaki uyarı rengi kontrastı (4,26 → 4,79).

## Değişmeyenler

Renk paleti, iki yazı tipi, Türkçe arayüz, OSM tarzı harita, rota çizimi, hareket belirtimi (`motion.html` bu pakette yok, eski paketteki geçerli).
