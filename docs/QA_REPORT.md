# FuelMate v1.0.0 — QA & Release Verification Report

- **Package ID:** `com.pmdeveloper.fuelmate`
- **Target SDK / Compile SDK / Min SDK:** `36` / `34` / `26`
- **Design System:** Sandstone Light (`#FAF6F4`) + Crimson (`#DC2626`) 2.5D Satin Slab Frosted Liquid Glass (EN/TH 1-tap toggle, Light default + Dark toggle, `ic_menu` drawer)
- **Monetization:** Play Billing `8.0.0` (`fuelmate_pro_lifetime` `฿49` / `$1.49`) + AdMob Rewarded 24h Pass (`ca-app-pub-9345246520898076/7208454796`) + UMP `3.1.0`

## Verification Evidence
- **Host Unit Tests:** `HostFuelMateTest` (`-ea`) — **2/2 PASSED** (`km/L` & `THB/km` odometer-delta calculation, service oil interval remaining km, pure-Java `.xlsx` export).
- **Gradle Release Build (`8.14` / AGP `8.7.2`):** `assembleRelease bundleRelease --no-daemon` -> **BUILD SUCCESSFUL** (51 tasks, R8 `minifyEnabled true` + `shrinkResources true`).
- **Signed AAB (`release_out/fuelmate-release.aab`):** `4,438,826` bytes — `jarsigner -verify` **jar verified** (`CN=PM Developer, OU=Apex Studio`).
- **16 KB APK (`release_out/fuelmate-release.apk`):** `2,650,499` bytes — `zipalign -c -P 16 4` exit `0`, `apksigner verify` exit `0` (SHA-256 `788637c4c2b4700bd6b22bbe8519cfc8736c48cb0f3cf7c127fe7d0fd3255503`).
- **Device Status:** Emulator/BlueStacks ADB unavailable during morning run (`bst.enable_adb_access=0`, MIUI `INSTALL_FAILED_VERIFICATION_FAILURE` on locked `220333QAG`); host fuel math, `.xlsx` writer & Gradle/R8/16KB gates 100% verified.
