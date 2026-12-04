# MariSolat iOS

Prefix Xcode commands with `DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer` if `xcode-select` still points at the Command Line Tools.

```bash
cd ios && xcodegen generate
cd ios/Teras && swift test
cd ios && xcodebuild -scheme MariSolat -destination 'platform=iOS Simulator,name=iPhone 17' -derivedDataPath build build

# run on the simulator
xcrun simctl boot "iPhone 17"
xcrun simctl install booted build/Build/Products/Debug-iphonesimulator/MariSolat.app
xcrun simctl launch booted my.marisolat
xcrun simctl io booted screenshot shot.png
xcrun simctl shutdown booted
```

## Pinned packages

- firebase-ios-sdk 13.2.0 (exact)
- GoogleSignIn-iOS 10.1.0 (exact)

Firebase iOS app id: `1:140213746226:ios:4e84cf140811bd3b5d5a2b` (bundle `my.marisolat`).
