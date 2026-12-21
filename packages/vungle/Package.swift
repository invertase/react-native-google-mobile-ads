// swift-tools-version: 6.0
import PackageDescription

// React Native's SwiftPM autolinker (React Native 0.88 or later) links this package. The package and
// product name must be the CocoaPods spec name, which the autolinker reads from
// RNGoogleMobileAdsAdapterVungle.podspec.
let package = Package(
    name: "RNGoogleMobileAdsAdapterVungle",
    platforms: [
        .iOS("15.1")
    ],
    products: [
        .library(name: "RNGoogleMobileAdsAdapterVungle", targets: ["RNGoogleMobileAdsAdapterVungle"])
    ],
    dependencies: [
        // Google's Swift package of the GoogleMobileAdsMediationVungle pod. Its tags are the pod
        // version with every part after the third appended as two digits. Keep this the tag of
        // sdkVersions.ios.googleMobileAdsMediation in package.json (7.7.8.0).
        .package(
            url: "https://github.com/googleads/googleads-mobile-ios-mediation-liftoffmonetize.git",
            exact: "7.7.800"
        )
    ],
    targets: [
        .target(
            name: "RNGoogleMobileAdsAdapterVungle",
            dependencies: [
                .product(name: "LiftoffMonetizeAdapterTarget", package: "googleads-mobile-ios-mediation-liftoffmonetize")
            ],
            path: "ios",
            publicHeadersPath: "."
        )
    ]
)
