#import <Foundation/Foundation.h>

NS_ASSUME_NONNULL_BEGIN

/** Creates app classes named from JavaScript. Compiles in the XCTest harness without GMA. */
@interface RNGoogleMobileAdsClassResolver : NSObject

/** Returns nil when the class is missing or does not conform to `protocol`. */
+ (nullable id)instanceOfClassNamed:(NSString *)className conformingToProtocol:(Protocol *)protocol;

@end

NS_ASSUME_NONNULL_END
