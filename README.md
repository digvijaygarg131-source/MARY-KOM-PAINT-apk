# Mary Kom Paint (Hapur) — Android App

Official e-commerce and bulk order Android app for **Mary Kom Paint (Hapur)** with All-India delivery, Litre / Bucket / Drum quantity options, COD & Paytm checkout, and direct owner dispatch to **Nitin Garg (9627439000)**.

## Direct APK Download

- **Direct Debug APK Download:** [Download MaryKomPaint-debug.apk](https://github.com/digvijaygarg131-source/MARY-KOM-PAINT-apk/releases/latest/download/MaryKomPaint-debug.apk)
- **All Releases:** [GitHub Releases](https://github.com/digvijaygarg131-source/MARY-KOM-PAINT-apk/releases)
- **Automated Builds:** [GitHub Actions](https://github.com/digvijaygarg131-source/MARY-KOM-PAINT-apk/actions)

## Automated GitHub Actions Workflow

Every push to `main` or `master` (or any `v*` tag, or manual trigger in the **Actions** tab) automatically:
1. Restores the registered `debug.keystore` from `debug.keystore.base64` so Firebase & Google Sign-In work out of the box.
2. Runs `./gradlew assembleDebug`.
3. Uploads `MaryKomPaint-debug.apk` as a workflow artifact and publishes it to the **Latest Release** for direct phone installation.
