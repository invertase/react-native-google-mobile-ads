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

#import "RNGoogleMobileAds/RNGoogleMobileAdsNativeUnregisteredTap.h"

@interface RNGoogleMobileAdsNativeUnregisteredTapOwner : NSObject
@property(nonatomic, assign) NSInteger tapCount;
- (void)onTap:(UIGestureRecognizer *)recognizer;
@end

@implementation RNGoogleMobileAdsNativeUnregisteredTapOwner
- (void)onTap:(UIGestureRecognizer *)recognizer {
  self.tapCount += 1;
}
@end

/**
 * Dependent tap that mirrors requireGestureRecognizerToFail gating when touches
 * are driven directly (UIKit's gesture environment is not fully in the loop).
 * Recognizes only after the required whitespace recognizer reaches Failed.
 */
@interface RNGoogleMobileAdsDependentTapRecognizer : UIGestureRecognizer
@property(nonatomic, weak, nullable) UIGestureRecognizer *mustFailFirst;
@end

@implementation RNGoogleMobileAdsDependentTapRecognizer {
  UIGestureRecognizerState _handledState;
}

- (void)setState:(UIGestureRecognizerState)state {
  [super setState:state];
  _handledState = state;
}

- (UIGestureRecognizerState)state {
  UIGestureRecognizerState underlying = [super state];
  if (underlying != UIGestureRecognizerStatePossible) {
    return underlying;
  }
  if (_handledState == UIGestureRecognizerStateFailed ||
      _handledState == UIGestureRecognizerStateRecognized ||
      _handledState == UIGestureRecognizerStateCancelled) {
    return _handledState;
  }
  return underlying;
}

- (void)touchesBegan:(NSSet<UITouch *> *)touches withEvent:(UIEvent *)event {
  [super touchesBegan:touches withEvent:event];
}

- (void)touchesEnded:(NSSet<UITouch *> *)touches withEvent:(UIEvent *)event {
  [super touchesEnded:touches withEvent:event];
  UIGestureRecognizerState required = self.mustFailFirst.state;
  if (required != UIGestureRecognizerStateFailed && required != UIGestureRecognizerStateCancelled) {
    // Stay Possible — same outcome as an unmet requireGestureRecognizerToFail.
    return;
  }
  self.state = UIGestureRecognizerStateRecognized;
}

- (void)touchesCancelled:(NSSet<UITouch *> *)touches withEvent:(UIEvent *)event {
  [super touchesCancelled:touches withEvent:event];
  self.state = UIGestureRecognizerStateCancelled;
}

- (void)reset {
  [super reset];
  _handledState = UIGestureRecognizerStatePossible;
}

@end

@interface RNGoogleMobileAdsNativeUnregisteredTapTests : XCTestCase
@end

@implementation RNGoogleMobileAdsNativeUnregisteredTapTests

/**
 * Build a UITouch UIKit will accept for gesture state transitions in XCTest.
 * KVC wiring is test-only; production delivers real touches from the window.
 */
- (UITouch *)touchInView:(UIView *)view phase:(UITouchPhase)phase {
  UITouch *touch = [[UITouch alloc] init];
  UIWindow *window = view.window;
  XCTAssertNotNil(window, @"host view must be in a window to synthesize touches");
  [touch setValue:window forKey:@"window"];
  [touch setValue:view forKey:@"view"];
  [touch setValue:@(phase) forKey:@"phase"];
  [touch setValue:@(1) forKey:@"tapCount"];
  CGPoint point = CGPointMake(CGRectGetMidX(view.bounds), CGRectGetMidY(view.bounds));
  [touch setValue:[NSValue valueWithCGPoint:point] forKey:@"locationInWindow"];
  return touch;
}

- (UIWindow *)attachHost:(UIView *)host {
  UIWindow *window = [[UIWindow alloc] initWithFrame:CGRectMake(0, 0, 320, 480)];
  window.rootViewController = [[UIViewController alloc] init];
  [window makeKeyAndVisible];
  [window addSubview:host];
  return window;
}

- (void)testWeakTargetProxyDoesNotRetainOwner {
  __weak RNGoogleMobileAdsNativeUnregisteredTapOwner *weakOwner = nil;
  RNGoogleMobileAdsNativeWhitespaceTapRecognizer *tap = nil;

  @autoreleasepool {
    RNGoogleMobileAdsNativeUnregisteredTapOwner *owner =
        [[RNGoogleMobileAdsNativeUnregisteredTapOwner alloc] init];
    weakOwner = owner;
    tap = [RNGoogleMobileAdsNativeUnregisteredTap tapRecognizerWithTarget:owner
                                                                   action:@selector(onTap:)];
    UIView *host = [[UIView alloc] initWithFrame:CGRectMake(0, 0, 40, 40)];
    [host addGestureRecognizer:tap];
    XCTAssertNotNil(weakOwner);
    [host removeGestureRecognizer:tap];
  }

  XCTAssertNil(weakOwner,
               @"UIGestureRecognizer must not retain RNGoogleMobileAdsNativeView through the "
               @"whitespace tap target; otherwise dealloc / #896 restore never runs");
  XCTAssertNotNil(tap);
  XCTAssertTrue(tap.enabled);
}

- (void)testForceFailureResetsRecognizerSoDependentTapIsNotStuck {
  UIView *host = [[UIView alloc] initWithFrame:CGRectMake(0, 0, 120, 120)];
  UIWindow *window = [self attachHost:host];
  RNGoogleMobileAdsNativeUnregisteredTapOwner *owner =
      [[RNGoogleMobileAdsNativeUnregisteredTapOwner alloc] init];
  RNGoogleMobileAdsNativeWhitespaceTapRecognizer *whitespace =
      [RNGoogleMobileAdsNativeUnregisteredTap tapRecognizerWithTarget:owner
                                                               action:@selector(onTap:)];
  RNGoogleMobileAdsDependentTapRecognizer *sdkTap =
      [[RNGoogleMobileAdsDependentTapRecognizer alloc] initWithTarget:owner
                                                               action:@selector(onTap:)];
  sdkTap.mustFailFirst = whitespace;
  [sdkTap requireGestureRecognizerToFail:whitespace];
  [host addGestureRecognizer:whitespace];
  [host addGestureRecognizer:sdkTap];

  UIEvent *event = [[UIEvent alloc] init];
  UITouch *began = [self touchInView:host phase:UITouchPhaseBegan];
  NSSet *beganSet = [NSSet setWithObject:began];

  // Asset / AdChoices decline path: still receive the touch, then Failed via setState:.
  [whitespace declineTouch];
  [whitespace touchesBegan:beganSet withEvent:event];
  XCTAssertEqual(whitespace.state, UIGestureRecognizerStateFailed,
                 @"declined touch must reach Failed (enabled toggle while Possible does not)");

  UITouch *sdkBegan = [self touchInView:host phase:UITouchPhaseBegan];
  UITouch *sdkEnded = [self touchInView:host phase:UITouchPhaseEnded];
  [sdkTap touchesBegan:[NSSet setWithObject:sdkBegan] withEvent:event];
  [sdkTap touchesEnded:[NSSet setWithObject:sdkEnded] withEvent:event];
  XCTAssertEqual(sdkTap.state, UIGestureRecognizerStateRecognized,
                 @"dependent tap required to fail whitespace must Recognize after declined path; "
                 @"stuck Possible means requireGestureRecognizerToFail is still blocking");

  [host removeGestureRecognizer:whitespace];
  [host removeGestureRecognizer:sdkTap];
  window.hidden = YES;
}

- (void)testUndeclinedTouchDoesNotFailInTouchesBegan {
  UIView *host = [[UIView alloc] initWithFrame:CGRectMake(0, 0, 40, 40)];
  UIWindow *window = [self attachHost:host];
  RNGoogleMobileAdsNativeUnregisteredTapOwner *owner =
      [[RNGoogleMobileAdsNativeUnregisteredTapOwner alloc] init];
  RNGoogleMobileAdsNativeWhitespaceTapRecognizer *whitespace =
      [RNGoogleMobileAdsNativeUnregisteredTap tapRecognizerWithTarget:owner
                                                               action:@selector(onTap:)];
  [host addGestureRecognizer:whitespace];

  UIEvent *event = [[UIEvent alloc] init];
  UITouch *began = [self touchInView:host phase:UITouchPhaseBegan];
  [whitespace touchesBegan:[NSSet setWithObject:began] withEvent:event];
  XCTAssertNotEqual(whitespace.state, UIGestureRecognizerStateFailed,
                    @"whitespace-only taps must not force-fail in touchesBegan; they Recognize "
                    @"so the SDK tap that required this recognizer to fail is blocked");

  UITouch *ended = [self touchInView:host phase:UITouchPhaseEnded];
  [whitespace touchesEnded:[NSSet setWithObject:ended] withEvent:event];
  XCTAssertEqual(whitespace.state, UIGestureRecognizerStateRecognized,
                 @"undeclined whitespace tap must Recognize");

  [host removeGestureRecognizer:whitespace];
  window.hidden = YES;
}

@end
