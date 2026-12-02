package io.invertase.googlemobileads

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
 *
 */

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import com.facebook.react.bridge.LifecycleEventListener
import com.facebook.react.bridge.ReactContext
import com.facebook.react.uimanager.UIManagerHelper
import com.facebook.react.views.view.ReactViewGroup
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Collections
import java.util.WeakHashMap

@SuppressLint("ViewConstructor")
class ReactNativeGoogleMobileAdsNativeAdView(
  private val context: ReactContext,
) : FrameLayout(context),
  LifecycleEventListener {
  val viewGroup = ReactViewGroup(context)
  private var nativeAdView: NativeAdView? = null
  private var nativeAd: NativeAd? = null
  private var reloadJob: Job? = null
  private var destroyed = false
  private val sdkOwnedAssetViews: MutableSet<View> =
    Collections.newSetFromMap(WeakHashMap())
  private val pendingAssets = ArrayList<Pair<String, View>>()

  init {
    // Exclude the ad view hierarchy from instance state saving/restoring. Mediation
    // adapters (e.g. Facebook Audience Network) save view state under small view ids
    // that collide with React Native view tags, causing a crash
    // ("Wrong state class, expecting View State but received
    // com.facebook.ads.internal.util.parcelable.WrappedParcelable") when a fragment
    // (e.g. react-native-screens) restores its view hierarchy state.
    isSaveFromParentEnabled = false
    addView(viewGroup)
    context.addLifecycleEventListener(this)
    ensureSdkView()
  }

  fun setResponseId(responseId: String?) {
    val nativeModule = context.getNativeModule(ReactNativeGoogleMobileAdsNativeModule::class.java)
    nativeModule?.getNativeAd(responseId ?: "")?.let {
      if (nativeAd == it) {
        return
      }
      nativeAd = it
      reloadAd()
    }
  }

  /** Test hook: attach a [NativeAd] without a Catalyst native module (#992 bind deferral). */
  internal fun attachNativeAdForTest(ad: NativeAd) {
    if (nativeAd === ad) {
      return
    }
    nativeAd = ad
    reloadAd()
  }

  fun registerAsset(
    assetType: String,
    reactTag: Int,
  ) {
    val uiManager = UIManagerHelper.getUIManagerForReactTag(context, reactTag)
    val assetView = uiManager?.resolveView(reactTag) ?: return
    registerResolvedAsset(assetType, assetView)
  }

  /** Test / shared path after a view has been resolved from a React tag. */
  internal fun registerResolvedAsset(
    assetType: String,
    assetView: View,
  ) {
    val sdkNativeAdView = ensureSdkView()
    if (sdkNativeAdView == null) {
      // NativeAsset registers once; buffer until Activity-backed NativeAdView exists (#726).
      pendingAssets.add(assetType to assetView)
      return
    }
    applyResolvedAsset(sdkNativeAdView, assetType, assetView)
  }

  private fun applyResolvedAsset(
    sdkNativeAdView: NativeAdView,
    assetType: String,
    assetView: View,
  ) {
    when (assetType) {
      "advertiser" -> sdkNativeAdView.advertiserView = assetView
      "body" -> sdkNativeAdView.bodyView = assetView
      "callToAction" -> sdkNativeAdView.callToActionView = assetView
      "headline" -> sdkNativeAdView.headlineView = assetView
      "price" -> sdkNativeAdView.priceView = assetView
      "store" -> sdkNativeAdView.storeView = assetView
      "starRating" -> sdkNativeAdView.starRatingView = assetView
      "icon" -> sdkNativeAdView.iconView = assetView
      "image" -> sdkNativeAdView.imageView = assetView
      "media" -> {
        sdkNativeAdView.mediaView = assetView as MediaView
        reloadAd()
        return
      }
      else -> {
        reloadAd()
        return
      }
    }
    // The asset setter attaches the SDK click listener to assetView; keep its clickable state (#960).
    sdkOwnedAssetViews.add(assetView)
    reloadAd()
  }

  private fun flushPendingAssets(sdkNativeAdView: NativeAdView) {
    if (pendingAssets.isEmpty()) {
      return
    }
    val pending = ArrayList(pendingAssets)
    pendingAssets.clear()
    for ((assetType, assetView) in pending) {
      applyResolvedAsset(sdkNativeAdView, assetType, assetView)
    }
  }

  private fun reloadAd() {
    ensureSdkView() ?: return
    reloadJob?.cancel()
    reloadJob =
      CoroutineScope(Dispatchers.Main).launch {
        delay(100)
        // Re-read after delay: destroy / detach / clear may have raced (#906).
        if (destroyed || parent == null) {
          return@launch
        }
        val liveView = nativeAdView ?: return@launch
        val ad = nativeAd ?: return@launch
        // Assets register from JS after this delay; binding with no asset views makes mediation
        // adapters such as Meta Audience Network throw "Invalid set of clickable views". Each
        // registerAsset calls reloadAd again (#928).
        if (sdkOwnedAssetViews.isEmpty()) {
          return@launch
        }
        // Google validates against the SDK NativeAdView; bind only after it has a real size (#992).
        if (!ReactNativeGoogleMobileAdsNativeAdViewLayout.canBind(
            liveView.measuredWidth,
            liveView.measuredHeight,
          )
        ) {
          return@launch
        }
        val bound =
          ReactNativeGoogleMobileAdsNativeAdBind.runBindCatching {
            liveView.setNativeAd(ad)
          }
        if (!bound) {
          return@launch
        }
        // Keep the SDK overlay above React content after bind (#893).
        ReactNativeGoogleMobileAdsNativeAdClickOverlay.ensureSdkOverlayOnTop(liveView, viewGroup)
        // setNativeAd can land after the MediaView's first 0×0 layout; refresh so video paints (#775).
        (liveView.mediaView as? ReactNativeGoogleMobileAdsMediaView)?.refreshPresentation()
        liveView.rootView.requestLayout()
      }
  }

  /**
   * Builds GMA [NativeAdView] only with an [Activity] context (banner parity / mediation
   * guidance). A non-Activity [ReactContext] forces the SDK to start click destinations with
   * [android.content.Intent.FLAG_ACTIVITY_NEW_TASK], which can leave a blank app task in
   * Recents (#726).
   */
  private fun ensureSdkView(): NativeAdView? {
    if (destroyed) {
      return null
    }
    nativeAdView?.let {
      return it
    }
    val activity = sdkViewContext(context) ?: return null
    val sdkView = NativeAdView(activity)
    (viewGroup.parent as? ViewGroup)?.removeView(viewGroup)
    sdkView.addView(viewGroup)
    removeAllViews()
    addView(sdkView)
    nativeAdView = sdkView
    ReactNativeGoogleMobileAdsNativeAdClickOverlay.ensureSdkOverlayOnTop(sdkView, viewGroup)
    flushPendingAssets(sdkView)
    return sdkView
  }

  override fun requestLayout() {
    super.requestLayout()
    post(measureAndLayout)
  }

  override fun onLayout(
    changed: Boolean,
    left: Int,
    top: Int,
    right: Int,
    bottom: Int,
  ) {
    super.onLayout(changed, left, top, right, bottom)
    syncSdkViewToHostSize()
    ensureClickOverlayOnTop()
  }

  override fun onSizeChanged(
    w: Int,
    h: Int,
    oldw: Int,
    oldh: Int,
  ) {
    super.onSizeChanged(w, h, oldw, oldh)
    if (ReactNativeGoogleMobileAdsNativeAdViewLayout.shouldBindAfterSizeChange(oldw, oldh, w, h)) {
      reloadAd()
    }
  }

  /** Visible for tests / layout: keep GMA overlay above React content. */
  internal fun ensureClickOverlayOnTop() {
    nativeAdView?.let {
      ReactNativeGoogleMobileAdsNativeAdClickOverlay.ensureSdkOverlayOnTop(it, viewGroup)
    }
  }

  /** Visible for tests: size the SDK NativeAdView to the (ceiled) host box. */
  internal fun syncSdkViewToHostSize() {
    val sdkView = nativeAdView ?: return
    ReactNativeGoogleMobileAdsNativeAdViewLayout.syncSdkViewToHost(
      sdkView,
      width.toFloat(),
      height.toFloat(),
    )
  }

  override fun onHostResume() {
    // Activity may be unavailable at first mount; create the SDK view once it arrives and
    // flush any assets registered while construction was deferred (#726).
    if (nativeAdView == null) {
      ensureSdkView()
      if (nativeAd != null) {
        reloadAd()
      }
    }
  }

  override fun onHostPause() = Unit

  override fun onHostDestroy() = Unit

  fun destroy() {
    if (destroyed) {
      return
    }
    destroyed = true
    context.removeLifecycleEventListener(this)
    reloadJob?.cancel()
    reloadJob = null
    pendingAssets.clear()
    sdkOwnedAssetViews.clear()
    nativeAdView?.let {
      it.removeView(viewGroup)
      it.destroy()
    }
    nativeAdView = null
    removeAllViews()
  }

  private val measureAndLayout =
    Runnable {
      measure(
        MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY),
        MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY),
      )
      layout(left, top, right, bottom)
    }

  companion object {
    /**
     * Prefer the current Activity when constructing [NativeAdView] so click intents can start
     * without [android.content.Intent.FLAG_ACTIVITY_NEW_TASK] (same rationale as banner AdView).
     * Falls back to walking [ContextWrapper.getBaseContext] (ThemedReactContext often wraps
     * Activity even when [ReactContext.getCurrentActivity] is null). Returns null when neither
     * yields an Activity — callers must defer construction (#726).
     */
    internal fun sdkViewContext(reactContext: ReactContext): Activity? {
      reactContext.currentActivity?.let {
        return it
      }
      var current: Context? = reactContext
      while (current != null) {
        if (current is Activity) {
          return current
        }
        current = (current as? ContextWrapper)?.baseContext
      }
      return null
    }
  }
}
