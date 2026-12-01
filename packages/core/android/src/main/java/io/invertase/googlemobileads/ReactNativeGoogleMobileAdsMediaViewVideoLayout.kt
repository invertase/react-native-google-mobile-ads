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
import android.widget.ImageView
import kotlin.math.max

/**
 * Keeps GMA MediaView video children inside the MediaView bounds per `resizeMode`
 * ([#992](https://github.com/invertase/react-native-google-mobile-ads/issues/992)).
 *
 * [com.google.android.gms.ads.nativead.MediaView.setImageScaleType] only affects images; the
 * video surface can lay out larger than the MediaView (e.g. 213×120 in a 143×120 box) and fail
 * AdMob's "asset views lie inside the native ad view" check. Clipping alone is not enough —
 * the checker uses layout rectangles.
 *
 * Cover keeps aspect by laying out an aspect-correct (letterboxed) child inside the parent,
 * then scaling it up from the center so the media covers the view while [ViewGroup.clipChildren]
 * crops the overflow. The layout rect itself never exceeds the parent.
 */
object ReactNativeGoogleMobileAdsMediaViewVideoLayout {
  data class Frame(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int,
  ) {
    val right: Int
      get() = left + width

    val bottom: Int
      get() = top + height
  }

  /**
   * Target child layout rectangle inside a parent of [parentWidth]×[parentHeight] for the given
   * content aspect ratio (`width / height`) and resize mode. Defaults to `cover` when mode is
   * null/unknown. Cover and contain share an aspect-correct letterbox rect (always inside the
   * parent); cover then zooms via [coverScale]. Stretch fills the parent without preserving
   * aspect.
   */
  @JvmStatic
  fun targetChildFrame(
    parentWidth: Int,
    parentHeight: Int,
    contentAspectRatio: Float,
    resizeMode: String?,
  ): Frame {
    if (parentWidth <= 0 || parentHeight <= 0) {
      return Frame(0, 0, 0, 0)
    }
    return when (resizeMode) {
      "stretch" -> Frame(0, 0, parentWidth, parentHeight)
      else -> letterboxFrame(parentWidth, parentHeight, contentAspectRatio)
    }
  }

  /**
   * Uniform scale applied on top of [targetChildFrame] for cover (and default/unknown). Contain
   * and stretch leave scale at 1 so the layout rect is the painted size.
   */
  @JvmStatic
  fun coverScale(
    parentWidth: Int,
    parentHeight: Int,
    layoutFrame: Frame,
    resizeMode: String?,
  ): Float {
    if (resizeMode == "contain" || resizeMode == "stretch") {
      return 1f
    }
    if (parentWidth <= 0 || parentHeight <= 0 || layoutFrame.width <= 0 || layoutFrame.height <= 0) {
      return 1f
    }
    return max(
      parentWidth.toFloat() / layoutFrame.width.toFloat(),
      parentHeight.toFloat() / layoutFrame.height.toFloat(),
    )
  }

  /**
   * Measures and lays out [child] into [frame]. Returns false (and does not request layout)
   * when the child is already in that rectangle.
   */
  @JvmStatic
  fun applyChildFrame(
    child: View,
    frame: Frame,
  ): Boolean {
    if (frame.width <= 0 || frame.height <= 0) {
      return false
    }
    if (
      child.left == frame.left &&
      child.top == frame.top &&
      child.width == frame.width &&
      child.height == frame.height
    ) {
      return false
    }
    child.measure(
      View.MeasureSpec.makeMeasureSpec(frame.width, View.MeasureSpec.EXACTLY),
      View.MeasureSpec.makeMeasureSpec(frame.height, View.MeasureSpec.EXACTLY),
    )
    child.layout(frame.left, frame.top, frame.right, frame.bottom)
    return true
  }

  /**
   * Re-lays out non-[ImageView] children of [mediaView] into the [resizeMode] frame (and cover
   * scale). Image children already honor ScaleType from `setResizeMode`. Applies whenever the
   * target differs from the current child frame/scale so mode changes take effect even when the
   * child already lies inside the parent.
   */
  @JvmStatic
  fun ensureVideoChildrenInside(
    mediaView: ViewGroup,
    resizeMode: String?,
    contentAspectRatio: Float,
  ) {
    val parentWidth = mediaView.width
    val parentHeight = mediaView.height
    if (parentWidth <= 0 || parentHeight <= 0) {
      return
    }
    mediaView.clipChildren = true
    for (i in 0 until mediaView.childCount) {
      val child = mediaView.getChildAt(i)
      if (child is ImageView) {
        continue
      }
      val aspect =
        when {
          contentAspectRatio > 0f -> contentAspectRatio
          child.height > 0 -> child.width.toFloat() / child.height.toFloat()
          else -> continue
        }
      val frame = targetChildFrame(parentWidth, parentHeight, aspect, resizeMode)
      applyChildFrame(child, frame)
      applyCoverScale(child, coverScale(parentWidth, parentHeight, frame, resizeMode))
    }
  }

  private fun letterboxFrame(
    parentWidth: Int,
    parentHeight: Int,
    contentAspectRatio: Float,
  ): Frame {
    if (contentAspectRatio <= 0f) {
      return Frame(0, 0, parentWidth, parentHeight)
    }
    val parentAspect = parentWidth.toFloat() / parentHeight.toFloat()
    return if (contentAspectRatio > parentAspect) {
      val height = (parentWidth / contentAspectRatio).toInt().coerceAtLeast(1)
      Frame(0, (parentHeight - height) / 2, parentWidth, height)
    } else {
      val width = (parentHeight * contentAspectRatio).toInt().coerceAtLeast(1)
      Frame((parentWidth - width) / 2, 0, width, parentHeight)
    }
  }

  private fun applyCoverScale(
    child: View,
    scale: Float,
  ) {
    child.pivotX = child.width / 2f
    child.pivotY = child.height / 2f
    child.scaleX = scale
    child.scaleY = scale
  }
}
