#import <XCTest/XCTest.h>

#import "RNGoogleMobileAds/RNGoogleMobileAdsClassResolver.h"

@protocol RNGoogleMobileAdsResolvableFixture <NSObject>
@end

@interface RNGoogleMobileAdsConformingFixture : NSObject <RNGoogleMobileAdsResolvableFixture>
@end

@implementation RNGoogleMobileAdsConformingFixture
@end

@interface RNGoogleMobileAdsInheritedFixture : RNGoogleMobileAdsConformingFixture
@end

@implementation RNGoogleMobileAdsInheritedFixture
@end

@interface RNGoogleMobileAdsClassResolverTests : XCTestCase
@end

@implementation RNGoogleMobileAdsClassResolverTests

- (id)resolve:(NSString *)className {
  return [RNGoogleMobileAdsClassResolver
      instanceOfClassNamed:className
      conformingToProtocol:@protocol(RNGoogleMobileAdsResolvableFixture)];
}

- (void)testCreatesConformingClass {
  XCTAssertTrue([[self resolve:@"RNGoogleMobileAdsConformingFixture"]
      isMemberOfClass:[RNGoogleMobileAdsConformingFixture class]]);
}

- (void)testAcceptsInheritedConformance {
  XCTAssertTrue([[self resolve:@"RNGoogleMobileAdsInheritedFixture"]
      isMemberOfClass:[RNGoogleMobileAdsInheritedFixture class]]);
}

- (void)testReturnsNilForUnknownClass {
  XCTAssertNil([self resolve:@"RNGoogleMobileAdsMissingFixture"]);
}

- (void)testReturnsNilForNonConformingClass {
  XCTAssertNil([self resolve:@"NSObject"]);
}

@end
