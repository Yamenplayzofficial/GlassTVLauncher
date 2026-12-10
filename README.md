# Glass TV Launcher (Stage 1)

A native Android home-screen launcher (Kotlin + Jetpack Compose) with a
Liquid Glass look. Independent project, not affiliated with or endorsed by Apple.

**Stage 1 includes:** real HOME launcher registration, automatic discovery of
installed apps (real icons + names), tap to launch, long-press + drag to
rearrange (saved), search, recent apps, clock, glass settings panel
(set default launcher, glass intensity, reset layout), portrait + landscape.

## Build the APK from your tablet (no PC, no Android Studio)

You only need a free GitHub account (github.com) and a browser on your tablet.

1. Sign in to GitHub and create a **New repository** (private is fine).
2. In the repo tap **Add file -> Upload files**, choose the ZIP you downloaded
   (leave it zipped), then **Commit changes**.
3. Tap **Add file -> Create new file**. In the name box type exactly:
   `.github/workflows/build-apk.yml`
   (typing the slashes creates the folders). Paste in the whole contents of the
   `build-apk.yml` file that came with the ZIP, then **Commit changes**.
4. Open the **Actions** tab. A run called *Build debug APK* starts by itself
   (or tap it -> **Run workflow**). The first build takes about 5-10 minutes.
5. When it shows a green check, open the run, scroll to **Artifacts** and tap
   **GlassTV-debug-apk** to download it. Extract the downloaded ZIP
   (My Files -> tap the ZIP -> Extract) to get `app-debug.apk`.
6. Tap `app-debug.apk` to install. Allow "Install unknown apps" for your
   browser/My Files if Android asks. If Play Protect warns, choose
   **Install anyway** (it is a debug build you made yourself).

## Make it your home screen

Open the app and tap **Set default** on the banner (or Settings gear ->
Default launcher), then choose **Glass TV Launcher** -> Home app.
Alternative: Android Settings -> Apps -> Choose default apps -> Home app.

## Using it

- Tap an icon to open the app.
- Long-press an icon, then drag to rearrange. Drag near the top/bottom edge to scroll.
- Magnifier = search (Enter opens the first match). Gear = launcher settings.
- Home button while open = jump back to the start.

## If the build fails

Open the failed run in the Actions tab, tap the red step, and copy the last
red error lines. Send them back and the fix is usually one small edit.

## Optional: Codespaces

If you prefer a cloud computer: repo -> Code -> Codespaces -> Create. In its
terminal: `unzip *.zip`, `cd GlassTVLauncher`, `gradle assembleDebug`
(or just rely on the Actions workflow).
