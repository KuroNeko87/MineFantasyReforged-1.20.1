# Project status

**Current state (2026-12-27): R1 (baseline and hygiene) prepared; waiting for the maintainer's checkpoint run and the
privacy-audit approval.** The port itself (M1–M9, I1–I8) is complete; the release-preparation phase brings it to a
verified `1.20.1-1.0.0`. Records: decisions `DECISION_LOG.md`, findings `ISSUE_REGISTER.md`, checks and results
`TEST_MATRIX.md`, release steps `release/RELEASE_CHECKLIST.md`, milestone audits `audits/`.

| Milestone | Scope | Status |
|---|---|---|
| R0 | assessment against the reference projects | ✅ delivered (`audits/R0_ASSESSMENT.md`); decisions taken (D-R1-01…17) |
| R1 | baseline and hygiene: records, JDK fix, document cleanup, commit workflow, Ponder study, history backup and consolidation prepared locally | 🔨 prepared (`audits/R1_AUDIT.md`); device run and approval pending |
| R2 | static tooling: preflight, inventories, bytecode boundary check, `verifyReleaseJar`, release artifacts, reproducible archives | ⏳ |
| R3 | parity and code audit against 1.12.2 (findings presented before any gameplay change) | ⏳ |
| R4 | GameTests and the verification script `tools/verify/verify-mfr.ps1` (build, GameTests, server, client, integrations) | ⏳ |
| R5 | approved remediation | ⏳ |
| R6 | datapack support: tests for every recipe type, documentation, example datapack tested against the production jar | ⏳ |
| RP | Ponder integration (proposed, needs approval; `audits/PONDER_FEASIBILITY.md`) | proposal |
| R7 | release candidate `1.20.1-1.0.0-rc.1` | ⏳ |
| R8 | public documentation and repository: install, integrations, datapacks, known limitations, contributing, security, issue templates; CI evaluation | ⏳ |
| R9 | final `1.20.1-1.0.0` and publication (needs approval) | ⏳ |

## Toolchain
Forge 47.3.0, Minecraft 1.20.1, official mappings, ForgeGradle `[6.0.24,6.2)`, Gradle 8.8 (wrapper), JDK 17 from
`JAVA_HOME` (D-R1-09). Mod id `minefantasyreforged`; version `1.0.0-beta.1` until R7 (D-R1-04).

## Upstream
TeamMFR/MineFantasyReforged, branch `1.12.2`, commit `576878160908bc491252ba4cc88f2003a8b509aa` (v0.3.9), GPL-3.0.
