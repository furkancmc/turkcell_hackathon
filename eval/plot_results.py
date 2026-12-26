"""Turkcell Yarinin Teknoloji Liderleri raporu ve README icin yayin kalitesinde Turkce SVG grafikler.

Sifir harici gorsellestirme kutuphanesi (saf Python SVG -> GitHub, tarayici ve Word'de keskin vektor).
Tum metrikler dogrudan eval/sonuc/*.json ve eval/cihaz_olcum/*.json dosyalarindan okunur;
uretilen her SVG xml.etree.ElementTree ile dogrulanir.

  python -m eval.plot_results --tag clf4
"""
from __future__ import annotations

import argparse
import html
import json
import xml.etree.ElementTree as ET
from pathlib import Path

OUT_DIR = Path("eval/grafikler")
SONUC_DIR = Path("eval/sonuc")
CIHAZ_DIR = Path("eval/cihaz_olcum")

# Dikkat: XML cift tirnakli font-family="..." icinde cift tirnak bulunmamalidir.
FONT = "-apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Arial, sans-serif"
BG = "#FFFFFF"
CARD = "#F8FAFC"
BORDER = "#E2E8F0"
INK = "#0F172A"
MUTED = "#475569"
NAVY = "#0F4C81"
BLUE = "#2563EB"
GREEN = "#16A34A"
GREEN_DARK = "#15803D"
AMBER = "#D97706"
AMBER_DARK = "#B45309"
RED = "#DC2626"
RED_DARK = "#991B1B"
SLATE = "#64748B"


def _esc(s: object) -> str:
    return html.escape(str(s), quote=True)


def _tr(x: float, n: int = 1) -> str:
    return f"{x:.{n}f}".replace(".", ",")


def _svg_wrap(w: int, h: int, title: str, subtitle: str, body: str) -> str:
    svg = f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}" width="{w}" height="{h}" role="img" aria-label="{_esc(title)}">
  <defs>
    <style>
      text {{ font-family: {FONT}; }}
    </style>
  </defs>
  <rect width="{w}" height="{h}" rx="16" fill="{BG}" stroke="{BORDER}" stroke-width="1.5"/>
  <text x="28" y="36" font-family="{FONT}" font-size="18" font-weight="800" fill="{INK}">{_esc(title)}</text>
  <text x="28" y="56" font-family="{FONT}" font-size="12" fill="{MUTED}">{_esc(subtitle)}</text>
  {body}
</svg>
'''
    ET.fromstring(svg)  # Bozuk XML uretilmesini kesin olarak engeller
    return svg


def plot_architecture(olcum: dict, cihaz: dict) -> Path:
    """0. Uctan uca cihaz ici 3 katmanli koruma ve iki kademeli karar mimarisi."""
    w, h = 920, 395
    bf = olcum["bicimler"]["fp32"]
    tepe_rss = cihaz["olcumler"]["tepe_rss_mb"]
    parts = []

    # Sol sutun: Giris Katmanlari
    parts.append(f'<rect x="24" y="74" width="246" height="282" rx="14" fill="{CARD}" stroke="{BORDER}" stroke-width="1.4"/>')
    parts.append(f'<text x="40" y="98" font-family="{FONT}" font-size="13" font-weight="800" fill="{NAVY}">1. Tetikleme Katmanları</text>')

    katmanlar = [
        ("Katman 1 • Görüşme İçi", "Yabancı arama ≥4 dk: sakin uyarı", "6. dk: tek dokunuşla yakına SMS", "#FEF3C7", "#F59E0B", "#92400E"),
        ("Katman 2 • Tek Tuş Danışman", "“Biri Aradı / Şüphelendim” butonu", "10 sn sesli anlatım → anında analiz", "#EFF6FF", "#93C5FD", "#1E40AF"),
        ("Katman 3 • Çağrı Sonrası", "Yabancı + güvenli listede yok + ≥45 sn", "Sesli soru + HMAC güvenli beyaz liste", "#F0FDF4", "#86EFAC", "#166534"),
        ("Ek Kalkan • SMS & URL + Akademi", "Panodan/paylaşımla sıfır izinli tarama", "Tıklanamaz önizleme + mini güvenlik dersi", "#F8FAFC", "#CBD5E1", "#334155"),
    ]
    for i, (b, s1, s2, bgc, bdr, col) in enumerate(katmanlar):
        yy = 110 + i * 60
        parts.append(f'<rect x="36" y="{yy}" width="222" height="52" rx="10" fill="{bgc}" stroke="{bdr}" stroke-width="1.2"/>')
        parts.append(f'<text x="46" y="{yy + 17}" font-family="{FONT}" font-size="11" font-weight="800" fill="{col}">{_esc(b)}</text>')
        parts.append(f'<text x="46" y="{yy + 32}" font-family="{FONT}" font-size="10" fill="{INK}">{_esc(s1)}</text>')
        parts.append(f'<text x="46" y="{yy + 45}" font-family="{FONT}" font-size="9.5" fill="{MUTED}">{_esc(s2)}</text>')

    # Ok 1 -> 2
    parts.append(f'<line x1="270" y1="215" x2="296" y2="215" stroke="{NAVY}" stroke-width="2.2"/>')
    parts.append(f'<polygon points="296,215 288,210 288,220" fill="{NAVY}"/>')

    # Orta sutun: Cihaz Ici Gizlilik ve AI Hatti
    parts.append(f'<rect x="300" y="74" width="316" height="282" rx="14" fill="#EFF6FF" stroke="#93C5FD" stroke-width="1.6" stroke-dasharray="6,4"/>')
    parts.append(f'<rect x="316" y="86" width="284" height="24" rx="12" fill="{NAVY}"/>')
    parts.append(f'<text x="458" y="102" text-anchor="middle" font-family="{FONT}" font-size="10.5" font-weight="800" fill="#FFFFFF">%100 CİHAZ İÇİ • 0 KB AĞ • SES DİSKE YAZILMAZ</text>')

    adimlar = [
        ("RAM Ses Tamponu + VoiceInputGuard", "Yalnızca bellekte FloatArray; sessiz/boş ses koruması", "#FFFFFF", BORDER, INK),
        ("Akışlı Türkçe ASR — seda-v0.2", "sherpa-onnx int8 CPU • Türkçe normalizasyon", "#FFFFFF", "#BFDBFE", NAVY),
        (f"Çok Etiketli BERT — clf4 ONNX fp32", f"{_tr(bf['boyut_mb'])} MB • MAX_LEN=192 • ~{_tr(bf['ms_ornek'])} ms/örnek (PC CPU)", "#FFFFFF", "#93C5FD", BLUE),
        ("6 Sinyal Kalibre Eşikleme + ModelSlot", f"4 güçlü + 2 destekleyici sinyal • LRU=1 (tepe {_tr(tepe_rss)} MB RSS)", "#FFFFFF", "#CBD5E1", INK),
    ]
    for i, (b, alt, bgc, bdr, col) in enumerate(adimlar):
        yy = 120 + i * 57
        parts.append(f'<rect x="316" y="{yy}" width="284" height="46" rx="10" fill="{bgc}" stroke="{bdr}" stroke-width="1.3"/>')
        parts.append(f'<text x="328" y="{yy + 19}" font-family="{FONT}" font-size="11.5" font-weight="800" fill="{col}">{_esc(b)}</text>')
        parts.append(f'<text x="328" y="{yy + 35}" font-family="{FONT}" font-size="10" fill="{MUTED}">{_esc(alt)}</text>')
        if i < len(adimlar) - 1:
            ay = yy + 46
            parts.append(f'<line x1="458" y1="{ay}" x2="458" y2="{ay + 11}" stroke="{NAVY}" stroke-width="1.8"/>')
            parts.append(f'<polygon points="458,{ay + 11} 454,{ay + 5} 462,{ay + 5}" fill="{NAVY}"/>')

    # Ok 2 -> 3
    parts.append(f'<line x1="616" y1="215" x2="642" y2="215" stroke="{NAVY}" stroke-width="2.2"/>')
    parts.append(f'<polygon points="642,215 634,210 634,220" fill="{NAVY}"/>')

    # Sag sutun: 2 Kademeli Karar Motoru
    parts.append(f'<rect x="646" y="74" width="250" height="282" rx="14" fill="{CARD}" stroke="{BORDER}" stroke-width="1.4"/>')
    parts.append(f'<text x="662" y="98" font-family="{FONT}" font-size="13" font-weight="800" fill="{INK}">3. İki Kademeli Karar Motoru</text>')

    kararlar = [
        ("YEŞİL — Sorun Görünmüyor", "Koşul: Hiçbir sinyal eşiği aşmadı", "Sakin sesli onay; yakını rahatsız etmez", "#F0FDF4", GREEN, GREEN_DARK),
        ("SARI — Dikkatli Olun", "Koşul: ≥1 sinyal (Kırmızı kuralı altı)", "Yalnız kullanıcıya sesli/görsel uyarı", "#FFFBEB", AMBER, AMBER_DARK),
        ("KIRMIZI — Acil Dolandırıcılık!", "Koşul: ≥2 güçlü VEYA 1 güçlü + gizlilik", "Tam ekran uyarı + tek tuş Yakını Ara/SMS", "#FEF2F2", RED, RED_DARK),
    ]
    for i, (b, k1, k2, bgc, bdr, col) in enumerate(kararlar):
        yy = 112 + i * 78
        parts.append(f'<rect x="658" y="{yy}" width="226" height="66" rx="11" fill="{bgc}" stroke="{bdr}" stroke-width="1.6"/>')
        parts.append(f'<text x="670" y="{yy + 20}" font-family="{FONT}" font-size="11.5" font-weight="800" fill="{col}">{_esc(b)}</text>')
        parts.append(f'<text x="670" y="{yy + 37}" font-family="{FONT}" font-size="10" font-weight="700" fill="{INK}">{_esc(k1)}</text>')
        parts.append(f'<text x="670" y="{yy + 53}" font-family="{FONT}" font-size="9.8" fill="{MUTED}">{_esc(k2)}</text>')

    parts.append(f'<text x="28" y="{h - 14}" font-family="{FONT}" font-size="11" fill="{MUTED}">Android Manifest güvencesi: INTERNET, READ_CALL_LOG, READ_SMS, SEND_SMS ve ACCESSIBILITY_SERVICE izinleri bulunmaz (ManifestSecurityTest).</text>')
    out = OUT_DIR / "00_sistem_mimarisi_ve_karar.svg"
    out.write_text(
        _svg_wrap(
            w,
            h,
            "Uyanık — Cihaz İçi 3 Katmanlı Koruma ve Karar Mimarisi",
            "Android 10+ kısıtlarına ve KVKK ilkelerine tam uyumlu, sıfır bulut maliyetli Türkçe yapay zekâ hattı",
            "\n  ".join(parts),
        ),
        encoding="utf-8",
    )
    return out


def plot_bert_vs_regex(tag: str, kiyas: dict) -> Path:
    """1. BERT vs. Anahtar Kelime (Regex): Yanlis Alarm ve Kirmizi Yanlis Alarm (ASR metninde)."""
    w, h = 860, 395
    gruplar = [
        ("val (n=132, ASR)", kiyas["val"]["asr"]),
        ("test — Görülmemiş Aile (n=167, ASR)", kiyas["test"]["asr"]),
        ("test_model — Gemma (n=82, ASR)", kiyas["test_model"]["asr"]),
    ]
    chart_x, chart_y, chart_w, chart_h = 66, 112, 760, 206
    parts = []

    leg = [
        (28, NAVY, f"Uyanık BERT ({tag}) — Yanlış Alarm"),
        (300, RED, "Anahtar Kelime (Regex) — Yanlış Alarm"),
        (595, AMBER, "Anahtar Kelime — Kırmızı Panik FA"),
    ]
    for lx, col, lbl in leg:
        parts.append(f'<rect x="{lx}" y="72" width="12" height="12" rx="3" fill="{col}"/>')
        parts.append(f'<text x="{lx + 18}" y="82" font-family="{FONT}" font-size="11.5" font-weight="700" fill="{INK}">{_esc(lbl)}</text>')

    for pct in (0, 20, 40, 60, 80, 100):
        gy = chart_y + chart_h - (pct / 100.0) * chart_h
        dash = "" if pct == 0 else ' stroke-dasharray="4,4"'
        parts.append(f'<line x1="{chart_x}" y1="{gy:.1f}" x2="{chart_x + chart_w}" y2="{gy:.1f}" stroke="{BORDER}"{dash}/>')
        parts.append(f'<text x="{chart_x - 10}" y="{gy + 4:.1f}" text-anchor="end" font-family="{FONT}" font-size="11" fill="{MUTED}">%{pct}</text>')

    gw = chart_w / len(gruplar)
    bw = 48
    for gi, (label, d) in enumerate(gruplar):
        cx = chart_x + gi * gw + gw / 2
        vals = [
            (d["bert"]["yanlis_alarm_orani"] * 100, NAVY),
            (d["keywords"]["yanlis_alarm_orani"] * 100, RED),
            (d["keywords"]["yanlis_alarm_kirmizi"] * 100, AMBER),
        ]
        start_x = cx - (len(vals) * bw + (len(vals) - 1) * 12) / 2
        for bi, (v, col) in enumerate(vals):
            bx = start_x + bi * (bw + 12)
            bh = max(3.0, (v / 100.0) * chart_h)
            by = chart_y + chart_h - bh
            parts.append(f'<rect x="{bx:.1f}" y="{by:.1f}" width="{bw}" height="{bh:.1f}" rx="6" fill="{col}"/>')
            parts.append(f'<text x="{bx + bw/2:.1f}" y="{by - 7:.1f}" text-anchor="middle" font-family="{FONT}" font-size="11.5" font-weight="800" fill="{col}">%{_tr(v)}</text>')
        parts.append(f'<text x="{cx:.1f}" y="{chart_y + chart_h + 25}" text-anchor="middle" font-family="{FONT}" font-size="12" font-weight="700" fill="{INK}">{_esc(label)}</text>')

    fa_b = [d["bert"]["yanlis_alarm_orani"] * 100 for _, d in gruplar]
    fa_r = [d["keywords"]["yanlis_alarm_orani"] * 100 for _, d in gruplar]
    aralik = lambda xs: f"%{_tr(min(xs))}–%{_tr(max(xs))}"
    parts.append(f'<text x="28" y="{h - 16}" font-family="{FONT}" font-size="11.5" fill="{MUTED}">Daha düşük = daha iyi. Meşru çağrılarda yanlış alarm aralığı: Anahtar Kelime {aralik(fa_r)} iken Uyanık BERT yalnızca {aralik(fa_b)}.</text>')
    out = OUT_DIR / "01_bert_vs_regex.svg"
    out.write_text(
        _svg_wrap(
            w,
            h,
            "Neden Yapay Zekâ? — BERT vs. Anahtar Kelime Yanlış Alarm Oranı",
            "Gürültülü seda-v0.2 ASR metinleri üzerinde normal (meşru banka/kargo/sigorta) çağrılardaki yanlış alarm yüzdesi",
            "\n  ".join(parts),
        ),
        encoding="utf-8",
    )
    return out


def plot_model_evolution(clf2: dict, clf3_ms: dict, clf4_ms: dict | None = None) -> Path:
    """2. Model Gelisimi: clf2 -> clf3 (-> clf4) ASR test ve test_model uzerinde."""
    w, h = 860, 405
    seriler = [
        ("clf2 (yalnız temiz veri)", NAVY, clf2, False),
        ("clf3 (ASR-aug, 3 tohum)", BLUE, clf3_ms, True),
    ]
    if clf4_ms:
        seriler.append(("clf4 (+hedefli veri, 3 tohum)", GREEN, clf4_ms, True))

    metrikler = [
        ("test ASR\nDolandırıcı Rec", "test", "recall_dolandirici"),
        ("test ASR\nKırmızı Rec", "test", "kirmizi_recall"),
        ("test ASR\nMakro F1", "test", "makro_f1"),
        ("test_model ASR\nDolandırıcı Rec", "test_model", "recall_dolandirici"),
        ("test_model ASR\nKırmızı Rec", "test_model", "kirmizi_recall"),
        ("test_model ASR\nMakro F1", "test_model", "makro_f1"),
    ]
    chart_x, chart_y, chart_w, chart_h = 64, 112, 764, 208
    parts = []

    xs_leg = [28, 250, 490]
    for idx, (ad, col, _, _) in enumerate(seriler):
        lx = xs_leg[idx]
        parts.append(f'<rect x="{lx}" y="72" width="12" height="12" rx="3" fill="{col}"/>')
        parts.append(f'<text x="{lx + 18}" y="82" font-family="{FONT}" font-size="11.5" font-weight="700" fill="{INK}">{_esc(ad)}</text>')

    for pct in (0, 25, 50, 75, 100):
        gy = chart_y + chart_h - (pct / 100.0) * chart_h
        dash = "" if pct == 0 else ' stroke-dasharray="4,4"'
        parts.append(f'<line x1="{chart_x}" y1="{gy:.1f}" x2="{chart_x + chart_w}" y2="{gy:.1f}" stroke="{BORDER}"{dash}/>')
        parts.append(f'<text x="{chart_x - 10}" y="{gy + 4:.1f}" text-anchor="end" font-family="{FONT}" font-size="11" fill="{MUTED}">%{pct}</text>')

    gw = chart_w / len(metrikler)
    bw = 28 if len(seriler) == 3 else 36
    for gi, (lbl, sp, key) in enumerate(metrikler):
        cx = chart_x + gi * gw + gw / 2
        start_x = cx - (len(seriler) * bw + (len(seriler) - 1) * 6) / 2
        for si, (_, col, src, is_ms) in enumerate(seriler):
            if is_ms:
                v = src["ozet"][sp]["asr"][key]["ort"] * 100
                sd = src["ozet"][sp]["asr"][key]["std"] * 100
            else:
                v = src[sp]["asr"]["bert"][key] * 100
                sd = 0.0
            bx = start_x + si * (bw + 6)
            bh = max(3.0, (v / 100.0) * chart_h)
            by = chart_y + chart_h - bh
            parts.append(f'<rect x="{bx:.1f}" y="{by:.1f}" width="{bw}" height="{bh:.1f}" rx="5" fill="{col}"/>')
            if sd > 0.2:
                y1 = max(chart_y, by - (sd / 100.0) * chart_h)
                y2 = min(chart_y + chart_h, by + (sd / 100.0) * chart_h)
                parts.append(f'<line x1="{bx + bw/2:.1f}" y1="{y1:.1f}" x2="{bx + bw/2:.1f}" y2="{y2:.1f}" stroke="{INK}" stroke-width="1.5"/>')
            lbl_y = min(by - 7, chart_y + chart_h - bh - 7)
            parts.append(f'<text x="{bx + bw/2:.1f}" y="{lbl_y:.1f}" text-anchor="middle" font-family="{FONT}" font-size="10.5" font-weight="800" fill="{col}">%{v:.0f}</text>')
        for li, line in enumerate(lbl.split("\n")):
            parts.append(f'<text x="{cx:.1f}" y="{chart_y + chart_h + 20 + li * 15}" text-anchor="middle" font-family="{FONT}" font-size="11" font-weight="700" fill="{INK}">{_esc(line)}</text>')

    parts.append(f'<text x="28" y="{h - 14}" font-family="{FONT}" font-size="11.5" fill="{MUTED}">Tüm modeller aynı sabit test (sahte_yatirim + sigorta) ve test_model (gemma) ASR bölmelerinde değerlendirildi. Hata çubukları = ±1 std (3 tohum).</text>')
    out = OUT_DIR / "02_model_gelisimi.svg"
    out.write_text(
        _svg_wrap(
            w,
            h,
            "Sınıflandırıcı Gelişimi (Gürültülü ASR Metinlerinde)",
            "Temiz eğitimden (clf2) ASR-destekli ve hedefli 3-tohumlu eğitime (clf4) geçişin genelleme kazanımları (%)",
            "\n  ".join(parts),
        ),
        encoding="utf-8",
    )
    return out


def plot_signals_and_slices(tag: str, kiyas: dict, dilim: dict) -> Path:
    """3. Sol: 6 sinyal F1 (val & test_model ASR), Sag: Acik Cevap vs Yarim Agiz DolRec."""
    w, h = 880, 415
    parts = []
    parts.append(f'<rect x="24" y="76" width="452" height="308" rx="12" fill="{CARD}" stroke="{BORDER}"/>')
    parts.append(f'<text x="40" y="102" font-family="{FONT}" font-size="13.5" font-weight="800" fill="{INK}">6 Sinyal Bazında F1 Skoru ({tag}, ASR)</text>')
    parts.append(f'<rect x="40" y="111" width="10" height="10" rx="2" fill="{NAVY}"/>')
    parts.append(f'<text x="55" y="120" font-family="{FONT}" font-size="11" font-weight="600" fill="{MUTED}">val (ASR)</text>')
    parts.append(f'<rect x="132" y="111" width="10" height="10" rx="2" fill="{GREEN}"/>')
    parts.append(f'<text x="147" y="120" font-family="{FONT}" font-size="11" font-weight="600" fill="{MUTED}">test_model / Gemma (ASR)</text>')

    adlar = {
        "resmi_kimlik_iddiasi": "Resmi Kimlik",
        "para_altin_talebi": "Para / Altın",
        "gizlilik_telkini": "Gizlilik Telkini",
        "tehdit_aciliyet": "Tehdit / Aciliyet",
        "sifre_bilgi_talebi": "Şifre / Bilgi",
        "kurye_teslim": "Kurye Teslim",
    }
    val_sig = kiyas["val"]["asr"]["bert"]["sinyal"]
    tm_sig = kiyas["test_model"]["asr"]["bert"]["sinyal"]
    y0 = 142
    for i, (k, etiket) in enumerate(adlar.items()):
        yy = y0 + i * 39
        vf = val_sig[k]["f1"] * 100
        tf = tm_sig[k]["f1"] * 100
        parts.append(f'<text x="40" y="{yy + 13}" font-family="{FONT}" font-size="11.5" font-weight="700" fill="{INK}">{_esc(etiket)}</text>')
        bx, maxw = 156, 250
        parts.append(f'<rect x="{bx}" y="{yy - 1}" width="{maxw}" height="10" rx="5" fill="{BORDER}"/>')
        parts.append(f'<rect x="{bx}" y="{yy - 1}" width="{maxw * vf / 100:.1f}" height="10" rx="5" fill="{NAVY}"/>')
        parts.append(f'<text x="{bx + maxw + 8}" y="{yy + 8}" font-family="{FONT}" font-size="10.5" font-weight="800" fill="{NAVY}">%{_tr(vf, 0)}</text>')

        parts.append(f'<rect x="{bx}" y="{yy + 12}" width="{maxw}" height="10" rx="5" fill="{BORDER}"/>')
        parts.append(f'<rect x="{bx}" y="{yy + 12}" width="{maxw * tf / 100:.1f}" height="10" rx="5" fill="{GREEN}"/>')
        parts.append(f'<text x="{bx + maxw + 8}" y="{yy + 21}" font-family="{FONT}" font-size="10.5" font-weight="800" fill="{GREEN}">%{_tr(tf, 0)}</text>')

    parts.append(f'<rect x="492" y="76" width="364" height="308" rx="12" fill="{CARD}" stroke="{BORDER}"/>')
    parts.append(f'<text x="508" y="102" font-family="{FONT}" font-size="13.5" font-weight="800" fill="{INK}">Açık Cevap vs. Yarım Ağız (ASR)</text>')
    parts.append(f'<text x="508" y="120" font-family="{FONT}" font-size="11" fill="{MUTED}">Dolandırıcı yakalama oranı (Recall)</text>')

    slices = [
        ("val (n=132)", dilim["yarim_agiz"]["val"]["asr"]),
        ("test (görülmemiş aile)", dilim["yarim_agiz"]["test"]["asr"]),
        ("test_model (gemma)", dilim["yarim_agiz"]["test_model"]["asr"]),
    ]
    ya_vals = []
    sy = 148
    for i, (slbl, sd) in enumerate(slices):
        yy = sy + i * 76
        ac = sd["acik_cevap"]["bert"]["recall_dolandirici"] * 100
        ya = sd["yarim_agiz"]["bert"]["recall_dolandirici"] * 100
        ya_vals.append(ya)
        parts.append(f'<text x="508" y="{yy}" font-family="{FONT}" font-size="12" font-weight="800" fill="{INK}">{_esc(slbl)}</text>')
        bx, maxw = 602, 188
        parts.append(f'<text x="508" y="{yy + 20}" font-family="{FONT}" font-size="11" fill="{MUTED}">Açık cevap</text>')
        parts.append(f'<rect x="{bx}" y="{yy + 10}" width="{maxw}" height="12" rx="6" fill="{BORDER}"/>')
        parts.append(f'<rect x="{bx}" y="{yy + 10}" width="{maxw * ac / 100:.1f}" height="12" rx="6" fill="{BLUE}"/>')
        parts.append(f'<text x="{bx + maxw + 8}" y="{yy + 20}" font-family="{FONT}" font-size="11" font-weight="800" fill="{BLUE}">%{_tr(ac)}</text>')

        parts.append(f'<text x="508" y="{yy + 40}" font-family="{FONT}" font-size="11" fill="{MUTED}">Yarım ağız</text>')
        parts.append(f'<rect x="{bx}" y="{yy + 30}" width="{maxw}" height="12" rx="6" fill="{BORDER}"/>')
        parts.append(f'<rect x="{bx}" y="{yy + 30}" width="{maxw * ya / 100:.1f}" height="12" rx="6" fill="{AMBER}"/>')
        parts.append(f'<text x="{bx + maxw + 8}" y="{yy + 40}" font-family="{FONT}" font-size="11" font-weight="800" fill="{AMBER}">%{_tr(ya)}</text>')

    alt = f"Yaşlı bilgi saklamaya çalışsa dahi (yarım ağız) cihaz içi BERT dolandırıcılıkların %{_tr(min(ya_vals))}–%{_tr(max(ya_vals))}'ini yakalar"
    out = OUT_DIR / "03_sinyal_ve_yarim_agiz.svg"
    out.write_text(
        _svg_wrap(w, h, "6 Sinyal Bazında Başarım ve Kaçamak (Yarım Ağız) Cevap Analizi", alt, "\n  ".join(parts)),
        encoding="utf-8",
    )
    return out


def plot_audio_wer(ses: dict) -> Path:
    """4. Ses Pipeline WER Analizi: Uzunluk dilimi + TTS kaynagi."""
    w, h = 860, 365
    parts = []
    parts.append(f'<rect x="24" y="76" width="486" height="260" rx="12" fill="{CARD}" stroke="{BORDER}"/>')
    parts.append(f'<text x="40" y="102" font-family="{FONT}" font-size="13.5" font-weight="800" fill="{INK}">Kayıt Süresine Göre ASR Hata Oranı (WER)</text>')
    dilimler = list(ses["wer_uzunluk_dilimi"].items())
    cx0, cy0, cw, ch = 74, 128, 414, 148
    max_wer = 16.0
    for pct in (0, 5, 10, 15):
        gy = cy0 + ch - (pct / max_wer) * ch
        dash = "" if pct == 0 else ' stroke-dasharray="4,4"'
        parts.append(f'<line x1="{cx0}" y1="{gy:.1f}" x2="{cx0 + cw}" y2="{gy:.1f}" stroke="{BORDER}"{dash}/>')
        parts.append(f'<text x="{cx0 - 8}" y="{gy + 4:.1f}" text-anchor="end" font-family="{FONT}" font-size="10.5" fill="{MUTED}">%{pct}</text>')
    bw = 56
    step = cw / len(dilimler)
    cols = [AMBER, BLUE, NAVY, GREEN]
    for i, (k, v) in enumerate(dilimler):
        wer = v["ort"] * 100
        bx = cx0 + i * step + (step - bw) / 2
        bh = (wer / max_wer) * ch
        by = cy0 + ch - bh
        parts.append(f'<rect x="{bx:.1f}" y="{by:.1f}" width="{bw}" height="{bh:.1f}" rx="6" fill="{cols[i % len(cols)]}"/>')
        parts.append(f'<text x="{bx + bw/2:.1f}" y="{by - 6:.1f}" text-anchor="middle" font-family="{FONT}" font-size="11.5" font-weight="800" fill="{cols[i % len(cols)]}">%{_tr(wer, 2)}</text>')
        parts.append(f'<text x="{bx + bw/2:.1f}" y="{cy0 + ch + 18}" text-anchor="middle" font-family="{FONT}" font-size="11" font-weight="700" fill="{INK}">{_esc(k)}</text>')
        parts.append(f'<text x="{bx + bw/2:.1f}" y="{cy0 + ch + 33}" text-anchor="middle" font-family="{FONT}" font-size="10" fill="{MUTED}">n={v["n"]}</text>')

    parts.append(f'<rect x="526" y="76" width="310" height="260" rx="12" fill="{CARD}" stroke="{BORDER}"/>')
    parts.append(f'<text x="542" y="102" font-family="{FONT}" font-size="13.5" font-weight="800" fill="{INK}">{ses["n_toplam"]} Kayıt • {_tr(ses["sure"]["toplam_saat"], 2)} Saat Ses</text>')
    ozet_satirlar = [
        ("Toplam Kayıt / Hata", f"{ses['n_toplam']} / {ses['eksik_ses']} (%0 hata)"),
        ("Genel Ortalama WER", f"%{_tr(ses['wer_genel']['ort']*100, 2)} (medyan %{_tr(ses['wer_genel']['medyan']*100, 2)})"),
        ("Medyan / Maks Süre", f"{_tr(ses['sure']['medyan_sn'])} sn / {_tr(ses['sure']['maks_sn'])} sn"),
        ("30 sn Üstü Kayıt", f"{ses['sure']['uzun_30sn_ustu_adet']} kayıt (WER %{_tr(ses['wer_uzunluk_dilimi']['30sn+']['ort']*100, 2)})"),
        ("edge-tts WER", f"%{_tr(ses['wer_tts_kaynak']['edge-tts']['ort']*100, 2)} (n={ses['wer_tts_kaynak']['edge-tts']['n']})"),
        ("evren-voxcpm2 WER", f"%{_tr(ses['wer_tts_kaynak']['evren-voxcpm2']['ort']*100, 2)} (n={ses['wer_tts_kaynak']['evren-voxcpm2']['n']})"),
        ("Sessiz / Kırpılan", f"{ses['ses_seviyesi']['raw_sessiz_lt005']} / {ses['ses_seviyesi']['raw_kirpilan_ge099']}"),
    ]
    for i, (k, v) in enumerate(ozet_satirlar):
        yy = 132 + i * 28
        parts.append(f'<text x="542" y="{yy}" font-family="{FONT}" font-size="11" fill="{MUTED}">{_esc(k)}</text>')
        parts.append(f'<text x="820" y="{yy}" text-anchor="end" font-family="{FONT}" font-size="11.5" font-weight="800" fill="{INK}">{_esc(v)}</text>')

    w0 = _tr(ses["wer_uzunluk_dilimi"]["0-10sn"]["ort"] * 100, 2)
    w3 = _tr(ses["wer_uzunluk_dilimi"]["30sn+"]["ort"] * 100, 2)
    out = OUT_DIR / "04_ses_wer_analizi.svg"
    out.write_text(
        _svg_wrap(
            w,
            h,
            "Sentetik Telefon Kanalı + seda-v0.2 ASR Performansı",
            f"Uzun kayıtlarda akışlı seda-v0.2 bozulmak yerine bağlamla WER'i %{w0}'den %{w3}'ya düşürür",
            "\n  ".join(parts),
        ),
        encoding="utf-8",
    )
    return out


def plot_onnx_tradeoff(fp32: dict, int8: dict, tag: str) -> Path:
    """5. ONNX fp32 vs dinamik int8 karar grafigi."""
    w, h = 860, 345
    parts = []
    olcum = json.loads((SONUC_DIR / f"{tag}_onnx_olcum.json").read_text(encoding="utf-8"))
    bf, bi = olcum["bicimler"]["fp32"], olcum["bicimler"]["int8"]
    kartlar = [
        ("ONNX fp32 (model.onnx) — SEÇİLDİ", GREEN, "#F0FDF4", [
            ("Model Boyutu", f"{_tr(bf['boyut_mb'])} MB"),
            ("CPU Süresi (batch=3)", f"{_tr(bf['ms_batch'])} ms (~{_tr(bf['ms_ornek'])} ms/örnek)"),
            ("Maks Logit Farkı", f"{_tr(bf['maks_logit_farki_torch'], 4)}"),
            ("test Temiz / ASR Makro F1", f"{_tr(fp32['test']['temiz']['bert']['makro_f1'], 3)} / {_tr(fp32['test']['asr']['bert']['makro_f1'], 3)}"),
            ("test Temiz / ASR Kırmızı Rec", f"%{_tr(fp32['test']['temiz']['bert']['kirmizi_recall']*100)} / %{_tr(fp32['test']['asr']['bert']['kirmizi_recall']*100)}"),
            ("test_model ASR DolRec / FA", f"%{_tr(fp32['test_model']['asr']['bert']['recall_dolandirici']*100)} / %{_tr(fp32['test_model']['asr']['bert']['yanlis_alarm_orani']*100)}"),
        ]),
        ("ONNX Dinamik int8 (model.int8.onnx) — ELENDİ", RED, "#FEF2F2", [
            ("Model Boyutu", f"{_tr(bi['boyut_mb'])} MB (-{_tr(bf['boyut_mb'] - bi['boyut_mb'])} MB)"),
            ("CPU Süresi (batch=3)", f"{_tr(bi['ms_batch'])} ms (~{_tr(bi['ms_ornek'])} ms/örnek)"),
            ("Maks Logit Farkı", f"{_tr(bi['maks_logit_farki_torch'], 4)} (nicemleme kaybı)"),
            ("test Temiz / ASR Makro F1", f"{_tr(int8['test']['temiz']['bert']['makro_f1'], 3)} / {_tr(int8['test']['asr']['bert']['makro_f1'], 3)}"),
            ("test Temiz / ASR Kırmızı Rec", f"%{_tr(int8['test']['temiz']['bert']['kirmizi_recall']*100)} / %{_tr(int8['test']['asr']['bert']['kirmizi_recall']*100)}"),
            ("test_model ASR DolRec / FA", f"%{_tr(int8['test_model']['asr']['bert']['recall_dolandirici']*100)} / %{_tr(int8['test_model']['asr']['bert']['yanlis_alarm_orani']*100)}"),
        ]),
    ]
    for ci, (baslik, col, bgc, satirlar) in enumerate(kartlar):
        x0 = 24 + ci * 414
        parts.append(f'<rect x="{x0}" y="80" width="398" height="224" rx="14" fill="{bgc}" stroke="{col}" stroke-width="1.8"/>')
        parts.append(f'<text x="{x0 + 18}" y="108" font-family="{FONT}" font-size="13.5" font-weight="800" fill="{col}">{_esc(baslik)}</text>')
        for i, (k, v) in enumerate(satirlar):
            yy = 138 + i * 26
            parts.append(f'<text x="{x0 + 18}" y="{yy}" font-family="{FONT}" font-size="11.5" fill="{MUTED}">{_esc(k)}</text>')
            parts.append(f'<text x="{x0 + 380}" y="{yy}" text-anchor="end" font-family="{FONT}" font-size="12" font-weight="800" fill="{INK}">{_esc(v)}</text>')

    parts.append(f'<text x="28" y="{h - 14}" font-family="{FONT}" font-size="11.5" fill="{MUTED}">Embedding tablosu ({_tr(olcum["embedding_mb"])} MB) dinamik MatMul nicemlemesinden etkilenmediği için int8 az yer kazandırıp kaliteyi bozar → üretimde fp32 seçildi.</text>')
    out = OUT_DIR / "05_onnx_fp32_vs_int8.svg"
    out.write_text(
        _svg_wrap(w, h, f"Cihaz İçi ONNX Optimizasyon Kararı ({tag})", "Gerçek test kümelerinde fp32 ile dinamik int8 nicemleme kıyası", "\n  ".join(parts)),
        encoding="utf-8",
    )
    return out


def plot_confusion_matrix(tag: str, kiyas: dict, yeni: dict) -> Path:
    """6. Karar Dagilim ve Karisiklik Matrisi (Confusion Matrix): BERT vs Regex (test ASR + test_model + test_yeni)."""
    w, h = 920, 490
    parts = []

    def _draw_matrix(x0: int, baslik: str, rozet: str, rozet_col: str, d: dict) -> None:
        nd = d["n_dolandirici"]
        nn = d["n_normal"]
        kd = d["karar_dagilimi_dolandirici"]
        kn = d["karar_dagilimi_normal"]
        dk, ds, dy = kd.get("kirmizi", 0), kd.get("sari", 0), kd.get("yesil", 0)
        nk, ns, ny = kn.get("kirmizi", 0), kn.get("sari", 0), kn.get("yesil", 0)

        parts.append(f'<rect x="{x0}" y="76" width="426" height="252" rx="14" fill="{CARD}" stroke="{BORDER}" stroke-width="1.4"/>')
        parts.append(f'<text x="{x0 + 16}" y="101" font-family="{FONT}" font-size="13.5" font-weight="800" fill="{INK}">{_esc(baslik)}</text>')
        parts.append(f'<rect x="{x0 + 316}" y="85" width="96" height="22" rx="11" fill="{rozet_col}"/>')
        parts.append(f'<text x="{x0 + 364}" y="100" text-anchor="middle" font-family="{FONT}" font-size="10.5" font-weight="800" fill="#FFFFFF">{_esc(rozet)}</text>')

        # Sutun basliklari
        cols_hdr = [("KIRMIZI", RED_DARK), ("SARI", AMBER_DARK), ("YEŞİL", GREEN_DARK)]
        for ci, (clbl, ccol) in enumerate(cols_hdr):
            cx = x0 + 148 + ci * 88 + 40
            parts.append(f'<text x="{cx}" y="128" text-anchor="middle" font-family="{FONT}" font-size="11" font-weight="800" fill="{ccol}">{_esc(clbl)}</text>')

        # Satir 1: Gercek Dolandirici
        parts.append(f'<text x="{x0 + 16}" y="164" font-family="{FONT}" font-size="11.5" font-weight="800" fill="{INK}">Gerçek Dolandırıcı</text>')
        parts.append(f'<text x="{x0 + 16}" y="180" font-family="{FONT}" font-size="10.5" fill="{MUTED}">n = {nd} çağrı</text>')
        row1 = [
            (dk, nd, "#DCFCE7", GREEN, GREEN_DARK, "Doğru Acil"),
            (ds, nd, "#ECFDF5", "#34D399", "#047857", "Doğru Uyarı"),
            (dy, nd, "#FEF2F2", "#FCA5A5", RED_DARK, "Kaçan (FN)"),
        ]
        for ci, (cnt, tot, bgc, bdr, tcol, sub) in enumerate(row1):
            bx = x0 + 148 + ci * 88
            parts.append(f'<rect x="{bx}" y="138" width="80" height="62" rx="10" fill="{bgc}" stroke="{bdr}" stroke-width="1.4"/>')
            parts.append(f'<text x="{bx + 40}" y="162" text-anchor="middle" font-family="{FONT}" font-size="17" font-weight="900" fill="{tcol}">{cnt}</text>')
            parts.append(f'<text x="{bx + 40}" y="178" text-anchor="middle" font-family="{FONT}" font-size="10.5" font-weight="700" fill="{tcol}">%{_tr(cnt * 100 / tot)}</text>')
            parts.append(f'<text x="{bx + 40}" y="192" text-anchor="middle" font-family="{FONT}" font-size="9" fill="{MUTED}">{_esc(sub)}</text>')

        # Satir 2: Gercek Normal
        parts.append(f'<text x="{x0 + 16}" y="236" font-family="{FONT}" font-size="11.5" font-weight="800" fill="{INK}">Gerçek Normal</text>')
        parts.append(f'<text x="{x0 + 16}" y="252" font-family="{FONT}" font-size="10.5" fill="{MUTED}">n = {nn} meşru çağrı</text>')
        kirm_bg = "#FEE2E2" if nk > 5 else ("#FEF2F2" if nk > 0 else "#F8FAFC")
        kirm_bd = RED if nk > 5 else ("#FCA5A5" if nk > 0 else BORDER)
        sari_bg = "#FEF3C7" if ns > 5 else ("#FFFBEB" if ns > 0 else "#F8FAFC")
        sari_bd = AMBER if ns > 5 else ("#FCD34D" if ns > 0 else BORDER)
        row2 = [
            (nk, nn, kirm_bg, kirm_bd, RED_DARK if nk > 0 else SLATE, "Panik FA"),
            (ns, nn, sari_bg, sari_bd, AMBER_DARK if ns > 0 else SLATE, "Sarı FA"),
            (ny, nn, "#DCFCE7", GREEN, GREEN_DARK, "Doğru Onay"),
        ]
        for ci, (cnt, tot, bgc, bdr, tcol, sub) in enumerate(row2):
            bx = x0 + 148 + ci * 88
            parts.append(f'<rect x="{bx}" y="210" width="80" height="62" rx="10" fill="{bgc}" stroke="{bdr}" stroke-width="1.4"/>')
            parts.append(f'<text x="{bx + 40}" y="234" text-anchor="middle" font-family="{FONT}" font-size="17" font-weight="900" fill="{tcol}">{cnt}</text>')
            parts.append(f'<text x="{bx + 40}" y="250" text-anchor="middle" font-family="{FONT}" font-size="10.5" font-weight="700" fill="{tcol}">%{_tr(cnt * 100 / tot)}</text>')
            parts.append(f'<text x="{bx + 40}" y="264" text-anchor="middle" font-family="{FONT}" font-size="9" fill="{MUTED}">{_esc(sub)}</text>')

        tp = dk + ds
        fp = nk + ns
        parts.append(
            f'<text x="{x0 + 16}" y="302" font-family="{FONT}" font-size="11" font-weight="700" fill="{INK}">'
            f'Yakalama (TP): {tp}/{nd} (%{_tr(d["recall_dolandirici"]*100)})  •  '
            f'Yanlış Alarm (FP): {fp}/{nn} (%{_tr(d["yanlis_alarm_orani"]*100)})</text>'
        )
        parts.append(
            f'<text x="{x0 + 16}" y="318" font-family="{FONT}" font-size="10.5" fill="{MUTED}">'
            f'Kademe Doğruluğu: %{_tr(d["karar_dogrulugu_kademe"]*100)}  •  Sinyal Makro F1: {_tr(d["makro_f1"], 3)}</text>'
        )

    tb = kiyas["test"]["asr"]["bert"]
    tk = kiyas["test"]["asr"]["keywords"]
    _draw_matrix(24, f"Uyanık BERT ({tag}) — test ASR", f"FA %{_tr(tb['yanlis_alarm_orani']*100)}", GREEN_DARK, tb)
    _draw_matrix(470, "Anahtar Kelime (regex) — test ASR", f"FA %{_tr(tk['yanlis_alarm_orani']*100)}!", RED, tk)

    # Alt serit: test_model (gemma ASR) ve test_yeni (telekom/e-Devlet/icra) karar ozeti
    tmb = kiyas["test_model"]["asr"]["bert"]
    tmk = kiyas["test_model"]["asr"]["keywords"]
    yb = yeni.get(tag, yeni["clf4"])
    yk = yeni["keywords"]

    parts.append(f'<rect x="24" y="344" width="872" height="120" rx="12" fill="#EFF6FF" stroke="#BFDBFE" stroke-width="1.3"/>')
    parts.append(f'<text x="40" y="366" font-family="{FONT}" font-size="12.5" font-weight="800" fill="{NAVY}">Diğer Holdout Bölmelerinde Karar Dağılımı (Sıfır Sızıntı)</text>')

    def _ozet(d: dict) -> str:
        kd, kn = d["karar_dagilimi_dolandirici"], d["karar_dagilimi_normal"]
        yak = kd.get("kirmizi", 0) + kd.get("sari", 0)
        fa = kn.get("kirmizi", 0) + kn.get("sari", 0)
        return (f"dolandırıcı {kd.get('kirmizi', 0)}K+{kd.get('sari', 0)}S = {yak}/{d['n_dolandirici']} yakalandı (%{_tr(d['recall_dolandirici']*100)}) • "
                f"normal {kn.get('yesil', 0)}/{d['n_normal']} Yeşil, yanlış alarm {fa}/{d['n_normal']} (%{_tr(d['yanlis_alarm_orani']*100)})")

    satirlar = [
        (f"test_model (Gemma LLM, n={tmb['n']}, ASR) — Uyanık BERT:", _ozet(tmb), 388),
        ("Anahtar Kelime (regex):", _ozet(tmk), 405),
        (f"test_yeni (telekom / e-Devlet / icra, n={yb['n']}) — Uyanık BERT:", _ozet(yb), 430),
        ("Anahtar Kelime (regex):", _ozet(yk), 447),
    ]
    for etiket, metin, yy in satirlar:
        parts.append(f'<text x="40" y="{yy}" font-family="{FONT}" font-size="10.5" fill="{INK}"><tspan font-weight="800">{_esc(etiket)}</tspan><tspan dx="6">{_esc(metin)}</tspan></text>')
    h = 490

    parts.append(f'<text x="28" y="{h - 14}" font-family="{FONT}" font-size="11" fill="{MUTED}">Not: Dolandırıcı çağrıda KIRMIZI ve SARI kararların ikisi de kullanıcıyı uyaran doğru yakalamadır (TP); normal çağrıda SARI ve KIRMIZI yanlış alarmdır (FP).</text>')
    out = OUT_DIR / "06_karar_ve_karisiklik_matrisi.svg"
    out.write_text(
        _svg_wrap(
            w,
            h,
            "Karar Dağılımı ve Karışıklık Matrisi (Uyanık BERT vs. Anahtar Kelime)",
            f"Görülmemiş senaryo ailesi (test, n={tb['n']}, ASR): Regex normal aramaların %{_tr(tk['yanlis_alarm_orani']*100)}'sinde yanlış alarm verirken BERT %{_tr(tb['karar_dagilimi_normal'].get('yesil', 0) * 100 / tb['n_normal'])}'sini Yeşil tutar",
            "\n  ".join(parts),
        ),
        encoding="utf-8",
    )
    return out


def plot_signal_heatmap(tag: str, kiyas: dict, yeni: dict) -> Path:
    """7. 6 Dolandiricilik Sinyali x (Esik, Precision, Recall, F1) Isi Haritasi Matrisi."""
    w, h = 920, 430
    parts = []
    esikler = kiyas["esikler"]
    sinyaller = [
        ("resmi_kimlik_iddiasi", "Resmi Kimlik İddiası", "Güçlü", NAVY),
        ("para_altin_talebi", "Para / Altın Talebi", "Güçlü", NAVY),
        ("tehdit_aciliyet", "Tehdit ve Aciliyet", "Güçlü", NAVY),
        ("sifre_bilgi_talebi", "Şifre / Kod Talebi", "Güçlü", NAVY),
        ("gizlilik_telkini", "Gizlilik Telkini", "Destekleyici*", AMBER_DARK),
        ("kurye_teslim", "Eve Kurye / Elden Teslim", "Destekleyici", SLATE),
    ]

    def _heat_style(v: float) -> tuple[str, str, str]:
        if v >= 0.85:
            return "#DCFCE7", "#86EFAC", "#14532D"
        if v >= 0.72:
            return "#ECFDF5", "#A7F3D0", "#065F46"
        if v >= 0.60:
            return "#EFF6FF", "#BFDBFE", "#1E3A8A"
        return "#FFFBEB", "#FDE68A", "#92400E"

    # Tablo baslik satiri
    parts.append(f'<rect x="24" y="74" width="872" height="42" rx="10" fill="{NAVY}"/>')
    headers = [
        (38, "start", "Sinyal Etiketi & Rolü"),
        (238, "middle", "Eşik"),
        (350, "middle", "val ASR (P / R / F1)"),
        (516, "middle", "test ASR (P / R / F1)"),
        (682, "middle", "test_model ASR (P / R / F1)"),
        (828, "middle", "test_yeni F1"),
    ]
    for hx, anc, htxt in headers:
        parts.append(f'<text x="{hx}" y="100" text-anchor="{anc}" font-family="{FONT}" font-size="11.5" font-weight="800" fill="#FFFFFF">{_esc(htxt)}</text>')

    yb_sig = yeni.get(tag, yeni["clf4"])["sinyal"]
    for ri, (key, ad, rol, rcol) in enumerate(sinyaller):
        yy = 122 + ri * 44
        row_bg = "#FFFFFF" if ri % 2 == 0 else CARD
        parts.append(f'<rect x="24" y="{yy}" width="872" height="40" rx="8" fill="{row_bg}" stroke="{BORDER}" stroke-width="1"/>')
        parts.append(f'<text x="38" y="{yy + 18}" font-family="{FONT}" font-size="11.5" font-weight="800" fill="{INK}">{_esc(ad)}</text>')
        parts.append(f'<text x="38" y="{yy + 32}" font-family="{FONT}" font-size="9.8" font-weight="700" fill="{rcol}">{_esc(rol)}</text>')

        # Esik hucresi
        es = esikler[key]
        parts.append(f'<rect x="208" y="{yy + 6}" width="60" height="28" rx="7" fill="#F1F5F9" stroke="#CBD5E1"/>')
        parts.append(f'<text x="238" y="{yy + 24}" text-anchor="middle" font-family="{FONT}" font-size="11.5" font-weight="800" fill="{INK}">{_tr(es, 2)}</text>')

        # val, test, test_model (ASR)
        for ci, (sp, cx) in enumerate([("val", 350), ("test", 516), ("test_model", 682)]):
            sg = kiyas[sp]["asr"]["bert"]["sinyal"][key]
            bx = cx - 75
            if sg["destek"] == 0:
                parts.append(f'<rect x="{bx}" y="{yy + 6}" width="150" height="28" rx="7" fill="#F8FAFC" stroke="{BORDER}"/>')
                parts.append(f'<text x="{cx}" y="{yy + 24}" text-anchor="middle" font-family="{FONT}" font-size="10" fill="{SLATE}">Bu ailede yok (n=0)</text>')
            else:
                bgc, bdr, tcol = _heat_style(sg["f1"])
                parts.append(f'<rect x="{bx}" y="{yy + 6}" width="150" height="28" rx="7" fill="{bgc}" stroke="{bdr}"/>')
                txt = f"{_tr(sg['precision'], 2)} / {_tr(sg['recall'], 2)} / {_tr(sg['f1'], 2)}"
                parts.append(f'<text x="{cx}" y="{yy + 24}" text-anchor="middle" font-family="{FONT}" font-size="11" font-weight="800" fill="{tcol}">{_esc(txt)}</text>')

        # test_yeni F1
        ysg = yb_sig[key]
        bgc, bdr, tcol = _heat_style(ysg["f1"])
        parts.append(f'<rect x="772" y="{yy + 6}" width="112" height="28" rx="7" fill="{bgc}" stroke="{bdr}"/>')
        parts.append(f'<text x="828" y="{yy + 24}" text-anchor="middle" font-family="{FONT}" font-size="11.5" font-weight="800" fill="{tcol}">{_tr(ysg["f1"], 2)} (n={ysg["destek"]})</text>')

    parts.append(
        f'<text x="28" y="{h - 16}" font-family="{FONT}" font-size="11" fill="{MUTED}">'
        f'*Kırmızı karar kuralı: ≥2 Güçlü sinyal VEYA (1 Güçlü sinyal + Gizlilik Telkini). Hücre renkleri F1 skoruna göre ölçeklenmiştir (≥0,85 koyu yeşil, ≥0,72 açık yeşil, ≥0,60 mavi).</text>'
    )
    out = OUT_DIR / "07_sinyal_isi_haritasi.svg"
    out.write_text(
        _svg_wrap(
            w,
            h,
            f"6 Dolandırıcılık Sinyali × Metrik Isı Haritası ({tag} ONNX fp32)",
            "Doğrulama kümesinde kalibre edilen eşikler ve tüm değerlendirme bölmelerinde Precision / Recall / F1 matrisi",
            "\n  ".join(parts),
        ),
        encoding="utf-8",
    )
    return out


def plot_device_and_generalization(cihaz: dict, apk: dict, kiyas: dict, yeni: dict, gercek: dict) -> Path:
    """8. Sol: Fiziksel Samsung Tab A8 (SM-X207) RAM yasam dongusu & APK boyutlari; Sag: 4 kumede genelleme."""
    w, h = 920, 420
    parts = []
    ol = cihaz["olcumler"]

    # Sol panel: Cihaz Bellek Yasam Dongusu
    parts.append(f'<rect x="24" y="76" width="432" height="306" rx="12" fill="{CARD}" stroke="{BORDER}"/>')
    parts.append(f'<text x="40" y="101" font-family="{FONT}" font-size="13.5" font-weight="800" fill="{INK}">Fiziksel ARM64 Cihaz Bellek Profili (SM-X207)</text>')
    parts.append(f'<text x="40" y="118" font-family="{FONT}" font-size="11" fill="{MUTED}">Samsung Galaxy Tab A8 • Android 14 • ModelSlot (LRU=1)</text>')

    stages = [
        ("Boşta (Koruma Ekranı)", ol["bosta_pss_mb"], "PSS", BLUE),
        (f"seda-v0.2 ASR Aktif ({_tr(ol['asr_yukleme_sn'])} sn)", ol["asr_aktif_pss_mb"], "PSS", NAVY),
        ("Uçtan Uca Tepe Bellek (Peak)", ol["tepe_rss_mb"], "RSS", AMBER),
        (f"clf4 Aktif ({_tr(ol['clf4_yeniden_yukleme_ve_cikarim_sn'], 2)} sn)", ol["clf4_aktif_pss_mb"], "PSS", GREEN),
        ("ModelIdle Boşaltma Sonrası", ol["bellek_serbest_birakma_sonrasi_pss_mb"], "PSS", SLATE),
    ]
    max_mb = 420.0
    for i, (lbl, mb, tip, col) in enumerate(stages):
        yy = 136 + i * 33
        parts.append(f'<text x="40" y="{yy + 12}" font-family="{FONT}" font-size="10.8" font-weight="700" fill="{INK}">{_esc(lbl)}</text>')
        bx, maxw = 216, 156
        parts.append(f'<rect x="{bx}" y="{yy + 1}" width="{maxw}" height="13" rx="6.5" fill="{BORDER}"/>')
        parts.append(f'<rect x="{bx}" y="{yy + 1}" width="{maxw * mb / max_mb:.1f}" height="13" rx="6.5" fill="{col}"/>')
        parts.append(f'<text x="{bx + maxw + 7}" y="{yy + 12}" font-family="{FONT}" font-size="10.5" font-weight="800" fill="{col}">{_tr(mb)} MB {tip}</text>')

    # Alt kutu: Paket boyutlari & birim testler
    parts.append(f'<rect x="38" y="308" width="404" height="60" rx="10" fill="#FFFFFF" stroke="{BORDER}"/>')
    parts.append(
        f'<text x="50" y="328" font-family="{FONT}" font-size="10.5" font-weight="800" fill="{NAVY}">'
        f'Android V4.1 Derleme &amp; Test:  {cihaz["derleme_ciktilari"]["birim_test_gecen"]}/{cihaz["derleme_ciktilari"]["birim_test_toplam"]} JUnit Birim Testi Geçti • 0 Çökme</text>'
    )
    parts.append(
        f'<text x="50" y="349" font-family="{FONT}" font-size="10.8" fill="{MUTED}">'
        f'Play AAB: {_tr(apk["aab_r8_mb"])} MB  •  R8 Release APK: {_tr(apk["release_r8_mb"])} MB  •  CI Debug APK: {_tr(apk["boyut_mb"])} MB</text>'
    )

    # Sag panel: 4 Degerlendirme Kumesinde Genelleme
    parts.append(f'<rect x="472" y="76" width="424" height="306" rx="12" fill="{CARD}" stroke="{BORDER}"/>')
    parts.append(f'<text x="488" y="101" font-family="{FONT}" font-size="13.5" font-weight="800" fill="{INK}">4 Bağımsız Kümede Yakalama ve Yanlış Alarm</text>')
    parts.append(f'<rect x="488" y="110" width="10" height="10" rx="2" fill="{GREEN}"/>')
    parts.append(f'<text x="503" y="119" font-family="{FONT}" font-size="10.8" font-weight="700" fill="{MUTED}">Dolandırıcı Yakalama (Recall)</text>')
    parts.append(f'<rect x="684" y="110" width="10" height="10" rx="2" fill="{RED}"/>')
    parts.append(f'<text x="699" y="119" font-family="{FONT}" font-size="10.8" font-weight="700" fill="{MUTED}">Normalde Yanlış Alarm (FA)</text>')

    kumeler = [
        ("test — Görülmemiş Aile (n=167, ASR)", kiyas["test"]["asr"]["bert"]["recall_dolandirici"] * 100, kiyas["test"]["asr"]["bert"]["yanlis_alarm_orani"] * 100),
        ("test_model — Gemma LLM (n=82, ASR)", kiyas["test_model"]["asr"]["bert"]["recall_dolandirici"] * 100, kiyas["test_model"]["asr"]["bert"]["yanlis_alarm_orani"] * 100),
        ("test_yeni — Telekom/e-Devlet (n=12)", yeni["clf4"]["recall_dolandirici"] * 100, yeni["clf4"]["yanlis_alarm_orani"] * 100),
        (f"gercek_test — İlk Gerçek Ses (n={gercek['n_kayit']}, WER %{_tr(gercek['wer']['genel']*100, 2)})", gercek["asr_girdi"]["recall_dolandirici"] * 100, gercek["asr_girdi"]["yanlis_alarm_orani"] * 100),
    ]
    for i, (klbl, rec, fa) in enumerate(kumeler):
        yy = 140 + i * 60
        parts.append(f'<text x="488" y="{yy}" font-family="{FONT}" font-size="11.2" font-weight="800" fill="{INK}">{_esc(klbl)}</text>')
        bx, maxw = 548, 268
        # Recall bar
        parts.append(f'<text x="488" y="{yy + 18}" font-family="{FONT}" font-size="10" fill="{MUTED}">Yakalama</text>')
        parts.append(f'<rect x="{bx}" y="{yy + 8}" width="{maxw}" height="11" rx="5.5" fill="{BORDER}"/>')
        parts.append(f'<rect x="{bx}" y="{yy + 8}" width="{maxw * rec / 100:.1f}" height="11" rx="5.5" fill="{GREEN}"/>')
        parts.append(f'<text x="{bx + maxw + 8}" y="{yy + 18}" font-family="{FONT}" font-size="10.8" font-weight="800" fill="{GREEN_DARK}">%{_tr(rec)}</text>')
        # FA bar
        parts.append(f'<text x="488" y="{yy + 34}" font-family="{FONT}" font-size="10" fill="{MUTED}">Y. Alarm</text>')
        parts.append(f'<rect x="{bx}" y="{yy + 24}" width="{maxw}" height="11" rx="5.5" fill="{BORDER}"/>')
        fa_w = max(3.0, maxw * fa / 100) if fa > 0 else 0.0
        if fa_w > 0:
            parts.append(f'<rect x="{bx}" y="{yy + 24}" width="{fa_w:.1f}" height="11" rx="5.5" fill="{RED}"/>')
        fa_col = RED if fa > 0 else GREEN_DARK
        parts.append(f'<text x="{bx + maxw + 8}" y="{yy + 34}" font-family="{FONT}" font-size="10.8" font-weight="800" fill="{fa_col}">%{_tr(fa)}</text>')

    parts.append(f'<text x="28" y="{h - 14}" font-family="{FONT}" font-size="11" fill="{MUTED}">Not: İlk gerçek ses testi 2 katılımcıdan 4 kaydı kapsar (ön doğrulama); geniş saha doğrulaması Ocak–Şubat 2027’de 120 kayıtla yapılacaktır.</text>')
    out = OUT_DIR / "08_cihaz_bellek_ve_genelleme.svg"
    out.write_text(
        _svg_wrap(
            w,
            h,
            "Fiziksel Cihaz Performansı ve Bölmeler Arası Genelleme Özeti",
            f"{_tr(cihaz['cihaz']['kullanilabilir_ram_mb'] / 1000)} GB kullanılabilir RAM'li ARM64 tablette {_tr(ol['tepe_rss_mb'])} MB tepe RSS; 4 değerlendirme kümesinde yakalama ve yanlış alarm",
            "\n  ".join(parts),
        ),
        encoding="utf-8",
    )
    return out


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--tag", default="clf4", help="ana model etiketi (clf3 veya clf4)")
    a = ap.parse_args()

    OUT_DIR.mkdir(parents=True, exist_ok=True)
    ses = json.loads((SONUC_DIR / "ses_ozet.json").read_text(encoding="utf-8"))
    clf2 = json.loads((SONUC_DIR / "clf2_kiyas.json").read_text(encoding="utf-8"))
    clf3_ms = json.loads((SONUC_DIR / "clf3_multiseed.json").read_text(encoding="utf-8"))
    clf4_p = SONUC_DIR / "clf4_multiseed.json"
    clf4_ms = json.loads(clf4_p.read_text(encoding="utf-8")) if clf4_p.exists() else None

    kiyas_p = SONUC_DIR / f"{a.tag}_onnx_fp32_kiyas.json"
    if not kiyas_p.exists():
        kiyas_p = SONUC_DIR / f"{a.tag}_kiyas.json"
    kiyas = json.loads(kiyas_p.read_text(encoding="utf-8"))

    dilim_p = SONUC_DIR / f"{a.tag}_dilim.json"
    if not dilim_p.exists():
        dilim_p = SONUC_DIR / "clf3_dilim.json"
    dilim = json.loads(dilim_p.read_text(encoding="utf-8"))

    fp32_p = SONUC_DIR / f"{a.tag}_onnx_fp32_kiyas.json"
    int8_p = SONUC_DIR / f"{a.tag}_onnx_int8_kiyas.json"
    if not fp32_p.exists():
        fp32_p = SONUC_DIR / "clf3_onnx_fp32_kiyas.json"
        int8_p = SONUC_DIR / "clf3_onnx_int8_kiyas.json"
    fp32 = json.loads(fp32_p.read_text(encoding="utf-8"))
    int8 = json.loads(int8_p.read_text(encoding="utf-8"))

    olcum_p = SONUC_DIR / f"{a.tag}_onnx_olcum.json"
    if not olcum_p.exists():
        olcum_p = SONUC_DIR / "clf4_onnx_olcum.json"
    olcum = json.loads(olcum_p.read_text(encoding="utf-8"))

    yeni = json.loads((SONUC_DIR / "test_yeni_senaryo.json").read_text(encoding="utf-8"))
    gercek = json.loads((SONUC_DIR / "gercek_test.json").read_text(encoding="utf-8"))
    apk = json.loads((SONUC_DIR / "android_apk.json").read_text(encoding="utf-8"))
    cihaz = json.loads((CIHAZ_DIR / "samsung_SM-X207.json").read_text(encoding="utf-8"))

    dosyalar = [
        plot_architecture(olcum, cihaz),
        plot_bert_vs_regex(a.tag, kiyas),
        plot_model_evolution(clf2, clf3_ms, clf4_ms),
        plot_signals_and_slices(a.tag, kiyas, dilim),
        plot_audio_wer(ses),
        plot_onnx_tradeoff(fp32, int8, a.tag),
        plot_confusion_matrix(a.tag, kiyas, yeni),
        plot_signal_heatmap(a.tag, kiyas, yeni),
        plot_device_and_generalization(cihaz, apk, kiyas, yeni, gercek),
    ]
    for d in dosyalar:
        print("olusturuldu:", d)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
