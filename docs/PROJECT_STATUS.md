# Project status

**Current state (2026-12-27): R4 in progress: GameTest infrastructure confirmed on the device (first run), its test
defects fixed; network audit done; network, regression and tanning suites and the multiplayer harness (release-jar
servers, scripted client) written, not yet run; workstation and combat suites still being written. Findings R4-01 and
R4-03 (release blocker) approved for R5; R4-04 proposed.
Ponder: bundled, milestone RP.** The port itself (M1–M9, I1–I8) is complete; the release-preparation phase brings it to a
verified `1.20.1-1.0.0`. Records: decisions `DECISION_LOG.md`, findings `ISSUE_REGISTER.md`, checks and results
`TEST_MATRIX.md`, release steps `release/RELEASE_CHECKLIST.md`, milestone audits `audits/`.

| Milestone | Scope | Status |
|---|---|---|
| R0 | assessment against the reference projects | ✅ delivered (`audits/R0_ASSESSMENT.md`); decisions taken (D-R1-01…17) |
| R1 | baseline and hygiene: records, JDK fix, document cleanup, commit workflow, Ponder study, history backup and consolidation prepared locally | ✅ complete (`audits/R1_AUDIT.md`) |
| R2 | static tooling: preflight, inventories, bytecode boundary check, `verifyReleaseJar`, release artifacts, reproducible archives, verification script | ✅ complete (`audits/R2_AUDIT.md`; checkpoint 2026-12-27) |
| R3 | parity and code audit against 1.12.2 (findings presented before any gameplay change) | ✅ static parity complete (`audits/R3_AUDIT.md`); mechanic values verified by R4's GameTests |
| R4 | GameTests and the verification script `tools/verify/verify-mfr.ps1` (build, GameTests, server, client, integrations) | 🔨 infrastructure, first suites, network audit and harness (`audits/R4_AUDIT.md`, `audits/R4_NETWORK_AUDIT.md`) |
| R5 | approved remediation: R3-01…04, MFR-024, material sync (MFR-025), R4-01, R4-03 (with R4-02); R4-04 if confirmed; Forge range at release | ⏳ |
| R6 | datapack support: tests for every recipe type, documentation, example datapack tested against the production jar | ⏳ |
| RP | Ponder: native integration, Ponder and Flywheel bundled through Jar-in-Jar (D-R2-07, plan approved D-R2-09); scenes per coverage matrix, checked against the post-R5 gameplay; compatibility PC-1…12; functional scene checks PF-1…7 | ⏳ approved; after R6, before R7 |
| R7 | release candidate `1.20.1-1.0.0-rc.1` | ⏳ |
| R8 | public documentation and repository: install, integrations, datapacks, known limitations, contributing, security, issue templates; CI evaluation | ⏳ |
| R9 | final `1.20.1-1.0.0` and publication (needs approval) | ⏳ |

## Toolchain
Forge 47.3.0, Minecraft 1.20.1, official mappings, ForgeGradle `[6.0.24,6.2)`, Gradle 8.8 (wrapper), JDK 17 from
`JAVA_HOME` (D-R1-09). Mod id `minefantasyreforged`; version `1.0.0-beta.1` until R7 (D-R1-04).

## Upstream
TeamMFR/MineFantasyReforged, branch `1.12.2`, commit `576878160908bc491252ba4cc88f2003a8b509aa` (v0.3.9), GPL-3.0.
