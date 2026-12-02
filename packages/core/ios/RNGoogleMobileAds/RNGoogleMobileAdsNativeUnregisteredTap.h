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

#import <Foundation/Foundation.h>
#import <UIKit/UIKit.h>

NS_ASSUME_NONNULL_BEGIN

/**
 * Whitespace-tap gate for GADNativeAdView.
 *
 * Discrete single-tap recognizer (UIGestureRecognizer subclass, not
 * UITapGestureRecognizer) so declined (asset / AdChoices / SDK chrome) touches
 * can move this recognizer to UIGestureRecognizerStateFailed via setState:.
 * Returning NO from shouldReceiveTouch: alone leaves the recognizer in Possible;
 * toggling enabled while Possible also does not reach Failed.
 * requireGestureRecognizerToFail dependents only unblock once this recognizer is
 * Failed (or Cancelled). Undeclined whitespace taps transition to Recognized so
 * the SDK tap that required this recognizer to fail is blocked.
 *
 * Safe to compile in the lightweight XCTest harness (UIKit only; no GMA / Fabric).
 */
@interface RNGoogleMobileAdsNativeWhitespaceTapRecognizer : UIGestureRecognizer

/**
 * Mark the next received touch sequence so touchesBegan:withEvent: transitions
 * to Failed instead of continuing toward Recognized. Call from
 * shouldReceiveTouch: and still return YES so the touch is delivered.
 */
- (void)declineTouch;

@end

/**
 * Factory for whitespace-tap recognizers with a weak-owner proxy target.
 */
@interface RNGoogleMobileAdsNativeUnregisteredTap : NSObject

/**
 * Builds a whitespace tap recognizer whose target is a weak proxy to `target`.
 * The proxy is retained for the recognizer's lifetime (associated object); the
 * proxy holds `target` weakly. UIGestureRecognizer also retains its target —
 * without the proxy, attaching the recognizer to GADNativeAdView while targeting
 * RNGoogleMobileAdsNativeView creates a retain cycle that prevents dealloc /
 * #896 restore.
 */
+ (RNGoogleMobileAdsNativeWhitespaceTapRecognizer *)tapRecognizerWithTarget:(id)target
                                                                     action:(SEL)action;

@end

NS_ASSUME_NONNULL_END
