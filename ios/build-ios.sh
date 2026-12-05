#!/bin/sh
set -eu
cd "$(dirname "$0")"
if ! xcrun --find xcodebuild >/dev/null 2>&1; then
    echo '需要完整 Xcode 和 iOS SDK；Command Line Tools 不能构建 iOS 应用。' >&2
    echo '安装兼容当前 macOS 的 Xcode，并在 Xcode > Settings > Locations 选择 Command Line Tools。' >&2
    exit 1
fi
xcrun xcodebuild -project KumaViewer.xcodeproj -scheme KumaViewer \
    -configuration Debug -sdk iphonesimulator \
    -destination 'generic/platform=iOS Simulator' \
    -derivedDataPath build/DerivedData CODE_SIGNING_ALLOWED=NO build
echo '此产物仅供 iOS 模拟器使用。iPhone 真机请在 Xcode 选择自己的 Personal Team 和已连接设备。'
