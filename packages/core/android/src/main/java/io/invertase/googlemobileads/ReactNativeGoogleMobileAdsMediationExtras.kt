package io.invertase.googlemobileads

import android.os.Bundle
import com.google.android.gms.ads.mediation.MediationExtrasReceiver

/** Implemented by an app class, with a public no-argument constructor, named in `mediationExtras`. */
interface ReactNativeGoogleMobileAdsMediationExtras {
  /** The mediation adapter that receives the bundle. */
  fun getReceiverClass(): Class<out MediationExtrasReceiver>

  /** Converts the JavaScript `extras` to the bundle the adapter expects, or null to send nothing. */
  fun toBundle(extras: Map<String, Any?>): Bundle?
}
