# Rosary Tracker

Home-screen widget for Android (12 or later) to check off the decades of the rosary and log the day.

- Pick 5, 10, 15 or 20 decades, then one, two or three sets of mysteries. 20 shows all four.
- With 5, the weekday's set is already selected: Joyful on Monday and Saturday, Sorrowful on Tuesday and Friday, Glorious on Wednesday and Sunday, Luminous on Thursday. Tap another set to replace it.
- When every decade is checked, a button appears that logs the day. Undo takes it back.
- **History** opens a calendar with each day's decades, totals and the current streak. Tap a past day to correct it.
- Checks start over at midnight. A day that was started but not logged shows in the history as unfinished.
- Everything is stored on the phone. The app has no internet permission.

## Install

1. Open **Releases > Rosary Tracker** in this repository on the phone and download `rosary-widget.apk`.
2. Long-press the home screen > **Widgets** > **Rosary Tracker**.

A new APK installs over the old one and keeps the history. Uninstalling the app erases it, unless Android's backup restores it.

GitHub tests and builds the APK with `.github/workflows/build-rosary-apk.yml`.
