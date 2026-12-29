# MicroDepths (Windows and Android)

The game is `app/index.html`. Every push to `main` builds both installers and publishes them as a GitHub release. Installed apps find that release and update.

## One-time setup
1. Create a **public** GitHub repository (the apps cannot read releases from a private one).
2. Under **Settings → Secrets and variables → Actions**, add two repository secrets:
   - `ANDROID_KEYSTORE_BASE64`
   - `ANDROID_KEYSTORE_PASSWORD`
3. Upload everything in this folder, including `.github`, to the `main` branch. GitHub Desktop or `git push` keeps the folders intact.
4. Watch the **Actions** tab. When it finishes, download the `.exe` or `.apk` from **Releases**.

Keep the signing key and password backed up and private. Android only installs an update signed with the same key.

## Publishing an update
Replace `app/index.html` with your new game file (keep the name), then commit and push.

## Installing
- **Windows:** run the setup `.exe`. It is not code-signed, so SmartScreen may warn: choose More info → Run anyway.
- **Android:** open the `.apk` and allow installing from that source. Android always asks you to confirm each update.

## Test locally
`npm install` then `npm start`.
