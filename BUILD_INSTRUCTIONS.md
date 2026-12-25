# BUILD & INSTALL INSTRUCTIONS — GAME BOOSTER (NO ANDROID STUDIO NEEDED)

You do **NOT** need Android Studio to install or rebuild **GAME BOOSTER**. Choose whichever option fits best:

---

## Option 1 — Install Directly on Your Phone (Fastest — Zero Setup)
Use the pre-built, **signed & R8-optimized release APK**: **`GAME_BOOSTER.apk`** (~1.7 MB, APK Signature Scheme v2 + v3, `minSdk 26` / `targetSdk 35`).

1. Copy `GAME_BOOSTER.apk` to your Android phone (USB cable, Google Drive, AirDrop/Nearby Share, email, etc.).
2. Tap `GAME_BOOSTER.apk` on your phone.
3. If prompted, allow **Install unknown apps** for your file manager or browser.
4. Tap **Install**, then open **GAME BOOSTER**.
5. Optional: when enabling the Floating Gaming HUD, Android will ask you to allow **Display over other apps**.

> **Note:** On Google Play Protect, sideloaded personal APKs may display an "unrecognized app" prompt — tap **More details > Install anyway** if you built/trust this file.

---

## Option 2 — Rebuild in the Cloud with GitHub Actions (Zero Local Software)
Included workflow: `.github/workflows/build-apk.yml`

1. Upload the `GAME_BOOSTER` folder to a GitHub repository.
2. Open the **Actions** tab on GitHub and run **Build GAME BOOSTER APK** (it also runs automatically on every push to `main`).
3. Download the ready-to-install APK from **Artifacts**:
   - `GAME_BOOSTER-debug-apk` (installable directly on any Android 8+ device)
   - `GAME_BOOSTER-release-unsigned-apk` (minified release build)

---

## Option 3 — One-Click Command-Line Build (No Android Studio IDE)
Requires only **JDK 17** and lightweight **Android Command-Line Tools** (~150 MB, instead of the full Android Studio IDE):

1. Install JDK 17 (`openjdk-17-jdk` / Temurin 17).
2. Download only the **Command line tools** from developer.android.com/studio#command-line-tools-only and extract to e.g. `$HOME/android-sdk/cmdline-tools/latest`.
3. Install SDK 35 once:
   ```bash
   yes | sdkmanager --licenses
   sdkmanager "platforms;android-35" "build-tools;35.0.0" "platform-tools"
   ```
4. Set `ANDROID_HOME=$HOME/android-sdk`.
5. Run the included one-click script:
   - **Linux / macOS:** `./build-apk.sh` (outputs installable `GAME_BOOSTER.apk`)
   - **Windows:** `build-apk.bat` (outputs installable `GAME_BOOSTER.apk`)
   - **Signed release (optional):**
     ```bash
     KEYSTORE_PATH=my-key.jks KEYSTORE_PASS=yourpass KEY_ALIAS=myalias ./build-apk.sh release
     ```

---

## Option 4 — Android Studio (Optional)
1. Extract `GAME_BOOSTER_PROJECT.zip` and open `GAME_BOOSTER/` in Android Studio.
2. Wait for Gradle Sync, then choose **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
3. For a Play Store release, use **Build > Generate Signed Bundle / APK...**.

---

## Installing via ADB (USB)
```bash
adb install -r GAME_BOOSTER.apk
```
