# nikk's tv

A Fire TV app that lets an iPhone mirror its screen to the TV, with nothing to set up on the TV after the first install.

- Every push to `main` builds the app. The finished `tv.apk` is under Releases.
- Look of the clock screen: `IdleStyle` in `app/src/main/kotlin/io/github/jqssun/airplay/ui/IdleScreen.kt`
- Default name and options: `app/src/main/kotlin/io/github/jqssun/airplay/Prefs.kt`

Based on [AirPlay Server](https://github.com/jqssun/android-airplay-server) by jqssun and
[UxPlay](https://github.com/FDH2/UxPlay). Licensed under GPL-3.0 (see `LICENSE`): anyone given the app must also be
offered this source code.
