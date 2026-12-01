# My Finance Android app

Native Android app in Kotlin and Jetpack Compose. The app provides Home, Activity, Plans, Ask and Review screens, including a swipeable stacked-card wallet for credit cards, category questions backed by your existing Firefly categories, and optional direction-specific rules for incoming deposits and outgoing payments. Activity Insights summarize cash flow, spending categories, which ledger account paid, top payees, and saved net-worth snapshots from existing read-only APIs. The UI uses a vivid blue, lavender and aqua palette with glass-inspired cards and a floating navigation dock; dark appearance follows the phone's system setting, using near-navy backgrounds, solid high-contrast surfaces and restrained accent lighting. Open unknown/unparsed message reviews can trigger a private generic notification that opens the matching item. For known-sender messages, checked local-model transaction suggestions prefill details for your review; the owner can correct them and must tap **Review and save transaction** before the normal duplicate/reconciliation flow proceeds. Suggestions never post on their own. Message-review notification lock-screen text omits message and transaction details. The app connects to the private bridge and keeps the API token and SMS HMAC secret encrypted with Android Keystore. Build 9 adds opt-in incoming SMS reception with on-device secret filtering, a Keystore-encrypted offline outbox, WorkManager retries, and biometric locking. Follow [docs/android-sms.md](../docs/android-sms.md) before enabling SMS; keep the existing SMS forwarder until end-to-end phone verification. The app does not create or post ledger entries without the owner's explicit review action.

## Design direction

- Use Firefly III's green-ledger visual language and clear account/category hierarchy.
- Use Waterfly III's Material 3 dashboard cards and compact transaction-list patterns as visual inspiration only: <https://github.com/dreautall/waterfly-iii>.
- FireflyMobile is another Kotlin client reference, but this app remains a separate client for the versioned bridge API: <https://github.com/emansih/FireflyMobile>.
- No source code or assets are copied from those projects.

## Build in Docker

The Android SDK and Gradle are isolated in a separate Docker image; this does not install Java or Android tooling on the host or touch the finance service containers. From the repository root:

```sh
docker build --platform linux/amd64 -t my-finance-android-builder ./android-app
mkdir -p ./android-app/dist
docker run --rm --platform linux/amd64 \
  -v "$PWD/android-app:/workspace" \
  -v "$PWD/android-app/dist:/out" \
  -v "$HOME/.gradle:/root/.gradle" \
  -v "$HOME/.android:/root/.android" \
  my-finance-android-builder \
  sh -c 'gradle --no-daemon --no-watch-fs assembleDebug && cp app/build/outputs/apk/debug/app-debug.apk /out/my-finance-debug.apk'
```

The builder image contains the pinned Android command-line tools, Android API 37 platform/build tools, and Gradle. The project directory is mounted into the container so each build uses current source; the Android Gradle cache and debug signing key persist on the host. Output: `android-app/dist/my-finance-debug.apk`. This debug APK is for personal sideloading; it is not a signed release build.

The app connects to `https://finance.tail1cee0a.ts.net` by default. The phone needs access to the owner's Tailscale network. Paste the existing bridge API token into the app once; the app stores the token encrypted with a key held by Android Keystore.
