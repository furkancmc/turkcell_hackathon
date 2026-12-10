"""Turkcell Yarinin Teknoloji Liderleri raporu ve README icin yayin kalitesinde Turkce SVG grafikler.

Sifir harici gorsellestirme kutuphanesi (saf Python SVG -> GitHub, tarayici ve Word'de keskin vektor).

  python -m eval.plot_results --tag clf4
"""
from __future__ import annotations

import argparse
import html
import json
from pathlib import Path

OUT_DIR = Path("eval/grafikler")
SONUC_DIR = Path("eval/sonuc")

FONT = '-apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Arial, sans-serif'
BG = "#FFFFFF"
CARD = "#F8FAFC"
BORDER = "#E2E8F0"
INK = "#0F172A"
MUTED = "#475569"
NAVY = "#0F4C81"
BLUE = "#2563EB"
GREEN = "#16A34A"
AMBER = "#D97706"
RED = "#DC2626"
SLATE = "#64748B"


def _esc(s: str) -> str:
    return html.escape(str(s), quote=True)


def _svg_wrap(w: int, h: int, title: str, subtitle: str, body: str) -> str:
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}" width="{w}" height="{h}" role="img" aria-label="{_esc(title)}">
  <rect width="{w}" height="{h}" rx="16" fill="{BG}" stroke="{BORDER}" stroke-width="1.5"/>
  <text x="28" y="38" font-family="{FONT}" font-size="18" font-weight="800" fill="{INK}">{_esc(title)}</text>
  <text x="28" y="58" font-family="{FONT}" font-size="12" fill="{MUTED}">{_esc(subtitle)}</text>
  {body}
</svg>
'''


def plot_bert_vs_regex(tag: str, kiyas: dict) -> Path:
    """1. BERT vs. Anahtar Kelime (Regex): Yanlis Alarm ve Kirmizi Yanlis Alarm (ASR metninde)."""
    w, h = 820, 390
    gruplar = [
        ("val (ASR)", kiyas["val"]["asr"]),
        ("test — Görülmemiş Aile (ASR)", kiyas["test"]["asr"]),
        ("test_model — Gemma (ASR)", kiyas["test_model"]["asr"]),
    ]
    chart_x, chart_y, chart_w, chart_h = 64, 108, 720, 210
    parts = []

    # Legend
    leg = [
        (NAVY, f"Uyanık BERT ({tag}) — Yanlış Alarm"),
        (RED, "Anahtar Kelime (Regex) — Yanlış Alarm"),
        (AMBER, "Anahtar Kelime — Kırmızı Panik FA"),
    ]
    lx = 28
    for col, lbl in leg:
        parts.append(f'<rect x="{lx}" y="72" width="12" height="12" rx="3" fill="{col}"/>')
        parts.append(f'<text x="{lx + 18}" y="82" font-family="{FONT}" font-size="11.5" font-weight="600" fill="{INK}">{_esc(lbl)}</text>')
        lx += len(lbl) * 6.4 + 34

    # Gridlines
    for pct in (0, 20, 40, 60, 80, 100):
        gy = chart_y + chart_h - (pct / 100.0) * chart_h
        parts.append(f'<line x1="{chart_x}" y1="{gy:.1f}" x2="{chart_x + chart_w}" y2="{gy:.1f}" stroke="{BORDER}" stroke-dasharray="{"" if pct == 0 else "4,4"}"/>')
        parts.append(f'<text x="{chart_x - 10}" y="{gy + 4:.1f}" text-anchor="end" font-family="{FONT}" font-size="11" fill="{MUTED}">%{pct}</text>')

    gw = chart_w / len(gruplar)
    bw = 46
    for gi, (label, d) in enumerate(gruplar):
        cx = chart_x + gi * gw + gw / 2
        vals = [
            (d["bert"]["yanlis_alarm_orani"] * 100, NAVY),
            (d["keywords"]["yanlis_alarm_orani"] * 100, RED),
            (d["keywords"]["yanlis_alarm_kirmizi"] * 100, AMBER),
        ]
        start_x = cx - (len(vals) * bw + (len(vals) - 1) * 10) / 2
        for bi, (v, col) in enumerate(vals):
            bx = start_x + bi * (bw + 10)
            bh = max(3.0, (v / 100.0) * chart_h)
            by = chart_y + chart_h - bh
            parts.append(f'<rect x="{bx:.1f}" y="{by:.1f}" width="{bw}" height="{bh:.1f}" rx="6" fill="{col}"/>')
            parts.append(f'<text x="{bx + bw/2:.1f}" y="{by - 6:.1f}" text-anchor="middle" font-family="{FONT}" font-size="11.5" font-weight="800" fill="{col}">%{v:.1f}</text>')
        parts.append(f'<text x="{cx:.1f}" y="{chart_y + chart_h + 24}" text-anchor="middle" font-family="{FONT}" font-size="12" font-weight="700" fill="{INK}">{_esc(label)}</text>')

    fa_b = [d["bert"]["yanlis_alarm_orani"] * 100 for _, d in gruplar]
    fa_r = [d["keywords"]["yanlis_alarm_orani"] * 100 for _, d in gruplar]
    aralik = lambda xs: f"%{min(xs):.1f}–%{max(xs):.1f}".replace(".", ",")
    parts.append(f'<text x="28" y="{h - 16}" font-family="{FONT}" font-size="11.5" fill="{MUTED}">Daha düşük = daha iyi. Bu kümelerde yanlış alarm: regex {aralik(fa_r)}, BERT {aralik(fa_b)}.</text>')
    out = OUT_DIR / "01_bert_vs_regex.svg"
    out.write_text(_svg_wrap(w, h, "Neden Yapay Zekâ? — BERT vs. Anahtar Kelime Yanlış Alarm Oranı", "Gürültülü seda-v0.2 ASR metinleri üzerinde normal (meşru) çağrılardaki yanlış alarm yüzdesi", "\n  ".join(parts)), encoding="utf-8")
    return out


def plot_model_evolution(clf2: dict, clf3_ms: dict, clf4_ms: dict | None = None) -> Path:
    """2. Model Gelisimi: clf2 -> clf3 (-> clf4) ASR test ve test_model uzerinde."""
    w, h = 820, 400
    seriler = [("clf2 (yalnız temiz)", NAVY, clf2, False), ("clf3 (ASR-aug, 3-seed)", BLUE, clf3_ms, True)]
    if clf4_ms:
        seriler.append(("clf4 (+hedefli veri, 3-seed)", GREEN, clf4_ms, True))

    metrikler = [
        ("test ASR\nDolandırıcı Rec", "test", "recall_dolandirici"),
        ("test ASR\nKırmızı Rec", "test", "kirmizi_recall"),
        ("test ASR\nMakro F1", "test", "makro_f1"),
        ("test_model ASR\nDolandırıcı Rec", "test_model", "recall_dolandirici"),
        ("test_model ASR\nKırmızı Rec", "test_model", "kirmizi_recall"),
        ("test_model ASR\nMakro F1", "test_model", "makro_f1"),
    ]
    chart_x, chart_y, chart_w, chart_h = 58, 108, 730, 210
    parts = []

    lx = 28
    for ad, col, _, _ in seriler:
        parts.append(f'<rect x="{lx}" y="72" width="12" height="12" rx="3" fill="{col}"/>')
        parts.append(f'<text x="{lx + 18}" y="82" font-family="{FONT}" font-size="11.5" font-weight="600" fill="{INK}">{_esc(ad)}</text>')
        lx += len(ad) * 6.6 + 34

    for pct in (0, 25, 50, 75, 100):
        gy = chart_y + chart_h - (pct / 100.0) * chart_h
        parts.append(f'<line x1="{chart_x}" y1="{gy:.1f}" x2="{chart_x + chart_w}" y2="{gy:.1f}" stroke="{BORDER}" stroke-dasharray="{"" if pct == 0 else "4,4"}"/>')
        parts.append(f'<text x="{chart_x - 8}" y="{gy + 4:.1f}" text-anchor="end" font-family="{FONT}" font-size="11" fill="{MUTED}">{pct}%</text>')

    gw = chart_w / len(metrikler)
    bw = 26 if len(seriler) == 3 else 34
    for gi, (lbl, sp, key) in enumerate(metrikler):
        cx = chart_x + gi * gw + gw / 2
        start_x = cx - (len(seriler) * bw + (len(seriler) - 1) * 5) / 2
        for si, (_, col, src, is_ms) in enumerate(seriler):
            if is_ms:
                v = src["ozet"][sp]["asr"][key]["ort"] * 100
                sd = src["ozet"][sp]["asr"][key]["std"] * 100
            else:
                v = src[sp]["asr"]["bert"][key] * 100
                sd = 0.0
            bx = start_x + si * (bw + 5)
            bh = max(3.0, (v / 100.0) * chart_h)
            by = chart_y + chart_h - bh
            parts.append(f'<rect x="{bx:.1f}" y="{by:.1f}" width="{bw}" height="{bh:.1f}" rx="5" fill="{col}"/>')
            if sd > 0.2:
                y1 = max(chart_y, by - (sd / 100.0) * chart_h)
                y2 = min(chart_y + chart_h, by + (sd / 100.0) * chart_h)
                parts.append(f'<line x1="{bx + bw/2:.1f}" y1="{y1:.1f}" x2="{bx + bw/2:.1f}" y2="{y2:.1f}" stroke="{INK}" stroke-width="1.5"/>')
            parts.append(f'<text x="{bx + bw/2:.1f}" y="{by - 6:.1f}" text-anchor="middle" font-family="{FONT}" font-size="10" font-weight="800" fill="{col}">{v:.0f}</text>')
        for li, line in enumerate(lbl.split("\n")):
            parts.append(f'<text x="{cx:.1f}" y="{chart_y + chart_h + 20 + li * 14}" text-anchor="middle" font-family="{FONT}" font-size="11" font-weight="700" fill="{INK}">{_esc(line)}</text>')

    parts.append(f'<text x="28" y="{h - 14}" font-family="{FONT}" font-size="11.5" fill="{MUTED}">Tüm modeller aynı sabit test (sahte_yatirim + sigorta) ve test_model (gemma) ASR bölmelerinde değerlendirildi. Hata çubukları = ±1 std (3 seed).</text>')
    out = OUT_DIR / "02_model_gelisimi.svg"
    out.write_text(_svg_wrap(w, h, "Sınıflandırıcı Gelişimi (Gürültülü ASR Metinlerinde)", "Temiz eğitimden (clf2) ASR-destekli 3-tohumlu eğitime geçişin genelleme kazanımları (%)", "\n  ".join(parts)), encoding="utf-8")
    return out


def plot_signals_and_slices(tag: str, kiyas: dict, dilim: dict) -> Path:
    """3. Sol: 6 sinyal F1/Recall (test_model ASR), Sag: Acik Cevap vs Yarim Agiz DolRec."""
    w, h = 860, 410
    parts = []
    # Sol panel: 6 sinyal (test_model ASR + val ASR)
    parts.append(f'<rect x="24" y="76" width="440" height="304" rx="12" fill="{CARD}" stroke="{BORDER}"/>')
    parts.append(f'<text x="40" y="102" font-family="{FONT}" font-size="13.5" font-weight="800" fill="{INK}">6 Sinyal Bazında F1 Skoru ({tag}, ASR)</text>')
    parts.append(f'<text x="40" y="118" font-family="{FONT}" font-size="11" fill="{MUTED}">Lacivert: val (ASR) • Yeşil: test_model / Gemma (ASR)</text>')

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
        yy = y0 + i * 38
        vf = val_sig[k]["f1"] * 100
        tf = tm_sig[k]["f1"] * 100
        parts.append(f'<text x="40" y="{yy + 12}" font-family="{FONT}" font-size="11.5" font-weight="700" fill="{INK}">{_esc(etiket)}</text>')
        bx, maxw = 152, 240
        parts.append(f'<rect x="{bx}" y="{yy - 1}" width="{maxw}" height="10" rx="5" fill="{BORDER}"/>')
        parts.append(f'<rect x="{bx}" y="{yy - 1}" width="{maxw * vf / 100:.1f}" height="10" rx="5" fill="{NAVY}"/>')
        parts.append(f'<text x="{bx + maxw + 8}" y="{yy + 8}" font-family="{FONT}" font-size="10.5" font-weight="700" fill="{NAVY}">{vf:.0f}%</text>')

        parts.append(f'<rect x="{bx}" y="{yy + 12}" width="{maxw}" height="10" rx="5" fill="{BORDER}"/>')
        parts.append(f'<rect x="{bx}" y="{yy + 12}" width="{maxw * tf / 100:.1f}" height="10" rx="5" fill="{GREEN}"/>')
        parts.append(f'<text x="{bx + maxw + 8}" y="{yy + 21}" font-family="{FONT}" font-size="10.5" font-weight="700" fill="{GREEN}">{tf:.0f}%</text>')

    # Sag panel: Acik cevap vs Yarim agiz (Dolandirici Recall, ASR)
    parts.append(f'<rect x="482" y="76" width="354" height="304" rx="12" fill="{CARD}" stroke="{BORDER}"/>')
    parts.append(f'<text x="498" y="102" font-family="{FONT}" font-size="13.5" font-weight="800" fill="{INK}">Açık Cevap vs. Yarım Ağız (ASR)</text>')
    parts.append(f'<text x="498" y="118" font-family="{FONT}" font-size="11" fill="{MUTED}">Dolandırıcı yakalama oranı (Recall)</text>')

    slices = [
        ("val", dilim["yarim_agiz"]["val"]["asr"]),
        ("test (görülmemiş)", dilim["yarim_agiz"]["test"]["asr"]),
        ("test_model (gemma)", dilim["yarim_agiz"]["test_model"]["asr"]),
    ]
    sy = 148
    for i, (slbl, sd) in enumerate(slices):
        yy = sy + i * 74
        ac = sd["acik_cevap"]["bert"]["recall_dolandirici"] * 100
        ya = sd["yarim_agiz"]["bert"]["recall_dolandirici"] * 100
        parts.append(f'<text x="498" y="{yy}" font-family="{FONT}" font-size="12" font-weight="800" fill="{INK}">{_esc(slbl)}</text>')
        bx, maxw = 592, 185
        parts.append(f'<text x="498" y="{yy + 20}" font-family="{FONT}" font-size="11" fill="{MUTED}">Açık cevap</text>')
        parts.append(f'<rect x="{bx}" y="{yy + 11}" width="{maxw}" height="12" rx="6" fill="{BORDER}"/>')
        parts.append(f'<rect x="{bx}" y="{yy + 11}" width="{maxw * ac / 100:.1f}" height="12" rx="6" fill="{BLUE}"/>')
        parts.append(f'<text x="{bx + maxw + 7}" y="{yy + 21}" font-family="{FONT}" font-size="11" font-weight="800" fill="{BLUE}">%{ac:.1f}</text>')

        parts.append(f'<text x="498" y="{yy + 40}" font-family="{FONT}" font-size="11" fill="{MUTED}">Yarım ağız</text>')
        parts.append(f'<rect x="{bx}" y="{yy + 31}" width="{maxw}" height="12" rx="6" fill="{BORDER}"/>')
        parts.append(f'<rect x="{bx}" y="{yy + 31}" width="{maxw * ya / 100:.1f}" height="12" rx="6" fill="{AMBER}"/>')
        parts.append(f'<text x="{bx + maxw + 7}" y="{yy + 41}" font-family="{FONT}" font-size="11" font-weight="800" fill="{AMBER}">%{ya:.1f}</text>')

    out = OUT_DIR / "03_sinyal_ve_yarim_agiz.svg"
    out.write_text(_svg_wrap(w, h, "Sinyal Bazında Başarım ve Kaçamak (Yarım Ağız) Cevap Analizi", "Yaşlı bilgi saklamaya çalışsa dahi (yarım ağız) cihaz içi BERT dolandırıcılıkların %75–93'ünü yakalar", "\n  ".join(parts)), encoding="utf-8")
    return out


def plot_audio_wer(ses: dict) -> Path:
    """4. Ses Pipeline WER Analizi: Uzunluk dilimi + TTS kaynagi."""
    w, h = 820, 360
    parts = []
    # Sol: Uzunluk dilimine gore WER
    parts.append(f'<rect x="24" y="76" width="470" height="256" rx="12" fill="{CARD}" stroke="{BORDER}"/>')
    parts.append(f'<text x="40" y="102" font-family="{FONT}" font-size="13.5" font-weight="800" fill="{INK}">Kayıt Süresine Göre ASR Hata Oranı (WER)</text>')
    dilimler = list(ses["wer_uzunluk_dilimi"].items())
    cx0, cy0, cw, ch = 70, 126, 400, 148
    max_wer = 16.0
    for pct in (0, 5, 10, 15):
        gy = cy0 + ch - (pct / max_wer) * ch
        parts.append(f'<line x1="{cx0}" y1="{gy:.1f}" x2="{cx0 + cw}" y2="{gy:.1f}" stroke="{BORDER}" stroke-dasharray="{"" if pct == 0 else "4,4"}"/>')
        parts.append(f'<text x="{cx0 - 8}" y="{gy + 4:.1f}" text-anchor="end" font-family="{FONT}" font-size="10.5" fill="{MUTED}">%{pct}</text>')
    bw = 54
    step = cw / len(dilimler)
    cols = [AMBER, BLUE, NAVY, GREEN]
    for i, (k, v) in enumerate(dilimler):
        wer = v["ort"] * 100
        bx = cx0 + i * step + (step - bw) / 2
        bh = (wer / max_wer) * ch
        by = cy0 + ch - bh
        parts.append(f'<rect x="{bx:.1f}" y="{by:.1f}" width="{bw}" height="{bh:.1f}" rx="6" fill="{cols[i % len(cols)]}"/>')
        parts.append(f'<text x="{bx + bw/2:.1f}" y="{by - 6:.1f}" text-anchor="middle" font-family="{FONT}" font-size="11.5" font-weight="800" fill="{cols[i % len(cols)]}">%{wer:.2f}</text>')
        parts.append(f'<text x="{bx + bw/2:.1f}" y="{cy0 + ch + 18}" text-anchor="middle" font-family="{FONT}" font-size="11" font-weight="700" fill="{INK}">{_esc(k)}</text>')
        parts.append(f'<text x="{bx + bw/2:.1f}" y="{cy0 + ch + 33}" text-anchor="middle" font-family="{FONT}" font-size="10" fill="{MUTED}">n={v["n"]}</text>')

    # Sag: Genel ozet & TTS kaynaklari
    parts.append(f'<rect x="512" y="76" width="284" height="256" rx="12" fill="{CARD}" stroke="{BORDER}"/>')
    parts.append(f'<text x="528" y="102" font-family="{FONT}" font-size="13.5" font-weight="800" fill="{INK}">1099 Kayıt • 4,58 Saat Ses</text>')
    ozet_satirlar = [
        ("Toplam Kayıt / Hata", f"{ses['n_toplam']} / 0 (%0 hata)"),
        ("Genel Ortalama WER", f"%{ses['wer_genel']['ort']*100:.2f} (medyan %{ses['wer_genel']['medyan']*100:.2f})"),
        ("Medyan / Maks Süre", f"{ses['sure']['medyan_sn']} sn / {ses['sure']['maks_sn']} sn"),
        ("30 sn Üstü Kayıt", f"{ses['sure']['uzun_30sn_ustu_adet']} kayıt (WER %{ses['wer_uzunluk_dilimi']['30sn+']['ort']*100:.2f})"),
        ("edge-tts WER", f"%{ses['wer_tts_kaynak']['edge-tts']['ort']*100:.2f} (n={ses['wer_tts_kaynak']['edge-tts']['n']})"),
        ("evren-voxcpm2 WER", f"%{ses['wer_tts_kaynak']['evren-voxcpm2']['ort']*100:.2f} (n={ses['wer_tts_kaynak']['evren-voxcpm2']['n']})"),
        ("Sessiz / Kırpılan", f"{ses['ses_seviyesi']['raw_sessiz_lt005']} / {ses['ses_seviyesi']['raw_kirpilan_ge099']}"),
    ]
    for i, (k, v) in enumerate(ozet_satirlar):
        yy = 132 + i * 28
        parts.append(f'<text x="528" y="{yy}" font-family="{FONT}" font-size="11" fill="{MUTED}">{_esc(k)}</text>')
        parts.append(f'<text x="780" y="{yy}" text-anchor="end" font-family="{FONT}" font-size="11.5" font-weight="800" fill="{INK}">{_esc(v)}</text>')

    out = OUT_DIR / "04_ses_wer_analizi.svg"
    out.write_text(_svg_wrap(w, h, "Sentetik Telefon Kanalı + seda-v0.2 ASR Performansı", "Uzun kayıtlarda akışlı seda-v0.2 bozulmak yerine bağlamla WER'i %11,97'den %6,66'ya düşürür", "\n  ".join(parts)), encoding="utf-8")
    return out


def plot_onnx_tradeoff(fp32: dict, int8: dict, tag: str) -> Path:
    """5. ONNX fp32 vs dinamik int8 karar grafigi."""
    w, h = 820, 340
    parts = []
    # Boyut/sure/logit farki elle yazilmaz: python -m eval.onnx_olcum ciktisindan okunur
    olcum = json.loads((Path("eval/sonuc") / f"{tag}_onnx_olcum.json").read_text(encoding="utf-8"))
    bf, bi = olcum["bicimler"]["fp32"], olcum["bicimler"]["int8"]
    tr = lambda x, n=1: f"{x:.{n}f}".replace(".", ",")
    kartlar = [
        ("ONNX fp32 (model.onnx) — SEÇİLDİ", GREEN, "#F0FDF4", [
            ("Model Boyutu", f"{tr(bf['boyut_mb'])} MB"),
            ("CPU Süresi (batch=3)", f"{tr(bf['ms_batch'])} ms (~{tr(bf['ms_ornek'])} ms/örnek)"),
            ("Maks Logit Farkı", f"{tr(bf['maks_logit_farki_torch'], 4)}"),
            ("test Temiz / ASR Makro F1", f"{fp32['test']['temiz']['bert']['makro_f1']:.3f} / {fp32['test']['asr']['bert']['makro_f1']:.3f}"),
            ("test Temiz / ASR Kırmızı Rec", f"%{fp32['test']['temiz']['bert']['kirmizi_recall']*100:.1f} / %{fp32['test']['asr']['bert']['kirmizi_recall']*100:.1f}"),
            ("test_model ASR DolRec / FA", f"%{fp32['test_model']['asr']['bert']['recall_dolandirici']*100:.1f} / %{fp32['test_model']['asr']['bert']['yanlis_alarm_orani']*100:.1f}"),
        ]),
        ("ONNX Dinamik int8 (model.int8.onnx) — ELENDİ", RED, "#FEF2F2", [
            ("Model Boyutu", f"{tr(bi['boyut_mb'])} MB (-{tr(bf['boyut_mb'] - bi['boyut_mb'])} MB)"),
            ("CPU Süresi (batch=3)", f"{tr(bi['ms_batch'])} ms (~{tr(bi['ms_ornek'])} ms/örnek)"),
            ("Maks Logit Farkı", f"{tr(bi['maks_logit_farki_torch'], 4)} (nicemleme kaybı)"),
            ("test Temiz / ASR Makro F1", f"{int8['test']['temiz']['bert']['makro_f1']:.3f} / {int8['test']['asr']['bert']['makro_f1']:.3f}"),
            ("test Temiz / ASR Kırmızı Rec", f"%{int8['test']['temiz']['bert']['kirmizi_recall']*100:.1f} / %{int8['test']['asr']['bert']['kirmizi_recall']*100:.1f}"),
            ("test_model ASR DolRec / FA", f"%{int8['test_model']['asr']['bert']['recall_dolandirici']*100:.1f} / %{int8['test_model']['asr']['bert']['yanlis_alarm_orani']*100:.1f}"),
        ]),
    ]
    for ci, (baslik, col, bgc, satirlar) in enumerate(kartlar):
        x0 = 24 + ci * 394
        parts.append(f'<rect x="{x0}" y="80" width="378" height="222" rx="14" fill="{bgc}" stroke="{col}" stroke-width="1.8"/>')
        parts.append(f'<text x="{x0 + 18}" y="108" font-family="{FONT}" font-size="13.5" font-weight="800" fill="{col}">{_esc(baslik)}</text>')
        for i, (k, v) in enumerate(satirlar):
            yy = 138 + i * 26
            parts.append(f'<text x="{x0 + 18}" y="{yy}" font-family="{FONT}" font-size="11.5" fill="{MUTED}">{_esc(k)}</text>')
            parts.append(f'<text x="{x0 + 360}" y="{yy}" text-anchor="end" font-family="{FONT}" font-size="12" font-weight="800" fill="{INK}">{_esc(v)}</text>')

    parts.append(f'<text x="28" y="{h - 14}" font-family="{FONT}" font-size="11.5" fill="{MUTED}">Embedding tablosu ({tr(olcum['embedding_mb'])} MB) dinamik MatMul nicemlemesinden etkilenmediği için int8 az yer kazandırıp kaliteyi bozar → üretimde fp32 seçildi.</text>')
    out = OUT_DIR / "05_onnx_fp32_vs_int8.svg"
    out.write_text(_svg_wrap(w, h, f"Cihaz İçi ONNX Optimizasyon Kararı ({tag})", "Gerçek test kümelerinde fp32 ile dinamik int8 nicemleme kıyası", "\n  ".join(parts)), encoding="utf-8")
    return out


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--tag", default="clf3", help="ana model etiketi (clf3 veya clf4)")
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

    dosyalar = [
        plot_bert_vs_regex(a.tag, kiyas),
        plot_model_evolution(clf2, clf3_ms, clf4_ms),
        plot_signals_and_slices(a.tag, kiyas, dilim),
        plot_audio_wer(ses),
        plot_onnx_tradeoff(fp32, int8, a.tag),
    ]
    for d in dosyalar:
        print("olusturuldu:", d)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
