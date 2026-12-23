// swift-tools-version: 6.0
import PackageDescription

// React Native's SwiftPM autolinker (React Native 0.88 or later) links this package. The package and
// product name must be the CocoaPods spec name, which the autolinker reads from
// RNGoogleMobileAdsAdapterInMobi.podspec.
let package = Package(
    name: "RNGoogleMobileAdsAdapterInMobi",
    platforms: [
        .iOS("15.1")
    ],
    products: [
        .library(name: "RNGoogleMobileAdsAdapterInMobi", targets: ["RNGoogleMobileAdsAdapterInMobi"])
    ],
    dependencies: [
        // Google's Swift package of the GoogleMobileAdsMediationInMobi pod. Its tags are the pod
        // version with every part after the third appended as two digits. Keep this the tag of
        // sdkVersions.ios.googleMobileAdsMediation in package.json (11.5.0.0).
        .package(
            url: "https://github.com/googleads/googleads-mobile-ios-mediation-inmobi.git",
            exact: "11.5.000"
        )
    ],
    targets: [
        .target(
            name: "RNGoogleMobileAdsAdapterInMobi",
            dependencies: [
                .product(name: "InMobiAdapterTarget", package: "googleads-mobile-ios-mediation-inmobi")
            ],
            path: "ios",
            publicHeadersPath: "."
        )
    ]
)
