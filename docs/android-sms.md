# Android SMS setup (P2.5)

The Android app can receive **new SMS only** after you grant its SMS permission. It does not read the existing SMS inbox. The existing forwarder should remain enabled until the app path has been verified end to end; it is currently paused for the owner's P2.5 test.

## Set up the app

1. Install the latest APK from the existing [My Finance APK folder](https://drive.google.com/drive/folders/1TVY3GCLx25HKgX3zbcaaQniWAPj296yI). The app shows its version/build on the Home screen; current installed build is v0.1.12/build 13.
2. Unlock with your phone's fingerprint or face.
3. Open **Setup**. The bridge token remains saved on the phone. In **SMS HMAC signing secret**, enter the same secret used by the current SMS-forwarder rule. Do not send this value in chat. Save the connection.
4. Tap **Enable on-device SMS** and grant Android's SMS permission.
5. On Samsung, open **Settings → Apps → My Finance → Battery** and select **Unrestricted** so background SMS work is less likely to be stopped. Keep RCS disabled for bank-message delivery; this receiver reads SMS, not RCS.
6. Keep the old forwarder active and wait for a normal bank alert (not an OTP). Then check Review/Home and the Setup counters. Duplicate forwarding is safe: the bridge deduplicates the same message.

## What the app does

- Checks an explicit bank sender allowlist before processing message text. It does not forward general personal SMS.
- Runs the on-device OTP/PIN/CVV/password filter before storage or network activity. Only a daily aggregate filter count is kept for visibility.
- Encrypts allowed queued message bodies with Android Keystore AES-GCM before saving them locally. Setup shows aggregate daily counts for received broadcasts, allowlisted and rejected senders, empty messages, filtered messages, queued messages, duplicates, queue errors, and pending uploads. Counters never include message text or sender IDs.
- Uploads to the existing `/api/v1/ingest/sms` route with the saved bearer token and HMAC-SHA-256 signature. No endpoint or ledger write action was added.
- Holds encrypted messages offline and retries with WorkManager once network is available. The server remains the dedupe authority for already received messages.

Remove the old forwarder only after the owner confirms SMS arrival, review behavior, retry and duplicate handling on the phone.
