package io.invertase.googlemobileads

/*
 * Copyright (c) 2016-present Invertase Limited & Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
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

import android.content.SharedPreferences
import android.preference.PreferenceManager
import com.facebook.react.bridge.BridgeReactContext
import com.facebook.react.bridge.Promise
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.lang.reflect.Proxy

/**
 * Neutral (classic+nextgen) coverage for the IAB preference reads on
 * [ReactNativeGoogleMobileAdsConsentModule]. Missing purpose bitfields resolve
 * to an empty string. A missing TC string resolves to null. Missing gdprApplies
 * resolves to false.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReactNativeGoogleMobileAdsConsentPreferencesTest {
  private lateinit var module: ReactNativeGoogleMobileAdsConsentModule
  private lateinit var defaultPreferences: SharedPreferences

  @Before
  fun setUp() {
    val application = RuntimeEnvironment.getApplication()
    module = ReactNativeGoogleMobileAdsConsentModule(BridgeReactContext(application))
    @Suppress("DEPRECATION") // The IAB in-app specs name PreferenceManager's default store.
    defaultPreferences = PreferenceManager.getDefaultSharedPreferences(application)
  }

  @After
  fun tearDown() {
    defaultPreferences.edit().clear().commit()
  }

  @Test
  fun getPurposeConsents_resolvesStoredValue() {
    defaultPreferences.edit().putString("IABTCF_PurposeConsents", "100").commit()

    assertEquals("100", resolvedValueOf { module.getPurposeConsents(it) })
  }

  @Test
  fun getPurposeConsents_resolvesEmptyStringWhenMissing() {
    assertEquals("", resolvedValueOf { module.getPurposeConsents(it) })
  }

  @Test
  fun getPurposeLegitimateInterests_resolvesStoredValue() {
    defaultPreferences.edit().putString("IABTCF_PurposeLegitimateInterests", "010").commit()

    assertEquals("010", resolvedValueOf { module.getPurposeLegitimateInterests(it) })
  }

  @Test
  fun getPurposeLegitimateInterests_resolvesEmptyStringWhenMissing() {
    assertEquals("", resolvedValueOf { module.getPurposeLegitimateInterests(it) })
  }

  @Test
  fun getTCString_resolvesStoredValue() {
    defaultPreferences.edit().putString("IABTCF_TCString", "CPxxxx").commit()

    assertEquals("CPxxxx", resolvedValueOf { module.getTCString(it) })
  }

  @Test
  fun getTCString_resolvesNullWhenMissing() {
    assertNull(resolvedValueOf { module.getTCString(it) })
  }

  @Test
  fun getGdprApplies_resolvesTrueWhenStoredAsOne() {
    defaultPreferences.edit().putInt("IABTCF_gdprApplies", 1).commit()

    assertEquals(true, resolvedValueOf { module.getGdprApplies(it) })
  }

  @Test
  fun getGdprApplies_resolvesFalseWhenStoredAsZero() {
    defaultPreferences.edit().putInt("IABTCF_gdprApplies", 0).commit()

    assertEquals(false, resolvedValueOf { module.getGdprApplies(it) })
  }

  @Test
  fun getGdprApplies_resolvesFalseWhenMissing() {
    assertFalse(resolvedValueOf { module.getGdprApplies(it) } as Boolean)
  }

  private fun resolvedValueOf(call: (Promise) -> Unit): Any? {
    var resolved: Any? = null
    var settled = false
    val promise =
      Proxy.newProxyInstance(
        Promise::class.java.classLoader,
        arrayOf(Promise::class.java),
      ) { _, method, args ->
        if (method.name == "resolve") {
          resolved = args?.firstOrNull()
          settled = true
        } else if (method.name.startsWith("reject")) {
          throw AssertionError("promise rejected: ${args?.joinToString()}")
        }
        null
      } as Promise
    call(promise)
    assertTrue("promise settled synchronously", settled)
    return resolved
  }
}
