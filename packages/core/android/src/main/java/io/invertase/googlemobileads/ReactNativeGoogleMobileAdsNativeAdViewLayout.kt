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

import android.view.View
import android.view.ViewGroup
import kotlin.math.ceil

/**
 * Host → SDK [com.google.android.gms.ads.nativead.NativeAdView] sizing for Android
 * ([#992](https://github.com/invertase/react-native-google-mobile-ads/issues/992)).
 *
 * Google validates asset containment against the SDK NativeAdView, not the React host
 * FrameLayout. Binding while that child is still 0×0 (or smaller than a fractional Yoga
 * host) makes every asset look "outside". Mirror iOS #700: ceil the host box onto the
 * SDK view, and defer [NativeAdView.setNativeAd] / registerNativeAd until measured size
 * is non-zero.
 */
object ReactNativeGoogleMobileAdsNativeAdViewLayout {
  data class Size(
    val width: Int,
    val height: Int,
  )

  /**
   * Ceil fractional host width/height to whole pixels (iOS
   * `RNGoogleMobileAdsCeilNativeAdViewFrame` parity / #700).
   */
  @JvmStatic
  fun ceilHostSize(
    width: Float,
    height: Float,
  ): Size =
    Size(
      ceil(width.toDouble()).toInt(),
      ceil(height.toDouble()).toInt(),
    )

  /** True when the SDK NativeAdView has a non-zero measured box safe for bind. */
  @JvmStatic
  fun canBind(
    measuredWidth: Int,
    measuredHeight: Int,
  ): Boolean = measuredWidth > 0 && measuredHeight > 0

  /**
   * True when layout grows from a zero axis to a positive box (first real Yoga/RN layout),
   * so a previously deferred bind should retry.
   */
  @JvmStatic
  fun shouldBindAfterSizeChange(
    oldWidth: Int,
    oldHeight: Int,
    width: Int,
    height: Int,
  ): Boolean = canBind(width, height) && (oldWidth == 0 || oldHeight == 0)

  /**
   * Assigns [sdkView] the ceiled host pixel size and lays it out at (0,0) inside the host.
   * Returns the applied size.
   */
  @JvmStatic
  fun syncSdkViewToHost(
    sdkView: View,
    hostWidth: Float,
    hostHeight: Float,
  ): Size {
    val size = ceilHostSize(hostWidth, hostHeight)
    val lp = sdkView.layoutParams
    if (lp == null) {
      sdkView.layoutParams = ViewGroup.LayoutParams(size.width, size.height)
    } else if (lp.width != size.width || lp.height != size.height) {
      lp.width = size.width
      lp.height = size.height
      sdkView.layoutParams = lp
    }
    if (
      sdkView.width == size.width &&
      sdkView.height == size.height &&
      sdkView.measuredWidth == size.width &&
      sdkView.measuredHeight == size.height &&
      !sdkView.isLayoutRequested
    ) {
      return size
    }
    sdkView.measure(
      View.MeasureSpec.makeMeasureSpec(size.width, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(size.height, View.MeasureSpec.EXACTLY),
    )
    sdkView.layout(0, 0, size.width, size.height)
    return size
  }
}
