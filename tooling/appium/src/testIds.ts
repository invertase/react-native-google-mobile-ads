/**
 * Canonical Appium accessibility / testID inventory for RNGoogleMobileAdsExample.
 * Keep string values in sync with RNGoogleMobileAdsExample/src/appiumTestIds.ts.
 *
 * Banner / GAM banner containers use `bannerVariant` / `gamBannerVariant` (size-specific).
 * `format.banner` / `format.gamBanner` are family prefixes for docs and helpers, not mounted IDs.
 */
export const AppiumTestIds = {
  root: 'gma.app.root',
  gallery: 'gma.gallery',
  galleryBack: 'gma.gallery.back',
  nativeBlankTap: 'gma.format.native.blank-tap',
  nativeCta: 'gma.format.native.cta',
  nativeTapStatus: 'gma.format.native.tap-status',
  /** Home-screen section filter chips (short lists for Appium reachability). */
  section: {
    all: 'gma.gallery.section.all',
    formats: 'gma.gallery.section.formats',
    hooks: 'gma.gallery.section.hooks',
    pools: 'gma.gallery.section.pools',
    debug: 'gma.gallery.section.debug',
  },
  format: {
    banner: 'gma.format.banner',
    collapsibleBanner: 'gma.format.collapsible-banner',
    interstitial: 'gma.format.interstitial',
    rewarded: 'gma.format.rewarded',
    rewardedInterstitial: 'gma.format.rewarded-interstitial',
    appOpen: 'gma.format.app-open',
    native: 'gma.format.native',
    gamBanner: 'gma.format.gam-banner',
    gamInterstitial: 'gma.format.gam-interstitial',
    interstitialHook: 'gma.format.interstitial-hook',
    rewardedHook: 'gma.format.rewarded-hook',
    rewardedInterstitialHook: 'gma.format.rewarded-interstitial-hook',
    appOpenHook: 'gma.format.app-open-hook',
    consent: 'gma.format.consent',
    adInspector: 'gma.format.ad-inspector',
    debugMenu: 'gma.format.debug-menu',
    /** Manual QA surface for react-native-coverage flush (Appium uses home-button path). */
    flushCoverage: 'gma.format.flush-coverage',
    /** Pattern C NativeRNGMATesting probe ping (debug gallery). */
    nativeRngmaTesting: 'gma.format.native-rngma-testing',
    poolInterstitialProvider: 'gma.format.pool-interstitial-provider',
    poolInterstitialImperative: 'gma.format.pool-interstitial-imperative',
    poolCapabilityGates: 'gma.format.pool-capability-gates',
    poolRwiPreloadGate: 'gma.format.pool-rwi-preload-gate',
    multiFormatRequest: 'gma.format.multi-format-request',
    multiFormatHook: 'gma.format.multi-format-hook',
  },
  /** Home-screen flush control — Appium session teardown taps this before pull. */
  flushCoverage: 'gma.debug.flushCoverage',
  action: {
    load: (formatId: string) => `${formatId}.load`,
    show: (formatId: string) => `${formatId}.show`,
    reload: (formatId: string) => `${formatId}.reload`,
    loaded: (formatId: string) => `${formatId}.loaded`,
    rendered: (formatId: string) => `${formatId}.rendered`,
    /** Fullscreen show / dismiss phases and hook-side impression markers (manual QA + future Appium). */
    lifecycle: (formatId: string) => `${formatId}.lifecycle`,
    recordImpression: (formatId: string) => `${formatId}.record-impression`,
  },
  /** Open a format from the gallery home list. */
  openFormat: (formatId: string) => `gma.gallery.open.${formatId}`,
  /** Banner size variants use `gma.format.banner.<VariantKey>` (e.g. Banner, LargeBanner). */
  bannerVariant: (variantKey: string) => `gma.format.banner.${variantKey}`,
  /** GAM banner size variants use `gma.format.gam-banner.<sizesJoined>`. */
  gamBannerVariant: (sizesKey: string) => `gma.format.gam-banner.${sizesKey}`,
} as const;

export type AppiumFormatId = (typeof AppiumTestIds.format)[keyof typeof AppiumTestIds.format];
