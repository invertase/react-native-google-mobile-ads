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
- (void)onWhitespaceTap:(UIGestureRecognizer *)recognizer;
@end

@implementation RNGoogleMobileAdsNativeUnregisteredTapOwner
- (void)onWhitespaceTap:(UIGestureRecognizer *)recognizer {
  self.tapCount += 1;
}
@end

/**
 * UITapGestureRecognizer that records enabled NO→YES cancel cycles. Outside the
 * real UIGestureEnvironment, state may stay Possible; the disable pulse is the
 * assertable effect of cancelSiblingTapRecognizers.
 */
@interface RNGoogleMobileAdsTrackingTapRecognizer : UITapGestureRecognizer
@property(nonatomic, assign) NSInteger disablePulseCount;
@property(nonatomic, assign) BOOL recognizedAfterCancel;
@end

@implementation RNGoogleMobileAdsTrackingTapRecognizer {
  UIGestureRecognizerState _handledState;
}

- (void)setEnabled:(BOOL)enabled {
  if (!enabled && self.enabled) {
    self.disablePulseCount += 1;
  }
  [super setEnabled:enabled];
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
  if (self.disablePulseCount > 0) {
    // After a cancel pulse, do not Recognize — same product outcome as a
    // force-failed SDK click recognizer.
    self.recognizedAfterCancel = NO;
    return;
  }
  self.state = UIGestureRecognizerStateRecognized;
  self.recognizedAfterCancel = YES;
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
    tap = [RNGoogleMobileAdsNativeUnregisteredTap
        tapRecognizerWithTarget:owner
                         action:@selector(onWhitespaceTap:)];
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

- (void)testWhitespaceRecognizeCancelsSiblingTapRecognizer {
  UIView *host = [[UIView alloc] initWithFrame:CGRectMake(0, 0, 120, 120)];
  UIWindow *window = [self attachHost:host];
  RNGoogleMobileAdsNativeUnregisteredTapOwner *owner =
      [[RNGoogleMobileAdsNativeUnregisteredTapOwner alloc] init];
  RNGoogleMobileAdsNativeWhitespaceTapRecognizer *whitespace =
      [RNGoogleMobileAdsNativeUnregisteredTap tapRecognizerWithTarget:owner
                                                               action:@selector(onWhitespaceTap:)];
  RNGoogleMobileAdsTrackingTapRecognizer *sdkTap =
      [[RNGoogleMobileAdsTrackingTapRecognizer alloc] initWithTarget:nil action:nil];
  [host addGestureRecognizer:whitespace];
  [host addGestureRecognizer:sdkTap];

  UIEvent *event = [[UIEvent alloc] init];
  UITouch *began = [self touchInView:host phase:UITouchPhaseBegan];
  UITouch *ended = [self touchInView:host phase:UITouchPhaseEnded];
  NSSet *beganSet = [NSSet setWithObject:began];
  NSSet *endedSet = [NSSet setWithObject:ended];

  // Sibling starts a tap sequence (Possible), then whitespace touchesEnded
  // must cancel siblings synchronously before Recognized. Do not rely on the
  // Recognize action (UIKit may skip it in XCTest, and on device it may run
  // on a later run-loop turn after a sibling has already Recognized).
  [sdkTap touchesBegan:beganSet withEvent:event];
  [whitespace touchesBegan:beganSet withEvent:event];
  [whitespace touchesEnded:endedSet withEvent:event];

  XCTAssertEqual(whitespace.state, UIGestureRecognizerStateRecognized,
                 @"undeclined whitespace tap must Recognize");
  XCTAssertGreaterThanOrEqual(
      sdkTap.disablePulseCount, 1,
      @"cancelSiblingTapRecognizers must run inside touchesEnded before Recognized "
      @"(not only via a later Recognize action or a manual post-hoc cancel)");

  [sdkTap touchesEnded:endedSet withEvent:event];
  XCTAssertFalse(sdkTap.recognizedAfterCancel,
                 @"sibling SDK tap must not Recognize after whitespace cancel pulse");
  XCTAssertNotEqual(sdkTap.state, UIGestureRecognizerStateRecognized);

  [host removeGestureRecognizer:whitespace];
  [host removeGestureRecognizer:sdkTap];
  window.hidden = YES;
}

- (void)testSiblingTapRecognizesWhenWhitespaceDoesNotReceiveTouch {
  // Asset / AdChoices / no-ad path: shouldReceiveTouch: returns NO, so the
  // whitespace gate never claims the touch. Without require-to-fail, the SDK
  // tap must still be able to Recognize (CTA / registered asset clicks).
  UIView *host = [[UIView alloc] initWithFrame:CGRectMake(0, 0, 120, 120)];
  UIWindow *window = [self attachHost:host];
  RNGoogleMobileAdsNativeUnregisteredTapOwner *owner =
      [[RNGoogleMobileAdsNativeUnregisteredTapOwner alloc] init];
  RNGoogleMobileAdsNativeWhitespaceTapRecognizer *whitespace =
      [RNGoogleMobileAdsNativeUnregisteredTap tapRecognizerWithTarget:owner
                                                               action:@selector(onWhitespaceTap:)];
  RNGoogleMobileAdsTrackingTapRecognizer *sdkTap =
      [[RNGoogleMobileAdsTrackingTapRecognizer alloc] initWithTarget:nil action:nil];
  [host addGestureRecognizer:whitespace];
  [host addGestureRecognizer:sdkTap];

  UIEvent *event = [[UIEvent alloc] init];
  UITouch *began = [self touchInView:host phase:UITouchPhaseBegan];
  UITouch *ended = [self touchInView:host phase:UITouchPhaseEnded];

  // Whitespace never receives the touch (shouldReceiveTouch: NO). Only SDK tap.
  [sdkTap touchesBegan:[NSSet setWithObject:began] withEvent:event];
  [sdkTap touchesEnded:[NSSet setWithObject:ended] withEvent:event];

  XCTAssertEqual(sdkTap.state, UIGestureRecognizerStateRecognized,
                 @"SDK tap must Recognize when whitespace does not receive the touch; "
                 @"stuck Possible would mean a require-to-fail gate is still blocking");
  XCTAssertEqual(owner.tapCount, 0, @"whitespace action must not run when it never received");
  XCTAssertEqual(sdkTap.disablePulseCount, 0, @"no cancel pulse when whitespace stays out");
  XCTAssertEqual(whitespace.state, UIGestureRecognizerStatePossible);

  [host removeGestureRecognizer:whitespace];
  [host removeGestureRecognizer:sdkTap];
  window.hidden = YES;
}

@end
