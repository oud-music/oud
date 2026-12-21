# Oud lab (عود تجريبي)

This folder only exists to mark a build that belongs to the lab app. Touching it makes the
`build lab` workflow run and keeps the main app's build out of the same commit.

The lab app is the same source tree built with `-PoudLab=true`: its own applicationId
(`com.oud.lab`), its own label (عود تجريبي) and its own version line (`0.0.lab.<sha>`), signed
with the same key as the main app. It installs alongside the main app and never over it.

- the phone library now also files every phone song under one album named على الجهاز, so the source is visible in the library.

- fixed: the permission request failure is reported through recovery.capture, not recovery.run.

- kept PhoneMusicLibrary whole so the built APK can be checked for it by name.

- the phone album is bookmarked too, so it shows in Albums whether or not the app is signed in.

- the app now says at launch how many phone tracks it found, or that the permission is missing.

- the status line is a plain Arabic string, not a string resource, so it cannot miss the build.

- the phone card cover is library_cover_phone.webp (hand-drawn, graphite).

- the add-song sheet has an على الجهاز tab, and the card uses the violet tile until his own art arrives.

- the phone card cover is his own art (orange-red SD card), cropped to full bleed.

- fixed: the phone tab needed kotlinx.coroutines.flow.first.

- the phone card and tab use written-out Arabic text, not new string resources (the resource generator did not see them).

- the scan no longer trusts IS_MUSIC: it accepts audio/*, drops clips under 30s and alert folders, and the toast shows kept out of scanned.

- query() needs the selection args typed when the selection is null, or Kotlin picks the CancellationSignal overload.

- the scan now reads every external volume, counts what each stage drops, and writes the numbers to Settings so the sheet and the phone screen show them permanently.

- a folder he picks himself is read with DocumentFile and a persistable permission, so songs show up whether or not the media scanner indexed them; the Files-table probe now says when it is refused instead of reporting zero.

- the app answers ACTION_VIEW for audio files now, imports the file as a phone song and plays it in its own player.

- a new optional parameter goes before the trailing song-list lambda, or every existing call site stops compiling.

- phone songs get their cover from the file first, then from the same thumbnail source as online tracks, saved on disk; lyrics come from the same providers and are cached.

- lyrics are matched by a chain of attempts with a duration check, and an artist cover he picks is stored once and carried through every scan.

- an inline runCatching around a chain of suspend calls needs its type written out, or the compiler cannot infer it.

- a Flow needs kotlinx.coroutines.flow.first imported in every file that calls it.

- the app is called Oud now, and every brand surface reads one file: drawable-nodpi/oud_mark.webp.

- the final mark assets are in: adaptive foreground and monochrome, notification glyph at three densities, the splash art on #252827, and one in-app mark file.

- the notification mark is the two-wave version, sharper at 24dp.

- new logo everywhere; offline songs keep their cover and lyrics; a per-song cover from the gallery; the previous button is no longer grey.
