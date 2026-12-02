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

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import com.facebook.react.bridge.BridgeReactContext
import com.google.android.gms.ads.MediaContent
import com.google.android.gms.ads.MuteThisAdListener
import com.google.android.gms.ads.MuteThisAdReason
import com.google.android.gms.ads.OnPaidEventListener
import com.google.android.gms.ads.ResponseInfo
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowViewGroup
import java.util.concurrent.TimeUnit

/**
 * Classic host → SDK NativeAdView size wiring and bind deferral for
 * [#992](https://github.com/invertase/react-native-google-mobile-ads/issues/992).
 *
 * Neutral ceil / canBind locks live in [ReactNativeGoogleMobileAdsNativeAdViewLayoutTest].
 *
 * known_debt: Next-Gen host mirrors the same onLayout sync + canBind / shouldBindAfterSizeChange
 * gates, but JVM tests must not construct a Next-Gen SDK NativeAdView (poisons MobileAds init).
 * Shared [ReactNativeGoogleMobileAdsNativeAdViewLayout] + this classic host suite lock the
 * behavior both backends call.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], shadows = [ShadowRecordingNativeAdView::class])
class ReactNativeGoogleMobileAdsNativeAdViewHostSizeTest {
  @Before
  fun resetShadow() {
    ShadowRecordingNativeAdView.reset()
  }

  @Test
  fun onLayout_sizesSdkChildToHost_withoutManualSync() {
    val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    val context = BridgeReactContext(activity)
    context.onHostResume(activity)
    val host = ReactNativeGoogleMobileAdsNativeAdView(context)
    val sdkView = findNativeAdView(host)
    assertNotNull(sdkView)

    host.measure(
      View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(300, View.MeasureSpec.EXACTLY),
    )
    host.layout(0, 0, 400, 300)

    assertEquals(400, sdkView!!.width)
    assertEquals(300, sdkView.height)
    assertTrue(
      ReactNativeGoogleMobileAdsNativeAdViewLayout.canBind(
        sdkView.measuredWidth,
        sdkView.measuredHeight,
      ),
    )
  }

  @Test
  fun onLayout_zeroHost_defersBindGate() {
    val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    val context = BridgeReactContext(activity)
    context.onHostResume(activity)
    val host = ReactNativeGoogleMobileAdsNativeAdView(context)
    val sdkView = findNativeAdView(host)
    assertNotNull(sdkView)

    host.measure(
      View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.EXACTLY),
    )
    host.layout(0, 0, 0, 0)

    assertEquals(0, sdkView!!.width)
    assertEquals(0, sdkView.height)
    assertFalse(
      "0×0 SDK NativeAdView must not be bind-ready (#992)",
      ReactNativeGoogleMobileAdsNativeAdViewLayout.canBind(
        sdkView.measuredWidth,
        sdkView.measuredHeight,
      ),
    )
  }

  @Test
  fun reloadAd_defersSetNativeAd_untilHostHasPositiveSize() {
    val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    val context = BridgeReactContext(activity)
    context.onHostResume(activity)
    val root = FrameLayout(activity)
    val host = ReactNativeGoogleMobileAdsNativeAdView(context)
    root.addView(host)
    val sdkView = findNativeAdView(host)
    assertNotNull(sdkView)

    val ad = StubNativeAd()
    host.attachNativeAdForTest(ad)
    val headline =
      TextView(context).also {
        it.text = "headline"
        it.isClickable = true
      }
    host.viewGroup.addView(headline)

    host.measure(
      View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.EXACTLY),
    )
    host.layout(0, 0, 0, 0)
    host.registerResolvedAsset("headline", headline)

    ShadowLooper.idleMainLooper(150, TimeUnit.MILLISECONDS)

    assertEquals(
      "setNativeAd must not run while the SDK NativeAdView is still 0×0 (#992)",
      0,
      ShadowRecordingNativeAdView.setNativeAdCount,
    )
    assertFalse(
      ReactNativeGoogleMobileAdsNativeAdViewLayout.canBind(
        sdkView!!.measuredWidth,
        sdkView.measuredHeight,
      ),
    )

    host.measure(
      View.MeasureSpec.makeMeasureSpec(400, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(300, View.MeasureSpec.EXACTLY),
    )
    host.layout(0, 0, 400, 300)

    assertEquals(400, sdkView.width)
    assertEquals(300, sdkView.height)
    assertTrue(
      ReactNativeGoogleMobileAdsNativeAdViewLayout.canBind(
        sdkView.measuredWidth,
        sdkView.measuredHeight,
      ),
    )

    ShadowLooper.idleMainLooper(150, TimeUnit.MILLISECONDS)

    assertEquals(
      "growing 0×0 → positive via host.layout() must retry bind (#992)",
      1,
      ShadowRecordingNativeAdView.setNativeAdCount,
    )
    assertSame(ad, ShadowRecordingNativeAdView.lastNativeAd)
  }

  private fun findNativeAdView(host: ViewGroup): NativeAdView? {
    for (i in 0 until host.childCount) {
      val child = host.getChildAt(i)
      if (child is NativeAdView) {
        return child
      }
    }
    return null
  }

  /** Minimal [NativeAd] stub so Robolectric can exercise bind deferral without GMA fill. */
  private class StubNativeAd : NativeAd() {
    override fun getHeadline(): String = "headline"

    override fun getImages(): List<Image> = emptyList()

    override fun getBody(): String? = null

    override fun getIcon(): Image? = null

    override fun getCallToAction(): String? = null

    override fun getAdvertiser(): String? = null

    override fun getStarRating(): Double? = null

    override fun getStore(): String? = null

    override fun getPrice(): String? = null

    override fun getAdChoicesInfo(): AdChoicesInfo? = null

    override fun isCustomMuteThisAdEnabled(): Boolean = false

    override fun getMuteThisAdReasons(): List<MuteThisAdReason> = emptyList()

    override fun muteThisAd(reason: MuteThisAdReason) = Unit

    override fun setMuteThisAdListener(listener: MuteThisAdListener) = Unit

    override fun getExtras(): Bundle = Bundle()

    override fun destroy() = Unit

    override fun setUnconfirmedClickListener(listener: UnconfirmedClickListener) = Unit

    override fun cancelUnconfirmedClick() = Unit

    override fun enableCustomClickGesture() = Unit

    override fun isCustomClickGestureEnabled(): Boolean = false

    override fun recordCustomClickGesture() = Unit

    override fun performClick(clickData: Bundle) = Unit

    override fun recordImpression(impressionData: Bundle): Boolean = false

    override fun reportTouchEvent(touchEventData: Bundle) = Unit

    override fun getMediaContent(): MediaContent? = null

    override fun getResponseInfo(): ResponseInfo? = null

    override fun setOnPaidEventListener(listener: OnPaidEventListener?) = Unit

    override fun getPlacementId(): Long = 0L

    override fun setPlacementId(placementId: Long) = Unit

    override fun recordEvent(eventData: Bundle) = Unit

    override fun zza(): Any? = null
  }
}

/** Records [NativeAdView.setNativeAd] without invoking GMA internals under Robolectric. */
@Implements(NativeAdView::class)
class ShadowRecordingNativeAdView : ShadowViewGroup() {
  @Implementation
  fun setNativeAd(ad: NativeAd?) {
    setNativeAdCount++
    lastNativeAd = ad
  }

  companion object {
    var setNativeAdCount: Int = 0
    var lastNativeAd: NativeAd? = null

    fun reset() {
      setNativeAdCount = 0
      lastNativeAd = null
    }
  }
}
