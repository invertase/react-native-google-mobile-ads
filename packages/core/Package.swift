// swift-tools-version: 6.0
import PackageDescription

// React Native's SwiftPM autolinker (React Native 0.88 or later) resolves this package through the
// symlink <app>/ios/build/generated/autolinking/libs/RNGoogleMobileAds. The local package paths
// below are relative to that symlink, not to the directory in node_modules. They fit the default
// local layout only: a remote React Native package or a custom autolinking output directory is not
// supported.
//
// The package and product name must be the CocoaPods spec name, which the autolinker reads from
// RNGoogleMobileAds.podspec.
let package = Package(
    name: "RNGoogleMobileAds",
    platforms: [
        .iOS("15.1")
    ],
    products: [
        .library(name: "RNGoogleMobileAds", targets: ["RNGoogleMobileAds"])
    ],
    dependencies: [
        .package(name: "ReactNative", path: "../../../../xcframeworks"),
        .package(name: "React-GeneratedCode", path: "../../../ios"),
        // Keep these the same as sdkVersions.ios in package.json. SwiftPM has no counterpart to the
        // CocoaPods overrides ($RNGoogleMobileAdsSDKVersion, RNGMA_IOS_GOOGLE_MOBILE_ADS_SDK_VERSION
        // and the two for the UMP SDK), so the package pins are the only versions here.
        .package(
            url: "https://github.com/googleads/swift-package-manager-google-mobile-ads.git",
            exact: "13.13.0"
        ),
        .package(
            url: "https://github.com/googleads/swift-package-manager-google-user-messaging-platform.git",
            exact: "3.1.0"
        )
    ],
    targets: [
        .target(
            name: "RNGoogleMobileAds",
            dependencies: [
                // iOS only, as in the podspec: the sources leave both SDKs out on Mac Catalyst
                .product(
                    name: "GoogleMobileAds",
                    package: "swift-package-manager-google-mobile-ads",
                    condition: .when(platforms: [.iOS])
                ),
                .product(
                    name: "GoogleUserMessagingPlatform",
                    package: "swift-package-manager-google-user-messaging-platform",
                    condition: .when(platforms: [.iOS])
                ),
                .product(name: "ReactHeaders", package: "ReactNative"),
                .product(name: "ReactNativeHeaders", package: "ReactNative"),
                .product(name: "ReactNativeDependenciesHeaders", package: "ReactNative"),
                .product(name: "ReactAppHeaders", package: "React-GeneratedCode")
            ],
            path: "ios",
            sources: ["RNGoogleMobileAds", "generated"],
            resources: [
                .copy("PrivacyInfo.xcprivacy")
            ],
            publicHeadersPath: "RNGoogleMobileAds",
            cSettings: [
                .headerSearchPath("generated"),
                .headerSearchPath("RNGoogleMobileAds/common"),
                .define("RCT_NEW_ARCH_ENABLED", to: "1")
            ],
            cxxSettings: [
                .headerSearchPath("generated"),
                .headerSearchPath("RNGoogleMobileAds/common"),
                .define("RCT_NEW_ARCH_ENABLED", to: "1"),
                // The prebuilt React Native has a different ABI in Debug and in Release
                .define("DEBUG", .when(configuration: .debug)),
                .define("NDEBUG", .when(configuration: .release))
            ],
            linkerSettings: [
                .linkedFramework("UIKit"),
                .linkedFramework("Foundation"),
                .linkedFramework("AppTrackingTransparency", .when(platforms: [.iOS]))
            ]
        )
    ],
    cxxLanguageStandard: .cxx20
)
