# Sayı Doğrulama Tablosu

> Bu dosya `python scripts/sayi_dogrula.py` ile **otomatik üretilir**; elle düzenlemeyin.
> Belgelerdeki her ondalık sayı ve yüzde `eval/sonuc/*.json` değerleriyle (gösterilen hassasiyette, yarım yukarı yuvarlamayla) karşılaştırılır. *uretildi*: tablo betikle JSON'dan yazıldı; *dogru*: eşleşen JSON yolu verildi; *metrik degil*: sürüm, URL, parametre vb.

**Özet:** dogru: 145, metrik degil: 125, uretildi: 173

| Sayı | Konum | Kaynak | Durum | Bağlam |
|---|---|---|---|---|
| 2.0 | README.md:11 | lisans adi | metrik degil | …[![Lisans: Apache-2.0](https://img.shields.io/… |
| 2.0 | README.md:11 | URL/baglanti | metrik degil | ….io/badge/lisans-Apache--2.0-555555.svg)](LICENSE)… |
| %94,2 | README.md:21 | fp32_test_dolrec = clf4_onnx_fp32_kiyas.json: test.asr.bert.recall_dolandirici | dogru | …\| **%94,2** \| **%6,3** \| **371,7 M… |
| %6,3 | README.md:21 | fp32_test_fa = clf4_onnx_fp32_kiyas.json: test.asr.bert.yanlis_alarm_orani | dogru | …\| **%94,2** \| **%6,3** \| **371,7 MB** \| **Yok… |
| 371,7 | README.md:21 | tab_a8_rss_mb = cihaz.json: olcumler.tepe_rss_mb | dogru | …**%94,2** \| **%6,3** \| **371,7 MB** \| **Yok** \|… |
| %67,9 | README.md:23 | int8_test_temiz_kirmrec = clf4_onnx_int8_kiyas.json: test.temiz.bert.kirmizi_recall<br>serbest_dolrec = serbest_anlatim.json: clf4.recall_dolandirici | dogru | …ış 50 anlatımda yakalama %67,9'a düşer, yanlış alarm %2… |
| %22,7 | README.md:23 | serbest_fa = serbest_anlatim.json: clf4.yanlis_alarm_orani | dogru | …,9'a düşer, yanlış alarm %22,7'ye çıkar ([ayrıntı](#zor… |
| 63.021 | README.md:37 | EGM verisi, Çalışkan 2025 | metrik degil | …ı mağduru, 2020–2023 \| **63.021** \| EGM verisi, [Çalışka… |
| 11.048 | README.md:38 | EGM verisi, Çalışkan 2025 | metrik degil | …ğdur sayısındaki artış \| 11.048 → 20.166 (**%82,5**) \| A… |
| 20.166 | README.md:38 | EGM verisi, Çalışkan 2025 | metrik degil | …sındaki artış \| 11.048 → 20.166 (**%82,5**) \| Aynı çalış… |
| %82,5 | README.md:38 | EGM verisi, Çalışkan 2025 | metrik degil | …tış \| 11.048 → 20.166 (**%82,5**) \| Aynı çalışma \|… |
| 5.844 | README.md:39 | EGM verisi, Çalışkan 2025 | metrik degil | …ın 65 yaş üstü olanı \| **5.844** \| Aynı çalışma \|… |
| 9,58 | README.md:40 | TÜİK 2025 | metrik degil | …de 65 yaş üstü nüfus \| **9,58 milyon** (beş yılda %20,… |
| %20,5 | README.md:40 | TÜİK 2025 | metrik degil | …9,58 milyon** (beş yılda %20,5 artış) \| TÜİK, 2025 \|… |
| %62,1 | README.md:41 | TÜİK 2025 (100 - 37,9) | metrik degil | …e yaşamayan yaşlılar \| **%62,1** \| TÜİK, 2025 \|… |
| 0.2 | README.md:55 | model adi | metrik degil | …Konuşma tanıma<br/>seda-v0.2"]… |
| 0.2 | README.md:98 | model adi | metrik degil | … Konuşma tanıma \| seda-v0.2 Zipformer, sherpa-onnx … |
| 118,2 | README.md:99 | fp32_mb = clf4_onnx_olcum.json: bicimler.fp32.boyut_mb | dogru | …k etiketli, ONNX fp32, 118,2 MB \|… |
| 4,58 | README.md:103 | ses_toplam_saat = ses_ozet.json: sure.toplam_saat | dogru | … yeniden yazıya döküldü (4,58 saat ses). Böylece model… |
| %9,71 | README.md:118 | scripts/metrik_tablolari.py | uretildi | …R çıktısı \| Ortalama WER %9,71 \| [ses_ozet.json](eval/s… |
| %94,2 | README.md:119 | scripts/metrik_tablolari.py | uretildi | …k ASR çıktısı \| Yakalama %94,2, yanlış alarm %6,3 \| [cl… |
| %6,3 | README.md:119 | scripts/metrik_tablolari.py | uretildi | …lama %94,2, yanlış alarm %6,3 \| [clf4_onnx_fp32_kiyas.… |
| %96,1 | README.md:120 | scripts/metrik_tablolari.py | uretildi | …k ASR çıktısı \| Yakalama %96,1, yanlış alarm %0,0 \| [cl… |
| %0,0 | README.md:120 | scripts/metrik_tablolari.py | uretildi | …lama %96,1, yanlış alarm %0,0 \| [clf4_onnx_fp32_kiyas.… |
| %100,0 | README.md:121 | scripts/metrik_tablolari.py | uretildi | …s ve ASR yok) \| Yakalama %100,0, yanlış alarm %0,0 \| [te… |
| %0,0 | README.md:121 | scripts/metrik_tablolari.py | uretildi | …ama %100,0, yanlış alarm %0,0 \| [test_yeni_senaryo.jso… |
| %67,9 | README.md:122 | scripts/metrik_tablolari.py | uretildi | …s ve ASR yok) \| Yakalama %67,9, yanlış alarm %22,7 \| [s… |
| %22,7 | README.md:122 | scripts/metrik_tablolari.py | uretildi | …lama %67,9, yanlış alarm %22,7 \| [serbest_anlatim.json]… |
| 371,7 | README.md:123 | scripts/metrik_tablolari.py | uretildi | …Galaxy Tab A8 \| Tepe RSS 371,7 MB \| [samsung_SM-X207.js… |
| 255,2 | README.md:124 | scripts/metrik_tablolari.py | uretildi | …CI çıktısı \| Release APK 255,2 MB \| [android_apk.json](… |
| %67,9 | README.md:159 | int8_test_temiz_kirmrec = clf4_onnx_int8_kiyas.json: test.temiz.bert.kirmizi_recall<br>serbest_dolrec = serbest_anlatim.json: clf4.recall_dolandirici | dogru | …\| Uyanık (BERT) \| %67,9 \| %22,7 \| 0,472 \|… |
| %22,7 | README.md:159 | serbest_fa = serbest_anlatim.json: clf4.yanlis_alarm_orani | dogru | … Uyanık (BERT) \| %67,9 \| %22,7 \| 0,472 \|… |
| 0,472 | README.md:159 | serbest_f1 = serbest_anlatim.json: clf4.makro_f1 | dogru | …(BERT) \| %67,9 \| %22,7 \| 0,472 \|… |
| %82,1 | README.md:160 | serbest_regex_dolrec = serbest_anlatim.json: keywords.recall_dolandirici | dogru | …\| Anahtar kelime \| %82,1 \| %63,6 \| 0,626 \|… |
| %63,6 | README.md:160 | serbest_regex_fa = serbest_anlatim.json: keywords.yanlis_alarm_orani | dogru | …Anahtar kelime \| %82,1 \| %63,6 \| 0,626 \|… |
| 0,626 | README.md:160 | serbest_regex_f1 = serbest_anlatim.json: keywords.makro_f1 | dogru | …kelime \| %82,1 \| %63,6 \| 0,626 \|… |
| 0,940 | README.md:172 | scripts/metrik_tablolari.py | uretildi | … (3 tohum ort ± std)** \| 0,940 ± 0,012 \| 0,949 ± 0,018 … |
| 0,012 | README.md:172 | scripts/metrik_tablolari.py | uretildi | …m ort ± std)** \| 0,940 ± 0,012 \| 0,949 ± 0,018 \| 0,000 … |
| 0,949 | README.md:172 | scripts/metrik_tablolari.py | uretildi | …std)** \| 0,940 ± 0,012 \| 0,949 ± 0,018 \| 0,000 ± 0,000 … |
| 0,018 | README.md:172 | scripts/metrik_tablolari.py | uretildi | … 0,940 ± 0,012 \| 0,949 ± 0,018 \| 0,000 ± 0,000 \| 0,000 … |
| 0,000 | README.md:172 | scripts/metrik_tablolari.py | uretildi | … 0,012 \| 0,949 ± 0,018 \| 0,000 ± 0,000 \| 0,000 ± 0,000 … |
| 0,000 | README.md:172 | scripts/metrik_tablolari.py | uretildi | … 0,949 ± 0,018 \| 0,000 ± 0,000 \| 0,000 ± 0,000 \| 0,780 … |
| 0,000 | README.md:172 | scripts/metrik_tablolari.py | uretildi | … 0,018 \| 0,000 ± 0,000 \| 0,000 ± 0,000 \| 0,780 ± 0,008 … |
| 0,000 | README.md:172 | scripts/metrik_tablolari.py | uretildi | … 0,000 ± 0,000 \| 0,000 ± 0,000 \| 0,780 ± 0,008 \|… |
| 0,780 | README.md:172 | scripts/metrik_tablolari.py | uretildi | … 0,000 \| 0,000 ± 0,000 \| 0,780 ± 0,008 \|… |
| 0,008 | README.md:172 | scripts/metrik_tablolari.py | uretildi | … 0,000 ± 0,000 \| 0,780 ± 0,008 \|… |
| 0,962 | README.md:173 | scripts/metrik_tablolari.py | uretildi | … keywords.py (regex) \| 0,962 \| 0,885 \| 0,796 \| 0,426 … |
| 0,885 | README.md:173 | scripts/metrik_tablolari.py | uretildi | …ds.py (regex) \| 0,962 \| 0,885 \| 0,796 \| 0,426 \| 0,643 … |
| 0,796 | README.md:173 | scripts/metrik_tablolari.py | uretildi | …regex) \| 0,962 \| 0,885 \| 0,796 \| 0,426 \| 0,643 \|… |
| 0,426 | README.md:173 | scripts/metrik_tablolari.py | uretildi | … 0,962 \| 0,885 \| 0,796 \| 0,426 \| 0,643 \|… |
| 0,643 | README.md:173 | scripts/metrik_tablolari.py | uretildi | … 0,885 \| 0,796 \| 0,426 \| 0,643 \|… |
| 0,827 | README.md:174 | scripts/metrik_tablolari.py | uretildi | …2 (yalnız temiz veri) \| 0,827 \| 0,786 \| 0,016 \| 0,000 … |
| 0,786 | README.md:174 | scripts/metrik_tablolari.py | uretildi | …ız temiz veri) \| 0,827 \| 0,786 \| 0,016 \| 0,000 \| 0,740 … |
| 0,016 | README.md:174 | scripts/metrik_tablolari.py | uretildi | … veri) \| 0,827 \| 0,786 \| 0,016 \| 0,000 \| 0,740 \|… |
| 0,000 | README.md:174 | scripts/metrik_tablolari.py | uretildi | … 0,827 \| 0,786 \| 0,016 \| 0,000 \| 0,740 \|… |
| 0,740 | README.md:174 | scripts/metrik_tablolari.py | uretildi | … 0,786 \| 0,016 \| 0,000 \| 0,740 \|… |
| 0,923 | README.md:175 | scripts/metrik_tablolari.py | uretildi | …f3 (ASR-aug, 3 tohum) \| 0,923 ± 0,024 \| 0,853 ± 0,025 … |
| 0,024 | README.md:175 | scripts/metrik_tablolari.py | uretildi | …-aug, 3 tohum) \| 0,923 ± 0,024 \| 0,853 ± 0,025 \| 0,042 … |
| 0,853 | README.md:175 | scripts/metrik_tablolari.py | uretildi | …tohum) \| 0,923 ± 0,024 \| 0,853 ± 0,025 \| 0,042 ± 0,008 … |
| 0,025 | README.md:175 | scripts/metrik_tablolari.py | uretildi | … 0,923 ± 0,024 \| 0,853 ± 0,025 \| 0,042 ± 0,008 \| 0,021 … |
| 0,042 | README.md:175 | scripts/metrik_tablolari.py | uretildi | … 0,024 \| 0,853 ± 0,025 \| 0,042 ± 0,008 \| 0,021 ± 0,008 … |
| 0,008 | README.md:175 | scripts/metrik_tablolari.py | uretildi | … 0,853 ± 0,025 \| 0,042 ± 0,008 \| 0,021 ± 0,008 \| 0,759 … |
| 0,021 | README.md:175 | scripts/metrik_tablolari.py | uretildi | … 0,025 \| 0,042 ± 0,008 \| 0,021 ± 0,008 \| 0,759 ± 0,033 … |
| 0,008 | README.md:175 | scripts/metrik_tablolari.py | uretildi | … 0,042 ± 0,008 \| 0,021 ± 0,008 \| 0,759 ± 0,033 \|… |
| 0,759 | README.md:175 | scripts/metrik_tablolari.py | uretildi | … 0,008 \| 0,021 ± 0,008 \| 0,759 ± 0,033 \|… |
| 0,033 | README.md:175 | scripts/metrik_tablolari.py | uretildi | … 0,021 ± 0,008 \| 0,759 ± 0,033 \|… |
| 0,949 | README.md:176 | scripts/metrik_tablolari.py | uretildi | … (3 tohum ort ± std)** \| 0,949 ± 0,005 \| 0,857 ± 0,010 … |
| 0,005 | README.md:176 | scripts/metrik_tablolari.py | uretildi | …m ort ± std)** \| 0,949 ± 0,005 \| 0,857 ± 0,010 \| 0,069 … |
| 0,857 | README.md:176 | scripts/metrik_tablolari.py | uretildi | …std)** \| 0,949 ± 0,005 \| 0,857 ± 0,010 \| 0,069 ± 0,033 … |
| 0,010 | README.md:176 | scripts/metrik_tablolari.py | uretildi | … 0,949 ± 0,005 \| 0,857 ± 0,010 \| 0,069 ± 0,033 \| 0,027 … |
| 0,069 | README.md:176 | scripts/metrik_tablolari.py | uretildi | … 0,005 \| 0,857 ± 0,010 \| 0,069 ± 0,033 \| 0,027 ± 0,015 … |
| 0,033 | README.md:176 | scripts/metrik_tablolari.py | uretildi | … 0,857 ± 0,010 \| 0,069 ± 0,033 \| 0,027 ± 0,015 \| 0,778 … |
| 0,027 | README.md:176 | scripts/metrik_tablolari.py | uretildi | … 0,010 \| 0,069 ± 0,033 \| 0,027 ± 0,015 \| 0,778 ± 0,032 … |
| 0,015 | README.md:176 | scripts/metrik_tablolari.py | uretildi | … 0,069 ± 0,033 \| 0,027 ± 0,015 \| 0,778 ± 0,032 \|… |
| 0,778 | README.md:176 | scripts/metrik_tablolari.py | uretildi | … 0,033 \| 0,027 ± 0,015 \| 0,778 ± 0,032 \|… |
| 0,032 | README.md:176 | scripts/metrik_tablolari.py | uretildi | … 0,027 ± 0,015 \| 0,778 ± 0,032 \|… |
| 0,942 | README.md:177 | scripts/metrik_tablolari.py | uretildi | … fp32 (seed=123)** \| 0,942 \| 0,857 \| 0,063 \| 0,016 … |
| 0,857 | README.md:177 | scripts/metrik_tablolari.py | uretildi | …(seed=123)** \| 0,942 \| 0,857 \| 0,063 \| 0,016 \| 0,818 … |
| 0,063 | README.md:177 | scripts/metrik_tablolari.py | uretildi | …23)** \| 0,942 \| 0,857 \| 0,063 \| 0,016 \| 0,818 \|… |
| 0,016 | README.md:177 | scripts/metrik_tablolari.py | uretildi | … 0,942 \| 0,857 \| 0,063 \| 0,016 \| 0,818 \|… |
| 0,818 | README.md:177 | scripts/metrik_tablolari.py | uretildi | … 0,857 \| 0,063 \| 0,016 \| 0,818 \|… |
| 0,971 | README.md:178 | scripts/metrik_tablolari.py | uretildi | … keywords.py (regex) \| 0,971 \| 0,881 \| 0,667 \| 0,365 … |
| 0,881 | README.md:178 | scripts/metrik_tablolari.py | uretildi | …ds.py (regex) \| 0,971 \| 0,881 \| 0,667 \| 0,365 \| 0,771 … |
| 0,667 | README.md:178 | scripts/metrik_tablolari.py | uretildi | …regex) \| 0,971 \| 0,881 \| 0,667 \| 0,365 \| 0,771 \|… |
| 0,365 | README.md:178 | scripts/metrik_tablolari.py | uretildi | … 0,971 \| 0,881 \| 0,667 \| 0,365 \| 0,771 \|… |
| 0,771 | README.md:178 | scripts/metrik_tablolari.py | uretildi | … 0,881 \| 0,667 \| 0,365 \| 0,771 \|… |
| 0,843 | README.md:179 | scripts/metrik_tablolari.py | uretildi | …2 (yalnız temiz veri) \| 0,843 \| 0,714 \| 0,000 \| 0,000 … |
| 0,714 | README.md:179 | scripts/metrik_tablolari.py | uretildi | …ız temiz veri) \| 0,843 \| 0,714 \| 0,000 \| 0,000 \| 0,664 … |
| 0,000 | README.md:179 | scripts/metrik_tablolari.py | uretildi | … veri) \| 0,843 \| 0,714 \| 0,000 \| 0,000 \| 0,664 \|… |
| 0,000 | README.md:179 | scripts/metrik_tablolari.py | uretildi | … 0,843 \| 0,714 \| 0,000 \| 0,000 \| 0,664 \|… |
| 0,664 | README.md:179 | scripts/metrik_tablolari.py | uretildi | … 0,714 \| 0,000 \| 0,000 \| 0,664 \|… |
| 0,948 | README.md:180 | scripts/metrik_tablolari.py | uretildi | …f3 (ASR-aug, 3 tohum) \| 0,948 ± 0,033 \| 0,829 ± 0,023 … |
| 0,033 | README.md:180 | scripts/metrik_tablolari.py | uretildi | …-aug, 3 tohum) \| 0,948 ± 0,033 \| 0,829 ± 0,023 \| 0,011 … |
| 0,829 | README.md:180 | scripts/metrik_tablolari.py | uretildi | …tohum) \| 0,948 ± 0,033 \| 0,829 ± 0,023 \| 0,011 ± 0,015 … |
| 0,023 | README.md:180 | scripts/metrik_tablolari.py | uretildi | … 0,948 ± 0,033 \| 0,829 ± 0,023 \| 0,011 ± 0,015 \| 0,011 … |
| 0,011 | README.md:180 | scripts/metrik_tablolari.py | uretildi | … 0,033 \| 0,829 ± 0,023 \| 0,011 ± 0,015 \| 0,011 ± 0,015 … |
| 0,015 | README.md:180 | scripts/metrik_tablolari.py | uretildi | … 0,829 ± 0,023 \| 0,011 ± 0,015 \| 0,011 ± 0,015 \| 0,697 … |
| 0,011 | README.md:180 | scripts/metrik_tablolari.py | uretildi | … 0,023 \| 0,011 ± 0,015 \| 0,011 ± 0,015 \| 0,697 ± 0,018 … |
| 0,015 | README.md:180 | scripts/metrik_tablolari.py | uretildi | … 0,011 ± 0,015 \| 0,011 ± 0,015 \| 0,697 ± 0,018 \|… |
| 0,697 | README.md:180 | scripts/metrik_tablolari.py | uretildi | … 0,015 \| 0,011 ± 0,015 \| 0,697 ± 0,018 \|… |
| 0,018 | README.md:180 | scripts/metrik_tablolari.py | uretildi | … 0,011 ± 0,015 \| 0,697 ± 0,018 \|… |
| 0,961 | README.md:181 | scripts/metrik_tablolari.py | uretildi | … (3 tohum ort ± std)** \| 0,961 ± 0,016 \| 0,829 ± 0,023 … |
| 0,016 | README.md:181 | scripts/metrik_tablolari.py | uretildi | …m ort ± std)** \| 0,961 ± 0,016 \| 0,829 ± 0,023 \| 0,011 … |
| 0,829 | README.md:181 | scripts/metrik_tablolari.py | uretildi | …std)** \| 0,961 ± 0,016 \| 0,829 ± 0,023 \| 0,011 ± 0,015 … |
| 0,023 | README.md:181 | scripts/metrik_tablolari.py | uretildi | … 0,961 ± 0,016 \| 0,829 ± 0,023 \| 0,011 ± 0,015 \| 0,011 … |
| 0,011 | README.md:181 | scripts/metrik_tablolari.py | uretildi | … 0,016 \| 0,829 ± 0,023 \| 0,011 ± 0,015 \| 0,011 ± 0,015 … |
| 0,015 | README.md:181 | scripts/metrik_tablolari.py | uretildi | … 0,829 ± 0,023 \| 0,011 ± 0,015 \| 0,011 ± 0,015 \| 0,714 … |
| 0,011 | README.md:181 | scripts/metrik_tablolari.py | uretildi | … 0,023 \| 0,011 ± 0,015 \| 0,011 ± 0,015 \| 0,714 ± 0,009 … |
| 0,015 | README.md:181 | scripts/metrik_tablolari.py | uretildi | … 0,011 ± 0,015 \| 0,011 ± 0,015 \| 0,714 ± 0,009 \|… |
| 0,714 | README.md:181 | scripts/metrik_tablolari.py | uretildi | … 0,015 \| 0,011 ± 0,015 \| 0,714 ± 0,009 \|… |
| 0,009 | README.md:181 | scripts/metrik_tablolari.py | uretildi | … 0,011 ± 0,015 \| 0,714 ± 0,009 \|… |
| 0,961 | README.md:182 | scripts/metrik_tablolari.py | uretildi | … fp32 (seed=123)** \| 0,961 \| 0,829 \| 0,000 \| 0,000 … |
| 0,829 | README.md:182 | scripts/metrik_tablolari.py | uretildi | …(seed=123)** \| 0,961 \| 0,829 \| 0,000 \| 0,000 \| 0,714 … |
| 0,000 | README.md:182 | scripts/metrik_tablolari.py | uretildi | …23)** \| 0,961 \| 0,829 \| 0,000 \| 0,000 \| 0,714 \|… |
| 0,000 | README.md:182 | scripts/metrik_tablolari.py | uretildi | … 0,961 \| 0,829 \| 0,000 \| 0,000 \| 0,714 \|… |
| 0,714 | README.md:182 | scripts/metrik_tablolari.py | uretildi | … 0,829 \| 0,000 \| 0,000 \| 0,714 \|… |
| 0,843 | README.md:183 | scripts/metrik_tablolari.py | uretildi | … keywords.py (regex) \| 0,843 \| 0,657 \| 0,097 \| 0,000 … |
| 0,657 | README.md:183 | scripts/metrik_tablolari.py | uretildi | …ds.py (regex) \| 0,843 \| 0,657 \| 0,097 \| 0,000 \| 0,630 … |
| 0,097 | README.md:183 | scripts/metrik_tablolari.py | uretildi | …regex) \| 0,843 \| 0,657 \| 0,097 \| 0,000 \| 0,630 \|… |
| 0,000 | README.md:183 | scripts/metrik_tablolari.py | uretildi | … 0,843 \| 0,657 \| 0,097 \| 0,000 \| 0,630 \|… |
| 0,630 | README.md:183 | scripts/metrik_tablolari.py | uretildi | … 0,657 \| 0,097 \| 0,000 \| 0,630 \|… |
| 1,000 | README.md:184 | scripts/metrik_tablolari.py | uretildi | …*clf4 (seed=123)** \| 1,000 \| 1,000 \| 0,000 \| 0,000 … |
| 1,000 | README.md:184 | scripts/metrik_tablolari.py | uretildi | …(seed=123)** \| 1,000 \| 1,000 \| 0,000 \| 0,000 \| 0,875 … |
| 0,000 | README.md:184 | scripts/metrik_tablolari.py | uretildi | …23)** \| 1,000 \| 1,000 \| 0,000 \| 0,000 \| 0,875 \|… |
| 0,000 | README.md:184 | scripts/metrik_tablolari.py | uretildi | … 1,000 \| 1,000 \| 0,000 \| 0,000 \| 0,875 \|… |
| 0,875 | README.md:184 | scripts/metrik_tablolari.py | uretildi | … 1,000 \| 0,000 \| 0,000 \| 0,875 \|… |
| 1,000 | README.md:185 | scripts/metrik_tablolari.py | uretildi | … keywords.py (regex) \| 1,000 \| 1,000 \| 1,000 \| 0,600 … |
| 1,000 | README.md:185 | scripts/metrik_tablolari.py | uretildi | …ds.py (regex) \| 1,000 \| 1,000 \| 1,000 \| 0,600 \| 0,753 … |
| 1,000 | README.md:185 | scripts/metrik_tablolari.py | uretildi | …regex) \| 1,000 \| 1,000 \| 1,000 \| 0,600 \| 0,753 \|… |
| 0,600 | README.md:185 | scripts/metrik_tablolari.py | uretildi | … 1,000 \| 1,000 \| 1,000 \| 0,600 \| 0,753 \|… |
| 0,753 | README.md:185 | scripts/metrik_tablolari.py | uretildi | … 1,000 \| 1,000 \| 0,600 \| 0,753 \|… |
| 0,975 | README.md:205 | scripts/metrik_tablolari.py | uretildi | …çık cevap** \| 125 (80) \| 0,975 \| 0,921 \| 0,044 \| 0,845 … |
| 0,921 | README.md:205 | scripts/metrik_tablolari.py | uretildi | …p** \| 125 (80) \| 0,975 \| 0,921 \| 0,044 \| 0,845 \| 0,689 … |
| 0,044 | README.md:205 | scripts/metrik_tablolari.py | uretildi | …5 (80) \| 0,975 \| 0,921 \| 0,044 \| 0,845 \| 0,689 / 0,815 … |
| 0,845 | README.md:205 | scripts/metrik_tablolari.py | uretildi | … 0,975 \| 0,921 \| 0,044 \| 0,845 \| 0,689 / 0,815 \|… |
| 0,689 | README.md:205 | scripts/metrik_tablolari.py | uretildi | … 0,921 \| 0,044 \| 0,845 \| 0,689 / 0,815 \|… |
| 0,815 | README.md:205 | scripts/metrik_tablolari.py | uretildi | … 0,044 \| 0,845 \| 0,689 / 0,815 \|… |
| 0,833 | README.md:206 | scripts/metrik_tablolari.py | uretildi | … (kaçamak)** \| 42 (24) \| 0,833 \| 0,667 \| 0,111 \| 0,714 … |
| 0,667 | README.md:206 | scripts/metrik_tablolari.py | uretildi | …k)** \| 42 (24) \| 0,833 \| 0,667 \| 0,111 \| 0,714 \| 0,611 … |
| 0,111 | README.md:206 | scripts/metrik_tablolari.py | uretildi | …2 (24) \| 0,833 \| 0,667 \| 0,111 \| 0,714 \| 0,611 / 0,624 … |
| 0,714 | README.md:206 | scripts/metrik_tablolari.py | uretildi | … 0,833 \| 0,667 \| 0,111 \| 0,714 \| 0,611 / 0,624 \|… |
| 0,611 | README.md:206 | scripts/metrik_tablolari.py | uretildi | … 0,667 \| 0,111 \| 0,714 \| 0,611 / 0,624 \|… |
| 0,624 | README.md:206 | scripts/metrik_tablolari.py | uretildi | … 0,111 \| 0,714 \| 0,611 / 0,624 \|… |
| 0,975 | README.md:207 | scripts/metrik_tablolari.py | uretildi | …Açık cevap** \| 60 (40) \| 0,975 \| 0,893 \| 0,000 \| 0,759 … |
| 0,893 | README.md:207 | scripts/metrik_tablolari.py | uretildi | …ap** \| 60 (40) \| 0,975 \| 0,893 \| 0,000 \| 0,759 \| 0,150 … |
| 0,000 | README.md:207 | scripts/metrik_tablolari.py | uretildi | …0 (40) \| 0,975 \| 0,893 \| 0,000 \| 0,759 \| 0,150 / 0,681 … |
| 0,759 | README.md:207 | scripts/metrik_tablolari.py | uretildi | … 0,975 \| 0,893 \| 0,000 \| 0,759 \| 0,150 / 0,681 \|… |
| 0,150 | README.md:207 | scripts/metrik_tablolari.py | uretildi | … 0,893 \| 0,000 \| 0,759 \| 0,150 / 0,681 \|… |
| 0,681 | README.md:207 | scripts/metrik_tablolari.py | uretildi | … 0,000 \| 0,759 \| 0,150 / 0,681 \|… |
| 0,909 | README.md:208 | scripts/metrik_tablolari.py | uretildi | … (kaçamak)** \| 22 (11) \| 0,909 \| 0,571 \| 0,000 \| 0,565 … |
| 0,571 | README.md:208 | scripts/metrik_tablolari.py | uretildi | …k)** \| 22 (11) \| 0,909 \| 0,571 \| 0,000 \| 0,565 \| 0,000 … |
| 0,000 | README.md:208 | scripts/metrik_tablolari.py | uretildi | …2 (11) \| 0,909 \| 0,571 \| 0,000 \| 0,565 \| 0,000 / 0,377 … |
| 0,565 | README.md:208 | scripts/metrik_tablolari.py | uretildi | … 0,909 \| 0,571 \| 0,000 \| 0,565 \| 0,000 / 0,377 \|… |
| 0,000 | README.md:208 | scripts/metrik_tablolari.py | uretildi | … 0,571 \| 0,000 \| 0,565 \| 0,000 / 0,377 \|… |
| 0,377 | README.md:208 | scripts/metrik_tablolari.py | uretildi | … 0,000 \| 0,565 \| 0,000 / 0,377 \|… |
| 4,58 | README.md:222 | scripts/metrik_tablolari.py | uretildi | …\| Toplam ses süresi \| **4,58 saat** (medyan 11,7 sn, … |
| 11,7 | README.md:222 | scripts/metrik_tablolari.py | uretildi | … \| **4,58 saat** (medyan 11,7 sn, maks 60,4 sn; ≥30 sn… |
| 60,4 | README.md:222 | scripts/metrik_tablolari.py | uretildi | …** (medyan 11,7 sn, maks 60,4 sn; ≥30 sn: 109 kayıt) \|… |
| %9,71 | README.md:223 | scripts/metrik_tablolari.py | uretildi | … (ortalama / medyan) \| **%9,71 / %7,14** \|… |
| %7,14 | README.md:223 | scripts/metrik_tablolari.py | uretildi | …ma / medyan) \| **%9,71 / %7,14** \|… |
| %9,41 | README.md:224 | scripts/metrik_tablolari.py | uretildi | …göre WER \| edge-tts: **%9,41** (n=537) · evren-voxcp… |
| %10,00 | README.md:224 | scripts/metrik_tablolari.py | uretildi | …37) · evren-voxcpm2: **%10,00** (n=562) \|… |
| %11,97 | README.md:225 | scripts/metrik_tablolari.py | uretildi | …eye göre WER \| 0-10sn: %11,97 → 10-20sn: %9,01 → 20… |
| %9,01 | README.md:225 | scripts/metrik_tablolari.py | uretildi | …sn: %11,97 → 10-20sn: %9,01 → 20-30sn: %6,87 → 30… |
| %6,87 | README.md:225 | scripts/metrik_tablolari.py | uretildi | …0sn: %9,01 → 20-30sn: %6,87 → 30sn+: %6,66 \|… |
| %6,66 | README.md:225 | scripts/metrik_tablolari.py | uretildi | …-30sn: %6,87 → 30sn+: %6,66 \|… |
| 118,2 | README.md:238 | scripts/metrik_tablolari.py | uretildi | … fp32 (model.onnx) \| 118,2 MB \| 8,9 ms (3,0 ms/örne… |
| 8,9 | README.md:238 | scripts/metrik_tablolari.py | uretildi | …odel.onnx) \| 118,2 MB \| 8,9 ms (3,0 ms/örnek) \| 0,00… |
| 3,0 | README.md:238 | scripts/metrik_tablolari.py | uretildi | …x) \| 118,2 MB \| 8,9 ms (3,0 ms/örnek) \| 0,0000 \| 0,8… |
| 0,0000 | README.md:238 | scripts/metrik_tablolari.py | uretildi | … 8,9 ms (3,0 ms/örnek) \| 0,0000 \| 0,802 / 0,818 \| 0,833 … |
| 0,802 | README.md:238 | scripts/metrik_tablolari.py | uretildi | …3,0 ms/örnek) \| 0,0000 \| 0,802 / 0,818 \| 0,833 \| 0,961 … |
| 0,818 | README.md:238 | scripts/metrik_tablolari.py | uretildi | …rnek) \| 0,0000 \| 0,802 / 0,818 \| 0,833 \| 0,961 \|… |
| 0,833 | README.md:238 | scripts/metrik_tablolari.py | uretildi | …0,0000 \| 0,802 / 0,818 \| 0,833 \| 0,961 \|… |
| 0,961 | README.md:238 | scripts/metrik_tablolari.py | uretildi | … 0,802 / 0,818 \| 0,833 \| 0,961 \|… |
| 79,8 | README.md:239 | scripts/metrik_tablolari.py | uretildi | …8 (model.int8.onnx) \| 79,8 MB \| 6,3 ms (2,1 ms/örne… |
| 6,3 | README.md:239 | scripts/metrik_tablolari.py | uretildi | ….int8.onnx) \| 79,8 MB \| 6,3 ms (2,1 ms/örnek) \| 0,51… |
| 2,1 | README.md:239 | scripts/metrik_tablolari.py | uretildi | …nx) \| 79,8 MB \| 6,3 ms (2,1 ms/örnek) \| 0,5105 \| 0,6… |
| 0,5105 | README.md:239 | scripts/metrik_tablolari.py | uretildi | … 6,3 ms (2,1 ms/örnek) \| 0,5105 \| 0,673 / 0,739 \| 0,679 … |
| 0,673 | README.md:239 | scripts/metrik_tablolari.py | uretildi | …2,1 ms/örnek) \| 0,5105 \| 0,673 / 0,739 \| 0,679 \| 0,882 … |
| 0,739 | README.md:239 | scripts/metrik_tablolari.py | uretildi | …rnek) \| 0,5105 \| 0,673 / 0,739 \| 0,679 \| 0,882 \|… |
| 0,679 | README.md:239 | scripts/metrik_tablolari.py | uretildi | …0,5105 \| 0,673 / 0,739 \| 0,679 \| 0,882 \|… |
| 0,882 | README.md:239 | scripts/metrik_tablolari.py | uretildi | … 0,673 / 0,739 \| 0,679 \| 0,882 \|… |
| 38,4 | README.md:242 | int8_kazanc_mb = türetilmiş: fp32_mb − int8_mb | dogru | …int8 yalnızca 38,4 MB kazandırırken test … |
| 12,9 | README.md:242 | int8_f1_kaybi_puan = türetilmiş: (fp32_test_temiz_f1 − int8_test_temiz_f1) × 100 | dogru | … (temiz) makro F1'ini **12,9 puan**, Kırmızı recall'u… |
| 15,5 | README.md:242 | int8_kirmrec_kaybi_puan = türetilmiş: (fp32_test_temiz_kirmrec − int8_test_temiz_kirmrec) × 100 | dogru | …an**, Kırmızı recall'u **15,5 puan** düşürdü; bu yüzde… |
| 65,5 | README.md:242 | embedding_mb = clf4_onnx_olcum.json: embedding_mb | dogru | …ildi. Embedding tablosu (65,5 MB) dinamik nicemlemeden… |
| 255,2 | README.md:265 | apk_release_mb = android_apk.json: release_r8_mb | dogru | …boyutları: release APK **255,2 MB**, Google Play AAB **… |
| 193,8 | README.md:265 | aab_release_mb = android_apk.json: aab_r8_mb | dogru | … MB**, Google Play AAB **193,8 MB**, debug APK **287,8 … |
| 287,8 | README.md:265 | apk_debug_mb = android_apk.json: boyut_mb | dogru | …*193,8 MB**, debug APK **287,8 MB**. Ayrıntılar: [Andro… |
| 9,58 | README.md:295 | TÜİK 2025 | metrik degil | …deki 65 yaş üstü nüfus \| 9,58 milyon kişi \|… |
| 2,5 | README.md:296 | türetilmiş: docs/pazar_verileri.json | metrik degil | …d kullananlar \| yaklaşık 2,5 milyon kişi \|… |
| %1 | README.md:297 | ilk yıl hedefi, varsayım | metrik degil | …\| İlk yıl hedefi, SAM'in %1'i \| 25.000 ücretli abone… |
| 25.000 | README.md:297 | ilk yıl abone hedefi, varsayım | metrik degil | …ıl hedefi, SAM'in %1'i \| 25.000 ücretli abone \|… |
| 10.000 | README.md:327 | gelir senaryosu | metrik degil | …\| 10.000 abone \| 5,9 milyon TL \|… |
| 5,9 | README.md:327 | türetilmiş: 10.000 × 49 × 12 | metrik degil | …\| 10.000 abone \| 5,9 milyon TL \|… |
| 25.000 | README.md:328 | ilk yıl abone hedefi, varsayım | metrik degil | …\| **25.000 abone (ilk yıl hedefi)**… |
| 14,7 | README.md:328 | türetilmiş: 25.000 × 49 × 12 | metrik degil | …e (ilk yıl hedefi)** \| **14,7 milyon TL** \|… |
| 50.000 | README.md:329 | gelir senaryosu | metrik degil | …\| 50.000 abone \| 29,4 milyon TL \|… |
| 29,4 | README.md:329 | türetilmiş: 50.000 × 49 × 12 | metrik degil | …\| 50.000 abone \| 29,4 milyon TL \|… |
| %85 | README.md:387 | pilot hedefi | metrik degil | …ıcılığı yakalama \| en az %85 \|… |
| %10 | README.md:388 | pilot hedefi | metrik degil | … Yanlış alarm \| en fazla %10 \|… |
| %60 | README.md:389 | pilot hedefi | metrik degil | …ası soruya yanıt \| en az %60 \|… |
| %80 | README.md:390 | pilot hedefi | metrik degil | …dan kullanabilme \| en az %80 \|… |
| %70 | README.md:391 | pilot hedefi | metrik degil | … kullanıma devam \| en az %70 \|… |
| 2.0 | README.md:402 | lisans adi | metrik degil | … \| Ticari sürümde Apache-2.0 lisanslı modele geçiş \|… |
| 3.11 | README.md:408 | surum | metrik degil | …asaüstü demo için Python 3.11 veya üzeri yeterlidir; P… |
| 0.2 | README.md:433 | model adi | metrik degil | …i indirir: models/seda-v0.2/ (sherpa-onnx Türkçe ak… |
| 1.0 | README.md:433 | surum etiketi | metrik degil | …nnx/ (GitHub Release [v1.0-clf4](https://github.co… |
| 1.0 | README.md:433 | URL/baglanti | metrik degil | …_hackathon/releases/tag/v1.0-clf4) üzerinden model.o… |
| 127.0 | README.md:433 | URL/baglanti | metrik degil | …cab.txt). Demo **http://127.0.0.1:8765** adresinde açı… |
| 0.1 | README.md:433 | URL/baglanti | metrik degil | …t). Demo **http://127.0.0.1:8765** adresinde açılır.… |
| 0.2 | README.md:474 | model adi | metrik degil | …-onnx ile akışlı seda-v0.2, Türkçe normalizasyon v… |
| 0.2 | README.md:476 | model adi | metrik degil | …/gürültü kanalı → seda-v0.2 ile **0 hatayla** işlen… |
| %67,9 | README.md:486 | int8_test_temiz_kirmrec = clf4_onnx_int8_kiyas.json: test.temiz.bert.kirmizi_recall<br>serbest_dolrec = serbest_anlatim.json: clf4.recall_dolandirici | dogru | …atımda yakalama şimdiden %67,9'a iniyor. Gerçek yaşlı s… |
| 78,5 | README.md:488 | tab_a8_bosta_pss_mb = cihaz.json: olcumler.bosta_pss_mb | dogru | …tan uca çalışır (boşta **78,5 MB** PSS, seda-v0.2 yü… |
| 0.2 | README.md:488 | model adi | metrik degil | … **78,5 MB** PSS, seda-v0.2 yükleme **9,0 sn**, cl… |
| 9,0 | README.md:488 | tab_a8_asr_sn = cihaz.json: olcumler.asr_yukleme_sn | dogru | …S, seda-v0.2 yükleme **9,0 sn**, clf4 yeniden yük… |
| 6,47 | README.md:488 | tab_a8_clf4_sn = cihaz.json: olcumler.clf4_yeniden_yukleme_ve_cikarim_sn | dogru | …den yükleme ve çıkarım **6,47 sn**, tepe RSS **371,7 M… |
| 371,7 | README.md:488 | tab_a8_rss_mb = cihaz.json: olcumler.tepe_rss_mb | dogru | … **6,47 sn**, tepe RSS **371,7 MB**, **0** çökme). Tabl… |
| 2.0 | README.md:522 | lisans adi | metrik degil | …d ve belgeler:** [Apache-2.0](LICENSE).… |
| 0.2 | README.md:524 | model adi | metrik degil | …  - seda-v0.2 (atasoglu/seda-v0.2, … |
| 0.2 | README.md:524 | model adi | metrik degil | …a-v0.2 (atasoglu/seda-v0.2, Türkçe ASR): **CC-BY-S… |
| 4.0 | README.md:524 | lisans adi | metrik degil | … Türkçe ASR): **CC-BY-SA-4.0**. setup_demo.py ve a… |
| 2.0 | README.md:524 | lisans adi | metrik degil | …. Ticari faz için Apache-2.0 uyumlu bir ASR modeline … |
| 1.0 | README.md:525 | surum etiketi | metrik degil | …kları: GitHub Release [v1.0-clf4](https://github.co… |
| 1.0 | README.md:525 | URL/baglanti | metrik degil | …_hackathon/releases/tag/v1.0-clf4) üzerinden ayrı dağ… |
| 2.0 | README.md:526 | lisans adi | metrik degil | … - sherpa-onnx: Apache-2.0.… |
| 0.2 | docs/BASVURU_TASLAGI.md:13 | model adi | metrik degil | …kışlı Türkçe ASR (seda-v0.2, sherpa-onnx CPU) + çok… |
| 4.1 | docs/BASVURU_TASLAGI.md:52 | bolum basligi numarasi | metrik degil | …### 4.1. Veri Seti ve Sızıntısız… |
| 0.2 | docs/BASVURU_TASLAGI.md:58 | model adi | metrik degil | …tü kanalı → yerel seda-v0.2 ASR'dan geçirildi (**4,… |
| 4,58 | docs/BASVURU_TASLAGI.md:58 | ses_toplam_saat = ses_ozet.json: sure.toplam_saat | dogru | ….2 ASR'dan geçirildi (**4,58 saat** ses, ortalama WER… |
| %9,71 | docs/BASVURU_TASLAGI.md:58 | wer_ort = ses_ozet.json: wer_genel.ort | dogru | …at** ses, ortalama WER **%9,71**, medyan **%7,14**; 30 … |
| %7,14 | docs/BASVURU_TASLAGI.md:58 | wer_medyan = ses_ozet.json: wer_genel.medyan | dogru | … WER **%9,71**, medyan **%7,14**; 30 sn+ uzun kayıtlard… |
| %6,66 | docs/BASVURU_TASLAGI.md:58 | wer_30sn_ustu = ses_ozet.json: wer_uzunluk_dilimi.30sn+.ort | dogru | …n+ uzun kayıtlarda WER **%6,66**).… |
| 4.2 | docs/BASVURU_TASLAGI.md:60 | bolum basligi numarasi | metrik degil | …### 4.2. Sınıflandırıcı Sonuçlar… |
| %77,8 | docs/BASVURU_TASLAGI.md:61 | regex_val_fa = clf4_onnx_fp32_kiyas.json: val.asr.keywords.yanlis_alarm_orani<br>ms_test_f1_ort = clf4_multiseed.json: ozet.test.asr.makro_f1.ort | dogru | …al aramaların val'de **%77,8**, test'te **%66,7**'s… |
| %66,7 | docs/BASVURU_TASLAGI.md:61 | regex_test_fa = clf4_onnx_fp32_kiyas.json: test.asr.keywords.yanlis_alarm_orani<br>yarim_test_kirmrec = clf4_dilim.json: yarim_agiz.test.asr.yarim_agiz.bert.kirmizi_recall | dogru | …e **%77,8**, test'te **%66,7**'sinde yanlış alarm üre… |
| %9,7 | docs/BASVURU_TASLAGI.md:61 | wer_ort = ses_ozet.json: wer_genel.ort<br>regex_tm_fa = clf4_onnx_fp32_kiyas.json: test_model.asr.keywords.yanlis_alarm_orani | dogru | … üretir (test_model'de %9,7). Aynı kümelerde BERT (… |
| %0,0 | docs/BASVURU_TASLAGI.md:61 | fp32_tm_fa = clf4_onnx_fp32_kiyas.json: test_model.asr.bert.yanlis_alarm_orani<br>yeni_fa = test_yeni_senaryo.json: clf4.yanlis_alarm_orani<br>yarim_tm_fa = clf4_dilim.json: yarim_agiz.test_model.asr.yarim_agiz.bert.yanlis_alarm_orani<br>fp32_logit_farki = clf4_onnx_olcum.json: bicimler.fp32.maks_logit_farki_torch | dogru | …2) yanlış alarm oranı **%0,0–%6,3** aralığındadır (t… |
| %6,3 | docs/BASVURU_TASLAGI.md:61 | fp32_test_fa = clf4_onnx_fp32_kiyas.json: test.asr.bert.yanlis_alarm_orani | dogru | …anlış alarm oranı **%0,0–%6,3** aralığındadır (test:… |
| %6,3 | docs/BASVURU_TASLAGI.md:61 | fp32_test_fa = clf4_onnx_fp32_kiyas.json: test.asr.bert.yanlis_alarm_orani | dogru | …* aralığındadır (test: %6,3, test_model: %0,0).… |
| %0,0 | docs/BASVURU_TASLAGI.md:61 | fp32_tm_fa = clf4_onnx_fp32_kiyas.json: test_model.asr.bert.yanlis_alarm_orani<br>yeni_fa = test_yeni_senaryo.json: clf4.yanlis_alarm_orani<br>yarim_tm_fa = clf4_dilim.json: yarim_agiz.test_model.asr.yarim_agiz.bert.yanlis_alarm_orani<br>fp32_logit_farki = clf4_onnx_olcum.json: bicimler.fp32.maks_logit_farki_torch | dogru | …st: %6,3, test_model: %0,0).… |
| %94,9 | docs/BASVURU_TASLAGI.md:63 | ms_test_dolrec_ort = clf4_multiseed.json: ozet.test.asr.recall_dolandirici.ort | dogru | …R): Dolandırıcı recall **%94,9 ± 0,5**, Kırmızı recall … |
| 0,5 | docs/BASVURU_TASLAGI.md:63 | ms_test_dolrec_std = clf4_multiseed.json: ozet.test.asr.recall_dolandirici.std<br>serbest_f1 = serbest_anlatim.json: clf4.makro_f1 | dogru | …ndırıcı recall **%94,9 ± 0,5**, Kırmızı recall **%85,… |
| %85,7 | docs/BASVURU_TASLAGI.md:63 | fp32_test_kirmrec = clf4_onnx_fp32_kiyas.json: test.asr.bert.kirmizi_recall<br>ms_test_kirmrec_ort = clf4_multiseed.json: ozet.test.asr.kirmizi_recall.ort | dogru | … 0,5**, Kırmızı recall **%85,7 ± 1,0**, Makro F1 **0,77… |
| 1,0 | docs/BASVURU_TASLAGI.md:63 | fp32_tm_dolrec = clf4_onnx_fp32_kiyas.json: test_model.asr.bert.recall_dolandirici<br>regex_test_dolrec = clf4_onnx_fp32_kiyas.json: test.asr.keywords.recall_dolandirici<br>ms_test_kirmrec_std = clf4_multiseed.json: ozet.test.asr.kirmizi_recall.std<br>ms_tm_dolrec_ort = clf4_multiseed.json: ozet.test_model.asr.recall_dolandirici.ort<br>yeni_dolrec = test_yeni_senaryo.json: clf4.recall_dolandirici<br>acik_test_dolrec = clf4_dilim.json: yarim_agiz.test.asr.acik_cevap.bert.recall_dolandirici | dogru | …Kırmızı recall **%85,7 ± 1,0**, Makro F1 **0,778 ± 0,… |
| 0,778 | docs/BASVURU_TASLAGI.md:63 | regex_val_fa = clf4_onnx_fp32_kiyas.json: val.asr.keywords.yanlis_alarm_orani<br>ms_test_f1_ort = clf4_multiseed.json: ozet.test.asr.makro_f1.ort | dogru | …85,7 ± 1,0**, Makro F1 **0,778 ± 0,032** (seed=123 ON… |
| 0,032 | docs/BASVURU_TASLAGI.md:63 | ms_test_f1_std = clf4_multiseed.json: ozet.test.asr.makro_f1.std | dogru | …,0**, Makro F1 **0,778 ± 0,032** (seed=123 ONNX fp32… |
| 0,818 | docs/BASVURU_TASLAGI.md:63 | fp32_test_f1 = clf4_onnx_fp32_kiyas.json: test.asr.bert.makro_f1<br>fp32_tm_kurye_recall = clf4_onnx_fp32_kiyas.json: test_model.asr.bert.sinyal.kurye_teslim.recall | dogru | …d=123 ONNX fp32: **F1 0,818**, Kırmızı FA **%1,6**).… |
| %1,6 | docs/BASVURU_TASLAGI.md:63 | fp32_test_kirm_fa = clf4_onnx_fp32_kiyas.json: test.asr.bert.yanlis_alarm_kirmizi<br>ms_tm_dolrec_std = clf4_multiseed.json: ozet.test_model.asr.recall_dolandirici.std | dogru | …F1 0,818**, Kırmızı FA **%1,6**).… |
| %96,1 | docs/BASVURU_TASLAGI.md:64 | fp32_tm_dolrec = clf4_onnx_fp32_kiyas.json: test_model.asr.bert.recall_dolandirici<br>ms_tm_dolrec_ort = clf4_multiseed.json: ozet.test_model.asr.recall_dolandirici.ort | dogru | …R): Dolandırıcı recall **%96,1 ± 1,6**, Kırmızı recall … |
| 1,6 | docs/BASVURU_TASLAGI.md:64 | fp32_test_kirm_fa = clf4_onnx_fp32_kiyas.json: test.asr.bert.yanlis_alarm_kirmizi<br>ms_tm_dolrec_std = clf4_multiseed.json: ozet.test_model.asr.recall_dolandirici.std | dogru | …ndırıcı recall **%96,1 ± 1,6**, Kırmızı recall **%82,… |
| %82,9 | docs/BASVURU_TASLAGI.md:64 | fp32_tm_kirmrec = clf4_onnx_fp32_kiyas.json: test_model.asr.bert.kirmizi_recall<br>ms_tm_kirmrec_ort = clf4_multiseed.json: ozet.test_model.asr.kirmizi_recall.ort | dogru | … 1,6**, Kırmızı recall **%82,9 ± 2,3**, Yanlış alarm **… |
| 2,3 | docs/BASVURU_TASLAGI.md:64 | ms_tm_kirmrec_std = clf4_multiseed.json: ozet.test_model.asr.kirmizi_recall.std | dogru | …Kırmızı recall **%82,9 ± 2,3**, Yanlış alarm **%1,1 ±… |
| %1,1 | docs/BASVURU_TASLAGI.md:64 | ms_tm_fa_ort = clf4_multiseed.json: ozet.test_model.asr.yanlis_alarm_orani.ort | dogru | … ± 2,3**, Yanlış alarm **%1,1 ± 1,5** (seed=123: **%… |
| 1,5 | docs/BASVURU_TASLAGI.md:64 | ms_tm_fa_std = clf4_multiseed.json: ozet.test_model.asr.yanlis_alarm_orani.std | dogru | …*, Yanlış alarm **%1,1 ± 1,5** (seed=123: **%0,0**)… |
| %0,0 | docs/BASVURU_TASLAGI.md:64 | fp32_tm_fa = clf4_onnx_fp32_kiyas.json: test_model.asr.bert.yanlis_alarm_orani<br>yeni_fa = test_yeni_senaryo.json: clf4.yanlis_alarm_orani<br>yarim_tm_fa = clf4_dilim.json: yarim_agiz.test_model.asr.yarim_agiz.bert.yanlis_alarm_orani<br>fp32_logit_farki = clf4_onnx_olcum.json: bicimler.fp32.maks_logit_farki_torch | dogru | …1 ± 1,5** (seed=123: **%0,0**), Makro F1 **0,714 ± 0… |
| 0,714 | docs/BASVURU_TASLAGI.md:64 | fp32_tm_f1 = clf4_onnx_fp32_kiyas.json: test_model.asr.bert.makro_f1<br>ms_tm_f1_ort = clf4_multiseed.json: ozet.test_model.asr.makro_f1.ort<br>yarim_test_f1 = clf4_dilim.json: yarim_agiz.test.asr.yarim_agiz.bert.makro_f1 | dogru | …: **%0,0**), Makro F1 **0,714 ± 0,009**, kurye_teslim… |
| 0,009 | docs/BASVURU_TASLAGI.md:64 | ms_tm_f1_std = clf4_multiseed.json: ozet.test_model.asr.makro_f1.std | dogru | …0**), Makro F1 **0,714 ± 0,009**, kurye_teslim recall… |
| %82 | docs/BASVURU_TASLAGI.md:64 | fp32_test_f1 = clf4_onnx_fp32_kiyas.json: test.asr.bert.makro_f1<br>fp32_tm_kurye_recall = clf4_onnx_fp32_kiyas.json: test_model.asr.bert.sinyal.kurye_teslim.recall<br>serbest_regex_dolrec = serbest_anlatim.json: keywords.recall_dolandirici | dogru | … kurye_teslim recall **%82**.… |
| 0,875 | docs/BASVURU_TASLAGI.md:65 | yeni_f1 = test_yeni_senaryo.json: clf4.makro_f1 | dogru | …, 0/5 yanlış alarm, F1 **0,875**. Küme çok küçüktür.… |
| %67,9 | docs/BASVURU_TASLAGI.md:66 | int8_test_temiz_kirmrec = clf4_onnx_int8_kiyas.json: test.temiz.bert.kirmizi_recall<br>serbest_dolrec = serbest_anlatim.json: clf4.recall_dolandirici | dogru | … anlatımlarda yakalama **%67,9**'a düşer, yanlış alarm … |
| %22,7 | docs/BASVURU_TASLAGI.md:66 | serbest_fa = serbest_anlatim.json: clf4.yanlis_alarm_orani | dogru | …'a düşer, yanlış alarm **%22,7**'ye çıkar (regex: **%82… |
| %82,1 | docs/BASVURU_TASLAGI.md:66 | serbest_regex_dolrec = serbest_anlatim.json: keywords.recall_dolandirici | dogru | …2,7**'ye çıkar (regex: **%82,1** ve **%63,6**). Ayrıca … |
| %63,6 | docs/BASVURU_TASLAGI.md:66 | serbest_regex_fa = serbest_anlatim.json: keywords.yanlis_alarm_orani | dogru | …r (regex: **%82,1** ve **%63,6**). Ayrıca *"Bankadan ar… |
| %97,5 | docs/BASVURU_TASLAGI.md:67 | acik_test_dolrec = clf4_dilim.json: yarim_agiz.test.asr.acik_cevap.bert.recall_dolandirici | dogru | …ASR dolandırıcı recall **%97,5** (Kırmızı **%92,1**, F1… |
| %92,1 | docs/BASVURU_TASLAGI.md:67 | acik_test_kirmrec = clf4_dilim.json: yarim_agiz.test.asr.acik_cevap.bert.kirmizi_recall | dogru | …all **%97,5** (Kırmızı **%92,1**, F1 **0,845**); doland… |
| 0,845 | docs/BASVURU_TASLAGI.md:67 | acik_test_f1 = clf4_dilim.json: yarim_agiz.test.asr.acik_cevap.bert.makro_f1 | dogru | …(Kırmızı **%92,1**, F1 **0,845**); dolandırıcının telki… |
| %83,3 | docs/BASVURU_TASLAGI.md:67 | fp32_test_temiz_kirmrec = clf4_onnx_fp32_kiyas.json: test.temiz.bert.kirmizi_recall<br>yarim_test_dolrec = clf4_dilim.json: yarim_agiz.test.asr.yarim_agiz.bert.recall_dolandirici | dogru | …z*) dahi test ASR'de **%83,3** (F1 **0,714**), test_… |
| 0,714 | docs/BASVURU_TASLAGI.md:67 | fp32_tm_f1 = clf4_onnx_fp32_kiyas.json: test_model.asr.bert.makro_f1<br>ms_tm_f1_ort = clf4_multiseed.json: ozet.test_model.asr.makro_f1.ort<br>yarim_test_f1 = clf4_dilim.json: yarim_agiz.test.asr.yarim_agiz.bert.makro_f1 | dogru | … ASR'de **%83,3** (F1 **0,714**), test_model ASR'de … |
| %90,9 | docs/BASVURU_TASLAGI.md:67 | yarim_tm_dolrec = clf4_dilim.json: yarim_agiz.test_model.asr.yarim_agiz.bert.recall_dolandirici | dogru | …), test_model ASR'de **%90,9** (FA **%0,0**, F1 **0,5… |
| %0,0 | docs/BASVURU_TASLAGI.md:67 | fp32_tm_fa = clf4_onnx_fp32_kiyas.json: test_model.asr.bert.yanlis_alarm_orani<br>yeni_fa = test_yeni_senaryo.json: clf4.yanlis_alarm_orani<br>yarim_tm_fa = clf4_dilim.json: yarim_agiz.test_model.asr.yarim_agiz.bert.yanlis_alarm_orani<br>fp32_logit_farki = clf4_onnx_olcum.json: bicimler.fp32.maks_logit_farki_torch | dogru | … ASR'de **%90,9** (FA **%0,0**, F1 **0,565** vs regex… |
| 0,565 | docs/BASVURU_TASLAGI.md:67 | yarim_tm_f1 = clf4_dilim.json: yarim_agiz.test_model.asr.yarim_agiz.bert.makro_f1 | dogru | …0,9** (FA **%0,0**, F1 **0,565** vs regex **0,377**) ya… |
| 0,377 | docs/BASVURU_TASLAGI.md:67 | yarim_tm_regex_f1 = clf4_dilim.json: yarim_agiz.test_model.asr.yarim_agiz.keywords.makro_f1 | dogru | … F1 **0,565** vs regex **0,377**) yakalama sağlanır.… |
| 4.3 | docs/BASVURU_TASLAGI.md:69 | bolum basligi numarasi | metrik degil | …### 4.3. Cihaz İçi Optimizasyon … |
| 79,8 | docs/BASVURU_TASLAGI.md:70 | int8_mb = clf4_onnx_olcum.json: bicimler.int8.boyut_mb | dogru | …nt8 MatMul nicemlemesi (79,8 MB) yalnızca 38,4 MB yer… |
| 38,4 | docs/BASVURU_TASLAGI.md:70 | int8_kazanc_mb = türetilmiş: fp32_mb − int8_mb | dogru | …emesi (79,8 MB) yalnızca 38,4 MB yer kazandırırken (em… |
| 65,5 | docs/BASVURU_TASLAGI.md:70 | embedding_mb = clf4_onnx_olcum.json: embedding_mb | dogru | …ırken (embedding tablosu 65,5 MB sabit kaldığı için) … |
| 12,9 | docs/BASVURU_TASLAGI.md:70 | int8_f1_kaybi_puan = türetilmiş: (fp32_test_temiz_f1 − int8_test_temiz_f1) × 100 | dogru | …st temiz makro F1'ini **12,9 puan** (0,802 → 0,673)… |
| 0,802 | docs/BASVURU_TASLAGI.md:70 | fp32_test_temiz_f1 = clf4_onnx_fp32_kiyas.json: test.temiz.bert.makro_f1 | dogru | …o F1'ini **12,9 puan** (0,802 → 0,673), Kırmızı recal… |
| 0,673 | docs/BASVURU_TASLAGI.md:70 | int8_test_temiz_f1 = clf4_onnx_int8_kiyas.json: test.temiz.bert.makro_f1 | dogru | … **12,9 puan** (0,802 → 0,673), Kırmızı recall'u **15… |
| 15,5 | docs/BASVURU_TASLAGI.md:70 | int8_kirmrec_kaybi_puan = türetilmiş: (fp32_test_temiz_kirmrec − int8_test_temiz_kirmrec) × 100 | dogru | …73), Kırmızı recall'u **15,5 puan** (0,833 → 0,679)… |
| 0,833 | docs/BASVURU_TASLAGI.md:70 | fp32_test_temiz_kirmrec = clf4_onnx_fp32_kiyas.json: test.temiz.bert.kirmizi_recall<br>yarim_test_dolrec = clf4_dilim.json: yarim_agiz.test.asr.yarim_agiz.bert.recall_dolandirici | dogru | …recall'u **15,5 puan** (0,833 → 0,679) düşürdü. **fp… |
| 0,679 | docs/BASVURU_TASLAGI.md:70 | int8_test_temiz_kirmrec = clf4_onnx_int8_kiyas.json: test.temiz.bert.kirmizi_recall<br>serbest_dolrec = serbest_anlatim.json: clf4.recall_dolandirici | dogru | … **15,5 puan** (0,833 → 0,679) düşürdü. **fp32 ONNX… |
| 118,2 | docs/BASVURU_TASLAGI.md:70 | fp32_mb = clf4_onnx_olcum.json: bicimler.fp32.boyut_mb | dogru | …p32 ONNX (model.onnx, 118,2 MB)** PyTorch'a göre **0… |
| 0,0000 | docs/BASVURU_TASLAGI.md:70 | fp32_tm_fa = clf4_onnx_fp32_kiyas.json: test_model.asr.bert.yanlis_alarm_orani<br>yeni_fa = test_yeni_senaryo.json: clf4.yanlis_alarm_orani<br>yarim_tm_fa = clf4_dilim.json: yarim_agiz.test_model.asr.yarim_agiz.bert.yanlis_alarm_orani<br>fp32_logit_farki = clf4_onnx_olcum.json: bicimler.fp32.maks_logit_farki_torch | dogru | …2 MB)** PyTorch'a göre **0,0000 logit farkıyla** çalıştı… |
| 8,9 | docs/BASVURU_TASLAGI.md:70 | fp32_ms_batch = clf4_onnx_olcum.json: bicimler.fp32.ms_batch | dogru | … makinesi CPU'sunda süre 8,9 ms / batch(3) (~3,0 ms/ö… |
| 3,0 | docs/BASVURU_TASLAGI.md:70 | fp32_ms_ornek = clf4_onnx_olcum.json: bicimler.fp32.ms_ornek | dogru | …süre 8,9 ms / batch(3) (~3,0 ms/örnek) ölçüldü ([clf4… |
| 371,7 | docs/BASVURU_TASLAGI.md:70 | tab_a8_rss_mb = cihaz.json: olcumler.tepe_rss_mb | dogru | …LRU=1) ile tepe bellek **371,7 MB** RSS düzeyinde doğru… |
| 118,2 | docs/BASVURU_TASLAGI.md:75 | scripts/metrik_tablolari.py | uretildi | … fp32 (model.onnx) \| 118,2 MB \| 8,9 ms (3,0 ms/örne… |
| 8,9 | docs/BASVURU_TASLAGI.md:75 | scripts/metrik_tablolari.py | uretildi | …odel.onnx) \| 118,2 MB \| 8,9 ms (3,0 ms/örnek) \| 0,00… |
| 3,0 | docs/BASVURU_TASLAGI.md:75 | scripts/metrik_tablolari.py | uretildi | …x) \| 118,2 MB \| 8,9 ms (3,0 ms/örnek) \| 0,0000 \| 0,8… |
| 0,0000 | docs/BASVURU_TASLAGI.md:75 | scripts/metrik_tablolari.py | uretildi | … 8,9 ms (3,0 ms/örnek) \| 0,0000 \| 0,802 / 0,818 \| 0,833 … |
| 0,802 | docs/BASVURU_TASLAGI.md:75 | scripts/metrik_tablolari.py | uretildi | …3,0 ms/örnek) \| 0,0000 \| 0,802 / 0,818 \| 0,833 \| 0,961 … |
| 0,818 | docs/BASVURU_TASLAGI.md:75 | scripts/metrik_tablolari.py | uretildi | …rnek) \| 0,0000 \| 0,802 / 0,818 \| 0,833 \| 0,961 \|… |
| 0,833 | docs/BASVURU_TASLAGI.md:75 | scripts/metrik_tablolari.py | uretildi | …0,0000 \| 0,802 / 0,818 \| 0,833 \| 0,961 \|… |
| 0,961 | docs/BASVURU_TASLAGI.md:75 | scripts/metrik_tablolari.py | uretildi | … 0,802 / 0,818 \| 0,833 \| 0,961 \|… |
| 79,8 | docs/BASVURU_TASLAGI.md:76 | scripts/metrik_tablolari.py | uretildi | …8 (model.int8.onnx) \| 79,8 MB \| 6,3 ms (2,1 ms/örne… |
| 6,3 | docs/BASVURU_TASLAGI.md:76 | scripts/metrik_tablolari.py | uretildi | ….int8.onnx) \| 79,8 MB \| 6,3 ms (2,1 ms/örnek) \| 0,51… |
| 2,1 | docs/BASVURU_TASLAGI.md:76 | scripts/metrik_tablolari.py | uretildi | …nx) \| 79,8 MB \| 6,3 ms (2,1 ms/örnek) \| 0,5105 \| 0,6… |
| 0,5105 | docs/BASVURU_TASLAGI.md:76 | scripts/metrik_tablolari.py | uretildi | … 6,3 ms (2,1 ms/örnek) \| 0,5105 \| 0,673 / 0,739 \| 0,679 … |
| 0,673 | docs/BASVURU_TASLAGI.md:76 | scripts/metrik_tablolari.py | uretildi | …2,1 ms/örnek) \| 0,5105 \| 0,673 / 0,739 \| 0,679 \| 0,882 … |
| 0,739 | docs/BASVURU_TASLAGI.md:76 | scripts/metrik_tablolari.py | uretildi | …rnek) \| 0,5105 \| 0,673 / 0,739 \| 0,679 \| 0,882 \|… |
| 0,679 | docs/BASVURU_TASLAGI.md:76 | scripts/metrik_tablolari.py | uretildi | …0,5105 \| 0,673 / 0,739 \| 0,679 \| 0,882 \|… |
| 0,882 | docs/BASVURU_TASLAGI.md:76 | scripts/metrik_tablolari.py | uretildi | … 0,673 / 0,739 \| 0,679 \| 0,882 \|… |
| 4.4 | docs/BASVURU_TASLAGI.md:79 | bolum basligi numarasi | metrik degil | …### 4.4. Gizlilik ve Güvenlik (P… |
| 5.1 | docs/BASVURU_TASLAGI.md:88 | bolum basligi numarasi | metrik degil | …### 5.1. Birim Ekonomi (Neden Öl… |
| 5.2 | docs/BASVURU_TASLAGI.md:91 | bolum basligi numarasi | metrik degil | …### 5.2. Turkcell Ekosistem Ente… |
| 4,58 | docs/BASVURU_TASLAGI.md:106 | ses_toplam_saat = ses_ozet.json: sure.toplam_saat | dogru | …2026** \| Sentetik veri & 4,58 saat telefon-kanalı ASR … |
| 4.1 | docs/BASVURU_TASLAGI.md:106 | uygulama surum etiketi | metrik degil | …el, canlı demo, Android V4.1 (çağrı + SMS + URL + Aka… |
| 371,7 | docs/BASVURU_TASLAGI.md:106 | tab_a8_rss_mb = cihaz.json: olcumler.tepe_rss_mb | dogru | …Samsung Galaxy Tab A8 (**371,7 MB** tepe RSS) cihaz ölç… |
| 255,2 | docs/BASVURU_TASLAGI.md:108 | apk_release_mb = android_apk.json: release_r8_mb | dogru | …boyut küçültme (R8 APK **255,2 MB**, AAB **193,8 MB**),… |
| 193,8 | docs/BASVURU_TASLAGI.md:108 | aab_release_mb = android_apk.json: aab_r8_mb | dogru | … APK **255,2 MB**, AAB **193,8 MB**), 20 aileyle 4 haft… |
| 2.0 | docs/BASVURU_TASLAGI.md:109 | lisans adi | metrik degil | …i teknik dosyası, Apache-2.0 konuşma modeline geçiş v… |
| %66,7 | docs/BASVURU_TASLAGI.md:122 | regex_test_fa = clf4_onnx_fp32_kiyas.json: test.asr.keywords.yanlis_alarm_orani<br>yarim_test_kirmrec = clf4_dilim.json: yarim_agiz.test.asr.yarim_agiz.bert.kirmizi_recall | dogru | …py) normal aramaların **%66,7**'sinde yanlış alarm (%3… |
| %36,5 | docs/BASVURU_TASLAGI.md:122 | regex_test_kirm_fa = clf4_onnx_fp32_kiyas.json: test.asr.keywords.yanlis_alarm_kirmizi | dogru | …,7**'sinde yanlış alarm (%36,5 Kırmızı) verirken BERT y… |
| %6,3 | docs/BASVURU_TASLAGI.md:122 | fp32_test_fa = clf4_onnx_fp32_kiyas.json: test.asr.bert.yanlis_alarm_orani | dogru | …ERT yanlış alarm oranı **%6,3** (Kırmızı %1,6). Çünkü … |
| %1,6 | docs/BASVURU_TASLAGI.md:122 | fp32_test_kirm_fa = clf4_onnx_fp32_kiyas.json: test.asr.bert.yanlis_alarm_kirmizi<br>ms_tm_dolrec_std = clf4_multiseed.json: ozet.test_model.asr.recall_dolandirici.std | dogru | … oranı **%6,3** (Kırmızı %1,6). Çünkü meşru banka aram… |
| %83,3 | docs/BASVURU_TASLAGI.md:124 | fp32_test_temiz_kirmrec = clf4_onnx_fp32_kiyas.json: test.temiz.bert.kirmizi_recall<br>yarim_test_dolrec = clf4_dilim.json: yarim_agiz.test.asr.yarim_agiz.bert.recall_dolandirici | dogru | …) görülmemiş ailelerde **%83,3**, görülmemiş modelde **… |
| %90,9 | docs/BASVURU_TASLAGI.md:124 | yarim_tm_dolrec = clf4_dilim.json: yarim_agiz.test_model.asr.yarim_agiz.bert.recall_dolandirici | dogru | …**, görülmemiş modelde **%90,9** dolandırıcılığı yakalı… |
| %66,7 | docs/BASVURU_TASLAGI.md:124 | regex_test_fa = clf4_onnx_fp32_kiyas.json: test.asr.keywords.yanlis_alarm_orani<br>yarim_test_kirmrec = clf4_dilim.json: yarim_agiz.test.asr.yarim_agiz.bert.kirmizi_recall | dogru | … Kırmızı recall düşüyor (%66,7 / %57,1). Bu, gerçek kul… |
| %57,1 | docs/BASVURU_TASLAGI.md:124 | yarim_tm_kirmrec = clf4_dilim.json: yarim_agiz.test_model.asr.yarim_agiz.bert.kirmizi_recall | dogru | … recall düşüyor (%66,7 / %57,1). Bu, gerçek kullanıcı t… |
| %9,71 | docs/BASVURU_TASLAGI.md:126 | wer_ort = ses_ozet.json: wer_genel.ort | dogru | … gerçektir (ortalama WER %9,71). Kendi zorlayıcı testim… |
| %67,9 | docs/BASVURU_TASLAGI.md:126 | int8_test_temiz_kirmrec = clf4_onnx_int8_kiyas.json: test.temiz.bert.kirmizi_recall<br>serbest_dolrec = serbest_anlatim.json: clf4.recall_dolandirici | dogru | … 50 anlatımda yakalama **%67,9**'a indi. Bu yüzden Ocak… |
| 38,4 | docs/BASVURU_TASLAGI.md:128 | int8_kazanc_mb = türetilmiş: fp32_mb − int8_mb | dogru | … Dinamik int8 yalnızca 38,4 MB yer kazandırırken te… |
| 12,9 | docs/BASVURU_TASLAGI.md:128 | int8_f1_kaybi_puan = türetilmiş: (fp32_test_temiz_f1 − int8_test_temiz_f1) × 100 | dogru | …st (temiz) makro F1'ini 12,9 puan, Kırmızı recall'u 1… |
| 15,5 | docs/BASVURU_TASLAGI.md:128 | int8_kirmrec_kaybi_puan = türetilmiş: (fp32_test_temiz_kirmrec − int8_test_temiz_kirmrec) × 100 | dogru | …9 puan, Kırmızı recall'u 15,5 puan düşürdü. fp32 PyT… |
| 0,0000 | docs/BASVURU_TASLAGI.md:128 | fp32_tm_fa = clf4_onnx_fp32_kiyas.json: test_model.asr.bert.yanlis_alarm_orani<br>yeni_fa = test_yeni_senaryo.json: clf4.yanlis_alarm_orani<br>yarim_tm_fa = clf4_dilim.json: yarim_agiz.test_model.asr.yarim_agiz.bert.yanlis_alarm_orani<br>fp32_logit_farki = clf4_onnx_olcum.json: bicimler.fp32.maks_logit_farki_torch | dogru | …ıyı veriyor (logit farkı 0,0000).… |
| 0.2 | docs/BASVURU_TASLAGI.md:129 | model adi | metrik degil | …8. **"seda-v0.2 CC-BY-SA-4.0 lisanslı; … |
| 4.0 | docs/BASVURU_TASLAGI.md:129 | lisans adi | metrik degil | … **"seda-v0.2 CC-BY-SA-4.0 lisanslı; ticari ürün/ya… |
| 2.0 | docs/BASVURU_TASLAGI.md:130 | lisans adi | metrik degil | …ari faza geçerken Apache-2.0 lisanslı seda-v0.1 vey… |
| 0.1 | docs/BASVURU_TASLAGI.md:130 | model adi | metrik degil | …ache-2.0 lisanslı seda-v0.1 veya kendi izinli Türkç… |
| %82,5 | docs/SUNUM_VE_VIDEO_SENARYOSU.md:12 | EGM verisi, Çalışkan 2025 | metrik degil | …ı mağdur sayısı üç yılda %82,5 arttı; yalnız yaşayan 65… |
| 0.2 | docs/SUNUM_VE_VIDEO_SENARYOSU.md:14 | model adi | metrik degil | …lityService yok. seda-v0.2 (sherpa-onnx) + turkis… |
| %66,7 | docs/SUNUM_VE_VIDEO_SENARYOSU.md:15 | regex_test_fa = clf4_onnx_fp32_kiyas.json: test.asr.keywords.yanlis_alarm_orani<br>yarim_test_kirmrec = clf4_dilim.json: yarim_agiz.test.asr.yarim_agiz.bert.kirmizi_recall | dogru | …regex meşru aramaların **%66,7**'sinde yanlış alarm (%3… |
| %36,5 | docs/SUNUM_VE_VIDEO_SENARYOSU.md:15 | regex_test_kirm_fa = clf4_onnx_fp32_kiyas.json: test.asr.keywords.yanlis_alarm_kirmizi | dogru | …,7**'sinde yanlış alarm (%36,5 Kırmızı) üretir; Uyanık … |
| %6,3 | docs/SUNUM_VE_VIDEO_SENARYOSU.md:15 | fp32_test_fa = clf4_onnx_fp32_kiyas.json: test.asr.bert.yanlis_alarm_orani | dogru | …bağlamı anlayarak bunu **%6,3**'e (Kırmızı %1,6) indir… |
| %1,6 | docs/SUNUM_VE_VIDEO_SENARYOSU.md:15 | fp32_test_kirm_fa = clf4_onnx_fp32_kiyas.json: test.asr.bert.yanlis_alarm_kirmizi<br>ms_tm_dolrec_std = clf4_multiseed.json: ozet.test_model.asr.recall_dolandirici.std | dogru | …bunu **%6,3**'e (Kırmızı %1,6) indirir. \| eval/grafik… |
| 4,58 | docs/SUNUM_VE_VIDEO_SENARYOSU.md:16 | ses_toplam_saat = ses_ozet.json: sure.toplam_saat | dogru | …ıklılık** \| 1099 kayıt / 4,58 saat telefon-kanalı ASR … |
| %9,71 | docs/SUNUM_VE_VIDEO_SENARYOSU.md:16 | wer_ort = ses_ozet.json: wer_genel.ort | dogru | …kanalı ASR (ortalama WER %9,71). Görülmemiş senaryo ve … |
| %67,9 | docs/SUNUM_VE_VIDEO_SENARYOSU.md:16 | int8_test_temiz_kirmrec = clf4_onnx_int8_kiyas.json: test.temiz.bert.kirmizi_recall<br>serbest_dolrec = serbest_anlatim.json: clf4.recall_dolandirici | dogru | …üşen başarım (yakalama **%67,9**, yanlış alarm **%22,7*… |
| %22,7 | docs/SUNUM_VE_VIDEO_SENARYOSU.md:16 | serbest_fa = serbest_anlatim.json: clf4.yanlis_alarm_orani | dogru | …*%67,9**, yanlış alarm **%22,7**) + kaçamak (*yarım ağı… |
| 371,7 | docs/SUNUM_VE_VIDEO_SENARYOSU.md:18 | tab_a8_rss_mb = cihaz.json: olcumler.tepe_rss_mb | dogru | …Samsung Galaxy Tab A8 (**371,7 MB** tepe RSS) ölçümü. H… |
| 0.2 | docs/SUNUM_VE_VIDEO_SENARYOSU.md:24 | model adi | metrik degil | … **"Gerçek Model • seda-v0.2 + ONNX fp32"** etiketiyl… |
| 0.2 | docs/SUNUM_VE_VIDEO_SENARYOSU.md:32 | model adi | metrik degil | … *(Gerçek Model — seda-v0.2 + ONNX fp32)*… |
| 0.2 | docs/SUNUM_VE_VIDEO_SENARYOSU.md:34 | model adi | metrik degil | …- Gerçek seda-v0.2 yazıya döker → gerçek … |
| %94,2 | docs/SUNUM_VE_VIDEO_SENARYOSU.md:37 | fp32_test_dolrec = clf4_onnx_fp32_kiyas.json: test.asr.bert.recall_dolandirici | dogru | …iş senaryolarda yakalama %94,2, yanlış alarm %6,3"* (an… |
| %6,3 | docs/SUNUM_VE_VIDEO_SENARYOSU.md:37 | fp32_test_fa = clf4_onnx_fp32_kiyas.json: test.asr.bert.yanlis_alarm_orani | dogru | …lama %94,2, yanlış alarm %6,3"* (anahtar kelime yöntem… |
| %66,7 | docs/SUNUM_VE_VIDEO_SENARYOSU.md:37 | regex_test_fa = clf4_onnx_fp32_kiyas.json: test.asr.keywords.yanlis_alarm_orani<br>yarim_test_kirmrec = clf4_dilim.json: yarim_agiz.test.asr.yarim_agiz.bert.kirmizi_recall | dogru | … yönteminde yanlış alarm %66,7).… |
| 0.2 | android/README.md:11 | model adi | metrik degil | …on → sherpa-onnx (seda-v0.2) akışlı ASR → ONNX Runt… |
| 0.2 | android/README.md:20 | model adi | metrik degil | …ad_models --models seda-v0.2… |
| 0.2 | android/README.md:30 | model adi | metrik degil | …- Lisans: seda-v0.2 CC-BY-SA-4.0 (atıf + ayn… |
| 4.0 | android/README.md:30 | lisans adi | metrik degil | …sans: seda-v0.2 CC-BY-SA-4.0 (atıf + aynı lisans şart… |
| 2.0 | android/README.md:30 | lisans adi | metrik degil | …rtı), sherpa-onnx Apache-2.0.… |
| 0.0635 | docs/basvuru_metinleri.md:7 | fp32_test_fa = clf4_onnx_fp32_kiyas.json: test.asr.bert.yanlis_alarm_orani | dogru | …> yüzde, 1 basamak      (0.0635 -> %6,3)… |
| %6,3 | docs/basvuru_metinleri.md:7 | fp32_test_fa = clf4_onnx_fp32_kiyas.json: test.asr.bert.yanlis_alarm_orani | dogru | … basamak      (0.0635 -> %6,3)… |
| 0.8182 | docs/basvuru_metinleri.md:9 | fp32_test_f1 = clf4_onnx_fp32_kiyas.json: test.asr.bert.makro_f1<br>fp32_tm_kurye_recall = clf4_onnx_fp32_kiyas.json: test_model.asr.bert.sinyal.kurye_teslim.recall | dogru | …> ondalık, 3 basamak    (0.8182 -> 0,818)… |
| 0,818 | docs/basvuru_metinleri.md:9 | fp32_test_f1 = clf4_onnx_fp32_kiyas.json: test.asr.bert.makro_f1<br>fp32_tm_kurye_recall = clf4_onnx_fp32_kiyas.json: test_model.asr.bert.sinyal.kurye_teslim.recall | dogru | … 3 basamak    (0.8182 -> 0,818)… |
| 118.2 | docs/basvuru_metinleri.md:11 | fp32_mb = clf4_onnx_olcum.json: bicimler.fp32.boyut_mb | dogru | …> ondalık, 1 basamak    (118.2 -> 118,2)… |
| 118,2 | docs/basvuru_metinleri.md:11 | fp32_mb = clf4_onnx_olcum.json: bicimler.fp32.boyut_mb | dogru | …, 1 basamak    (118.2 -> 118,2)… |
| %94,9 | docs/basvuru_metinleri.md:12 | ms_test_dolrec_ort = clf4_multiseed.json: ozet.test.asr.recall_dolandirici.ort | dogru | …td (ad_ort / ad_std)  -> %94,9 ± 0,5… |
| 0,5 | docs/basvuru_metinleri.md:12 | ms_test_dolrec_std = clf4_multiseed.json: ozet.test.asr.recall_dolandirici.std<br>serbest_f1 = serbest_anlatim.json: clf4.makro_f1 | dogru | …rt / ad_std)  -> %94,9 ± 0,5… |
| 4.1 | docs/basvuru_metinleri.md:27 | uygulama surum etiketi | metrik degil | …- Cemal Yasa: Android V4.1 uygulaması, çağrı/SMS/ba… |
| 63.021 | docs/basvuru_metinleri.md:46 | EGM verisi, Çalışkan 2025 | metrik degil | … göre 2020-2023 arasında 63.021 kişi telefonla dolandırı… |
| 11.048 | docs/basvuru_metinleri.md:46 | EGM verisi, Çalışkan 2025 | metrik degil | …dı; yıllık mağdur sayısı 11.048'den 20.166'ya çıkarak %8… |
| 20.166 | docs/basvuru_metinleri.md:46 | EGM verisi, Çalışkan 2025 | metrik degil | …mağdur sayısı 11.048'den 20.166'ya çıkarak %82,5 arttı. … |
| %82,5 | docs/basvuru_metinleri.md:46 | EGM verisi, Çalışkan 2025 | metrik degil | …48'den 20.166'ya çıkarak %82,5 arttı. Mağdurların 5.844… |
| 5.844 | docs/basvuru_metinleri.md:46 | EGM verisi, Çalışkan 2025 | metrik degil | …%82,5 arttı. Mağdurların 5.844'ü 65+ yaştaydı (Çalışkan… |
| %20,5 | docs/basvuru_metinleri.md:46 | TÜİK 2025 | metrik degil | …e'de 65+ nüfus beş yılda %20,5 artışla 9,58 milyona ula… |
| 9,58 | docs/basvuru_metinleri.md:46 | TÜİK 2025 | metrik degil | … beş yılda %20,5 artışla 9,58 milyona ulaştı ve %62,1'… |
| %62,1 | docs/basvuru_metinleri.md:46 | TÜİK 2025 (100 - 37,9) | metrik degil | …a 9,58 milyona ulaştı ve %62,1'i çocuklarıyla aynı evde… |
| 0.2 | docs/basvuru_metinleri.md:79 | model adi | metrik degil | …çe konuşma tanıma (seda-v0.2 Zipformer, sherpa-onnx, … |
| 1.22 | docs/basvuru_metinleri.md:82 | surum | metrik degil | …ck Compose, ONNX Runtime 1.22 (16 KB sayfa uyumlu); ve… |
| 2,5 | docs/basvuru_metinleri.md:82 | cihaz kullanilabilir RAM sinifi | metrik degil | …alaxy Tab A8'de (ARM64, ~2,5 GB kullanılabilir RAM) t… |
| 0.2 | docs/basvuru_metinleri.md:91 | model adi | metrik degil | …ı çağrı testi; (5) seda-v0.2 CC-BY-SA lisansı → ticar… |
| 2.0 | docs/basvuru_metinleri.md:91 | lisans adi | metrik degil | … → ticari sürümde Apache-2.0 modele geçiş.… |
| 9,58 | docs/basvuru_metinleri.md:99 | TÜİK 2025 | metrik degil | …- TAM: Türkiye'deki 9,58 milyon 65+ birey (TÜİK, … |
| %62,9 | docs/basvuru_metinleri.md:100 | TÜİK 2025 | metrik degil | …- SAM: 65-74 yaşta (%62,9), internet (%53,2) ve An… |
| %53,2 | docs/basvuru_metinleri.md:100 | TÜİK BT Kullanım | metrik degil | …yaşta (%62,9), internet (%53,2) ve Android (~%76,8, Sta… |
| %76,8 | docs/basvuru_metinleri.md:100 | StatCounter Ekim 2026 | metrik degil | …net (%53,2) ve Android (~%76,8, StatCounter Ekim 2026) … |
| 2,5 | docs/basvuru_metinleri.md:100 | türetilmiş: docs/pazar_verileri.json | metrik degil | … 2026) kullanan yaklaşık 2,5 milyon kişi (75+ dahil d… |
| %1 | docs/basvuru_metinleri.md:101 | ilk yıl hedefi, varsayım | metrik degil | …İlk yıl hedefimiz SAM'in %1'i, yani 25.000 ücretli a… |
| 25.000 | docs/basvuru_metinleri.md:101 | ilk yıl abone hedefi, varsayım | metrik degil | …efimiz SAM'in %1'i, yani 25.000 ücretli aile abonesi (va… |
| 25.000 | docs/basvuru_metinleri.md:110 | ilk yıl abone hedefi, varsayım | metrik degil | …ği pilotta ölçülecektir. 25.000 abonede yıllık brüt geli… |
| 14,7 | docs/basvuru_metinleri.md:110 | türetilmiş: 25.000 × 49 × 12 | metrik degil | …llık brüt gelir yaklaşık 14,7 milyon TL'dir (operatör … |
| 4.1 | docs/basvuru_metinleri.md:115 | uygulama surum etiketi | metrik degil | … prototip (MVP: Android V4.1 ve çevrimdışı masaüstü d… |
| 4.1 | docs/basvuru_metinleri.md:119 | uygulama surum etiketi | metrik degil | …- Android V4.1 uygulaması: 3 katmanlı ç… |
| %85 | docs/basvuru_metinleri.md:128 | pilot hedefi | metrik degil | …: Gerçek seste yakalama ≥%85, yanlış alarm ≤%10, çağr… |
| %10 | docs/basvuru_metinleri.md:128 | pilot hedefi | metrik degil | …lama ≥%85, yanlış alarm ≤%10, çağrı sonrası soruya ya… |
| %60 | docs/basvuru_metinleri.md:128 | pilot hedefi | metrik degil | …rı sonrası soruya yanıt ≥%60, sonuç süresi ≤5 sn, yar… |
| %80 | docs/basvuru_metinleri.md:128 | pilot hedefi | metrik degil | … sn, yardımsız kullanım ≥%80, 4. hafta devam ≥%70. Eş… |
| %70 | docs/basvuru_metinleri.md:128 | pilot hedefi | metrik degil | …ım ≥%80, 4. hafta devam ≥%70. Eşik kalibrasyonunda ve… |
| 2.0 | docs/basvuru_metinleri.md:133 | lisans adi | metrik degil | …paket küçültme ve Apache-2.0 konuşma modeline geçiş (… |
| 4.1 | docs/ANDROID_VE_CIHAZ_DOGRULAMA.md:1 | uygulama surum etiketi | metrik degil | …# Uyanık Android V4.1 — Mimari, Otomatik Testl… |
| 0.2 | docs/ANDROID_VE_CIHAZ_DOGRULAMA.md:11 | model adi | metrik degil | … RAM'de işleyerek seda-v0.2 (sherpa-onnx) ile yazıy… |
| %100 | docs/ANDROID_VE_CIHAZ_DOGRULAMA.md:18 | erisilebilirlik yazi tipi olcekleri | metrik degil | …okuyucu semantikleri ve %100 / %150 / %200 yazı tipi… |
| %150 | docs/ANDROID_VE_CIHAZ_DOGRULAMA.md:18 | erisilebilirlik yazi tipi olcekleri | metrik degil | … semantikleri ve %100 / %150 / %200 yazı tipi ölçeği… |
| %200 | docs/ANDROID_VE_CIHAZ_DOGRULAMA.md:18 | erisilebilirlik yazi tipi olcekleri | metrik degil | …ikleri ve %100 / %150 / %200 yazı tipi ölçeği uyumu.… |
| 4.1 | docs/ANDROID_VE_CIHAZ_DOGRULAMA.md:24 | uygulama surum etiketi | metrik degil | …i ve Derleme Çıktıları (V4.1)… |
| 255,2 | docs/ANDROID_VE_CIHAZ_DOGRULAMA.md:32 | apk_release_mb = android_apk.json: release_r8_mb | dogru | …K (R8 küçültülmüş)** \| **255,2 MB** \| minifyReleaseWit… |
| 0.2 | docs/ANDROID_VE_CIHAZ_DOGRULAMA.md:32 | model adi | metrik degil | … + clf4 fp32 + seda-v0.2) \|… |
| 193,8 | docs/ANDROID_VE_CIHAZ_DOGRULAMA.md:33 | aab_release_mb = android_apk.json: aab_r8_mb | dogru | …e App Bundle (AAB)** \| **193,8 MB** \| Cihaz mimarisine … |
| 287,8 | docs/ANDROID_VE_CIHAZ_DOGRULAMA.md:34 | apk_debug_mb = android_apk.json: boyut_mb | dogru | …\| **CI Debug APK** \| **287,8 MB** \| GitHub Actions çı… |
| 2,5 | docs/ANDROID_VE_CIHAZ_DOGRULAMA.md:40 | cihaz kullanilabilir RAM sinifi | metrik degil | …, Android 14 / SDK 34, ~2,5 GB kullanılabilir RAM).… |
| 0.2 | docs/ANDROID_VE_CIHAZ_DOGRULAMA.md:42 | model adi | metrik degil | …şaltma) sayesinde seda-v0.2 ASR ve clf4 ONNX fp32… |
| 371,7 | docs/ANDROID_VE_CIHAZ_DOGRULAMA.md:42 | tab_a8_rss_mb = cihaz.json: olcumler.tepe_rss_mb | dogru | …e RSS bellek kullanımı **371,7 MB (~372 MB)** düzeyinde… |
| 78,5 | docs/ANDROID_VE_CIHAZ_DOGRULAMA.md:43 | tab_a8_bosta_pss_mb = cihaz.json: olcumler.bosta_pss_mb | dogru | …s, boşta Koruma ekranı 78,5 MB PSS, seda-v0.2 ilk… |
| 0.2 | docs/ANDROID_VE_CIHAZ_DOGRULAMA.md:43 | model adi | metrik degil | …nı 78,5 MB PSS, seda-v0.2 ilk yükleme ~9,0 sn, … |
| 9,0 | docs/ANDROID_VE_CIHAZ_DOGRULAMA.md:43 | tab_a8_asr_sn = cihaz.json: olcumler.asr_yukleme_sn | dogru | …seda-v0.2 ilk yükleme ~9,0 sn, clf4 yeniden yükl… |
| 6,47 | docs/ANDROID_VE_CIHAZ_DOGRULAMA.md:43 | tab_a8_clf4_sn = cihaz.json: olcumler.clf4_yeniden_yukleme_ve_cikarim_sn | dogru | …niden yükleme + çıkarım 6,47 sn.… |
| 4,58 | ROADMAP.md:6 | ses_toplam_saat = ses_ozet.json: sure.toplam_saat | dogru | … qwen) ile 1099 kayıt, 4,58 saat telefon kanalı sesi… |
| 4.1 | ROADMAP.md:8 | uygulama surum etiketi | metrik degil | …- [x] **Android V4.1 uygulaması ve modüller:*… |
| 255,2 | ROADMAP.md:21 | apk_release_mb = android_apk.json: release_r8_mb | dogru | …ulama boyutunun (R8 APK: 255,2 MB, AAB: 193,8 MB) daha … |
| 193,8 | ROADMAP.md:21 | aab_release_mb = android_apk.json: aab_r8_mb | dogru | … (R8 APK: 255,2 MB, AAB: 193,8 MB) daha da küçültülmesi… |
| 0.2 | ROADMAP.md:29 | model adi | metrik degil | … lisans geçişi:** seda-v0.2 (CC-BY-SA-4.0) yerine t… |
| 4.0 | ROADMAP.md:29 | lisans adi | metrik degil | …** seda-v0.2 (CC-BY-SA-4.0) yerine ticari dağıtıma … |
| 2.0 | ROADMAP.md:29 | lisans adi | metrik degil | …ri dağıtıma uygun Apache-2.0 lisanslı Türkçe konuşma … |
| 0.2 | README_pipeline.md:3 | model adi | metrik degil | …/gürültü kanalı → seda-v0.2 konuşma tanıma adımları… |
| 0.2 | README_pipeline.md:47 | model adi | metrik degil | …r, asr_model \| seda-v0.2 çıktısı ve Türkçe norma… |
| 0.20 | README_pipeline.md:51 | komut satiri parametresi | metrik degil | …labs-ratio, varsayılan 0.20) tabakalı örnekleme ile… |
| 0.2 | README_pipeline.md:58 | model adi | metrik degil | …- **seda-v0.2 (atasoglu/seda-v0.2):… |
| 0.2 | README_pipeline.md:58 | model adi | metrik degil | …a-v0.2 (atasoglu/seda-v0.2):** CC-BY-SA-4.0 lisans… |
| 4.0 | README_pipeline.md:58 | lisans adi | metrik degil | …/seda-v0.2):** CC-BY-SA-4.0 lisanslıdır (atıf ve ayn… |
| 2.0 | README_pipeline.md:58 | lisans adi | metrik degil | …i dağıtım fazında Apache-2.0 uyumlu modele geçiş plan… |
| %9,71 | README_pipeline.md:59 | wer_ort = ses_ozet.json: wer_genel.ort | dogru | …lefon kanalı WER değeri (%9,71) modelin ASR hatalarına … |
| 2,5 | eval/cihaz_olcum/README.md:7 | cihaz kullanilabilir RAM sinifi | metrik degil | …, Android 14 / SDK 34, ~2,5 GB kullanılabilir RAM — … |
| 103,7 | eval/cihaz_olcum/README.md:11 | tab_a8_acilis_pss_mb = cihaz.json: olcumler.soguk_acilis_pss_mb | dogru | …çılış (MainActivity) \| 103,7 MB \| 181,5 MB \| İlk açıl… |
| 181,5 | eval/cihaz_olcum/README.md:11 | tab_a8_acilis_rss_mb = cihaz.json: olcumler.soguk_acilis_rss_mb | dogru | …nActivity) \| 103,7 MB \| 181,5 MB \| İlk açılış: 2869 m… |
| 78,5 | eval/cihaz_olcum/README.md:12 | tab_a8_bosta_pss_mb = cihaz.json: olcumler.bosta_pss_mb | dogru | …ta Koruma Ana Ekranı \| **78,5 MB** \| 147,1 MB \| Yapay … |
| 147,1 | eval/cihaz_olcum/README.md:12 | tab_a8_bosta_rss_mb = cihaz.json: olcumler.bosta_rss_mb | dogru | …a Ekranı \| **78,5 MB** \| 147,1 MB \| Yapay zekâ modeller… |
| 0.2 | eval/cihaz_olcum/README.md:13 | model adi | metrik degil | …\| seda-v0.2 (sherpa-onnx) ASR aktif… |
| 290,5 | eval/cihaz_olcum/README.md:13 | tab_a8_asr_pss_mb = cihaz.json: olcumler.asr_aktif_pss_mb | dogru | …sherpa-onnx) ASR aktif \| 290,5 MB \| 361,7 MB \| İlk mode… |
| 361,7 | eval/cihaz_olcum/README.md:13 | tab_a8_asr_rss_mb = cihaz.json: olcumler.asr_aktif_rss_mb | dogru | …) ASR aktif \| 290,5 MB \| 361,7 MB \| İlk model yükleme: … |
| 9,0 | eval/cihaz_olcum/README.md:13 | tab_a8_asr_sn = cihaz.json: olcumler.asr_yukleme_sn | dogru | …B \| İlk model yükleme: ~9,0 sn \|… |
| 298,3 | eval/cihaz_olcum/README.md:14 | tab_a8_tepe_pss_mb = cihaz.json: olcumler.tepe_rss_aninda_pss_mb | dogru | …nı (ModelSlot LRU=1) \| 298,3 MB \| **371,7 MB** \| Mode… |
| 371,7 | eval/cihaz_olcum/README.md:14 | tab_a8_rss_mb = cihaz.json: olcumler.tepe_rss_mb | dogru | …t LRU=1) \| 298,3 MB \| **371,7 MB** \| Modeller aynı and… |
| 305,3 | eval/cihaz_olcum/README.md:15 | tab_a8_clf4_pss_mb = cihaz.json: olcumler.clf4_aktif_pss_mb | dogru | …iden yükleme + çıkarım \| 305,3 MB \| 371,1 MB \| ASR bell… |
| 371,1 | eval/cihaz_olcum/README.md:15 | tab_a8_clf4_rss_mb = cihaz.json: olcumler.clf4_aktif_rss_mb | dogru | …e + çıkarım \| 305,3 MB \| 371,1 MB \| ASR bellekten boşal… |
| 6,47 | eval/cihaz_olcum/README.md:15 | tab_a8_clf4_sn = cihaz.json: olcumler.clf4_yeniden_yukleme_ve_cikarim_sn | dogru | …en boşaltıldıktan sonra 6,47 sn \|… |
| 172,1 | eval/cihaz_olcum/README.md:16 | tab_a8_bosaltma_pss_mb = cihaz.json: olcumler.bellek_serbest_birakma_sonrasi_pss_mb | dogru | …est bırakma) sonrası \| **172,1 MB** \| 237,9 MB \| 60 sn … |
| 237,9 | eval/cihaz_olcum/README.md:16 | tab_a8_bosaltma_rss_mb = cihaz.json: olcumler.bellek_serbest_birakma_sonrasi_rss_mb | dogru | …sonrası \| **172,1 MB** \| 237,9 MB \| 60 sn hareketsizlik… |
| 0.2 | eval/cihaz_olcum/README.md:18 | model adi | metrik degil | …M64 donanımda hem seda-v0.2 hem clf4 ONNX fp32 mo… |
| 0.2 | eval/cihaz_olcum/README.md:30 | model adi | metrik degil | …ms / asr.rtf \| seda-v0.2 yüklenme süresi ve gerç… |
