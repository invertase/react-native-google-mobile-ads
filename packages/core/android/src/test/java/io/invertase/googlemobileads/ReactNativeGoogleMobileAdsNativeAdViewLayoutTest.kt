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

import android.widget.FrameLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Neutral (classic+nextgen) coverage for [#992](https://github.com/invertase/react-native-google-mobile-ads/issues/992)
 * host → SDK NativeAdView sizing / bind gates (Android parity with iOS #700 ceil).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReactNativeGoogleMobileAdsNativeAdViewLayoutTest {
  @Test
  fun ceilHostSize_ceilsFractionalHeightFromIssue700() {
    val size =
      ReactNativeGoogleMobileAdsNativeAdViewLayout.ceilHostSize(
        390f,
        637.3333129882812f,
      )

    assertEquals(390, size.width)
    assertEquals(638, size.height)
  }

  @Test
  fun ceilHostSize_ceilsFractionalWidthLeavesIntegralUnchanged() {
    val size =
      ReactNativeGoogleMobileAdsNativeAdViewLayout.ceilHostSize(
        100.25f,
        200f,
      )

    assertEquals(101, size.width)
    assertEquals(200, size.height)
  }

  @Test
  fun ceilHostSize_integralUnchanged() {
    val size =
      ReactNativeGoogleMobileAdsNativeAdViewLayout.ceilHostSize(
        320f,
        480f,
      )

    assertEquals(320, size.width)
    assertEquals(480, size.height)
  }

  @Test
  fun canBind_requiresPositiveMeasuredSize() {
    assertFalse(ReactNativeGoogleMobileAdsNativeAdViewLayout.canBind(0, 300))
    assertFalse(ReactNativeGoogleMobileAdsNativeAdViewLayout.canBind(400, 0))
    assertFalse(ReactNativeGoogleMobileAdsNativeAdViewLayout.canBind(0, 0))
    assertTrue(ReactNativeGoogleMobileAdsNativeAdViewLayout.canBind(400, 300))
  }

  @Test
  fun shouldBindAfterSizeChange_onlyWhenGrowingFromZeroAxis() {
    assertTrue(
      ReactNativeGoogleMobileAdsNativeAdViewLayout.shouldBindAfterSizeChange(0, 0, 400, 300),
    )
    assertTrue(
      ReactNativeGoogleMobileAdsNativeAdViewLayout.shouldBindAfterSizeChange(0, 300, 400, 300),
    )
    assertTrue(
      ReactNativeGoogleMobileAdsNativeAdViewLayout.shouldBindAfterSizeChange(400, 0, 400, 300),
    )
    assertFalse(
      ReactNativeGoogleMobileAdsNativeAdViewLayout.shouldBindAfterSizeChange(400, 300, 420, 320),
    )
    assertFalse(
      ReactNativeGoogleMobileAdsNativeAdViewLayout.shouldBindAfterSizeChange(0, 0, 0, 300),
    )
  }

  @Test
  fun syncSdkViewToHost_appliesCeiledSize_zeroLeavesNotBindable() {
    val context = RuntimeEnvironment.getApplication()
    val host = FrameLayout(context)
    val sdkView = FrameLayout(context)
    host.addView(sdkView)

    val zero =
      ReactNativeGoogleMobileAdsNativeAdViewLayout.syncSdkViewToHost(
        sdkView,
        0f,
        0f,
      )
    assertEquals(0, zero.width)
    assertEquals(0, zero.height)
    assertEquals(0, sdkView.width)
    assertEquals(0, sdkView.height)
    assertFalse(
      "0×0 SDK view must defer bind (#992)",
      ReactNativeGoogleMobileAdsNativeAdViewLayout.canBind(
        sdkView.measuredWidth,
        sdkView.measuredHeight,
      ),
    )

    val applied =
      ReactNativeGoogleMobileAdsNativeAdViewLayout.syncSdkViewToHost(
        sdkView,
        100.25f,
        200.1f,
      )
    assertEquals(101, applied.width)
    assertEquals(201, applied.height)
    assertEquals(101, sdkView.width)
    assertEquals(201, sdkView.height)
    assertTrue(
      ReactNativeGoogleMobileAdsNativeAdViewLayout.canBind(
        sdkView.measuredWidth,
        sdkView.measuredHeight,
      ),
    )
  }

  @Test
  fun syncSdkViewToHost_nullLayoutParams_assignsAndMeasures() {
    val context = RuntimeEnvironment.getApplication()
    val sdkView = FrameLayout(context)
    assertEquals(null, sdkView.layoutParams)

    val applied =
      ReactNativeGoogleMobileAdsNativeAdViewLayout.syncSdkViewToHost(
        sdkView,
        120.4f,
        80.1f,
      )

    assertEquals(121, applied.width)
    assertEquals(81, applied.height)
    assertNotNull(sdkView.layoutParams)
    assertEquals(121, sdkView.layoutParams.width)
    assertEquals(81, sdkView.layoutParams.height)
    assertEquals(121, sdkView.width)
    assertEquals(81, sdkView.height)
    assertEquals(121, sdkView.measuredWidth)
    assertEquals(81, sdkView.measuredHeight)
  }

  @Test
  fun syncSdkViewToHost_skipsRedundantMeasureWhenUnchanged() {
    val context = RuntimeEnvironment.getApplication()
    val host = FrameLayout(context)
    val sdkView = CountingLayoutFrameLayout(context)
    host.addView(sdkView)

    ReactNativeGoogleMobileAdsNativeAdViewLayout.syncSdkViewToHost(sdkView, 200f, 100f)
    val afterFirst = sdkView.layoutCount
    assertTrue("first sync must lay out the child", afterFirst >= 1)

    ReactNativeGoogleMobileAdsNativeAdViewLayout.syncSdkViewToHost(sdkView, 200f, 100f)
    assertEquals(
      "unchanged size with no pending layout request must not re-layout",
      afterFirst,
      sdkView.layoutCount,
    )

    sdkView.requestLayout()
    ReactNativeGoogleMobileAdsNativeAdViewLayout.syncSdkViewToHost(sdkView, 200f, 100f)
    assertTrue(
      "isLayoutRequested must force another measure/layout",
      sdkView.layoutCount > afterFirst,
    )
  }

  private class CountingLayoutFrameLayout(
    context: android.content.Context,
  ) : FrameLayout(context) {
    var layoutCount = 0
      private set

    override fun onLayout(
      changed: Boolean,
      left: Int,
      top: Int,
      right: Int,
      bottom: Int,
    ) {
      layoutCount++
      super.onLayout(changed, left, top, right, bottom)
    }
  }
}
