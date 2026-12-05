#!/bin/sh
set -eu
cd "$(dirname "$0")"
mkdir -p build/module-cache
xcrun swiftc -module-cache-path build/module-cache KumaViewer/ServerAddress.swift Tests/main.swift -o build/address-tests
./build/address-tests
plutil -lint KumaViewer/Info.plist KumaViewer.xcodeproj/project.pbxproj
xcrun swiftc -parse KumaViewer/*.swift
echo 'PASS: Swift parsing and project plist validation'
