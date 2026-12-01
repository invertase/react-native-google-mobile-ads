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
import android.widget.FrameLayout
import android.widget.ImageView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Neutral (classic+nextgen) coverage for [#992](https://github.com/invertase/react-native-google-mobile-ads/issues/992)
 * MediaView video containment helpers.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReactNativeGoogleMobileAdsMediaViewVideoLayoutTest {
  @Test
  fun targetChildFrame_contain_letterboxesReporterVideoBox() {
    // Reporter: 16:9 video in a 143×120 NativeMediaView with resizeMode contain.
    val frame =
      ReactNativeGoogleMobileAdsMediaViewVideoLayout.targetChildFrame(
        143,
        120,
        16f / 9f,
        "contain",
      )

    assertEquals(0, frame.left)
    assertEquals(143, frame.width)
    assertTrue(frame.top >= 0)
    assertTrue(frame.bottom <= 120)
    assertEquals(120, frame.top * 2 + frame.height)
    assertTrue(frame.height < 120)
  }

  @Test
  fun targetChildFrame_coverKeepsAspect_stretchFillsParent() {
    val cover =
      ReactNativeGoogleMobileAdsMediaViewVideoLayout.targetChildFrame(
        143,
        120,
        16f / 9f,
        "cover",
      )
    val stretch =
      ReactNativeGoogleMobileAdsMediaViewVideoLayout.targetChildFrame(
        143,
        120,
        16f / 9f,
        "stretch",
      )
    val defaultMode =
      ReactNativeGoogleMobileAdsMediaViewVideoLayout.targetChildFrame(
        143,
        120,
        16f / 9f,
        null,
      )
    val contain =
      ReactNativeGoogleMobileAdsMediaViewVideoLayout.targetChildFrame(
        143,
        120,
        16f / 9f,
        "contain",
      )

    assertEquals(ReactNativeGoogleMobileAdsMediaViewVideoLayout.Frame(0, 0, 143, 120), stretch)
    assertNotEquals(stretch, cover)
    assertEquals(contain, cover)
    assertEquals(cover, defaultMode)
    assertTrue(cover.height < 120)
    assertEquals(143, cover.width)
    assertEquals(
      120f / cover.height.toFloat(),
      ReactNativeGoogleMobileAdsMediaViewVideoLayout.coverScale(143, 120, cover, "cover"),
      0.001f,
    )
    assertEquals(
      1f,
      ReactNativeGoogleMobileAdsMediaViewVideoLayout.coverScale(143, 120, stretch, "stretch"),
      0.0f,
    )
  }

  @Test
  fun targetChildFrame_contain_tallContentFitsHeight() {
    val frame =
      ReactNativeGoogleMobileAdsMediaViewVideoLayout.targetChildFrame(
        200,
        100,
        0.5f,
        "contain",
      )

    assertEquals(0, frame.top)
    assertEquals(100, frame.height)
    assertEquals(50, frame.width)
    assertEquals(75, frame.left)
  }

  @Test
  fun ensureVideoChildrenInside_contain_movesOverflowingChildInside() {
    val context = RuntimeEnvironment.getApplication()
    val mediaView = FrameLayout(context)
    mediaView.layout(0, 0, 143, 120)
    val video =
      object : View(context) {
        var layoutRequests = 0

        override fun requestLayout() {
          layoutRequests++
          super.requestLayout()
        }
      }
    mediaView.addView(video)
    video.layout(-14, 0, 199, 120)

    ReactNativeGoogleMobileAdsMediaViewVideoLayout.ensureVideoChildrenInside(
      mediaView,
      "contain",
      16f / 9f,
    )

    assertTrue(video.left >= 0)
    assertTrue(video.top >= 0)
    assertTrue(video.right <= 143)
    assertTrue(video.bottom <= 120)
    assertEquals(143, video.width)
    assertEquals(1f, video.scaleX, 0.0f)
  }

  @Test
  fun ensureVideoChildrenInside_contain_letterboxesFullBleedChild_secondPassNoRequestLayout() {
    val context = RuntimeEnvironment.getApplication()
    val mediaView = FrameLayout(context)
    mediaView.layout(0, 0, 143, 120)
    var layoutRequests = 0
    val video =
      object : View(context) {
        override fun requestLayout() {
          layoutRequests++
          super.requestLayout()
        }
      }
    mediaView.addView(video)
    video.layout(0, 0, 143, 120)

    ReactNativeGoogleMobileAdsMediaViewVideoLayout.ensureVideoChildrenInside(
      mediaView,
      "contain",
      16f / 9f,
    )

    val expected =
      ReactNativeGoogleMobileAdsMediaViewVideoLayout.targetChildFrame(
        143,
        120,
        16f / 9f,
        "contain",
      )
    assertEquals(expected.left, video.left)
    assertEquals(expected.top, video.top)
    assertEquals(expected.width, video.width)
    assertEquals(expected.height, video.height)
    assertTrue(video.height < 120)

    layoutRequests = 0
    ReactNativeGoogleMobileAdsMediaViewVideoLayout.ensureVideoChildrenInside(
      mediaView,
      "contain",
      16f / 9f,
    )

    assertEquals(0, layoutRequests)
    assertEquals(expected.left, video.left)
    assertEquals(expected.top, video.top)
    assertEquals(expected.width, video.width)
    assertEquals(expected.height, video.height)
  }

  @Test
  fun ensureVideoChildrenInside_cover_scalesLetterboxToFillParent() {
    val context = RuntimeEnvironment.getApplication()
    val mediaView = FrameLayout(context)
    mediaView.layout(0, 0, 143, 120)
    val video = View(context)
    mediaView.addView(video)
    video.layout(0, 0, 143, 120)

    ReactNativeGoogleMobileAdsMediaViewVideoLayout.ensureVideoChildrenInside(
      mediaView,
      "cover",
      16f / 9f,
    )

    val expected =
      ReactNativeGoogleMobileAdsMediaViewVideoLayout.targetChildFrame(
        143,
        120,
        16f / 9f,
        "cover",
      )
    assertEquals(expected.width, video.width)
    assertEquals(expected.height, video.height)
    assertTrue(video.left >= 0)
    assertTrue(video.top >= 0)
    assertTrue(video.right <= 143)
    assertTrue(video.bottom <= 120)
    assertTrue(video.scaleX > 1f)
    assertEquals(video.scaleX, video.scaleY, 0.0f)
    assertEquals(
      ReactNativeGoogleMobileAdsMediaViewVideoLayout.coverScale(143, 120, expected, "cover"),
      video.scaleX,
      0.001f,
    )
    assertTrue(mediaView.clipChildren)
  }

  @Test
  fun ensureVideoChildrenInside_cover_sameAspectLargerParent_staysCenteredAndFills() {
    val context = RuntimeEnvironment.getApplication()
    val mediaView = FrameLayout(context)
    mediaView.layout(0, 0, 143, 120)
    val video = View(context)
    mediaView.addView(video)
    video.layout(0, 0, 143, 120)

    ReactNativeGoogleMobileAdsMediaViewVideoLayout.ensureVideoChildrenInside(
      mediaView,
      "cover",
      16f / 9f,
    )
    val firstScale = video.scaleX

    mediaView.layout(0, 0, 286, 240)
    ReactNativeGoogleMobileAdsMediaViewVideoLayout.ensureVideoChildrenInside(
      mediaView,
      "cover",
      16f / 9f,
    )

    assertEquals(firstScale, video.scaleX, 0.0f)
    assertTrue(video.scaleX > 1f)
    assertEquals(video.width / 2f, video.pivotX, 0.0f)
    assertEquals(video.height / 2f, video.pivotY, 0.0f)
    val scale = video.scaleX
    val drawnLeft = video.left + video.pivotX * (1f - scale)
    val drawnTop = video.top + video.pivotY * (1f - scale)
    val drawnRight = drawnLeft + video.width * scale
    val drawnBottom = drawnTop + video.height * scale
    assertTrue(drawnLeft <= 0f)
    assertTrue(drawnTop <= 0f)
    assertTrue(drawnRight >= 286f)
    assertTrue(drawnBottom >= 240f)
    assertEquals(286f, drawnLeft + drawnRight, 0.5f)
    assertEquals(240f, drawnTop + drawnBottom, 0.5f)
  }

  @Test
  fun ensureVideoChildrenInside_nullMode_behavesAsCover() {
    val context = RuntimeEnvironment.getApplication()
    val mediaView = FrameLayout(context)
    mediaView.layout(0, 0, 143, 120)
    val video = View(context)
    mediaView.addView(video)
    video.layout(0, 0, 143, 120)

    ReactNativeGoogleMobileAdsMediaViewVideoLayout.ensureVideoChildrenInside(
      mediaView,
      null,
      16f / 9f,
    )

    val cover =
      ReactNativeGoogleMobileAdsMediaViewVideoLayout.targetChildFrame(
        143,
        120,
        16f / 9f,
        "cover",
      )
    val coverScale =
      ReactNativeGoogleMobileAdsMediaViewVideoLayout.coverScale(143, 120, cover, "cover")
    assertEquals(
      coverScale,
      ReactNativeGoogleMobileAdsMediaViewVideoLayout.coverScale(143, 120, cover, null),
      0.0f,
    )
    assertTrue(coverScale > 1f)
    assertEquals(cover.top, video.top)
    assertEquals(cover.height, video.height)
    assertEquals(coverScale, video.scaleX, 0.0f)
    assertEquals(coverScale, video.scaleY, 0.0f)
  }

  @Test
  fun applyChildFrame_whenAlreadyInPlace_doesNotRequestLayout() {
    val context = RuntimeEnvironment.getApplication()
    var layoutRequests = 0
    val child =
      object : View(context) {
        override fun requestLayout() {
          layoutRequests++
          super.requestLayout()
        }
      }
    child.layout(0, 20, 143, 100)
    layoutRequests = 0

    val changed =
      ReactNativeGoogleMobileAdsMediaViewVideoLayout.applyChildFrame(
        child,
        ReactNativeGoogleMobileAdsMediaViewVideoLayout.Frame(0, 20, 143, 80),
      )

    assertFalse(changed)
    assertEquals(0, layoutRequests)
  }

  @Test
  fun ensureVideoChildrenInside_skipsImageViewChildren() {
    val context = RuntimeEnvironment.getApplication()
    val mediaView = FrameLayout(context)
    mediaView.layout(0, 0, 143, 120)
    val image = ImageView(context)
    mediaView.addView(image)
    image.layout(-14, 0, 199, 120)

    ReactNativeGoogleMobileAdsMediaViewVideoLayout.ensureVideoChildrenInside(
      mediaView,
      "contain",
      16f / 9f,
    )

    assertEquals(-14, image.left)
    assertEquals(213, image.width)
  }
}
