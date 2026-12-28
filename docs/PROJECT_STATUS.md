# Project status

**Current state (2026-12-27): R6 closed (D-R6-02); RP (bundled Ponder) in progress: RP.1 complete (D-RP-01); RP.2–RP.4 done, automated checks passed (D-RP-02); the visual review is the last RP step.** All approved findings fixed
and verified; R4-07 and R4-08 documented as intentional differences; no expected failures remain
(`audits/R5_AUDIT.md`). Datapack override policy: `DATAPACKS.md`.

| Milestone | Scope | Status |
|---|---|---|
| R0 | assessment against the reference projects | ✅ delivered (`audits/R0_ASSESSMENT.md`); decisions taken (D-R1-01…17) |
| R1 | baseline and hygiene: records, JDK fix, document cleanup, commit workflow, Ponder study, history backup and consolidation prepared locally | ✅ complete (`audits/R1_AUDIT.md`) |
| R2 | static tooling: preflight, inventories, bytecode boundary check, `verifyReleaseJar`, release artifacts, reproducible archives, verification script | ✅ complete (`audits/R2_AUDIT.md`; checkpoint 2026-12-27) |
| R3 | parity and code audit against 1.12.2 (findings presented before any gameplay change) | ✅ static parity complete (`audits/R3_AUDIT.md`); mechanic values verified by R4's GameTests |
| R4 | GameTests and the verification script `tools/verify/verify-mfr.ps1` (build, GameTests, server, client, integrations) | ✅ closed (D-R4-21; `audits/R4_AUDIT.md`, `audits/R4_NETWORK_AUDIT.md`) |
| R5 | approved remediation: R3-01…04, MFR-024, material sync (MFR-025), R4-01, R4-03 (disconnect check), R4-04, R4-09, R4-10, R5-01; Forge range at release | ✅ closed (D-R5-07; `audits/R5_AUDIT.md`) |
| R6 | datapack support: tests for every recipe type, documentation, example datapack tested against the production jar | ✅ closed (D-R6-02; `audits/R6_AUDIT.md`) |
| RP | Ponder: native integration, Ponder and Flywheel bundled through Jar-in-Jar (D-R2-07, plan approved D-R2-09); scenes per coverage matrix, checked against the post-R5 gameplay; compatibility PC-1…12; functional scene checks PF-1…7 | 🔨 RP.1 complete (Jar-in-Jar build, release-jar checks, `compat.ponder` plugin, schematic and text tooling, pilot scene `forge_heating`; build verified 2026-12-28); RP.2 and RP.3 written: all scenes, 23 storyboards (`audits/RP_AUDIT.md` §6–7); RP.4 automated checks passed (run 20261228-010800, D-RP-02); consolidated visual review next (`audits/RP_VISUAL_REVIEW.md`) |
| R7 | release candidate `1.20.1-1.0.0-rc.1` | ⏳ |
| R8 | public documentation and repository: install, integrations, datapacks, known limitations, contributing, security, issue templates; CI evaluation | ⏳ |
| R9 | final `1.20.1-1.0.0` and publication (needs approval) | ⏳ |

## Toolchain
Forge 47.3.0, Minecraft 1.20.1, official mappings, ForgeGradle `[6.0.24,6.2)`, Gradle 8.8 (wrapper), JDK 17 from
`JAVA_HOME` (D-R1-09). Mod id `minefantasyreforged`; version `1.0.0-beta.1` until R7 (D-R1-04).

## Upstream
TeamMFR/MineFantasyReforged, branch `1.12.2`, commit `576878160908bc491252ba4cc88f2003a8b509aa` (v0.3.9), GPL-3.0.
