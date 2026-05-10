# HuriBatas TV — Android TV App

A standalone Android TV / Android phone app for watching HuriBatas TV channels (techjail.net).

No PC needed once installed. Just open the app on your TV — channels load automatically, fresh stream tokens are fetched on every play.

## How to build the APK (free, ~10 minutes, no installs needed)

You'll use **GitHub Actions** to build the APK in the cloud. You just need a free GitHub account.

### Step 1: Create a GitHub account
Go to https://github.com and sign up (free). Verify your email.

### Step 2: Create a new repository
1. Click the **+** button (top-right) → **New repository**
2. Name it `HuriBatasTV` (or anything)
3. Set it to **Private** if you prefer
4. Click **Create repository**

### Step 3: Upload these project files
1. On the new empty repo page, click **uploading an existing file** (the link in the middle of the page)
2. **Drag the entire contents of this folder** (the unzipped project) into the upload area — including the hidden `.github` folder
3. Scroll down and click **Commit changes**

> Tip: if the `.github` folder doesn't appear in your file manager, enable "Show hidden files" before dragging.

### Step 4: Wait for the build
1. Click the **Actions** tab at the top of your repo
2. You'll see a workflow running called "Build APK" (yellow circle = in progress)
3. Wait ~5 minutes until it shows a green checkmark

### Step 5: Download the APK
1. Click on the completed workflow run
2. Scroll to the bottom — you'll see **Artifacts** with `HuriBatasTV-debug-apk`
3. Click it to download a ZIP. Inside is `app-debug.apk`

### Step 6: Install on your Android TV

**Easiest method — Send Files to TV** (works on any Android TV):
1. On your TV: install **Send Files to TV** from Google Play
2. On your phone: install the same app
3. Put the APK on your phone (email it to yourself, USB transfer, etc.)
4. Open Send Files to TV on both devices → send the APK to your TV
5. On TV: open file manager → tap the APK → install
6. You may need to enable "Install unknown apps" the first time (TV will prompt)

**Alternative — USB stick:**
1. Copy the APK to a USB drive
2. Plug into your TV
3. Open the TV's file manager → navigate to the USB → tap the APK → install

### Step 7: Open the app
After install, the app appears in your TV's app launcher as **HuriBatas TV**. Open it.

## How it works

- App opens to a channel grid (logos + names) — same channels as the website
- Use TV remote to navigate, OK to select, Back to return from playback
- Search box at the top filters the channel list
- ExoPlayer handles HLS streaming with auto-retry if the token expires
- Every channel click fetches a fresh stream URL — no 24-hour expiry to worry about

## If channels stop loading in the future

If the techjail site changes its URL structure, edit `app/src/main/java/com/huribatas/tv/TvApi.kt`:
```kotlin
private const val BASE = "http://tv.techjail.net"
const val CHANNELS_PAGE = "$BASE/v9x9/"          // <-- update this
const val GETLINK = "$BASE/huritv9/getlink.php"  // <-- and this
```
Then commit, GitHub rebuilds, download new APK, reinstall.

## Tested on
- Android TV (Sony Bravia, Mi TV)
- Fire TV
- Android phones / tablets
- Min Android version: 5.0 (API 21)
