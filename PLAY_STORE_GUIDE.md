# Publishing VoiceTask as a $0.99 Paid App on Google Play

Because VoiceTask uses a **one-time upfront purchase ($0.99)** with **zero ads and zero in-app paywalls**, you do **not** need Google Play Billing SDK, backend receipt verification, or ad mediation.

---

## Step 1: Confirm Your Permanent Package ID (`applicationId`)

Before your first upload to Google Play Console, verify `applicationId` in `app/build.gradle.kts` (currently `com.voicetaskbreakdown.app`).
> **Important:** Google Play locks your `applicationId` permanently after your first upload. Choose a unique reverse-domain ID you want to keep forever (e.g., `com.yourname.voicetask`).

---

## Step 2: Generate Your Private Upload Keystore (Keep Safe!)

Run this once on your computer (not committed to Git — `.jks` and `keystore.properties` are already gitignored):

```bash
keytool -genkeypair -v \
  -keystore voicetask-upload.jks \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -alias voicetask
```

Then copy `keystore.properties.example` to `keystore.properties` and fill in your passwords. Back up `voicetask-upload.jks` securely in a password manager or encrypted backup.

---

## Step 3: Build the Signed Release App Bundle (`.aab`)

```bash
./gradlew testDebugUnitTest bundleRelease
```

Your Play Store upload file will be created at:
```
app/build/outputs/bundle/release/app-release.aab
```

R8 code shrinking (`isMinifyEnabled = true`) and resource shrinking (`isShrinkResources = true`) are already enabled for release builds.

---

## Step 4: Publish Your Free HTTPS Privacy Policy URL

Google Play requires a live HTTPS Privacy Policy URL. This repository already includes `docs/privacy-policy.html`:

1. Open your GitHub repository **Settings → Pages**.
2. Under **Build and deployment → Source**, choose **Deploy from a branch**.
3. Select branch **`main`** and folder **`/docs`**, then click **Save**.
4. Your live Privacy Policy URL will be:
   `https://tarson12591.github.io/VoiceTaskBreakdown/privacy-policy.html`

---

## Step 5: Set Up Google Play Console ($0.99 Paid App)

1. **Register Developer Account:** Create a Google Play Console account ($25 one-time fee) and complete identity verification.
2. **Set Up Payments Profile (Required to sell paid apps):**
   - In Play Console, go to **Setup → Payments profile** and connect your bank account + tax info so Google can disburse your app sales payouts.
3. **Create App:** Click **Create app**, name it **VoiceTask** (or your chosen name), select **App** and **Paid**.
4. **Set Price to $0.99:**
   - Go to **Monetize → Products → App pricing** → click **Set price** → enter **$0.99 USD** (Google Play automatically converts local prices across countries; note that you can change a Paid app to Free later, though Google Play does not allow switching a Free app back to Paid).
5. **Store Listing Assets Needed:**
   - App icon: `512 × 512 px` PNG
   - Feature graphic: `1024 × 500 px` PNG/JPEG
   - At least 2 phone screenshots (plus optional tablet / Chromebook screenshots)
   - Short description (≤ 80 chars) and Full description
6. **App Content & Data Safety Form:**
   - **Privacy Policy:** Paste your GitHub Pages URL from Step 4.
   - **Ads:** Select **No, my app does not contain ads**.
   - **Data Safety:**
     - Offline mode stores everything locally on the device (not collected/shared by developer).
     - Mention that optional user-configured Gemini API key sends only task text/deadline directly from the device to Google's Gemini API when enabled by the user.
   - **App Access:** Select **All functionality is available without special access**.
   - **Content Rating:** Complete the IARC questionnaire (Productivity utility).
7. **Closed Testing (Personal Accounts Only):**
   - Personal Play Console accounts created after Nov 2023 must run a **Closed test with at least 12 opted-in testers for 14 continuous days** before applying for Production access.
   - Upload `app-release.aab` to the **Closed testing** track first, enroll 12+ testers via email list, keep it active for 14 days, then click **Apply for production**.
8. **Release to Production:**
   - Upload `app-release.aab` (with Play App Signing enabled) to **Production**, submit for Google Play review, and your $0.99 app will go live on Android phones, tablets, and Chromebooks!
