// swift-tools-version: 6.0
import PackageDescription

// React Native's SwiftPM autolinker (React Native 0.88 or later) links this package. The package and
// product name must be the CocoaPods spec name, which the autolinker reads from
// RNGoogleMobileAdsAdapterMintegral.podspec.
let package = Package(
    name: "RNGoogleMobileAdsAdapterMintegral",
    platforms: [
        .iOS("15.1")
    ],
    products: [
        .library(name: "RNGoogleMobileAdsAdapterMintegral", targets: ["RNGoogleMobileAdsAdapterMintegral"])
    ],
    dependencies: [
        // Google's Swift package of the GoogleMobileAdsMediationMintegral pod. Its tags are the pod
        // version with every part after the third appended as two digits. Keep this the tag of
        // sdkVersions.ios.googleMobileAdsMediation in package.json (8.1.9.0).
        .package(
            url: "https://github.com/googleads/googleads-mobile-ios-mediation-mintegral.git",
            exact: "8.1.900"
        )
    ],
    targets: [
        .target(
            name: "RNGoogleMobileAdsAdapterMintegral",
            dependencies: [
                .product(name: "MintegralAdapterTarget", package: "googleads-mobile-ios-mediation-mintegral")
            ],
            path: "ios",
            publicHeadersPath: "."
        )
    ]
)
