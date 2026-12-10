/*
 * Copyright (c) 2016-present Invertase Limited & Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this library except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

#import <XCTest/XCTest.h>

#import "RNGoogleMobileAds/RNGoogleMobileAdsNativeAssetInteraction.h"

/**
 * Regression for invertase/react-native-google-mobile-ads#896:
 * registerAsset disables userInteractionEnabled on NativeAsset views; Fabric
 * recycles those views into the component pool still disabled, poisoning
 * unrelated Pressables that reuse them.
 */
@interface RNGoogleMobileAdsNativeAssetInteractionTests : XCTestCase
@end

@implementation RNGoogleMobileAdsNativeAssetInteractionTests

- (void)testDisableLeavesInteractionOffWithoutRestore {
  UIView *view = [[UIView alloc] initWithFrame:CGRectMake(0, 0, 20, 20)];
  view.userInteractionEnabled = YES;
  NSHashTable<UIView *> *tracked = [NSHashTable weakObjectsHashTable];

  [RNGoogleMobileAdsNativeAssetInteraction disableInteractionOnAssetView:view trackingIn:tracked];

  XCTAssertFalse(view.userInteractionEnabled,
                 @"GMA click ownership requires the asset view interaction flag off");
  XCTAssertTrue([tracked containsObject:view]);
}

- (void)testRestoreReenablesInteractionBeforeFabricRecycle {
  UIView *view = [[UIView alloc] initWithFrame:CGRectMake(0, 0, 20, 20)];
  view.userInteractionEnabled = YES;
  NSHashTable<UIView *> *tracked = [NSHashTable weakObjectsHashTable];

  [RNGoogleMobileAdsNativeAssetInteraction disableInteractionOnAssetView:view trackingIn:tracked];
  [RNGoogleMobileAdsNativeAssetInteraction restoreInteractionOnTrackedAssetViews:tracked];

  XCTAssertTrue(view.userInteractionEnabled,
                @"#896: teardown must restore interaction before the view re-enters the Fabric "
                @"recycle pool, otherwise an unrelated Pressable that claims it stays dead");
  XCTAssertEqual(tracked.count, (NSUInteger)0);
}

- (void)testSubtreeRestoreOnlyTouchesDescendants {
  UIView *root = [[UIView alloc] initWithFrame:CGRectMake(0, 0, 100, 100)];
  UIView *child = [[UIView alloc] initWithFrame:CGRectMake(0, 0, 20, 20)];
  UIView *other = [[UIView alloc] initWithFrame:CGRectMake(0, 0, 20, 20)];
  [root addSubview:child];
  child.userInteractionEnabled = YES;
  other.userInteractionEnabled = YES;
  NSHashTable<UIView *> *tracked = [NSHashTable weakObjectsHashTable];

  [RNGoogleMobileAdsNativeAssetInteraction disableInteractionOnAssetView:child trackingIn:tracked];
  [RNGoogleMobileAdsNativeAssetInteraction disableInteractionOnAssetView:other trackingIn:tracked];
  [RNGoogleMobileAdsNativeAssetInteraction restoreInteractionOnTrackedAssetViews:tracked
                                                                       inSubtree:root];

  XCTAssertTrue(child.userInteractionEnabled);
  XCTAssertFalse(other.userInteractionEnabled,
                 @"views outside the unmounted subtree stay owned by the live ad");
  XCTAssertTrue([tracked containsObject:other]);
  XCTAssertFalse([tracked containsObject:child]);
}

- (void)testDisabledCallToActionHitTestsToHostAndRegisterAssetDisablesBeforeAssign {
  UIView *host = [[UIView alloc] initWithFrame:CGRectMake(0, 0, 200, 120)];
  UIView *callToAction = [[UIView alloc] initWithFrame:CGRectMake(110, 40, 70, 40)];
  UIView *sibling = [[UIView alloc] initWithFrame:CGRectMake(20, 40, 70, 40)];
  [host addSubview:sibling];
  [host addSubview:callToAction];
  callToAction.userInteractionEnabled = YES;
  sibling.userInteractionEnabled = YES;
  NSHashTable<UIView *> *tracked = [NSHashTable weakObjectsHashTable];

  [RNGoogleMobileAdsNativeAssetInteraction disableInteractionOnAssetView:callToAction
                                                              trackingIn:tracked];

  CGPoint ctaCenter =
      CGPointMake(CGRectGetMidX(callToAction.frame), CGRectGetMidY(callToAction.frame));
  XCTAssertEqual([host hitTest:ctaCenter withEvent:nil], host,
                 @"after disableInteractionOnAssetView:trackingIn: the CTA center must hit-test "
                 @"to the ad host");

  CGPoint siblingCenter = CGPointMake(CGRectGetMidX(sibling.frame), CGRectGetMidY(sibling.frame));
  XCTAssertEqual([host hitTest:siblingCenter withEvent:nil], sibling,
                 @"a sibling left interactive must still hit-test to itself");

  // The unit target cannot compile RNGoogleMobileAdsNativeView.mm (GMA / Fabric).
  // Read it from the test so this fails when registerAsset: stops disabling
  // interaction before it assigns the asset view.
  NSString *testFile = [NSString stringWithUTF8String:__FILE__];
  NSString *nativeViewPath = [[[testFile stringByDeletingLastPathComponent]
      stringByAppendingPathComponent:@"../RNGoogleMobileAds/RNGoogleMobileAdsNativeView.mm"]
      stringByStandardizingPath];
  NSError *readError = nil;
  NSString *source = [NSString stringWithContentsOfFile:nativeViewPath
                                               encoding:NSUTF8StringEncoding
                                                  error:&readError];
  XCTAssertNotNil(source, @"expected to read registerAsset: from %@ (%@)", nativeViewPath,
                  readError);
  if (source == nil) {
    return;
  }

  NSRange methodStart = [source rangeOfString:@"- (void)registerAsset:"];
  XCTAssertNotEqual(methodStart.location, (NSUInteger)NSNotFound,
                    @"-registerAsset: must stay in RNGoogleMobileAdsNativeView.mm");
  if (methodStart.location == NSNotFound) {
    return;
  }

  NSRange rest = NSMakeRange(NSMaxRange(methodStart), source.length - NSMaxRange(methodStart));
  NSRange nextMethod = [source rangeOfString:@"\n- (" options:0 range:rest];
  NSRange endImpl = [source rangeOfString:@"\n@end" options:0 range:rest];
  NSUInteger methodEnd = nextMethod.location != NSNotFound ? nextMethod.location : endImpl.location;
  XCTAssertNotEqual(methodEnd, (NSUInteger)NSNotFound,
                    @"registerAsset: must have a bounded method body");
  if (methodEnd == NSNotFound) {
    return;
  }

  NSString *method = [source
      substringWithRange:NSMakeRange(methodStart.location, methodEnd - methodStart.location)];
  NSRange disable = [method rangeOfString:@"disableInteractionOnAssetView:"];
  NSRange assign = [method rangeOfString:@"setValue:view forKey:property"];
  XCTAssertNotEqual(disable.location, (NSUInteger)NSNotFound,
                    @"registerAsset: must call disableInteractionOnAssetView:");
  XCTAssertNotEqual(
      assign.location, (NSUInteger)NSNotFound,
      @"registerAsset: must assign the asset view with setValue:view forKey:property");
  if (disable.location == NSNotFound || assign.location == NSNotFound) {
    return;
  }
  XCTAssertLessThan(disable.location, assign.location,
                    @"registerAsset: must call disableInteractionOnAssetView: before it assigns "
                    @"the asset view");
}

@end
