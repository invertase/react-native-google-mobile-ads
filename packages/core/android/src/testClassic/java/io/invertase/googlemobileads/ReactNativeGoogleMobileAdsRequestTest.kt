package io.invertase.googlemobileads

import android.os.Bundle
import com.facebook.react.bridge.JavaOnlyArray
import com.facebook.react.bridge.JavaOnlyMap
import com.google.ads.mediation.admob.AdMobAdapter
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class GoogleMediationExtras : ReactNativeGoogleMobileAdsMediationExtras {
  override fun getReceiverClass() = AdMobAdapter::class.java

  override fun toBundle(extras: Map<String, Any?>) = Bundle()
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReactNativeGoogleMobileAdsRequestTest {
  @Test
  fun buildAdRequest_addsMediationExtrasNextToGoogleExtras() {
    val request =
      ReactNativeGoogleMobileAdsCommon.buildAdRequest(
        JavaOnlyMap.of(
          "networkExtras",
          JavaOnlyMap.of("campaign", "launch"),
          "mediationExtras",
          JavaOnlyArray.of(
            JavaOnlyMap.of(
              "androidClassName",
              TestMediationExtras::class.java.name,
              "extras",
              JavaOnlyMap.of("category", "news"),
            ),
          ),
        ),
      )

    assertEquals("news", request.getNetworkExtrasBundle(TestExtrasReceiver::class.java)?.getString("category"))
    assertEquals("launch", request.getNetworkExtrasBundle(AdMobAdapter::class.java)?.getString("campaign"))
  }

  @Test
  fun buildAdRequest_keepsGoogleExtrasWhenMediationExtrasTargetGoogle() {
    val request =
      ReactNativeGoogleMobileAdsCommon.buildAdRequest(
        JavaOnlyMap.of(
          "requestNonPersonalizedAdsOnly",
          true,
          "mediationExtras",
          JavaOnlyArray.of(
            JavaOnlyMap.of("androidClassName", GoogleMediationExtras::class.java.name),
          ),
        ),
      )

    assertEquals("1", request.getNetworkExtrasBundle(AdMobAdapter::class.java)?.getString("npa"))
  }
}
