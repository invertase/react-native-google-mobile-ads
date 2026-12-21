// swift-tools-version: 6.0
import PackageDescription

// React Native's SwiftPM autolinker (React Native 0.88 or later) links this package. The package and
// product name must be the CocoaPods spec name, which the autolinker reads from
// RNGoogleMobileAdsAdapterFacebook.podspec.
//
// The autolinker resolves the package through the symlink
// <app>/ios/build/generated/autolinking/libs/RNGoogleMobileAdsAdapterFacebook. The local package paths
// below are relative to that symlink, not to the directory in node_modules.
let package = Package(
    name: "RNGoogleMobileAdsAdapterFacebook",
    platforms: [
        .iOS("15.1")
    ],
    products: [
        .library(name: "RNGoogleMobileAdsAdapterFacebook", targets: ["RNGoogleMobileAdsAdapterFacebook"])
    ],
    dependencies: [
        .package(name: "ReactNative", path: "../../../../xcframeworks"),
        .package(name: "React-GeneratedCode", path: "../../../ios"),
        // Google's Swift package of the GoogleMobileAdsMediationFacebook pod. Its tags are the pod
        // version with every part after the third appended as two digits. Keep this the tag of
        // sdkVersions.ios.googleMobileAdsMediation in package.json (6.22.1.0).
        .package(
            url: "https://github.com/googleads/googleads-mobile-ios-mediation-meta.git",
            exact: "6.22.100"
        )
    ],
    targets: [
        .target(
            name: "RNGoogleMobileAdsAdapterFacebook",
            dependencies: [
                .product(name: "MetaAdapterTarget", package: "googleads-mobile-ios-mediation-meta"),
                .product(name: "ReactHeaders", package: "ReactNative"),
                .product(name: "ReactNativeHeaders", package: "ReactNative"),
                .product(name: "ReactNativeDependenciesHeaders", package: "ReactNative"),
                .product(name: "ReactAppHeaders", package: "React-GeneratedCode")
            ],
            path: "ios",
            publicHeadersPath: "."
        )
    ]
)
