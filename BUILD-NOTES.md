# Noor AOD v1.0.0 — build notes (22 Dec 2026)

Source complete in ~/workspace/noor-aod (Kotlin + Jetpack Compose).
Gradle cannot run in this VM (Java loopback blocked) — CI build required.

## Parent browser steps (exact)
1. GitHub: create private repo rrktechnologies/nooraod (empty, no README).
2. GitHub Settings > Developer settings > Fine-grained tokens > 'Muse Roz Bhakti'
   > Repository access > add nooraod > Save. (Push currently 404s: repo not in PAT scope.)
3. Push all files (gh_push_files.py, gradlew must be mode 100755 — fix after push if needed).
   First commit via Contents API if repo empty (Git Data API 409 on empty repo).
4. Codemagic: add app from GitHub repo nooraod; signing group `noor_aod_signing`
   upload signing/noor-aod-release.keystore (passwords in signing/.passwords, alias nooraod).
5. Run workflow noor-aod-debug first -> APK phone test. Then noor-aod-release -> AAB+APK.
6. Verify signer is Atollix Global release (not debug), version 1.0.0, no INTERNET permission.
7. Play submit only on user haan. Declarations needed: overlay, notification access,
   accessibility (lock only), foreground service specialUse, exact-alarm NOT used.
