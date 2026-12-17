/*
 * Copyright 2026 Uyanık Contributors
 *
 * Independent offline URL threat-analysis facade (Phase 3.2.2).
 *
 * Security & privacy invariants:
 * - Zero dependency on clf4 ONNX model, ClassifierRuntime, or ModelSlot.
 * - Zero android.util.Log imports or calls.
 * - Zero network I/O, zero WebView, zero JavaScript execution, zero redirect following.
 * - Stateless & thread-safe across concurrent invocations.
 */
package com.uyanik.app.url

import com.uyanik.app.sms.ExtractedUrl

object UrlAnalyzer {
    /**
     * Analyzes a raw user-provided URL string offline.
     */
    fun analyze(rawUrl: String?): UrlAnalysisResult {
        val normalized = UrlNormalizer.normalize(rawUrl)
        val domain = if (normalized.isMalformed) {
            DomainAnalysis(isOfficialDomain = false, indicators = emptyList())
        } else {
            DomainAnalyzer.analyze(normalized)
        }
        return UrlRiskScorer.score(normalized, domain)
    }

    /**
     * Integration contract for Phase 3.2.1 SMS Protection:
     * evaluates an [ExtractedUrl] produced by [com.uyanik.app.sms.SmsUrlExtractor]
     * without modifying or coupling SmsAnalyzer.
     */
    fun analyzeExtracted(extracted: ExtractedUrl): UrlAnalysisResult = analyze(extracted.raw)
}
