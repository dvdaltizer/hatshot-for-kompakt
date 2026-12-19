# Hatshot for the Mudita Kompakt

An 8-bit western where everyone is a snail. Shoot the hats off the outlaws. Nothing gory. Made for E Ink, in black and white.

Made by Slow Pixels, not by Mudita.

## Get the app

It's at [slowpixels.com/hatshot](https://www.slowpixels.com/hatshot/). It's free.

## Build it

It's written in plain Kotlin, with no libraries. You need JDK 17 and the Android SDK. Then run:

```
./gradlew assembleRelease
```

Without a key of your own, the build is signed with Android's debug key. An app you build yourself can't install over the one from slowpixels.com, because the keys are different.

This is the code of version 1.3.4. I work on the apps privately and share the code here, so a few comments mention notes that aren't included.

## License

My code is under the [MIT license](LICENSE), © 2026 David Altizer. Other people's work in the app keeps its own license:

- **Libraries and fonts** are listed in [NOTICES.txt](app/src/main/assets/licenses/NOTICES.txt).

The license covers the code. It doesn't cover the Slow Pixels name, the app's name, its icon or Mosey the snail. If you publish your own version, give it a name and icon of its own.
