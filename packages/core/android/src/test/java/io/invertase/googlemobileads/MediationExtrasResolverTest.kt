package io.invertase.googlemobileads

import android.os.Bundle
import com.facebook.react.bridge.JavaOnlyArray
import com.facebook.react.bridge.JavaOnlyMap
import com.google.android.gms.ads.mediation.MediationExtrasReceiver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

class TestExtrasReceiver : MediationExtrasReceiver

class TestMediationExtras : ReactNativeGoogleMobileAdsMediationExtras {
  override fun getReceiverClass() = TestExtrasReceiver::class.java

  override fun toBundle(extras: Map<String, Any?>) =
    Bundle().apply {
      putInt("count", extras.size)
      putString("category", extras["category"] as String?)
    }
}

class EmptyMediationExtras : ReactNativeGoogleMobileAdsMediationExtras {
  override fun getReceiverClass() = TestExtrasReceiver::class.java

  override fun toBundle(extras: Map<String, Any?>): Bundle? = null
}

class ArgumentMediationExtras(
  private val bundle: Bundle,
) : ReactNativeGoogleMobileAdsMediationExtras {
  override fun getReceiverClass() = TestExtrasReceiver::class.java

  override fun toBundle(extras: Map<String, Any?>) = bundle
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MediationExtrasResolverTest {
  @Test
  fun resolve_returnsNothingWithoutMediationExtras() {
    assertTrue(MediationExtrasResolver.resolve(JavaOnlyMap()).isEmpty())
  }

  @Test
  fun resolve_passesValuesToTheNamedClass() {
    val resolved =
      resolve(entry(TestMediationExtras::class.java.name, JavaOnlyMap.of("category", "news")))

    assertEquals(TestExtrasReceiver::class.java, resolved.single().receiverClass)
    assertEquals("news", resolved.single().bundle.getString("category"))
  }

  @Test
  fun resolve_passesAnEmptyMapWithoutExtras() {
    val resolved =
      resolve(JavaOnlyMap.of("androidClassName", TestMediationExtras::class.java.name))

    assertEquals(0, resolved.single().bundle.getInt("count"))
  }

  @Test
  fun resolve_skipsUnusableClassesWithAWarningAndKeepsTheRest() {
    val unusable =
      listOf(
        "com.example.Missing",
        TestExtrasReceiver::class.java.name,
        ArgumentMediationExtras::class.java.name,
      )
    val entries = (unusable + TestMediationExtras::class.java.name).map { entry(it) }

    val resolved = resolve(*entries.toTypedArray())

    assertEquals(1, resolved.size)
    val warnings = ShadowLog.getLogsForTag("RNGoogleMobileAds").map { it.msg }
    assertEquals(unusable.size, warnings.size)
    unusable.forEachIndexed { index, name -> assertTrue(warnings[index].contains(name)) }
  }

  @Test
  fun resolve_skipsIosOnlyEntriesAndNullBundlesSilently() {
    val resolved =
      resolve(
        JavaOnlyMap.of("iosClassName", "OnlyOnIos", "extras", JavaOnlyMap()),
        entry(EmptyMediationExtras::class.java.name),
      )

    assertTrue(resolved.isEmpty())
    assertTrue(ShadowLog.getLogsForTag("RNGoogleMobileAds").isEmpty())
  }

  private fun entry(
    className: String,
    extras: JavaOnlyMap = JavaOnlyMap(),
  ) = JavaOnlyMap.of("androidClassName", className, "extras", extras)

  private fun resolve(vararg entries: JavaOnlyMap) =
    MediationExtrasResolver.resolve(
      JavaOnlyMap.of("mediationExtras", JavaOnlyArray.of(*entries)),
    )
}
