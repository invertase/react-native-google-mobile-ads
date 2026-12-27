package io.invertase.googlemobileads

import android.os.Bundle
import android.util.Log
import com.facebook.react.bridge.ReadableMap
import com.google.android.gms.ads.mediation.MediationExtrasReceiver

internal class ResolvedMediationExtras(
  val receiverClass: Class<out MediationExtrasReceiver>,
  val bundle: Bundle,
)

internal object MediationExtrasResolver {
  private const val TAG = "RNGoogleMobileAds"

  @JvmStatic
  fun resolve(adRequestOptions: ReadableMap): List<ResolvedMediationExtras> {
    if (!adRequestOptions.hasKey("mediationExtras")) {
      return emptyList()
    }
    val entries = adRequestOptions.getArray("mediationExtras") ?: return emptyList()
    return (0 until entries.size()).mapNotNull { index -> entries.getMap(index)?.let(::resolveEntry) }
  }

  private fun resolveEntry(entry: ReadableMap): ResolvedMediationExtras? {
    if (!entry.hasKey("androidClassName")) {
      return null
    }
    val mediationExtras = entry.getString("androidClassName")?.let(::instantiate) ?: return null
    val values = if (entry.hasKey("extras")) entry.getMap("extras")?.toHashMap() else null
    val bundle = mediationExtras.toBundle(values.orEmpty()) ?: return null
    return ResolvedMediationExtras(mediationExtras.getReceiverClass(), bundle)
  }

  private fun instantiate(className: String): ReactNativeGoogleMobileAdsMediationExtras? =
    try {
      Class
        .forName(className)
        .asSubclass(ReactNativeGoogleMobileAdsMediationExtras::class.java)
        .getDeclaredConstructor()
        .newInstance()
    } catch (error: ReflectiveOperationException) {
      warnSkipped(className, error)
    } catch (error: ClassCastException) {
      warnSkipped(className, error)
    }

  private fun warnSkipped(
    className: String,
    error: Exception,
  ): ReactNativeGoogleMobileAdsMediationExtras? {
    Log.w(
      TAG,
      "Skipped mediationExtras for $className: it must exist, implement " +
        "ReactNativeGoogleMobileAdsMediationExtras and have a public no-argument constructor",
      error,
    )
    return null
  }
}
