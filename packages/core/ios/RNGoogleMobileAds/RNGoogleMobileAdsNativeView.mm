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
 *
 */

#import "RNGoogleMobileAdsNativeView.h"
#import "RNGoogleMobileAdsMediaView.h"
#import "RNGoogleMobileAdsNativeAdRegistry.h"
#import "RNGoogleMobileAdsNativeAdViewLayout.h"
#import "RNGoogleMobileAdsNativeAssetInteraction.h"
#import "RNGoogleMobileAdsNativeUnregisteredTap.h"

#import <RNGoogleMobileAdsSpec/ComponentDescriptors.h>
#import <RNGoogleMobileAdsSpec/EventEmitters.h>
#import <RNGoogleMobileAdsSpec/Props.h>
#import <RNGoogleMobileAdsSpec/RCTComponentViewHelpers.h>

#import "RCTFabricComponentsPlugins.h"

using namespace facebook::react;

@interface RNGoogleMobileAdsNativeView () <RCTRNGoogleMobileAdsNativeViewViewProtocol,
                                           UIGestureRecognizerDelegate>
@end

@implementation RNGoogleMobileAdsNativeView {
  __weak GADNativeAd *_nativeAd;
  GADNativeAdView *_nativeAdView;
  RNGoogleMobileAdsNativeWhitespaceTapRecognizer *_unregisteredTap;
  NSHashTable<UIView *> *_reactSubviews;
  dispatch_block_t _debouncedReload;
  // Weak: asset views may already be gone when we tear down (#896 Fabric recycle).
  NSHashTable<UIView *> *_assetViewsDisabled;
}

@dynamic contentView;  // provided by superclass, but we narrow the type in our declaration

- (instancetype)initWithFrame:(CGRect)frame {
  if (self = [super initWithFrame:frame]) {
    static const auto defaultProps = std::make_shared<const RNGoogleMobileAdsNativeViewProps>();
    _props = defaultProps;

    _nativeAdView = [[GADNativeAdView alloc] init];
    self.contentView = _nativeAdView;
    _reactSubviews = [NSHashTable weakObjectsHashTable];
    // Weak-target proxy: UIGestureRecognizer retains its target; targeting self
    // while _nativeAdView owns the recognizer would leak this component.
    _unregisteredTap = [RNGoogleMobileAdsNativeUnregisteredTap
        tapRecognizerWithTarget:self
                         action:@selector(ignoreUnregisteredTap:)];
    _unregisteredTap.delegate = self;
    [_nativeAdView addGestureRecognizer:_unregisteredTap];
  }

  return self;
}

#pragma mark - UIGestureRecognizerDelegate

- (void)ignoreUnregisteredTap:(UIGestureRecognizer *)recognizer {
  // Recognizing the tap makes the SDK's ad-view tap recognizer fail.
  // UIKit still delivers the touch to the original target.
}

- (BOOL)gestureRecognizer:(UIGestureRecognizer *)recognizer
    shouldBeRequiredToFailByGestureRecognizer:(UIGestureRecognizer *)other {
  // Predicate: any UITapGestureRecognizer attached to _nativeAdView must wait for
  // our whitespace gate. Motivated by Google Mobile Ads SDK 13.13.0 attaching its
  // click recognizer there; still match any tap on that view, not only a named class.
  return recognizer == _unregisteredTap && other.view == _nativeAdView &&
         [other isKindOfClass:UITapGestureRecognizer.class];
}

- (void)declineUnregisteredTapTouch {
  // Declined touches must still be received (shouldReceiveTouch: YES) so the
  // whitespace subclass can setState:Failed. Returning NO or toggling enabled
  // while Possible leaves requireGestureRecognizerToFail dependents stuck.
  [_unregisteredTap declineTouch];
}

- (BOOL)gestureRecognizer:(UIGestureRecognizer *)recognizer shouldReceiveTouch:(UITouch *)touch {
  if (recognizer != _unregisteredTap) {
    return YES;
  }
  if (!_nativeAdView.nativeAd) {
    [self declineUnregisteredTapTouch];
    return YES;
  }

  for (UIView *view = touch.view; view && view != _nativeAdView; view = view.superview) {
    // The SDK mounts the automatic AdChoices badge directly in the ad view.
    // Non-React direct subviews are treated as SDK chrome. A future full-bleed SDK
    // click-catcher mounted as a direct subview would also opt touches out of
    // whitespace suppression here.
    if ([view isKindOfClass:GADAdChoicesView.class] ||
        (view.superview == _nativeAdView && ![_reactSubviews containsObject:view])) {
      [self declineUnregisteredTapTouch];
      return YES;
    }
  }

  // Non-interactive registered assets may not be the UIKit hit target.
  CGPoint point = [touch locationInView:_nativeAdView];
  UIView *assets[] = {_nativeAdView.headlineView,     _nativeAdView.bodyView,
                      _nativeAdView.callToActionView, _nativeAdView.iconView,
                      _nativeAdView.imageView,        _nativeAdView.advertiserView,
                      _nativeAdView.starRatingView,   _nativeAdView.storeView,
                      _nativeAdView.priceView,        _nativeAdView.mediaView};
  for (UIView *asset : assets) {
    if ([RNGoogleMobileAdsNativeAssetInteraction point:point
                                  isInsideVisibleAsset:asset
                                                inView:_nativeAdView]) {
      [self declineUnregisteredTapTouch];
      return YES;
    }
  }
  return YES;
}

#pragma mark - RCTComponentViewProtocol

+ (ComponentDescriptorProvider)componentDescriptorProvider {
  return concreteComponentDescriptorProvider<RNGoogleMobileAdsNativeViewComponentDescriptor>();
}

+ (BOOL)shouldBeRecycled {
  return NO;
}

- (void)mountChildComponentView:(UIView<RCTComponentViewProtocol> *)childComponentView
                          index:(NSInteger)index {
  [_reactSubviews addObject:childComponentView];
  [_nativeAdView insertSubview:childComponentView atIndex:index];
}

- (void)unmountChildComponentView:(UIView<RCTComponentViewProtocol> *)childComponentView
                            index:(NSInteger)index {
  // Restore before the child re-enters Fabric's component-view recycle pool (#896).
  [RNGoogleMobileAdsNativeAssetInteraction
      restoreInteractionOnTrackedAssetViews:_assetViewsDisabled
                                  inSubtree:childComponentView];
  [_reactSubviews removeObject:childComponentView];
  [childComponentView removeFromSuperview];
}

- (void)updateProps:(Props::Shared const &)props oldProps:(Props::Shared const &)oldProps {
  const auto &oldViewProps =
      *std::static_pointer_cast<RNGoogleMobileAdsNativeViewProps const>(_props);
  const auto &newViewProps =
      *std::static_pointer_cast<RNGoogleMobileAdsNativeViewProps const>(props);

  if (oldViewProps.responseId != newViewProps.responseId) {
    NSString *responseId = [[NSString alloc] initWithUTF8String:newViewProps.responseId.c_str()];
    [self setResponseId:responseId];
  }

  [super updateProps:props oldProps:oldProps];
}

- (void)handleCommand:(const NSString *)commandName args:(const NSArray *)args {
  RCTRNGoogleMobileAdsNativeViewHandleCommand(self, commandName, args);
}

- (UIView *)findViewByTag:(NSInteger)targetTag inView:(UIView *)parentView {
  for (UIView *subview in parentView.subviews) {
    if (subview.tag == targetTag) {
      return subview;
    }
    if ([subview isKindOfClass:[RCTViewComponentView class]]) {
      UIView *contentView = ((RCTViewComponentView *)subview).contentView;
      if (contentView && contentView.tag == targetTag) {
        return contentView;
      }
    }
    UIView *found = [self findViewByTag:targetTag inView:subview];
    if (found) return found;
  }
  return nil;
}

#pragma mark - Common logics

/**
 * #700: GMA's native-ad validator rejects asset views that sit on a fractional
 * outer edge (e.g. height 637.333). Expand width/height to the next whole point
 * so assets remain inside the GADNativeAdView Google checks. Fabric hosts the
 * SDK view as contentView.
 */
- (void)layoutSubviews {
  [super layoutSubviews];
  _nativeAdView.frame = RNGoogleMobileAdsCeilNativeAdViewFrame(self.bounds);
}

- (void)setResponseId:(NSString *)responseId {
  _responseId = [responseId copy];
  _nativeAd = [RNGoogleMobileAdsNativeAdRegistry nativeAdForResponseId:responseId];
  [self reloadAd];
}

- (void)registerAsset:(NSString *)assetType reactTag:(NSInteger)reactTag {
  RCTExecuteOnMainQueue(^{
    UIView *view = [self findViewByTag:reactTag inView:_nativeAdView];
    if (!view) {
      view = [self findViewByTag:reactTag inView:self];
    }
    if (!view) {
      RCTLogError(@"Cannot find NativeAssetView with tag #%zd while registering asset type %@",
                  reactTag, assetType);
      return;
    }

    if ([assetType isEqual:@"media"] && [view isKindOfClass:RNGoogleMobileAdsMediaView.class]) {
      GADMediaView *mediaView = ((RNGoogleMobileAdsMediaView *)view).contentView;
      [_nativeAdView setMediaView:mediaView];
      [self reloadAd];
      return;
    }

    NSDictionary *viewMappings = @{
      @"advertiser" : @"advertiserView",
      @"body" : @"bodyView",
      @"callToAction" : @"callToActionView",
      @"headline" : @"headlineView",
      @"price" : @"priceView",
      @"store" : @"storeView",
      @"starRating" : @"starRatingView",
      @"icon" : @"iconView",
      @"image" : @"imageView",
    };
    NSString *property = viewMappings[assetType];
    if (property) {
      UIView *previous = [_nativeAdView valueForKey:property];
      if (previous != nil && previous != view) {
        previous.userInteractionEnabled = YES;
        [self->_assetViewsDisabled removeObject:previous];
      }
      if (self->_assetViewsDisabled == nil) {
        self->_assetViewsDisabled = [NSHashTable weakObjectsHashTable];
      }
      [RNGoogleMobileAdsNativeAssetInteraction
          disableInteractionOnAssetView:view
                             trackingIn:self->_assetViewsDisabled];
      [_nativeAdView setValue:view forKey:property];
      [self reloadAd];
    }
  });
}

- (void)reloadAd {
  if (_debouncedReload != nil) {
    dispatch_block_cancel(_debouncedReload);
  }
  // Weak self: accessing ivars in a block otherwise retains self and prevents
  // dealloc (and thus #896 restore on teardown).
  __weak __typeof(self) weakSelf = self;
  _debouncedReload = dispatch_block_create(DISPATCH_BLOCK_NO_QOS_CLASS, ^{
    __strong __typeof(weakSelf) strongSelf = weakSelf;
    if (strongSelf == nil) {
      return;
    }
    if (strongSelf->_nativeAd != nil) {
      strongSelf->_nativeAdView.nativeAd = strongSelf->_nativeAd;
    }
  });
  dispatch_time_t time = dispatch_time(DISPATCH_TIME_NOW, 0.1 * NSEC_PER_SEC);
  dispatch_after(time, dispatch_get_main_queue(), _debouncedReload);
}

- (void)dealloc {
  [RNGoogleMobileAdsNativeAssetInteraction
      restoreInteractionOnTrackedAssetViews:_assetViewsDisabled];
  if (_unregisteredTap != nil) {
    [_nativeAdView removeGestureRecognizer:_unregisteredTap];
    _unregisteredTap = nil;
  }
  _nativeAdView = nil;
  if (_debouncedReload != nil) {
    dispatch_block_cancel(_debouncedReload);
    _debouncedReload = nil;
  }
}

@end

Class<RCTComponentViewProtocol> RNGoogleMobileAdsNativeViewCls(void) {
  return RNGoogleMobileAdsNativeView.class;
}