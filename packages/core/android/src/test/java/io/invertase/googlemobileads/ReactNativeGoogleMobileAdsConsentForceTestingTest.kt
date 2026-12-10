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

import com.facebook.react.bridge.BridgeReactContext
import com.facebook.react.bridge.JavaOnlyMap
import com.google.android.ump.ConsentDebugSettings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * `forceTesting` is Android-only. Google UMP 4.0.0 stores it on the debug-settings builder field
 * `zzd` (`setForceTesting` writes that field). `isTestDevice()` is not a reliable probe here:
 * the SDK treats emulators as test devices before it consults the flag.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReactNativeGoogleMobileAdsConsentForceTestingTest {
  private lateinit var module: ReactNativeGoogleMobileAdsConsentModule

  @Before
  fun setUp() {
    module =
      ReactNativeGoogleMobileAdsConsentModule(
        BridgeReactContext(RuntimeEnvironment.getApplication()),
      )
  }

  @Test
  fun forceTesting_setsTheUmpFlagWhenTrue() {
    val builder = module.createDebugSettingsBuilder(JavaOnlyMap.of("forceTesting", true))

    assertTrue(forceTestingFlag(builder))
  }

  @Test
  fun forceTesting_clearsTheUmpFlagWhenFalse() {
    val builder = module.createDebugSettingsBuilder(JavaOnlyMap.of("forceTesting", false))

    assertFalse(forceTestingFlag(builder))
  }

  @Test
  fun forceTesting_leavesTheUmpFlagUnsetWhenOmitted() {
    val builder = module.createDebugSettingsBuilder(JavaOnlyMap())

    assertFalse(forceTestingFlag(builder))
  }

  private fun forceTestingFlag(builder: ConsentDebugSettings.Builder): Boolean {
    val field = ConsentDebugSettings.Builder::class.java.getDeclaredField("zzd")
    field.isAccessible = true
    return field.getBoolean(builder)
  }
}
