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
  // XCTest drives touches outside UIGestureEnvironment; setState: is often
  // ignored and underlying state stays Possible. Mirror terminal requests so
  // harness assertions (and any state readers) observe Recognized/Failed.
  UIGestureRecognizerState _handledState;
}

- (void)cancelSiblingTapRecognizers {
  UIView *view = self.view;
  if (view == nil) {
    return;
  }
  for (UIGestureRecognizer *other in view.gestureRecognizers) {
    if (other == self) {
      continue;
    }
    if (![other isKindOfClass:UITapGestureRecognizer.class]) {
      continue;
    }
    // Classic cancel: disabling a Possible/Began tap forces it to fail; re-enable
    // so the next gesture can run.
    other.enabled = NO;
    other.enabled = YES;
  }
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
  if (touches.count > 1) {
    self.state = UIGestureRecognizerStateFailed;
  }
}

- (void)touchesEnded:(NSSet<UITouch *> *)touches withEvent:(UIEvent *)event {
  [super touchesEnded:touches withEvent:event];
  if (self.state != UIGestureRecognizerStatePossible) {
    return;
  }
  // Cancel siblings synchronously before Recognized. The Recognize action may
  // run on a later run-loop turn (after a sibling UITap has already Recognized);
  // cancel here so blank-area taps cannot record SDK clicks.
  [self cancelSiblingTapRecognizers];
  self.state = UIGestureRecognizerStateRecognized;
}

- (void)touchesCancelled:(NSSet<UITouch *> *)touches withEvent:(UIEvent *)event {
  [super touchesCancelled:touches withEvent:event];
  if (self.state == UIGestureRecognizerStatePossible) {
    self.state = UIGestureRecognizerStateCancelled;
  }
}

- (void)reset {
  [super reset];
  _handledState = UIGestureRecognizerStatePossible;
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
