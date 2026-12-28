# Release checklist: MineFantasy Reforged 1.20.1

Items marked **KuroNeko87** are the maintainer's actions; nothing is pushed, tagged or published automatically.

## Before any public push (done in R1: preparation run P1–P9 and the public history replacement)
- [x] Complete private backup of the repository (all refs as a git bundle plus a copy of `.git`), verified and
      cloned back; public HEAD recorded (R1 preparation script).
- [x] Consolidated history on the local branch `public-main` under the KuroNeko87 noreply identity; privacy audit of
      its tree and commit: 0 findings.
- [x] Clean-checkout build of `public-main` passes.
- [x] **KuroNeko87**: GitHub → Settings → Emails: "Keep my email addresses private" and **"Block command line pushes
      that expose my email"** enabled.
- [x] **KuroNeko87**: approval of the privacy audit, then (from the repository folder):
      ```
      git branch -M public-main main
      git push --force-with-lease=main:<recorded public HEAD> origin main
      git branch -u origin/main main
      ```
- [x] Afterwards: the read-only audit of the published repository reports 0 findings.

## Candidate 1.20.1-1.0.0-rc.1 (R7)
- [x] Every mandatory acceptance criterion of R0 met (or the candidate is not built). *Withdrawn in R8: criteria 4
      and 5 were not verified (R8-01); met in run 20261228-130715 (V5, J-jei) with the GameTests after RC-02.*
- [x] Ponder (RP, closed D-RP-03): every scene in `integration/15_PONDER_COVERAGE_MATRIX.md` present or its exclusion documented;
      compatibility configurations PC-1…12 pass on the production jar; the jar embeds exactly Ponder and Flywheel
      through Jar-in-Jar (verified ranges, no development libraries, no duplicates, no shaded classes), with their
      licence texts and notices; it works without anything fetched from developer Maven repositories; scene
      function checks PF-1…7 pass.
- [x] Release documentation lists the bundled Ponder and Flywheel versions, the supported ranges, their licence
      notices and the compatibility results (PC-1…12). Only the bundled jar is published; the unbundled
      `-Pbundle_ponder=false` build is tested (PC-12) and documented as an advanced option.
- [x] `mod_version=1.20.1-1.0.0-rc.1`; `archivesName` = mod id (R1-05); CHANGELOG section.
- [x] Forge range from the API floor (`[47.1.32,)`, D-R7-01); the run tests 47.1.32, 47.3.0, 47.4.32 and the refusal on 47.1.30.
- [x] Full verification run 20261228-121008 (`tools/verify/verify-mfr.ps1`): offline checks, clean build, GameTests, server,
      client, integrations, datapacks, release artifacts built twice and byte-identical.
- [x] Production jar on a clean server from the official Forge installer and in a clean client instance
      (CS-install); example datapack against the production jar (D-example).
- [x] In an ordinary world (part of the run above, not a separate session): a bloomery under open sky lights and
      smelts; one with a block above it refuses to light, and goes out when the sky is covered while it burns
      (the GameTest world gives its test positions no sky light, D-R4-21).
- [x] Release notes (draft: `docs/release/RELEASE_NOTES.md`; public docs reviewed again in R8), known limitations, installation, integration and datapack documentation current.
- [x] Further candidates: none; rc.1 is the last candidate (D-R8-05).

## Final 1.20.1-1.0.0 (R9, needs approval)
- [x] `mod_version=1.20.1-1.0.0` (D-R8-05).
- [x] F-version: only version strings differ from the last candidate (run 20261228-130715, 5140 entries).
- [x] `build/release`: jar, sources jar, example datapack, SHA256SUMS, SHA512SUMS; archived in `verification/20261228-130715` and rebuilt byte-identically from the RC-02 commit.
- [x] Privacy audit of the repository: 0 findings (published `main` at c4f311c, 34 commits).
- [x] **KuroNeko87**: push `main`; tag `v1.20.1-1.0.0`; GitHub release with the jar, sources jar, example datapack,
      both checksum files and the release notes (2026-12-28).
- [x] Published jar downloaded again; SHA-256 equals the validated artifact (F-publish, `aafbcc2c…78a5c`).
