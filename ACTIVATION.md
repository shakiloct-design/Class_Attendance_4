# Offline single-device APK activation

This app does not use a server. Its final release APK is locked to one Android phone by that phone's Android ID and the release signing certificate.

## One-time GitHub setup

Create one Android signing key and keep it permanently. The alias must be `upload` because the project uses that alias.

```powershell
keytool -genkeypair -v -keystore my-upload-key.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

In the GitHub repository, open **Settings > Secrets and variables > Actions** and add these repository secrets:

* `KEYSTORE_BASE64`: run `[Convert]::ToBase64String([IO.File]::ReadAllBytes("my-upload-key.jks"))` in PowerShell and copy the output.
* `STORE_PASSWORD`: the keystore password.
* `KEY_PASSWORD`: the key password.

Do not add `my-upload-key.jks` or passwords to GitHub files.

## Lock the final APK to a phone

1. Leave `DEVICE_BINDING_HASH` absent/blank and run the GitHub action once. Install that release APK only on the target phone.
2. The app will show a 64-character activation code. Copy it exactly.
3. Add a GitHub Actions secret named `DEVICE_BINDING_HASH` containing that code, then run the workflow again.
4. Install the newly built release APK on the same phone. It opens normally; the same APK on another phone shows the locked screen.

The exact same signing key must be used for both builds. A factory reset, a different Android user profile, or changing the signing key needs a new activation build.

This is an offline deterrent, not an impossible-to-break DRM system: a skilled attacker with a modified APK can bypass local checks. Release minification/obfuscation is enabled and backups are disabled to make casual copying and inspection harder.
