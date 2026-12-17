# World Clock & Alarm — how to get the APK

## Option A: Android Studio (on a PC/Mac)
1. Install Android Studio (developer.android.com/studio).
2. File > Open > choose this folder. Wait for "Gradle sync" to finish.
3. Menu: Build > Build Bundle(s) / APK(s) > Build APK(s).
4. Click "locate" in the popup: app/build/outputs/apk/debug/app-debug.apk
5. Send that file to your phone, tap it, allow "Install unknown apps", install.
   (Or plug in the phone with USB debugging and press the green Run button.)

## Option B: No Android Studio (GitHub builds it for you, free)
1. Create a free account on github.com and a new repository.
2. Upload ALL files of this folder (including the hidden .github folder).
3. Open the repo > Actions tab > "Build APK" > Run workflow (or it runs by itself).
4. When the green check appears, open the run and download "WorldClock-APK".
5. Unzip it, send app-debug.apk to your phone, tap to install.

## On the phone
Open "World Clock", tap "Change country / state / time zone", pick country then
state/zone. Tap "Add widget to home screen". Allow notifications.
