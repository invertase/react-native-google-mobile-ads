#import "RNGoogleMobileAdsClassResolver.h"

@implementation RNGoogleMobileAdsClassResolver

+ (nullable id)instanceOfClassNamed:(NSString *)className
               conformingToProtocol:(Protocol *)protocol {
  Class resolvedClass = NSClassFromString(className);
  if (![resolvedClass conformsToProtocol:protocol]) {
    return nil;
  }
  return [[resolvedClass alloc] init];
}

@end
