(function () {
  "use strict";

  const STORAGE_KEY = "uyanik_ecc_lang";
  let currentLang = "tr";
  let cachedData = null;
  let lastLoadError = null;

  const TRANSLATIONS = {
    tr: {
      docTitle: "UYANIK V2 — Mühendislik Kontrol Merkezi",
      eyebrow: "YERELE ÖZEL GELİŞTİRİCİ PANELİ · TELEMETRİ YOK · KULLANICI VERİSİ YOK",
      pageTitle: "UYANIK V2 — Mühendislik Kontrol Merkezi",
      loadingMetrics: "Metrikler yükleniyor…",
      releaseTarget: "Sürüm 4.1",
      sec1Title: "1. Sürüm Özeti",
      sec2Title: "2. Derleme ve Test Durumu",
      unitTestsCard: "Android Birim Testleri (Yerel)",
      showSuites: "Test paketi dökümünü göster",
      lintCiCard: "Android Lint ve Tarihsel CI",
      sec3Title: "3. Performans ve Fiziksel Donanım Durumu",
      phase21Badge: "Faz 2.1: DONANIM KISITLARIYLA GEÇTİ",
      liveDeviceCard: "Bağlı Fiziksel Cihaz (ADB)",
      v41DeviceCard: "Güncel Sürüm 4.1 Fiziksel Cihaz Ölçümleri",
      histPerfCard: "Tarihsel SM-X207 ARM64 Ölçümleri",
      histPerfHint: "Açıkça TARİHSEL olarak işaretlenmiştir (SM-X207 üzerinde V4.0 debug APK). Yeniden çalıştırılmadıkça güncel ölçüm sayılmaz.",
      blockersCard: "Donanım ve İmzalama Engelleri",
      sec4Title: "4. Yerel Yapay Zekâ Çalışma Zamanı ve Bellek Hijyeni",
      aiModelsCard: "Cihaz İçi Modeller (Çevrimdışı Öncelikli)",
      aiV41Card: "Sürüm 4.1 Sertleştirmeleri (WS1)",
      sec5Title: "5. Sürüm Çıktıları (APK / AAB)",
      artifactsMeta: "Yerel Gradle çıktılarından boyut, SHA-256 ve derleme zamanı",
      sec6Title: "6. Mühendislik Etkinliği (Git)",
      recentCommitsCard: "Son Commit Kayıtları",
      dirtyFilesCard: "Yerel Commit Edilmemiş Değişiklikler",
      sec7Title: "7. Güvenlik ve Gizlilik Sınırları",
      manifestPermsCard: "Manifest İzinleri",
      privacyCard: "Gizlilik Güvenceleri",
      protectedCard: "Korunan Bileşenler (V4.1'de Dokunulmadı)",
      sec8Title: "8. EVREN Uzman İncelemeleri ve Sürüm 4.1 Raporları",
      evrenCard: "EVREN İncelemeleri",
      reportsCard: "Belgeler ve Raporlar",
      footerPrefix: "UYANIK V2 Mühendislik Kontrol Merkezi · Yerel statik panel · Veriyi yenilemek için:",

      // Dynamic labels
      generated: "Üretim Zamanı",
      branch: "Dal",
      head: "HEAD",
      source: "Kaynak",
      context: "Bağlam",
      kpiUnitTests: "Android Birim Testleri",
      kpiLint: "Android Lint (Debug)",
      kpiReleaseApk: "Release APK (Küçültülmüş)",
      kpiReleaseAab: "Release AAB (Küçültülmüş)",
      kpiAppVersion: "Uygulama Sürümü",
      kpiPermissions: "Manifest İzinleri",
      errShort: "hata",
      warnShort: "uyarı",
      v40Baseline: "V4.0 taban: 271.33 MB",
      notBuilt: "Derlenmedi",
      declared: "tanımlı",
      forbiddenCount: "Yasaklı",
      noJunitFound: "JUnit XML bulunamadı. Çalıştırın:",
      passedLabel: "geçti",
      failedLabel: "başarısız",
      errorsLabel: "hata",
      skippedLabel: "atlandı",
      thSuite: "Test Paketi",
      thPass: "Geçen",
      thFail: "Hata",
      thTime: "Süre",
      noLintFound: "Lint XML bulunamadı. Çalıştırın:",
      noLintIssues: "Herhangi bir sorun bildirilmedi.",
      ghActionsRun: "GitHub Actions Çalışması",
      noLiveDevice: "Veri toplama sırasında bağlı ADB cihazı bulunamadı",
      emulatorTag: "(Emülatör)",
      physicalTag: "(Fiziksel)",
      thSerial: "Seri No",
      thModel: "Model",
      thAndroid: "Android",
      thAbi: "ABI",
      thPageSize: "PAGE_SIZE",
      thMetric: "Metrik",
      thValue: "Değer",
      thStatus: "Durum",
      thItem: "Öğe",
      thReason: "Neden",
      thRuntime: "Çalışma Zamanı",
      thPolicy: "Politika",
      thArtifact: "Çıktı",
      thSize: "Boyut",
      thBuiltAt: "Derleme Zamanı",
      thSha256: "SHA-256 (önek)",
      thSha: "SHA",
      thDate: "Tarih",
      thSubject: "Açıklama",
      thCode: "Kod",
      thPath: "Yol",
      thSpecialist: "Uzman",
      thVerdict: "Karar",
      thSummary: "Özet",
      noV41Measurements: "Henüz güncel V4.1 fiziksel cihaz ölçümü kaydedilmedi.",
      dirtyTreeMeta: "Çalışma ağacı değişmiş",
      cleanWorkingTree: "Çalışma ağacı temiz.",
      dirtyFilesSummary: "yerel commit edilmemiş yol (sahip politikası gereği commit devre dışı):",
      andMore: "ve",
      moreItems: "öğe daha.",
      adaptiveIconLabel: "Uyarlanabilir simge",
      permissionsLabel: "izin",
      forbiddenPresentLabel: "Yasaklı izin sayısı",
      yes: "Evet",
      no: "Hayır",
      noEvrenFound: "Henüz Sürüm 4.1 EVREN inceleme kaydı toplanmadı.",
      loadErrorPrefix: "data/dashboard.json yüklenemedi",
      loadErrorHint: "Lütfen `python tools/engineering-control-center/collect_metrics.py` komutunu çalıştırıp bu klasörü `python -m http.server 8765` ile sunun.",

      // Status badges
      status: {
        PASS: "GEÇTİ",
        FAIL: "BAŞARISIZ",
        "NOT RUN": "ÇALIŞTIRILMADI",
        BLOCKED: "ENGELLİ",
        HISTORICAL: "TARİHSEL",
        APPROVE: "ONAYLANDI",
        CONDITIONAL: "KOŞULLU",
        REJECT: "REDDEDİLDİ",
        UNAVAILABLE: "ERİŞİLEMEDİ",
      },
    },
    en: {
      docTitle: "UYANIK V2 — Engineering Control Center",
      eyebrow: "DEVELOPER-ONLY LOCAL DASHBOARD · ZERO TELEMETRY · ZERO USER DATA",
      pageTitle: "UYANIK V2 — Engineering Control Center",
      loadingMetrics: "Loading metrics…",
      releaseTarget: "Version 4.1",
      sec1Title: "1. Release Overview",
      sec2Title: "2. Build & Test Status",
      unitTestsCard: "Android Unit Tests (Local)",
      showSuites: "Show per-suite breakdown",
      lintCiCard: "Android Lint & Historical CI",
      sec3Title: "3. Performance & Physical Hardware Status",
      phase21Badge: "Phase 2.1: PASS WITH HARDWARE LIMITATIONS",
      liveDeviceCard: "Live Connected Device (ADB)",
      v41DeviceCard: "Current Version 4.1 Physical Device Measurements",
      histPerfCard: "Historical SM-X207 ARM64 Benchmarks",
      histPerfHint: "Explicitly marked HISTORICAL (V4.0 debug APK on SM-X207). Not newly re-measured unless re-run.",
      blockersCard: "Hardware & Signing Blockers",
      sec4Title: "4. Local AI Runtime & Memory Hygiene",
      aiModelsCard: "On-Device Models (Offline-First)",
      aiV41Card: "Version 4.1 Hardening (WS1)",
      sec5Title: "5. Release Artifacts (APK / AAB)",
      artifactsMeta: "Size, SHA-256 & build timestamp from local Gradle outputs",
      sec6Title: "6. Engineering Activity (Git)",
      recentCommitsCard: "Recent Commits",
      dirtyFilesCard: "Local Uncommitted Changes",
      sec7Title: "7. Security & Privacy Boundaries",
      manifestPermsCard: "Manifest Permissions",
      privacyCard: "Privacy Guarantees",
      protectedCard: "Protected Components (Untouched in V4.1)",
      sec8Title: "8. EVREN Specialist Reviews & Version 4.1 Reports",
      evrenCard: "EVREN Reviews",
      reportsCard: "Documentation & Reports",
      footerPrefix: "UYANIK V2 Engineering Control Center · Local static dashboard · Refresh data via:",

      // Dynamic labels
      generated: "Generated",
      branch: "Branch",
      head: "HEAD",
      source: "Source",
      context: "Context",
      kpiUnitTests: "Android Unit Tests",
      kpiLint: "Android Lint (Debug)",
      kpiReleaseApk: "Release APK (Minified)",
      kpiReleaseAab: "Release AAB (Minified)",
      kpiAppVersion: "App Version",
      kpiPermissions: "Manifest Permissions",
      errShort: "err",
      warnShort: "warn",
      v40Baseline: "V4.0 baseline: 271.33 MB",
      notBuilt: "Not built",
      declared: "declared",
      forbiddenCount: "Forbidden",
      noJunitFound: "No JUnit XML found. Run:",
      passedLabel: "passed",
      failedLabel: "failed",
      errorsLabel: "errors",
      skippedLabel: "skipped",
      thSuite: "Suite",
      thPass: "Pass",
      thFail: "Fail",
      thTime: "Time",
      noLintFound: "Lint XML not found. Run:",
      noLintIssues: "No issues reported.",
      ghActionsRun: "GitHub Actions Run",
      noLiveDevice: "No live ADB device detected at collection time",
      emulatorTag: "(Emulator)",
      physicalTag: "(Physical)",
      thSerial: "Serial",
      thModel: "Model",
      thAndroid: "Android",
      thAbi: "ABI",
      thPageSize: "PAGE_SIZE",
      thMetric: "Metric",
      thValue: "Value",
      thStatus: "Status",
      thItem: "Item",
      thReason: "Reason",
      thRuntime: "Runtime",
      thPolicy: "Policy",
      thArtifact: "Artifact",
      thSize: "Size",
      thBuiltAt: "Built At",
      thSha256: "SHA-256 (prefix)",
      thSha: "SHA",
      thDate: "Date",
      thSubject: "Subject",
      thCode: "Code",
      thPath: "Path",
      thSpecialist: "Specialist",
      thVerdict: "Verdict",
      thSummary: "Summary",
      noV41Measurements: "No current Version 4.1 physical device measurements recorded yet.",
      dirtyTreeMeta: "Working tree dirty",
      cleanWorkingTree: "Working tree is clean.",
      dirtyFilesSummary: "local uncommitted paths (commits disabled by owner policy):",
      andMore: "…and",
      moreItems: "more.",
      adaptiveIconLabel: "Adaptive icon",
      permissionsLabel: "permissions",
      forbiddenPresentLabel: "Forbidden present",
      yes: "Yes",
      no: "No",
      noEvrenFound: "No Version 4.1 EVREN review records collected yet.",
      loadErrorPrefix: "Could not load data/dashboard.json",
      loadErrorHint: "Run `python tools/engineering-control-center/collect_metrics.py` and serve this folder via `python -m http.server 8765`.",

      // Status badges
      status: {
        PASS: "PASS",
        FAIL: "FAIL",
        "NOT RUN": "NOT RUN",
        BLOCKED: "BLOCKED",
        HISTORICAL: "HISTORICAL",
        APPROVE: "APPROVE",
        CONDITIONAL: "CONDITIONAL",
        REJECT: "REJECT",
        UNAVAILABLE: "UNAVAILABLE",
      },
    },
  };

  function t(key) {
    const dict = TRANSLATIONS[currentLang] || TRANSLATIONS.tr;
    return dict[key] !== undefined ? dict[key] : (TRANSLATIONS.tr[key] || key);
  }

  function loadSavedLang() {
    try {
      const saved = window.localStorage.getItem(STORAGE_KEY);
      if (saved === "tr" || saved === "en") return saved;
    } catch (_) {
      // Fallback cleanly to Turkish when localStorage is unavailable
    }
    return "tr";
  }

  function saveLang(lang) {
    try {
      window.localStorage.setItem(STORAGE_KEY, lang);
    } catch (_) {
      // Non-fatal: continue with in-memory language selection
    }
  }

  function esc(val) {
    if (val === null || val === undefined) return "—";
    return String(val)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;");
  }

  function badge(status) {
    const raw = (status || "NOT RUN").toUpperCase();
    let cls = "badge-notrun";
    if (raw === "PASS" || raw === "APPROVE") cls = "badge-pass";
    else if (raw === "FAIL" || raw === "REJECT") cls = "badge-fail";
    else if (raw === "BLOCKED" || raw === "CONDITIONAL" || raw === "UNAVAILABLE") cls = "badge-warn";
    else if (raw === "HISTORICAL") cls = "badge-hist";
    const dict = TRANSLATIONS[currentLang] || TRANSLATIONS.tr;
    const label = (dict.status && dict.status[raw]) ? dict.status[raw] : raw;
    return `<span class="badge ${cls}" title="${esc(raw)}">${esc(label)}</span>`;
  }

  function applyStaticTranslations() {
    document.documentElement.lang = currentLang;
    document.title = t("docTitle");
    document.querySelectorAll("[data-i18n]").forEach((el) => {
      const key = el.getAttribute("data-i18n");
      if (key) el.textContent = t(key);
    });
    document.querySelectorAll(".lang-btn").forEach((btn) => {
      const isActive = btn.getAttribute("data-lang") === currentLang;
      btn.classList.toggle("active", isActive);
      btn.setAttribute("aria-pressed", isActive ? "true" : "false");
    });
  }

  function renderOverview(d) {
    const u = d.buildAndTests.unitTests;
    const l = d.buildAndTests.lint;
    const rApk = d.artifacts.releaseApk;
    const rAab = d.artifacts.releaseAab;
    const m = d.securityAndPrivacy.manifest;

    document.getElementById("header-meta").innerHTML =
      `${esc(t("generated"))}: <strong>${esc(d.generatedAt)}</strong><br/>` +
      `${esc(t("branch"))}: <code>${esc(d.git.branch)}</code> · ${esc(t("head"))}: <code>${esc(d.git.headShortSha)}</code>`;

    const kpis = [
      {
        label: t("kpiUnitTests"),
        value: u.total !== null ? `${u.passed} / ${u.total}` : t("status")["NOT RUN"],
        sub: `${badge(u.status)} ${esc(u.timestamp || u.context)}`,
      },
      {
        label: t("kpiLint"),
        value: l.errors !== null ? `${l.errors} ${t("errShort")} / ${l.warnings} ${t("warnShort")}` : t("status")["NOT RUN"],
        sub: `${badge(l.status)} ${esc(l.timestamp || l.context)}`,
      },
      {
        label: t("kpiReleaseApk"),
        value: rApk.sizeMb !== null ? `${rApk.sizeMb} MB` : t("status")["NOT RUN"],
        sub: `${badge(rApk.status)} ${esc(t("v40Baseline"))}`,
      },
      {
        label: t("kpiReleaseAab"),
        value: rAab.sizeMb !== null ? `${rAab.sizeMb} MB` : t("status")["NOT RUN"],
        sub: `${badge(rAab.status)} ${esc(rAab.timestamp || t("notBuilt"))}`,
      },
      {
        label: t("kpiAppVersion"),
        value: `${esc(d.appMetadata.versionName)} (${esc(d.appMetadata.versionCode)})`,
        sub: `minSdk ${esc(d.appMetadata.minSdk)} / targetSdk ${esc(d.appMetadata.targetSdk)}`,
      },
      {
        label: t("kpiPermissions"),
        value: `${esc(m.permissionCount)} ${t("declared")}`,
        sub: `${badge(m.status)} ${esc(t("forbiddenCount"))}: ${m.forbiddenPresent.length}`,
      },
    ];

    document.getElementById("overview-kpis").innerHTML = kpis
      .map(
        (k) =>
          `<div class="kpi"><div class="kpi-label">${esc(k.label)}</div>` +
          `<div class="kpi-value">${esc(k.value)}</div>` +
          `<div class="kpi-sub">${k.sub}</div></div>`
      )
      .join("");
  }

  function renderBuildAndTests(d) {
    const u = d.buildAndTests.unitTests;
    const l = d.buildAndTests.lint;
    const ci = d.buildAndTests.historicalCi;

    document.getElementById("junit-meta").textContent =
      `${t("source")}: ${u.source} · ${t("context")}: ${u.context}`;

    if (u.total === null) {
      document.getElementById("junit-summary").innerHTML =
        `${badge(u.status)} ${esc(t("noJunitFound"))} <code>./gradlew testDebugUnitTest</code>.`;
    } else {
      document.getElementById("junit-summary").innerHTML =
        `${badge(u.status)} <strong>${u.passed} ${esc(t("passedLabel"))}</strong>, ` +
        `${u.failed} ${esc(t("failedLabel"))}, ${u.errors} ${esc(t("errorsLabel"))}, ${u.skipped} ${esc(t("skippedLabel"))} ` +
        `(${u.durationSec}s) · <span class="meta-note">${esc(u.timestamp)}</span>`;

      document.getElementById("junit-suites").innerHTML =
        `<table><thead><tr><th>${esc(t("thSuite"))}</th><th>${esc(t("thPass"))}</th><th>${esc(t("thFail"))}</th><th>${esc(t("thTime"))}</th></tr></thead><tbody>` +
        u.suites
          .map(
            (s) =>
              `<tr><td><code>${esc(s.name.split(".").pop())}</code></td>` +
              `<td>${s.passed}/${s.tests}</td><td>${s.failures + s.errors}</td><td>${s.timeSec}s</td></tr>`
          )
          .join("") +
        `</tbody></table>`;
    }

    if (l.errors === null) {
      document.getElementById("lint-summary").innerHTML =
        `${badge(l.status)} ${esc(t("noLintFound"))} <code>./gradlew lintDebug</code>.`;
    } else {
      const issues = Object.entries(l.byId || {})
        .map(([k, v]) => `<code>${esc(k)}</code>: ${v}`)
        .join(" · ");
      document.getElementById("lint-summary").innerHTML =
        `${badge(l.status)} <strong>${l.errors} ${esc(t("errorsLabel"))}</strong>, ${l.warnings} ${esc(t("warnShort"))} ` +
        `<span class="meta-note">(${esc(l.timestamp)})</span>` +
        `<div class="hint mt-16">${issues || esc(t("noLintIssues"))}</div>`;
    }

    document.getElementById("ci-summary").innerHTML =
      `${badge(ci.status)} ${esc(t("ghActionsRun"))} <code>${esc(ci.runId)}</code> (${esc(ci.commit)}): ` +
      `<strong>${esc(ci.result)}</strong><div class="hint">${esc(ci.context)} · ${esc(ci.timestamp)}</div>`;
  }

  function renderPerformance(d) {
    const dev = d.performance.liveDevice;
    if (!dev.connected) {
      document.getElementById("live-device").innerHTML =
        `${badge(dev.status)} ${esc(t("noLiveDevice"))} (${esc(dev.timestamp)}).`;
    } else {
      document.getElementById("live-device").innerHTML =
        `<table><thead><tr><th>${esc(t("thSerial"))}</th><th>${esc(t("thModel"))}</th><th>${esc(t("thAndroid"))}</th><th>${esc(t("thAbi"))}</th><th>${esc(t("thPageSize"))}</th></tr></thead><tbody>` +
        dev.devices
          .map(
            (x) =>
              `<tr><td><code>${esc(x.serial)}</code> ${esc(x.isEmulator ? t("emulatorTag") : t("physicalTag"))}</td>` +
              `<td>${esc(x.model)}</td><td>${esc(x.androidRelease)} (SDK ${esc(x.sdk)})</td>` +
              `<td><code>${esc(x.abi)}</code></td><td>${esc(x.pageSizeBytes)} B</td></tr>`
          )
          .join("") +
        `</tbody></table>` +
        `<div class="hint">${esc(t("source"))}: ${esc(dev.source)} · ${esc(dev.timestamp)}</div>`;
    }

    const v41List = d.performance.v41DeviceMeasurements || [];
    if (!v41List.length) {
      document.getElementById("v41-device-measurements").innerHTML =
        `${badge("NOT RUN")} ${esc(t("noV41Measurements"))}`;
    } else {
      document.getElementById("v41-device-measurements").innerHTML =
        `<table><thead><tr><th>${esc(t("thMetric"))}</th><th>${esc(t("thValue"))}</th><th>${esc(t("thStatus"))}</th></tr></thead><tbody>` +
        v41List
          .map(
            (b) =>
              `<tr><td><strong>${esc(b.metric)}</strong><div class="hint">${esc(b.context)} · ${esc(b.source)} · ${esc(b.timestamp)}</div></td>` +
              `<td><strong>${esc(b.value)}</strong></td><td>${badge(b.status)}</td></tr>`
          )
          .join("") +
        `</tbody></table>`;
    }

    document.getElementById("historical-perf").innerHTML =
      `<table><thead><tr><th>${esc(t("thMetric"))}</th><th>${esc(t("thValue"))}</th><th>${esc(t("thStatus"))}</th></tr></thead><tbody>` +
      d.performance.historicalBenchmarks
        .map(
          (b) =>
            `<tr><td>${esc(b.metric)}<div class="hint">${esc(b.context)} · ${esc(b.timestamp)}</div></td>` +
            `<td><strong>${esc(b.value)}</strong></td><td>${badge(b.status)}</td></tr>`
        )
        .join("") +
      `</tbody></table>`;

    document.getElementById("hardware-blockers").innerHTML =
      `<table><thead><tr><th>${esc(t("thItem"))}</th><th>${esc(t("thStatus"))}</th><th>${esc(t("thReason"))}</th></tr></thead><tbody>` +
      d.performance.hardwareBlockers
        .map(
          (b) =>
            `<tr><td><strong>${esc(b.item)}</strong></td><td>${badge(b.status)}</td>` +
            `<td>${esc(b.reason)}<div class="hint">${esc(b.context)} · ${esc(b.timestamp)}</div></td></tr>`
        )
        .join("") +
      `</tbody></table>`;
  }

  function renderLocalAi(d) {
    const ai = d.localAi;
    document.getElementById("ai-meta").textContent = `${ai.context} · ${ai.timestamp}`;
    document.getElementById("ai-models").innerHTML =
      `<table><thead><tr><th>${esc(t("thModel"))}</th><th>${esc(t("thRuntime"))}</th><th>${esc(t("thPolicy"))}</th><th>${esc(t("thStatus"))}</th></tr></thead><tbody>` +
      ai.models
        .map(
          (m) =>
            `<tr><td><strong>${esc(m.name)}</strong></td><td>${esc(m.runtime)}</td>` +
            `<td>${esc(m.residency)}</td><td>${badge(m.status)}</td></tr>`
        )
        .join("") +
      `</tbody></table>`;

    document.getElementById("ai-improvements").innerHTML = ai.v41Improvements
      .map((x) => `<li>${esc(x)}</li>`)
      .join("");
  }

  function renderArtifacts(d) {
    const list = [d.artifacts.debugApk, d.artifacts.releaseApk, d.artifacts.releaseAab];
    document.getElementById("artifacts-table").innerHTML =
      `<table><thead><tr><th>${esc(t("thArtifact"))}</th><th>${esc(t("thStatus"))}</th><th>${esc(t("thSize"))}</th><th>${esc(t("thBuiltAt"))}</th><th>${esc(t("thSha256"))}</th></tr></thead><tbody>` +
      list
        .map(
          (a) =>
            `<tr><td><strong>${esc(a.label)}</strong><div class="hint"><code>${esc(a.path)}</code> · ${esc(a.context)}</div></td>` +
            `<td>${badge(a.status)}</td>` +
            `<td>${a.sizeMb !== null ? `<strong>${a.sizeMb} MB</strong>` : "—"}</td>` +
            `<td>${esc(a.timestamp)}</td>` +
            `<td>${a.sha256 ? `<code>${esc(a.sha256.slice(0, 16))}…</code>` : "—"}</td></tr>`
        )
        .join("") +
      `</tbody></table>`;
  }

  function renderGit(d) {
    const g = d.git;
    document.getElementById("git-meta").textContent =
      `${t("branch")}: ${g.branch} · ${t("head")}: ${g.headShortSha} · ${t("dirtyTreeMeta")}: ${g.workingTreeDirty ? t("yes") : t("no")}`;

    document.getElementById("git-commits").innerHTML =
      `<table><thead><tr><th>${esc(t("thSha"))}</th><th>${esc(t("thDate"))}</th><th>${esc(t("thSubject"))}</th></tr></thead><tbody>` +
      g.recentCommits
        .map(
          (c) =>
            `<tr><td><code>${esc(c.sha)}</code></td><td>${esc(c.date.slice(0, 10))}</td><td>${esc(c.subject)}</td></tr>`
        )
        .join("") +
      `</tbody></table>`;

    if (!g.changedFiles.length) {
      document.getElementById("git-dirty").innerHTML = `<p class="hint">${esc(t("cleanWorkingTree"))}</p>`;
    } else {
      document.getElementById("git-dirty").innerHTML =
        `<p class="hint">${g.changedFileCount} ${esc(t("dirtyFilesSummary"))}</p>` +
        `<table><thead><tr><th>${esc(t("thCode"))}</th><th>${esc(t("thPath"))}</th></tr></thead><tbody>` +
        g.changedFiles
          .slice(0, 30)
          .map((f) => `<tr><td><code>${esc(f.code)}</code></td><td><code>${esc(f.path)}</code></td></tr>`)
          .join("") +
        `</tbody></table>` +
        (g.changedFileCount > 30 ? `<p class="hint">${esc(t("andMore"))} ${g.changedFileCount - 30} ${esc(t("moreItems"))}</p>` : "");
    }
  }

  function renderSecurity(d) {
    const sec = d.securityAndPrivacy;
    const m = sec.manifest;
    document.getElementById("manifest-meta").textContent =
      `${t("source")}: ${m.source} · ${t("adaptiveIconLabel")}: ${m.adaptiveIconDeclared ? t("yes") : t("no")}`;

    document.getElementById("manifest-perms").innerHTML =
      `${badge(m.status)} <strong>${m.permissionCount} ${esc(t("permissionsLabel"))}</strong> (${esc(t("forbiddenPresentLabel"))}: ${m.forbiddenPresent.length})` +
      `<ul class="clean-list mt-16">` +
      m.permissions.map((p) => `<li><code>${esc(p)}</code></li>`).join("") +
      `</ul>`;

    document.getElementById("privacy-guarantees").innerHTML = sec.privacyGuarantees
      .map((x) => `<li>${esc(x)}</li>`)
      .join("");

    document.getElementById("protected-list").innerHTML = sec.protectedComponentsUntouched
      .map((x) => `<li><code>${esc(x)}</code></li>`)
      .join("");
  }

  function renderEvren(d) {
    const ev = d.evrenReviews;
    document.getElementById("evren-meta").textContent =
      `${t("source")}: ${ev.source} · ${ev.timestamp || t("status")["NOT RUN"]}`;

    if (!ev.reviews || !ev.reviews.length) {
      document.getElementById("evren-reviews").innerHTML =
        `${badge(ev.status)} ${esc(t("noEvrenFound"))}`;
    } else {
      document.getElementById("evren-reviews").innerHTML =
        `<table><thead><tr><th>${esc(t("thSpecialist"))}</th><th>${esc(t("thModel"))}</th><th>${esc(t("thVerdict"))}</th><th>${esc(t("thSummary"))}</th></tr></thead><tbody>` +
        ev.reviews
          .map(
            (r) =>
              `<tr><td><strong>${esc(r.role)}</strong></td><td><code>${esc(r.model)}</code></td>` +
              `<td>${badge(r.verdict)}</td><td>${esc(r.summary)}</td></tr>`
          )
          .join("") +
        `</tbody></table>`;
    }

    document.getElementById("report-links").innerHTML = d.reportLinks
      .map((r) => `<li><a href="${esc(r.path)}" target="_blank">${esc(r.title)}</a> (<code>${esc(r.path)}</code>)</li>`)
      .join("");
  }

  function renderError() {
    const el = document.getElementById("load-error");
    if (!lastLoadError) {
      el.classList.add("hidden");
      return;
    }
    el.textContent = `${t("loadErrorPrefix")} (${lastLoadError}). ${t("loadErrorHint")}`;
    el.classList.remove("hidden");
  }

  function renderAll() {
    applyStaticTranslations();
    renderError();
    if (!cachedData) return;
    renderOverview(cachedData);
    renderBuildAndTests(cachedData);
    renderPerformance(cachedData);
    renderLocalAi(cachedData);
    renderArtifacts(cachedData);
    renderGit(cachedData);
    renderSecurity(cachedData);
    renderEvren(cachedData);
  }

  function setLanguage(lang) {
    if (lang !== "tr" && lang !== "en") return;
    currentLang = lang;
    saveLang(lang);
    renderAll();
  }

  // Initialize language from localStorage (defaults to Turkish)
  currentLang = loadSavedLang();
  applyStaticTranslations();

  document.querySelectorAll(".lang-btn").forEach((btn) => {
    btn.addEventListener("click", () => {
      const lang = btn.getAttribute("data-lang");
      if (lang && lang !== currentLang) setLanguage(lang);
    });
  });

  fetch("data/dashboard.json", { cache: "no-store" })
    .then((res) => {
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      return res.json();
    })
    .then((data) => {
      cachedData = data;
      lastLoadError = null;
      renderAll();
    })
    .catch((err) => {
      lastLoadError = err.message;
      renderError();
    });
})();
