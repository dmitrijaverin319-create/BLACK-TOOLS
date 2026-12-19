# BLACK TOOLS 1.0.0

Android floating companion app with a black/red UI.

## Included
- Draggable floating launcher bubble.
- Overlay panel.
- Earnings calculator.
- Session timer.
- GitHub Actions workflow for a debug APK.

## Build
Use JDK 17, Android SDK 35, and Gradle 8.7:
`gradle assembleDebug`

Or push to GitHub and run the Android Build workflow.

## Permissions
Android's "Display over other apps" permission is required for the floating panel.
A persistent notification is shown while the overlay service is active.

## Boundaries
This is a standalone companion. It does not read or modify Black Russia memory,
inject code, automate gameplay, bypass anti-cheat, or alter game files.
