/**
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

#import "RNGoogleMobileAdsNativeUnregisteredTap.h"

#import <objc/runtime.h>

@interface RNGoogleMobileAdsWeakGestureTarget : NSObject
@property(nonatomic, weak, nullable) id target;
@property(nonatomic, assign) SEL action;
- (void)handleGesture:(UIGestureRecognizer *)recognizer;
@end

@implementation RNGoogleMobileAdsWeakGestureTarget

- (void)handleGesture:(UIGestureRecognizer *)recognizer {
  id target = self.target;
  SEL action = self.action;
  if (target == nil || action == NULL || ![target respondsToSelector:action]) {
    return;
  }
#pragma clang diagnostic push
#pragma clang diagnostic ignored "-Warc-performSelector-leaks"
  [target performSelector:action withObject:recognizer];
#pragma clang diagnostic pop
}

@end

@implementation RNGoogleMobileAdsNativeWhitespaceTapRecognizer {
  BOOL _declineNextTouch;
  UIGestureRecognizerState _handledState;
}

- (void)declineTouch {
  _declineNextTouch = YES;
}

- (void)setState:(UIGestureRecognizerState)state {
  // Record after super: XCTest-delivered touches often leave UIKit's underlying
  // state at Possible (setState: ignored outside the real UIGestureEnvironment),
  // and super may reset synchronously. Dependents / unit assertions still need
  // to observe the Failed / Recognized this subclass requested.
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
  BOOL decline = _declineNextTouch;
  _declineNextTouch = NO;
  if (decline) {
    // Subclasses may call setState:. Failed unblocks requireGestureRecognizerToFail
    // dependents so registered-asset / AdChoices taps can proceed.
    self.state = UIGestureRecognizerStateFailed;
    return;
  }
  if (touches.count > 1) {
    self.state = UIGestureRecognizerStateFailed;
  }
}

- (void)touchesEnded:(NSSet<UITouch *> *)touches withEvent:(UIEvent *)event {
  [super touchesEnded:touches withEvent:event];
  if (self.state != UIGestureRecognizerStatePossible) {
    return;
  }
  // Whitespace tap: Recognize so the SDK click recognizer that required us to
  // fail is blocked. UIKit still delivers the touch to the original target.
  self.state = UIGestureRecognizerStateRecognized;
}

- (void)touchesCancelled:(NSSet<UITouch *> *)touches withEvent:(UIEvent *)event {
  _declineNextTouch = NO;
  [super touchesCancelled:touches withEvent:event];
  if (self.state == UIGestureRecognizerStatePossible) {
    self.state = UIGestureRecognizerStateCancelled;
  }
}

- (void)reset {
  [super reset];
  _handledState = UIGestureRecognizerStatePossible;
  _declineNextTouch = NO;
}

@end

static const void *kRNGoogleMobileAdsWeakGestureProxyKey = &kRNGoogleMobileAdsWeakGestureProxyKey;

@implementation RNGoogleMobileAdsNativeUnregisteredTap

+ (RNGoogleMobileAdsNativeWhitespaceTapRecognizer *)tapRecognizerWithTarget:(id)target
                                                                     action:(SEL)action {
  RNGoogleMobileAdsWeakGestureTarget *proxy = [[RNGoogleMobileAdsWeakGestureTarget alloc] init];
  proxy.target = target;
  proxy.action = action;
  RNGoogleMobileAdsNativeWhitespaceTapRecognizer *tap =
      [[RNGoogleMobileAdsNativeWhitespaceTapRecognizer alloc]
          initWithTarget:proxy
                  action:@selector(handleGesture:)];
  // Retain the proxy for the recognizer lifetime even if a future UIKit build
  // stopped retaining targets; proxy still holds `target` weakly.
  objc_setAssociatedObject(tap, kRNGoogleMobileAdsWeakGestureProxyKey, proxy,
                           OBJC_ASSOCIATION_RETAIN_NONATOMIC);
  tap.cancelsTouchesInView = NO;
  tap.delaysTouchesBegan = NO;
  tap.delaysTouchesEnded = NO;
  return tap;
}

@end
