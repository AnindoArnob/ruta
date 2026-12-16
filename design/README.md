# Ruta tasarım kiti v5

Ruta'nın yeni tasarımı (6 ekran, açık + koyu) ve ajanın gelecekte çizeceği her ekranda aynı tasarımı korumasını sağlayan kurallar.

## İçinde ne var

| Dosya | Ne işe yarar |
|---|---|
| `reference/kit.html` | **Önce bunu aç.** Tüm bileşenler, açık ve koyu yan yana. |
| `reference/home.html` ... `settings.html` | 6 ekranın canlı prototipi (`?dark` koyu, `?fs=2` %200 yazı). |
| `DESIGN.md` | Tam kural kitabı: renk, yazı, bileşenler, yasaklar, yeni ekran çizme tarifi. |
| `AGENTS.md` | Ajana verilecek kısa kurallar (10 madde). |
| `skill/ruta-design/SKILL.md` | Aynı kurallar skill biçiminde. |
| `tokens.json` | Tüm renk, yarıçap, boyut, yazı değerleri (koddan üretilir). |
| `android/RutaTheme.kt` | Compose başlangıç teması. **Varsayım:** uygulamanın Compose olduğunu bilmiyorum, derlenmedi. |
| `tools/` | Ekran görüntüsü alma ve erişilebilirlik denetimi. |
| `previews/` | Hazır PNG'ler. |
| `CHANGES-v5.md` | v4'e göre ne değişti ve neden. |

## OpenCode ile kullanım (3 adım)

1. Bu klasörü projenin içine `design/` adıyla koy.
2. Projenin kök `AGENTS.md` dosyasına şunu ekle (OpenCode bu dosyayı otomatik okur):
   `Tüm arayüz işleri için design/AGENTS.md ve design/DESIGN.md kurallarına uy.`
   İstersen skill de ekle: `design/skill/ruta-design` klasörünü `.opencode/skills/ruta-design` olarak kopyala.
3. Ajana yeni ekranı şöyle iste:
   `design/ kitine uyarak "Rotalarım" ekranını çiz. Önce tek büyük sayıyı söyle, sonra design/tools ile açık, koyu ve %200 yazıda doğrula.`

## Kuralın özü

Kâğıt, mürekkep, **bir tane coral**. Ekranda tek büyük sayı. Veri JetBrains Mono, cümle Instrument Sans. Coral yalnızca rota, bugün ve ana eylem (Başla/Bitir) için. Hedef ilerlemesi cetvel çentikleri. Dokunma alanı en az 44 px.

## Kontrol etmek için (isteğe bağlı)

Python 3 + Playwright gerekir.

```
python3 tools/audit.py reference            # TOTAL ISSUES 0 yazmalı
python3 tools/shot.py reference out 1 home home~dark home~fs2
```

## Senin karar vermen gerekenler

- "12 gün seri": her gün en az bir yürüyüş mü, yoksa hedefe ulaşılan gün mü sayılsın? (Şimdi: kayıtlı yürüyüş.)
- Uygulama Compose mu, klasik görünüm (XML) mü? `RutaTheme.kt` buna göre kalır ya da değişir.
- Yürüyüş dışı adımlar Bugün ekranında ayrı gösterilsin mi?

Lisans notları: ikonlar Lucide (ISC), yazı tipleri Instrument Sans ve JetBrains Mono (OFL), harita çizimi OpenStreetMap tarzında kendi çizimimiz.
