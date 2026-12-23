# Signing WinterArc releases

Android only installs an update over an existing app if both are signed with the **same key**.
Lose the key and every user has to uninstall (and lose their workout data) to get a new version.
Leak it and someone else can publish "updates" that phones will accept. So: create it once, back
it up twice, never commit it.

## 1. Create the keystore (once)

`keytool` comes with any JDK, in its `bin` folder.
Run this in PowerShell **outside the project folder**, for example in your Documents:

```powershell
keytool -genkeypair -v -keystore winter-arc-release.jks -storetype PKCS12 -keyalg RSA -keysize 4096 -validity 36500 -alias winterarc
```

- It asks for a password (use a long random one from a password manager) and for a name;
  the name is shown in the certificate, a nickname is fine.
- With PKCS12 the key password is the same as the store password.
- `-validity 36500` is 100 years, so the key never expires under you.

## 2. Back it up

Keep **two** copies of `winter-arc-release.jks` plus its password and the alias (`winterarc`):

1. In your password manager (most can store a file attachment), and
2. Offline: a USB stick or an encrypted archive somewhere other than this PC.

Never put the `.jks` file in the repository. `.gitignore` already ignores `*.jks`, `*.keystore`
and `keystore.properties`.

## 3. Give it to GitHub Actions

The release workflow (`.github/workflows/release.yml`) needs four repository secrets
(GitHub → repo → Settings → Secrets and variables → Actions → New repository secret):

| Secret | Value |
| --- | --- |
| `KEYSTORE_BASE64` | the keystore file as base64 (see below) |
| `KEYSTORE_PASSWORD` | the store password |
| `KEY_ALIAS` | `winterarc` |
| `KEY_PASSWORD` | the same password (PKCS12) |

Copy the base64 text to the clipboard in PowerShell:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("$PWD\winter-arc-release.jks")) | Set-Clipboard
```

Or set all four with the GitHub CLI from the folder holding the keystore (it prompts for the passwords
so they don't end up in your shell history):

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("$PWD\winter-arc-release.jks")) | gh secret set KEYSTORE_BASE64 --repo acaksoy/WinterArc
```

```powershell
gh secret set KEYSTORE_PASSWORD --repo acaksoy/WinterArc
```

```powershell
gh secret set KEY_ALIAS --repo acaksoy/WinterArc --body winterarc
```

```powershell
gh secret set KEY_PASSWORD --repo acaksoy/WinterArc
```

The workflow writes the key to a temporary file on the runner, signs, verifies the signature with
`apksigner` and deletes the file again. If `KEYSTORE_BASE64` is missing it stops instead of
publishing an unsigned APK.

## 4. Release

Push a version tag; the number must go up every release:

```powershell
git tag v1.0.0
```

```powershell
git push origin v1.0.0
```

The tag `v1.2.3` becomes `versionName 1.2.3` and `versionCode 10203`. The release gets
`winter-arc-1.2.3.apk` and `winter-arc.apk`; the README's Download button always points at the
latest `winter-arc.apk`.

## Building a signed APK locally (optional)

Create `keystore.properties` in the project root (it is git-ignored):

```properties
storeFile=C:/Users/you/Documents/winter-arc-release.jks
storePassword=...
keyAlias=winterarc
keyPassword=...
```

Then `./gradlew assembleRelease` writes `app/build/outputs/apk/release/app-release.apk`.
Without that file (or the CI variables) the release build comes out unsigned.

## A note on the debug build

Debug builds are signed with the Android SDK's automatic debug key and install as a separate app,
"WinterArc" (`io.github.acaksoy.winterarc.debug`), so testing never touches your real data. With a release
installed too you see two apps with the same name; App info shows which is which by its id.
