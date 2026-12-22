# Keyline Morse

Native Android (Kotlin + Jetpack Compose) app for learning Morse code by **receiving** (ear training) and **sending** (straight key, Iambic dual paddle, and beginner tap pads).

## APK Output
- Built installable APK: `app/build/outputs/apk/debug/app-debug.apk` (also copied to `/home/antigravity/KeylineMorse-v1.0.0.apk`)
- Package: `com.keyline.morse` (`minSdk 24`, `targetSdk 35`, version `1.0.0`)

## Features
- **Learn**: 40-level Koch method progression (`K, M, U, R, ...`), accuracy rings for Receive & Send, daily streak, and Focus Spots highlighting your lowest-accuracy characters.
- **Receive**: Koch, Letters, Numbers, Words, Ham QSOs/Callsigns, Weak Spots, and Custom text drills. Includes Farnsworth spacing, instant slower replay, live oscilloscope tape, glowing signal lamp, Ear-Only / Dots-Shown toggle, Tap Choices or Type Answer input, and automatic Koch level-up suggestions at >= 90% accuracy.
- **Send**:
  - **Guided Drill** (scores every keyed character live with instant accuracy and WPM readout)
  - **Free Key** (real-time CW decoder with copy, clear, and CW audio playback of your message)
  - **Keyer Modes**: Straight Key (press-and-hold), Iambic Mode B & A dual paddle (true multitouch squeeze + Mode B release memory), and Tap Pads for beginners.
- **Chart**: Complete International Morse Code reference (Letters, Numbers, Punctuation, Prosigns, Q-Codes) with rhythm mnemonics, per-character accuracy badges, tap-to-hear audio, and a **Text -> Morse Beacon** transmitter.
- **Settings**: Character WPM (5-40), Effective Farnsworth spacing WPM, Tone frequency (350-1000 Hz), Volume, Audio / Haptics / Screen Lamp / Rear Flashlight (Torch) toggles, Adaptive Decoder toggle, Paddle Swap, and Dark / Light theme.

## Build & Test
```bash
gradle --no-daemon testDebugUnitTest assembleDebug
```
