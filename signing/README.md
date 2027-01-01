The signing key is not in this repo. It lives in the `SIGNING_KEY` Actions secret (the keystore as base64), and the build
writes it to `signing/tv.keystore`. Android only installs an update signed with the same key, so keep a backup: without
it, everyone has to uninstall and reinstall. The password in `app/build.gradle.kts` is useless without the key file.

Builds 1 to 4 used an older key that is still in this repo's history. It is retired: never use it again.
