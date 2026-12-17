## [17.6.1](https://github.com/invertase/react-native-google-mobile-ads/compare/v17.6.0...v17.6.1) (2026-12-17)

### Bug Fixes

* **android:** build committed codegen on react-native 0.89 ([4863865](https://github.com/invertase/react-native-google-mobile-ads/commit/48638655170488420d0c130de85b1b07038a3de0))

## [17.6.0](https://github.com/invertase/react-native-google-mobile-ads/compare/v17.5.0...v17.6.0) (2026-12-12)

### Features

* **consent:** expose Android UMP forceTesting ([3fcda69](https://github.com/invertase/react-native-google-mobile-ads/commit/3fcda69201dbae1557c0fc19de586ba2808da1d9))

### Bug Fixes

* **android:** register backend sources as Kotlin source directories for AGP 9 built-in Kotlin ([14d4d05](https://github.com/invertase/react-native-google-mobile-ads/commit/14d4d056b5b80201d201a7e8d37f0c16395f6551))
* **consent:** default missing purpose bitfields to an empty string ([69c3a00](https://github.com/invertase/react-native-google-mobile-ads/commit/69c3a00334cd4bff1181b48b6ff798dfd7056fd3))
* **hooks:** skip a destroyed fullscreen ad when effects reconnect ([bcc87b9](https://github.com/invertase/react-native-google-mobile-ads/commit/bcc87b982854b7776f4dee70b9b6580572de8df1))
* **iOS:** handle missing purpose consents ([1bc81e6](https://github.com/invertase/react-native-google-mobile-ads/commit/1bc81e63cb45f3fde19140a9cf6c066d837d9b85))
* **ios:** restore default native ad tap handling ([dbcc029](https://github.com/invertase/react-native-google-mobile-ads/commit/dbcc0291783903e6cb74f4bfc75a73e5dbaa391c))

## [17.5.0](https://github.com/invertase/react-native-google-mobile-ads/compare/v17.4.0...v17.5.0) (2026-12-03)

### Features

* add PictureInPictureAd (Google open beta) ([#953](https://github.com/invertase/react-native-google-mobile-ads/issues/953)) ([ce194e9](https://github.com/invertase/react-native-google-mobile-ads/commit/ce194e96b16fa7a03829a13d7c6f90217584746a))
* **android:** port Consent module to NativeConsentModuleSpec ([#949](https://github.com/invertase/react-native-google-mobile-ads/issues/949)) ([8983bc5](https://github.com/invertase/react-native-google-mobile-ads/commit/8983bc54a3cea5741a5acf3ff1dba63b1d4725b1))
* **consent:** expose UMP consentSyncId (Google beta) ([#950](https://github.com/invertase/react-native-google-mobile-ads/issues/950)) ([246d823](https://github.com/invertase/react-native-google-mobile-ads/commit/246d8235a38825da791102d042c4d588ece57286))
* **core:** wrap SwipeableInterstitialAd (private beta) ([#955](https://github.com/invertase/react-native-google-mobile-ads/issues/955)) ([1ac66ad](https://github.com/invertase/react-native-google-mobile-ads/commit/1ac66adf73590bf14483f7e0719704e6dd5fb8e2))
* **liveramp-ats:** scaffold ATS envelope manager and RTB adapter ([#952](https://github.com/invertase/react-native-google-mobile-ads/issues/952)) ([93432d3](https://github.com/invertase/react-native-google-mobile-ads/commit/93432d39f84bd4812f88a5e6467872ef1cf55b94))
* wrap IconAd for Android Next-Gen (alpha) ([#954](https://github.com/invertase/react-native-google-mobile-ads/issues/954)) ([bc8d777](https://github.com/invertase/react-native-google-mobile-ads/commit/bc8d77771fac775666b07606b4df39adc7b5d769))

### Bug Fixes

* align test renderer, Appium driver manifest, and strict lint with the dependency bump ([505e273](https://github.com/invertase/react-native-google-mobile-ads/commit/505e2730bf66d4ff2aada038857a3d63be4c3179))
* **android:** attach the banner event callback on load on the nextgen backend ([#929](https://github.com/invertase/react-native-google-mobile-ads/issues/929)) ([c25c33c](https://github.com/invertase/react-native-google-mobile-ads/commit/c25c33c720b770a49b89a53340c2a342f52f772c))
* **android:** defer native ad bind until assets register ([e8fed6e](https://github.com/invertase/react-native-google-mobile-ads/commit/e8fed6ef5d543be7391a4d873ca012ff96a2bb06))
* **android:** emit banner refresh events on the nextgen backend ([#927](https://github.com/invertase/react-native-google-mobile-ads/issues/927)) ([ae588b4](https://github.com/invertase/react-native-google-mobile-ads/commit/ae588b440cf68c31ac6394dfa09fe110ef0524c4))
* **android:** honor NativeMediaView resizeMode for video ([3b29ccd](https://github.com/invertase/react-native-google-mobile-ads/commit/3b29ccde82e7b7c3e6b34eca715fe0da86d36d8e))
* **android:** keep banner when another React Activity is destroyed ([fa7f7e3](https://github.com/invertase/react-native-google-mobile-ads/commit/fa7f7e317d809e4b46fb3c851a073876e5c576ee))
* **android:** size the SDK native ad view to its host before bind ([09cc169](https://github.com/invertase/react-native-google-mobile-ads/commit/09cc16982832cb19630297a3e1402e18c8d2df68))
* **android:** stop clearing clickable on registered native ad assets ([ab9b9ef](https://github.com/invertase/react-native-google-mobile-ads/commit/ab9b9eff9c43eba6f45cee25e24f185c9d94f2ce))
* **android:** stop native ad view redrawing every frame while idle ([#931](https://github.com/invertase/react-native-google-mobile-ads/issues/931)) ([907cd55](https://github.com/invertase/react-native-google-mobile-ads/commit/907cd550ddc1b28bc79d63563582205a4dd742e5))
* **appium:** defer session-create hang abort for launch-only prebuilt WDA xcodebuild ([#943](https://github.com/invertase/react-native-google-mobile-ads/issues/943)) ([3494633](https://github.com/invertase/react-native-google-mobile-ads/commit/3494633e2be3678003f85038c0a84b7e109fcd19)), closes [#939](https://github.com/invertase/react-native-google-mobile-ads/issues/939)
* **appium:** don't reset Booted-hang streak on transient simctl-list ETIMEDOUT ([#941](https://github.com/invertase/react-native-google-mobile-ads/issues/941)) ([7070538](https://github.com/invertase/react-native-google-mobile-ads/commit/707053834f9ff89918af5c2b3cf08ee123dff22d)), closes [#940](https://github.com/invertase/react-native-google-mobile-ads/issues/940)
* **appium:** harden iOS gallery back after app-open dismiss ([1999189](https://github.com/invertase/react-native-google-mobile-ads/commit/1999189c549d681409199612f9296d091031bcf7))
* **appium:** ignore finished AdActivity during gallery host recovery ([92bb0cd](https://github.com/invertase/react-native-google-mobile-ads/commit/92bb0cd1101d945bef4f7cfd4d752fbd03e00164))
* **appium:** nextgen Android pool interstitial show-close wait ([#961](https://github.com/invertase/react-native-google-mobile-ads/issues/961)) ([788defa](https://github.com/invertase/react-native-google-mobile-ads/commit/788defa5cd01b77e92e6334f787714e281bda576))
* **appium:** recover iOS session-create when WDA port stays down ([#956](https://github.com/invertase/react-native-google-mobile-ads/issues/956)) ([8a99f90](https://github.com/invertase/react-native-google-mobile-ads/commit/8a99f909fb55ac64739335260bc74a60008abd15))
* **appium:** replace session-create kills with launch-contract gate ([#958](https://github.com/invertase/react-native-google-mobile-ads/issues/958)) ([1837bde](https://github.com/invertase/react-native-google-mobile-ads/commit/1837bde099f601d06bc8dadb01840f89cc91fdc8))
* **appium:** sync drivers.manifest with appium 4.0.1 / xcuitest 13.7.0 ([e48d87a](https://github.com/invertase/react-native-google-mobile-ads/commit/e48d87aaed0625a0e83100a0f29d50715cb06a28))
* **appium:** sync drivers.manifest with xcuitest 13.8.0 ([6a43342](https://github.com/invertase/react-native-google-mobile-ads/commit/6a43342bad67bebff080cdb15302ca21e933f8aa))
* **appium:** sync xcuitest driver version in drivers.manifest ([d4a9a0f](https://github.com/invertase/react-native-google-mobile-ads/commit/d4a9a0ff6fc790d5f19914d8bf6b3d66b2617631))
* **ci:** log and recover simctl launch ETIMEDOUT before erase reset ([#964](https://github.com/invertase/react-native-google-mobile-ads/issues/964)) ([ac1a1e7](https://github.com/invertase/react-native-google-mobile-ads/commit/ac1a1e79dfc8f2ef7fb5b31d55136c1d70df7aaf))
* **ci:** shutdown before launch-gate erase and soften wedge docs ([90d6323](https://github.com/invertase/react-native-google-mobile-ads/commit/90d6323581feadd2d3262763946eed8025fd2ca6))
* **deps:** bumped native SDK ads-mobile-sdk to 1.7.0 ([bc8c208](https://github.com/invertase/react-native-google-mobile-ads/commit/bc8c208c200d68a43bad016cf9163e1ab42f4c6b))
* **deps:** bumped native SDK Google-Mobile-Ads-SDK to 13.13.0 ([0aa7fbc](https://github.com/invertase/react-native-google-mobile-ads/commit/0aa7fbc76a96b531f7258b3b1bf2b726bff1f1a9))
* drop Homebrew clang-format rewrite of iOS sources ([0a920d8](https://github.com/invertase/react-native-google-mobile-ads/commit/0a920d870b43b2100a9552a18d81b9e97c0a7c86))
* **e2e:** collapse notification shade during gallery home recover ([f7ea252](https://github.com/invertase/react-native-google-mobile-ads/commit/f7ea2523c3f52bf8dfd0a52dda17ccea7a330d8d))
* **example:** gate hardware back on fullscreen ads; tighten Appium waits ([13923a3](https://github.com/invertase/react-native-google-mobile-ads/commit/13923a33c412c62378110d8b3b94ffb01fba9f0e))
* **example:** swallow hardware back while format selected ([ba320f6](https://github.com/invertase/react-native-google-mobile-ads/commit/ba320f66c9693eba806d6a36c3a03b517070a9ab))
* ignore a finished AdActivity when dismissing an interstitial ([f262662](https://github.com/invertase/react-native-google-mobile-ads/commit/f2626620aba8416f4c495fd928fe31602fd91192))
* **ios:** drop dead Paper view-manager paths under New Arch-only ([#948](https://github.com/invertase/react-native-google-mobile-ads/issues/948)) ([fdd490a](https://github.com/invertase/react-native-google-mobile-ads/commit/fdd490aeaa9430f4e1040b392d8031061b95a614))
* **ios:** fail whitespace gate on declined native taps ([cd605db](https://github.com/invertase/react-native-google-mobile-ads/commit/cd605db029897e5a4458f45246958e2992e671ab))
* **ios:** prevent native ad clicks on blank space ([5e992f4](https://github.com/invertase/react-native-google-mobile-ads/commit/5e992f46b8ff45353646dbf37f05c0d20327f95b))
* **ios:** resolve consent form presenter after the form loads ([#946](https://github.com/invertase/react-native-google-mobile-ads/issues/946)) ([0209f45](https://github.com/invertase/react-native-google-mobile-ads/commit/0209f452c87e1d4cee9bc4ce6dee6f2b5c7b14d4))
* **ios:** resolve remaining windows via RCT scene helpers ([e08dfe4](https://github.com/invertase/react-native-google-mobile-ads/commit/e08dfe43b3279ca2cb045caf21128c9318587154))
* **ios:** ship a privacy manifest for required reason APIs ([c42b408](https://github.com/invertase/react-native-google-mobile-ads/commit/c42b408bea1019367d6dfc99ad02ea3e3d189696))
* **ios:** ship LiveRamp ATS privacy manifest in a named bundle ([e136153](https://github.com/invertase/react-native-google-mobile-ads/commit/e136153ceafa8243f7ff7e23a1b538d120354098)), closes [#1003](https://github.com/invertase/react-native-google-mobile-ads/issues/1003)
* **ios:** unblock native CTA taps under the whitespace gate ([069ef0d](https://github.com/invertase/react-native-google-mobile-ads/commit/069ef0dd122323d1623fdbf76bb998f6470f45a0))
* **native, ios:** break paid handler retain cycle so native ads dealloc ([9b6a41a](https://github.com/invertase/react-native-google-mobile-ads/commit/9b6a41ab692a52741d56d0a24806a532d4179b3f))

## [17.4.0](https://github.com/invertase/react-native-google-mobile-ads/compare/v17.3.1...v17.4.0) (2026-10-21)

### Features

* **consent:** add AdsConsent.getGppString to read the IAB GPP string ([985482f](https://github.com/invertase/react-native-google-mobile-ads/commit/985482f1ea21469114680e0508b4f4f4c1d87214))

## [17.3.1](https://github.com/invertase/react-native-google-mobile-ads/compare/v17.3.0...v17.3.1) (2026-10-19)

### Bug Fixes

* **android:** defer nextgen MobileAds init until JS initialize() ([61c2bc9](https://github.com/invertase/react-native-google-mobile-ads/commit/61c2bc902528f2268f1e2730952d5fe6ee6395fc))

## [17.3.0](https://github.com/invertase/react-native-google-mobile-ads/compare/v17.2.0...v17.3.0) (2026-10-16)

### Features

* **ad-manager:** add custom native ads ([4688b18](https://github.com/invertase/react-native-google-mobile-ads/commit/4688b18714e50d3a8076ca28674e66e82a6d5b4c))
* add mobileAds().registerWebView(viewTag) for WebView API for Ads ([a797dde](https://github.com/invertase/react-native-google-mobile-ads/commit/a797dde4e2330044f070b5ff595607b1c795b2b7))
* **facebook:** Meta ATT/DPO hooks and warn on unknown Expo plugin keys ([675e62f](https://github.com/invertase/react-native-google-mobile-ads/commit/675e62f954898ddb489166525a5e8f56cd2833de))
* **ios:** expose setAudioSessionIsApplicationManaged for page video coexistence ([f94470d](https://github.com/invertase/react-native-google-mobile-ads/commit/f94470d02893faae398551cfdd10df48cc571b3e))

### Bug Fixes

* **android:** build NativeAdView with Activity context for click intents ([2c5a3fe](https://github.com/invertase/react-native-google-mobile-ads/commit/2c5a3fe6a30bd964fd6ceff303e7681c7a1a679e))
* **android:** clear Java deprecations and alias ANCHORED to LargeAnchored ([f395a6e](https://github.com/invertase/react-native-google-mobile-ads/commit/f395a6e00d9a072ad46b9c47ee80945207567726))
* **android:** clear Kotlin deprecations with AgeRestrictedTreatment and Event surfaceId ([bc15327](https://github.com/invertase/react-native-google-mobile-ads/commit/bc153276308bdabc0d8e95727317d194bba0607c))
* **android:** clear owned Gradle deprecations and drop manifest package ([d3a45c5](https://github.com/invertase/react-native-google-mobile-ads/commit/d3a45c5c712abe09d241190af9cb120793d9184d))
* **android:** destroy BannerAd on host Activity destroy ([82de758](https://github.com/invertase/react-native-google-mobile-ads/commit/82de7587dfcac65695b266a36587d69a694cca09))
* **android:** guard googleMobileAdsJson when Expo plugin owns app config ([08a8330](https://github.com/invertase/react-native-google-mobile-ads/commit/08a83304883e983702a9e39364b875667f2f6c7c))
* **android:** guard NativeAdView reloadAd against dual-host rebind crash ([e537624](https://github.com/invertase/react-native-google-mobile-ads/commit/e5376242043678e3c8240f4d5c84eeeac3d632e3))
* **android:** keep native-ad SDK overlay above React content for clicks ([5cacb8d](https://github.com/invertase/react-native-google-mobile-ads/commit/5cacb8dcfa5c8c3de1f83c05bcecb6c48766739b))
* **android:** lay out collapsible banners with dynamic measured height ([4b93acf](https://github.com/invertase/react-native-google-mobile-ads/commit/4b93acfc7ae8928071eb0806f9bdb945b2f81c05))
* **android:** refresh BannerAd presentation for hybrid video creatives ([e8b208c](https://github.com/invertase/react-native-google-mobile-ads/commit/e8b208ca8b34db3c67dcc489462f2d53b9975c32))
* **android:** refresh NativeMediaView when pager layout becomes visible ([7a17e1c](https://github.com/invertase/react-native-google-mobile-ads/commit/7a17e1c9f634c4cfd44ad17c149d847710716f34))
* **android:** retain NativeAd AdLoader until createForAdRequest settles ([efc2284](https://github.com/invertase/react-native-google-mobile-ads/commit/efc22840cb72f81192f00cdae4fecdb71f8cc491))
* **android:** stop BannerAd from stealing hardware BACK focus ([3747341](https://github.com/invertase/react-native-google-mobile-ads/commit/37473412bad85a80a127e98502cca477c076e8ea))
* **android:** stop FLUID banner reload loop from sizeConfig and layout ([d1bd432](https://github.com/invertase/react-native-google-mobile-ads/commit/d1bd43292a8b439161a680e4b0c17cd18af8033e))
* **appium:** harden Android multi-format hook and native-overlay navigation ([698a712](https://github.com/invertase/react-native-google-mobile-ads/commit/698a712371a5d89889be3a04698734c532b496a1))
* **example:** skip Kotlin 2.3 metadata check for :app compile ([a71af5e](https://github.com/invertase/react-native-google-mobile-ads/commit/a71af5e01cf6138c81396a2318b7a79307995fb1))
* **ios:** bind fullscreen recovery to show-time presentation ([6c93c11](https://github.com/invertase/react-native-google-mobile-ads/commit/6c93c11f129b7a326d8352dd514a95242f8d974c))
* **ios:** bind presented-ad identity once at present time ([6b33173](https://github.com/invertase/react-native-google-mobile-ads/commit/6b33173da5a6c1f28c30c965bb89d9d3c1f72882))
* **ios:** break Fabric banner paidEventHandler retain cycle ([8a50f58](https://github.com/invertase/react-native-google-mobile-ads/commit/8a50f58dacac477b504ac9f8d504706ab6d242fb))
* **ios:** ceil NativeAdView frame to keep assets inside the ad view ([d20235a](https://github.com/invertase/react-native-google-mobile-ads/commit/d20235a4ec069d9b282d866ba8932c2b233b6cad))
* **ios:** emit fullscreen reward before CLOSED and keep weak delegate alive ([fca10d9](https://github.com/invertase/react-native-google-mobile-ads/commit/fca10d96feb7172e0c0bfd2ccc9e52fcc06eaf8b))
* **ios:** export CeilNativeAdViewFrame with C linkage for .mm callers ([2e3c154](https://github.com/invertase/react-native-google-mobile-ads/commit/2e3c1543ce9373cd90503e883062bf4491e2e816))
* **ios:** expose nativeAd.images in native ad payload ([8ccfe5e](https://github.com/invertase/react-native-google-mobile-ads/commit/8ccfe5e1e2a60913448ff662b506f37a0483cebe))
* **ios:** make fullscreen dismiss recovery scene-safe ([022d616](https://github.com/invertase/react-native-google-mobile-ads/commit/022d6167cc98da1055b37eb98991c266d9636d13))
* **ios:** mark RNGoogleMobileAds config script always out of date ([f1f154e](https://github.com/invertase/react-native-google-mobile-ads/commit/f1f154ee3962009adccef9b657c3811bf5fc398a))
* **ios:** recover touches when fullscreen dismiss callback is skipped ([b848e79](https://github.com/invertase/react-native-google-mobile-ads/commit/b848e79eabb90fcfdea410c7445b086cff6fabb7))
* **ios:** require bound identity before draining interaction locks ([7b8be1f](https://github.com/invertase/react-native-google-mobile-ads/commit/7b8be1fa5cd8acc4444f0c10443b4953802fd1b7))
* **ios:** resolve the window through the scene instead of the app delegate ([0e6d709](https://github.com/invertase/react-native-google-mobile-ads/commit/0e6d709bc18534dafeaf018b89fdf318b9d87b3d)), closes [#908](https://github.com/invertase/react-native-google-mobile-ads/issues/908)
* **ios:** restore Codegen trailing whitespace in Spec.mm ([2cf95b8](https://github.com/invertase/react-native-google-mobile-ads/commit/2cf95b883cb421b35edd129d8f5156dca1664366))
* **ios:** restore userInteractionEnabled after NativeAsset Fabric recycle ([98404d5](https://github.com/invertase/react-native-google-mobile-ads/commit/98404d506ca06d9126509681d79a7da5b4d7b2ad))
* **ios:** seal presented identity after first capture attempt ([5d805fd](https://github.com/invertase/react-native-google-mobile-ads/commit/5d805fd19685875c0be91d18dba8ee66ac526c9e))
* **ios:** wait briefly for Info.plist in RNGoogleMobileAds config script ([6f7b873](https://github.com/invertase/react-native-google-mobile-ads/commit/6f7b873043093e90a1598604fd766bcc7c6bfd02))
* **native-ad:** re-register NativeAsset when FlatList rebinds responseId ([2fb42e9](https://github.com/invertase/react-native-google-mobile-ads/commit/2fb42e9bca91d1d097f208474e1d20f6f454aa5b))

## [Unreleased]

### Features

* **facebook:** expose `setAdvertiserTrackingEnabled` / `setDataProcessingOptions` before GMA initialize ([#828](https://github.com/invertase/react-native-google-mobile-ads/issues/828))

### Bug Fixes

* **android:** keep hardware BACK for React Navigation when `<BannerAd>` is mounted ([#813](https://github.com/invertase/react-native-google-mobile-ads/issues/813))
* **plugin:** warn on unknown Expo config plugin keys (including ignored Meta `meta*` options) ([#828](https://github.com/invertase/react-native-google-mobile-ads/issues/828))

### Documentation

* **displaying-ads:** document Android host UI flicker after fullscreen dismiss as AdActivity resume / insets (not package window flags) ([#732](https://github.com/invertase/react-native-google-mobile-ads/issues/732))
* **displaying-ads:** document Android rewarded close / progress chrome under high-engagement as upstream AdActivity / creative UI ([#743](https://github.com/invertase/react-native-google-mobile-ads/issues/743))
* **mediation:** document Pangle dual-host / iOS creative Auto Layout conflicts; core `destroy()` already covers lifecycle ([#738](https://github.com/invertase/react-native-google-mobile-ads/issues/738))
* **mediation:** document Meta Audience Network iOS process-start abort as upstream FAN / adapter ([#783](https://github.com/invertase/react-native-google-mobile-ads/issues/783))
* **native-ads:** document Android `armeabi-v7a` TurboModule EventEmitter crash as upstream React Native ([#771](https://github.com/invertase/react-native-google-mobile-ads/issues/771), [#757](https://github.com/invertase/react-native-google-mobile-ads/issues/757), [#754](https://github.com/invertase/react-native-google-mobile-ads/issues/754))

## [17.2.0](https://github.com/invertase/react-native-google-mobile-ads/compare/v17.1.0...v17.2.0) (2026-09-25)
