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
 * UITapGestureRecognizer) so sibling SDK click taps can be cancelled by class
 * without cancelling this gate. Undeclined whitespace taps cancel sibling
 * UITapGestureRecognizers (enabled NO→YES) synchronously in touchesEnded
 * before transitioning to Recognized — the Recognize action may arrive on a
 * later run-loop turn after a sibling has already Recognized. The action
 * calls cancel again (harmless if already cancelled). Registered-asset /
 * AdChoices / SDK-chrome touches are filtered out in shouldReceiveTouch:
 * (return NO) so this recognizer never claims them and the SDK tap proceeds
 * without a require-to-fail wait. Terminal state is mirrored for XCTest
 * (setState: is ignored outside the real UIGestureEnvironment).
 *
 * Safe to compile in the lightweight XCTest harness (UIKit only; no GMA / Fabric).
 */
@interface RNGoogleMobileAdsNativeWhitespaceTapRecognizer : UIGestureRecognizer

/**
 * Force-fail sibling UITapGestureRecognizers attached to this recognizer's
 * view by toggling enabled NO→YES. Skips self and non-tap recognizers.
 * Invoked from touchesEnded before Recognized, and again from the Recognize
 * action (ignoreUnregisteredTap:) as a safety net.
 */
- (void)cancelSiblingTapRecognizers;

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
