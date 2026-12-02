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

#import "RNGoogleMobileAdsNativeAssetInteraction.h"

@implementation RNGoogleMobileAdsNativeAssetInteraction

+ (void)disableInteractionOnAssetView:(UIView *)view trackingIn:(NSHashTable<UIView *> *)tracked {
  if (view == nil || tracked == nil) {
    return;
  }
  view.userInteractionEnabled = NO;
  [tracked addObject:view];
}

+ (void)restoreInteractionOnTrackedAssetViews:(NSHashTable<UIView *> *)tracked {
  if (tracked == nil) {
    return;
  }
  for (UIView *view in tracked) {
    view.userInteractionEnabled = YES;
  }
  [tracked removeAllObjects];
}

+ (void)restoreInteractionOnTrackedAssetViews:(NSHashTable<UIView *> *)tracked
                                    inSubtree:(UIView *)root {
  if (tracked == nil || root == nil) {
    return;
  }
  NSMutableArray<UIView *> *toRestore = [NSMutableArray array];
  for (UIView *view in tracked) {
    if (view == root || [view isDescendantOfView:root]) {
      [toRestore addObject:view];
    }
  }
  for (UIView *view in toRestore) {
    view.userInteractionEnabled = YES;
    [tracked removeObject:view];
  }
}

+ (BOOL)point:(CGPoint)point isInsideVisibleAsset:(UIView *)asset inView:(UIView *)root {
  if (!asset || asset == root || ![asset isDescendantOfView:root]) {
    return NO;
  }

  for (UIView *view = asset; view != root; view = view.superview) {
    if (view.hidden || view.alpha <= 0.01 ||
        ((view == asset || view.clipsToBounds) &&
         !CGRectContainsPoint(view.bounds, [view convertPoint:point fromView:root]))) {
      return NO;
    }
  }
  return YES;
}

@end
