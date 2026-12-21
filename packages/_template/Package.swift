// swift-tools-version: 6.0
import PackageDescription

// React Native's SwiftPM autolinker (React Native 0.88 or later) links this package. The package and
// product name must be the CocoaPods spec name, which the autolinker reads from the podspec.
//
// When instantiating: rename every RNGoogleMobileAdsAdapterTemplate to RNGoogleMobileAdsAdapter<Network>
// and replace the __PLACEHOLDER__ tokens (see README).
let package = Package(
    name: "RNGoogleMobileAdsAdapterTemplate",
    platforms: [
        .iOS("15.1")
    ],
    products: [
        .library(name: "RNGoogleMobileAdsAdapterTemplate", targets: ["RNGoogleMobileAdsAdapterTemplate"])
    ],
    dependencies: [
        // Google's Swift package of the __IOS_MEDIATION_POD__ pod. Its tags are the pod version with
        // every part after the third appended as two digits. Keep this the tag of
        // sdkVersions.ios.googleMobileAdsMediation in package.json.
        .package(
            url: "https://github.com/googleads/__IOS_SWIFT_PACKAGE_REPOSITORY__.git",
            exact: "__IOS_SWIFT_PACKAGE_TAG__"
        )
    ],
    targets: [
        .target(
            name: "RNGoogleMobileAdsAdapterTemplate",
            dependencies: [
                .product(name: "__IOS_SWIFT_PACKAGE_PRODUCT__", package: "__IOS_SWIFT_PACKAGE_REPOSITORY__")
            ],
            path: "ios",
            publicHeadersPath: "."
        )
    ]
)
