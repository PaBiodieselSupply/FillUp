Building FillUp Bio
===================

Prerequisites
-------------

+ **JDK 17 or newer** — required by Android Gradle Plugin 8.13. Verified
  with JDK 21.
+ **Android SDK** with platform 36 installed, and `ANDROID_HOME` (or
  `ANDROID_SDK_ROOT`) pointing at it. Installing Android Studio is the easiest
  way to get this. If build-tools are missing, Gradle downloads them itself.
+ **Gradle 8.14.3** on your PATH *for the first build only* — see below.
  A wrapper generated earlier for 8.7 needs nothing: it reads
  `gradle-wrapper.properties` and fetches 8.14.3 on its next run.

The Gradle wrapper JAR is not in this repository
------------------------------------------------

`gradle/wrapper/gradle-wrapper.properties` is present, but `gradle-wrapper.jar`,
`gradlew` and `gradlew.bat` are not — they are binaries and could not be
generated on the machine this port was written on.

Generate them once, from the project root:

```bash
gradle wrapper --gradle-version 8.14.3
```

After that, use `./gradlew` (or `gradlew.bat`) as normal and Gradle need not be
installed globally any more.

Alternatively, just open the project folder in Android Studio — it will offer to
generate the wrapper and download the SDK components for you.

Building
--------

```bash
./gradlew assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/`.

Signed release build
--------------------

Google Play takes an Android App Bundle (`.aab`) signed with the **upload key**,
`waste-oil-mpg-release.jks`. Google then re-signs what it delivers to phones
with its own app signing key (Play App Signing, required for new apps).

The keystore and its passwords never go into git (`.gitignore` blocks `*.jks`
and `keystore.properties`), and should not go into a synced folder either: the
ThinkBook copy of this project is in OneDrive. So the passwords live next to
the key, in `C:\Users\Micha\AndroidKeys\keystore.properties`:

```properties
storeFile=C:/Users/Micha/AndroidKeys/waste-oil-mpg-release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

and one line in `C:\Users\Micha\.gradle\gradle.properties` (outside the
project) tells the build where it is:

```properties
keystoreProperties=C:/Users/Micha/AndroidKeys/keystore.properties
```

Use forward slashes in both. A `keystore.properties` in the project root also
works, for machines where the project is not in a synced folder. Without
either, release builds come out unsigned and debug builds are unaffected.

```bash
./gradlew bundleRelease
```

gives `app/build/outputs/bundle/release/app-release.aab`, for Play.

```bash
./gradlew assembleRelease
```

gives `app/build/outputs/apk/release/app-release.apk`, for installing on a
phone directly before uploading anything.

Three things about signatures that cost data if missed:

+ Android refuses to install a build over one signed with a different key.
  Going from a debug build to a release build, or from a release APK you
  installed yourself to the copy from Google Play (signed by Google's key),
  means **uninstalling first, which deletes the app's data**. Export every
  vehicle's CSV before uninstalling.
+ Google requires the upload key to be valid until at least 22 October 2033.
  Check with `keytool -list -v -keystore waste-oil-mpg-release.jks` ("Valid
  until").
+ If the upload key is lost, Google can reset it from the Play Console. The app
  signing key is held by Google and cannot be lost.

Notable build configuration
---------------------------

Three settings in this project are load-bearing and should not be changed
casually.

**`android.nonFinalResIds=false` in `gradle.properties`.**
AGP 8 makes `R` fields non-`final` by default, and a non-final `int` cannot be
used as a `switch` case label. This codebase has 8 switch statements over `R.id`
covering 32 case labels. Removing this line means rewriting all of them as
if/else chains.

**`targetSdk 36`.** Google Play has required API 36 for new apps and updates
since 31 August 2026 (https://developer.android.com/google/play/requirements/target-sdk).
Earlier builds targeted 29 to keep legacy storage; version 1.9.1 replaced that:

+ **No storage permissions.** CSV export opens the system "save as" picker
  (`ACTION_CREATE_DOCUMENT`) and import opens the system file picker
  (`ACTION_GET_CONTENT`), which covers Downloads and cloud apps. The old
  built-in file browser (`FileSelectionActivity`) and the "internal or cloud"
  choice are gone. Anything shared (CSV copy, statistics report, savings card)
  is written to the app's cache and handed out through the FileProvider.
+ **Edge-to-edge.** From API 35 the app is drawn behind the status and
  navigation bars, with no opt-out at API 36. `EdgeToEdge` (registered in
  `App`) pads every Activity's content by the system insets, so the 2014
  layouts did not need editing.
+ **Back button.** At API 36 Android stops delivering `KEYCODE_BACK`, which
  `HtmlViewerActivity` uses to go back a page. The manifest sets
  `android:enableOnBackInvokedCallback="false"` to keep the old behaviour.
  Google calls this opt-out temporary; when it is removed, move that code to
  `OnBackInvokedCallback`.

Play raises the required level every year, about a year after each Android
release, so expect to raise this again in 2027.

**`applicationId "com.pabiodiesel.fillup"`.**
The Java package is still `com.github.wdkapps.fillup` (kept for Apache 2.0
attribution and to avoid renaming 58 files), but the application id is
rebranded. This means the app installs **side by side** with a stock FillUp
install rather than upgrading it — a user migrating from stock FillUp must
export their CSV from the old app and import it into this one.

Database migration
------------------

Version 7 adds batch blend percentage and cost; version 8 adds waste oil
collected (the existing `raw_gallons` column now means oil *processed*).

Database version 6 adds `Records.fuel_type` (defaulting existing rows to
`diesel`) and creates the `Batches` table.

**The v5 → v6 migration does not run on a first install of this app, and will
not run for any existing FillUp user.** Because the application id was rebranded
to `com.pabiodiesel.fillup`, this app gets its own private database directory
and never sees a stock FillUp database. A first install therefore goes straight
to `onCreate()` at the current version; `onUpgrade()` is never called.

The migration code matters only for upgrades *between builds of this app* — for
example if an interim build reaches testers before a later schema change. It is
correct and worth keeping, but it is not on the path of a new install.

**The real migration path for an existing FillUp user is CSV**: export from
stock FillUp, import here. Prioritise testing that. Old exports have 7 or 8
fields, no fuel type column, and import as Pump Diesel.

`GasLogOpenHelper.onUpgrade()` responds to *any* failure by dropping and
recreating every table, which destroys all of the user's vehicles and fill-up
records. That behavior predates this fork and has been left alone, but a
best-effort copy of the database file is now made to `gaslog.db.bak` in the
app's private data directory before an upgrade is attempted.

There is no automated unit test coverage in this project. The device checks in
`test-data/` exercise the statistics and log screens on a phone.
