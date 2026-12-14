# Volume Edge Shortcut

[![Latest Release](https://img.shields.io/github/v/release/Jizzyyy/volume-edge-shortcut-?style=flat-square&color=111111)](https://github.com/Jizzyyy/volume-edge-shortcut-/releases/latest)
[![Android CI](https://img.shields.io/github/actions/workflow/status/Jizzyyy/volume-edge-shortcut-/ci.yml?style=flat-square&label=Android%20CI)](https://github.com/Jizzyyy/volume-edge-shortcut-/actions/workflows/ci.yml)

**Volume Edge Shortcut** is a lightweight native Android utility that adds a customizable floating shortcut at the edge of your screen to open the system volume panel with a single tap—built specifically to rescue Android phones with **broken physical volume buttons** or make one-handed volume control effortless without pulling down Quick Settings.

---

## Download APK

Unduh APK versi terbaru langsung dari halaman **GitHub Releases**:

- **[Download Volume Edge APK (Latest Release)](https://github.com/Jizzyyy/volume-edge-shortcut-/releases/latest)** — Android 8.0 (API 26)+

> **Cara install:** Download file `.apk` dari bagian *Assets* pada rilis terbaru, buka di perangkat Android kamu, lalu izinkan **Display over other apps** (*Tampilkan di atas aplikasi lain*) saat pertama kali mengaktifkan layanan.

---

## Why I Built This

When hardware volume rockers wear out or stop responding on older Android devices (like a well-used Redmi Note 10 Pro), adjusting media or ring volume becomes annoying because you constantly have to swipe down the notification shade. **Volume Edge Shortcut** solves this with zero bloat, minimal battery footprint, and instant access from any screen.

---

## Key Features

- **System-Wide Floating Edge Shortcut:** Renders cleanly over any app using Android `WindowManager` (`TYPE_APPLICATION_OVERLAY`).
- **3 Customizable Trigger Styles:** Switch between **Edge Tab**, **Handle**, or **Floating Bubble** (`overlay_edge_tab`, `overlay_handle`, `overlay_bubble`).
- **Drag & Snap with Orientation Memory:** Drag the shortcut anywhere along the left/right screen edge; its relative percentage position is preserved automatically across portrait/landscape rotations (`onConfigurationChanged`).
- **Auto-Start on Boot:** Automatically restores the shortcut after device restart via `BootReceiver` (`BOOT_COMPLETED` / `QUICKBOOT_POWERON`).
- **One-Tap System Volume Panel:** Triggers `AudioManager.adjustStreamVolume(..., FLAG_SHOW_UI)` with subtle haptic feedback—no custom fake slider, directly using the native OS volume UI.
- **Lightweight & R8 Optimized:** Zero third-party bloat, built with Kotlin, AndroidX Core, Material Components, and R8 code/resource shrinking enabled.

---

## Tech Stack & System APIs

| Component | Implementation |
| :--- | :--- |
| **Language** | Kotlin (JVM 17) |
| **Min / Target SDK** | API 26 (Android 8.0) / API 34 |
| **Overlay Engine** | `WindowManager` + `SYSTEM_ALERT_WINDOW` |
| **Background Lifecycle** | `ForegroundService` (`specialUse`) + `NotificationCompat` |
| **Volume Control** | `AudioManager` (`FLAG_SHOW_UI`) |
| **Boot Persistence** | `BroadcastReceiver` (`BOOT_COMPLETED`) + `SharedPreferences` (`PrefsManager`) |

---

## Local Build & Verification

```bash
./gradlew lintDebug assembleDebug assembleRelease
```
