// swift-tools-version: 6.0
import PackageDescription

// React Native's SwiftPM autolinker (React Native 0.88 or later) links this package. The package and
// product name must be the CocoaPods spec name, which the autolinker reads from
// RNGoogleMobileAdsAdapterMoloco.podspec.
let package = Package(
    name: "RNGoogleMobileAdsAdapterMoloco",
    platforms: [
        .iOS("15.1")
    ],
    products: [
        .library(name: "RNGoogleMobileAdsAdapterMoloco", targets: ["RNGoogleMobileAdsAdapterMoloco"])
    ],
    dependencies: [
        // Google's Swift package of the GoogleMobileAdsMediationMoloco pod. Its tags are the pod
        // version with every part after the third appended as two digits. Keep this the tag of
        // sdkVersions.ios.googleMobileAdsMediation in package.json (4.12.0.0).
        .package(
            url: "https://github.com/googleads/googleads-mobile-ios-mediation-moloco.git",
            exact: "4.12.000"
        )
    ],
    targets: [
        .target(
            name: "RNGoogleMobileAdsAdapterMoloco",
            dependencies: [
                .product(name: "MolocoAdapterTarget", package: "googleads-mobile-ios-mediation-moloco")
            ],
            path: "ios",
            publicHeadersPath: "."
        )
    ]
)
