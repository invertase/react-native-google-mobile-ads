// swift-tools-version: 6.0
import PackageDescription

// React Native's SwiftPM autolinker (React Native 0.88 or later) links this package. The package and
// product name must be the CocoaPods spec name, which the autolinker reads from
// RNGoogleMobileAdsAdapterApplovin.podspec.
let package = Package(
    name: "RNGoogleMobileAdsAdapterApplovin",
    platforms: [
        .iOS("15.1")
    ],
    products: [
        .library(name: "RNGoogleMobileAdsAdapterApplovin", targets: ["RNGoogleMobileAdsAdapterApplovin"])
    ],
    dependencies: [
        // Google's Swift package of the GoogleMobileAdsMediationAppLovin pod. Its tags are the pod
        // version with every part after the third appended as two digits. Keep this the tag of
        // sdkVersions.ios.googleMobileAdsMediation in package.json (13.7.0.0).
        .package(
            url: "https://github.com/googleads/googleads-mobile-ios-mediation-applovin.git",
            exact: "13.7.000"
        )
    ],
    targets: [
        .target(
            name: "RNGoogleMobileAdsAdapterApplovin",
            dependencies: [
                .product(name: "AppLovinAdapterTarget", package: "googleads-mobile-ios-mediation-applovin")
            ],
            path: "ios",
            publicHeadersPath: "."
        )
    ]
)
