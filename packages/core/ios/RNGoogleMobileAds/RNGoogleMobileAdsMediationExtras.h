#if !TARGET_OS_MACCATALYST

#import <GoogleMobileAds/GoogleMobileAds.h>

NS_ASSUME_NONNULL_BEGIN

/** Adopted by an app class, created with `init`, that is named in `mediationExtras`. */
@protocol RNGoogleMobileAdsMediationExtras <NSObject>

- (instancetype)init;

/** Converts the JavaScript `extras` to the adapter's own object, or nil to send nothing. */
- (nullable id<GADAdNetworkExtras>)adNetworkExtrasFromExtras:(NSDictionary<NSString *, id> *)extras;

@end

NS_ASSUME_NONNULL_END

#endif
