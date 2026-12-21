// swift-tools-version: 6.0
import PackageDescription

// React Native's SwiftPM autolinker (React Native 0.88 or later) links this package. The package and
// product name must be the CocoaPods spec name, which the autolinker reads from
// RNGoogleMobileAdsAdapterUnity.podspec.
let package = Package(
    name: "RNGoogleMobileAdsAdapterUnity",
    platforms: [
        .iOS("15.1")
    ],
    products: [
        .library(name: "RNGoogleMobileAdsAdapterUnity", targets: ["RNGoogleMobileAdsAdapterUnity"])
    ],
    dependencies: [
        // Google's Swift package of the GoogleMobileAdsMediationUnity pod. Its tags are the pod
        // version with every part after the third appended as two digits. Keep this the tag of
        // sdkVersions.ios.googleMobileAdsMediation in package.json (4.21.0.0).
        .package(
            url: "https://github.com/googleads/googleads-mobile-ios-mediation-unity.git",
            exact: "4.21.000"
        )
    ],
    targets: [
        .target(
            name: "RNGoogleMobileAdsAdapterUnity",
            dependencies: [
                .product(name: "UnityAdapterTarget", package: "googleads-mobile-ios-mediation-unity")
            ],
            path: "ios",
            publicHeadersPath: "."
        )
    ]
)
