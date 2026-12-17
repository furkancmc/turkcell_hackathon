# Uyanık V2 — Phase 3.4 Product Vision
## Intelligence & Personal Safety Experience

**Date:** 2026-12-17  
**Branch:** `feature/uyanik-v2-foundation`  
**Phase Status:** Architecture Discovery & Design Only (no source-code implementation started).  
**Phase 2.1 Status:** `IN PROGRESS — PHYSICAL DEVICE VALIDATION DEFERRED`.

---

## 1. Mission & Core Principle

Uyanık V2 already provides five working, offline-first product areas (**Protect**, **Assistant**, **Family**, **Academy**, **Settings & KVKK**) built on the **Sakin Güven** design system (`#F4F1EA` Warm Linen, `#0D3B46` Petroleum-Teal, `#102027` Deep Charcoal, `#DDD7CB` Stone Hairlines) and three independent protection engines (**Call**, **SMS**, **URL**).

Phase 3.4 evolves Uyanık from **five well-built sibling areas** into a **cohesive personal safety experience** — connecting guidance, learning, and family support across areas **without** merging engines, adding a generative cloud LLM, creating a central PII store, or introducing new Android permissions.

## 2. Non-Negotiable UX & Safety Guardrails

1. **Calm, non-fear-based Turkish UX** tailored for 65+ users (`200%` font-scale resilient, `>= 48×48 dp` touch targets, TalkBack-first).
2. **No absolute safety claims:** `SAFE` always displays *"Bilinen Bir Tehdit Bulunamadı"*.
3. **Honest uncertainty:** `UNKNOWN` never silently degrades to `SAFE`.
4. **Epistemic transparency:** Every explanation explicitly states whether it comes from the local classifier (`clf4`), a deterministic rule analyzer, a general educational guide, or an unverified/unknown state.
5. **No hidden profiling & zero PII leakage:** Cross-domain context is transient, strictly non-PII, and never exposes raw SMS text, private URLs, or phone numbers to Family or persistent logs.
