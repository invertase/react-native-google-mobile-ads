package io.invertase.googlemobileads;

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
import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import com.facebook.fbreact.specs.NativeConsentModuleSpec;
import com.facebook.react.bridge.Arguments;
import com.facebook.react.bridge.Promise;
import com.facebook.react.bridge.ReactApplicationContext;
import com.facebook.react.bridge.ReactMethod;
import com.facebook.react.bridge.ReadableArray;
import com.facebook.react.bridge.ReadableMap;
import com.facebook.react.bridge.WritableMap;
import com.facebook.react.module.annotations.ReactModule;
import com.google.android.ump.ConsentDebugSettings;
import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.UserMessagingPlatform;
import io.invertase.googlemobileads.common.ReactNativeModule;
import javax.annotation.Nullable;

@ReactModule(name = ReactNativeGoogleMobileAdsConsentModule.NAME)
public class ReactNativeGoogleMobileAdsConsentModule extends NativeConsentModuleSpec {

  public static final String NAME = NativeConsentModuleSpec.NAME;
  private ConsentInformation consentInformation;

  public ReactNativeGoogleMobileAdsConsentModule(ReactApplicationContext reactContext) {
    super(reactContext);
    consentInformation = UserMessagingPlatform.getConsentInformation(reactContext);
  }

  private String getConsentStatusString(int consentStatus) {
    switch (consentStatus) {
      case ConsentInformation.ConsentStatus.REQUIRED:
        return "REQUIRED";
      case ConsentInformation.ConsentStatus.NOT_REQUIRED:
        return "NOT_REQUIRED";
      case ConsentInformation.ConsentStatus.OBTAINED:
        return "OBTAINED";
      case ConsentInformation.ConsentStatus.UNKNOWN:
      default:
        return "UNKNOWN";
    }
  }

  private String getPrivacyOptionsRequirementStatusString(
      ConsentInformation.PrivacyOptionsRequirementStatus privacyOptionsRequirementStatus) {
    switch (privacyOptionsRequirementStatus) {
      case REQUIRED:
        return "REQUIRED";
      case NOT_REQUIRED:
        return "NOT_REQUIRED";
      case UNKNOWN:
      default:
        return "UNKNOWN";
    }
  }

  private WritableMap getConsentInformation() {
    WritableMap consentStatusMap = Arguments.createMap();
    consentStatusMap.putString(
        "status", getConsentStatusString(consentInformation.getConsentStatus()));
    consentStatusMap.putBoolean("canRequestAds", consentInformation.canRequestAds());
    consentStatusMap.putString(
        "privacyOptionsRequirementStatus",
        getPrivacyOptionsRequirementStatusString(
            consentInformation.getPrivacyOptionsRequirementStatus()));
    consentStatusMap.putBoolean(
        "isConsentFormAvailable", consentInformation.isConsentFormAvailable());
    return consentStatusMap;
  }

  /**
   * Builds the UMP debug settings for {@code requestInfoUpdate}. Package-visible so unit tests can
   * observe {@code forceTesting} without requesting a consent-info update.
   *
   * <p>{@code forceTesting} maps to {@code ConsentDebugSettings.Builder.setForceTesting}. iOS has
   * no equivalent and ignores the flag.
   */
  ConsentDebugSettings.Builder createDebugSettingsBuilder(@Nullable ReadableMap options) {
    ConsentDebugSettings.Builder debugSettingsBuilder =
        new ConsentDebugSettings.Builder(getReactApplicationContext().getApplicationContext());
    ReadableMap safeOptions = options != null ? options : Arguments.createMap();

    if (safeOptions.hasKey("testDeviceIdentifiers")) {
      ReadableArray devices = safeOptions.getArray("testDeviceIdentifiers");

      if (devices != null) {
        for (int i = 0; i < devices.size(); i++) {
          debugSettingsBuilder.addTestDeviceHashedId(devices.getString(i));
        }
      }
    }

    if (safeOptions.hasKey("debugGeography")) {
      debugSettingsBuilder.setDebugGeography(safeOptions.getInt("debugGeography"));
    }

    if (safeOptions.hasKey("forceTesting") && !safeOptions.isNull("forceTesting")) {
      debugSettingsBuilder.setForceTesting(safeOptions.getBoolean("forceTesting"));
    }

    return debugSettingsBuilder;
  }

  @Override
  @ReactMethod
  public void requestInfoUpdate(@Nullable final ReadableMap options, final Promise promise) {
    try {
      ConsentRequestParameters.Builder paramsBuilder = new ConsentRequestParameters.Builder();
      ReadableMap safeOptions = options != null ? options : Arguments.createMap();

      paramsBuilder.setConsentDebugSettings(createDebugSettingsBuilder(safeOptions).build());

      if (safeOptions.hasKey("tagForUnderAgeOfConsent")) {
        paramsBuilder.setTagForUnderAgeOfConsent(safeOptions.getBoolean("tagForUnderAgeOfConsent"));
      }

      if (safeOptions.hasKey("consentSyncId")) {
        String consentSyncId = safeOptions.getString("consentSyncId");
        if (consentSyncId != null) {
          paramsBuilder.setConsentSyncId(consentSyncId);
        }
      }

      ConsentRequestParameters consentRequestParameters = paramsBuilder.build();

      Activity currentActivity = getReactApplicationContext().getCurrentActivity();

      if (currentActivity == null) {
        ReactNativeModule.rejectPromiseWithCodeAndMessage(
            promise,
            "null-activity",
            "Attempted to request a consent info update but the current Activity was null.");
        return;
      }

      consentInformation.requestConsentInfoUpdate(
          currentActivity,
          consentRequestParameters,
          () -> {
            promise.resolve(getConsentInformation());
          },
          formError ->
              ReactNativeModule.rejectPromiseWithCodeAndMessage(
                  promise, "consent-update-failed", formError.getMessage()));
    } catch (Exception e) {
      ReactNativeModule.rejectPromiseWithCodeAndMessage(
          promise, "consent-update-failed", e.toString());
    }
  }

  @Override
  @ReactMethod
  public void showForm(final Promise promise) {
    try {
      Activity currentActivity = getReactApplicationContext().getCurrentActivity();

      if (currentActivity == null) {
        ReactNativeModule.rejectPromiseWithCodeAndMessage(
            promise,
            "null-activity",
            "Consent form attempted to show but the current Activity was null.");
        return;
      }

      currentActivity.runOnUiThread(
          () ->
              UserMessagingPlatform.loadConsentForm(
                  getReactApplicationContext(),
                  consentForm ->
                      consentForm.show(
                          currentActivity,
                          formError -> {
                            if (formError != null) {
                              ReactNativeModule.rejectPromiseWithCodeAndMessage(
                                  promise, "consent-form-error", formError.getMessage());
                            } else {
                              promise.resolve(getConsentInformation());
                            }
                          }),
                  formError ->
                      ReactNativeModule.rejectPromiseWithCodeAndMessage(
                          promise, "consent-form-error", formError.getMessage())));
    } catch (Exception e) {
      ReactNativeModule.rejectPromiseWithCodeAndMessage(
          promise, "consent-form-error", e.toString());
    }
  }

  @Override
  @ReactMethod
  public void showPrivacyOptionsForm(final Promise promise) {
    try {
      Activity currentActivity = getReactApplicationContext().getCurrentActivity();

      if (currentActivity == null) {
        ReactNativeModule.rejectPromiseWithCodeAndMessage(
            promise,
            "null-activity",
            "Privacy options form attempted to show but the current Activity was null.");
        return;
      }

      currentActivity.runOnUiThread(
          () ->
              UserMessagingPlatform.showPrivacyOptionsForm(
                  currentActivity,
                  formError -> {
                    if (formError != null) {
                      ReactNativeModule.rejectPromiseWithCodeAndMessage(
                          promise, "privacy-options-form-error", formError.getMessage());
                    } else {
                      promise.resolve(getConsentInformation());
                    }
                  }));
    } catch (Exception e) {
      ReactNativeModule.rejectPromiseWithCodeAndMessage(
          promise, "consent-form-error", e.toString());
    }
  }

  @Override
  @ReactMethod
  public void loadAndShowConsentFormIfRequired(final Promise promise) {
    try {
      Activity currentActivity = getReactApplicationContext().getCurrentActivity();

      if (currentActivity == null) {
        ReactNativeModule.rejectPromiseWithCodeAndMessage(
            promise,
            "null-activity",
            "Consent form attempted to load and show if required but the current Activity was"
                + " null.");
        return;
      }

      currentActivity.runOnUiThread(
          () ->
              UserMessagingPlatform.loadAndShowConsentFormIfRequired(
                  currentActivity,
                  formError -> {
                    if (formError != null) {
                      ReactNativeModule.rejectPromiseWithCodeAndMessage(
                          promise, "consent-form-error", formError.getMessage());
                    } else {
                      promise.resolve(getConsentInformation());
                    }
                  }));
    } catch (Exception e) {
      ReactNativeModule.rejectPromiseWithCodeAndMessage(
          promise, "consent-form-error", e.toString());
    }
  }

  @Override
  @ReactMethod
  public void getConsentInfo(Promise promise) {
    promise.resolve(getConsentInformation());
  }

  @Override
  @ReactMethod
  public void reset() {
    consentInformation.reset();
  }

  @Override
  @ReactMethod
  public void getTCString(Promise promise) {
    try {
      SharedPreferences prefs = defaultSharedPreferences(getReactApplicationContext());
      // https://github.com/InteractiveAdvertisingBureau/GDPR-Transparency-and-Consent-Framework/blob/master/TCFv2/IAB%20Tech%20Lab%20-%20CMP%20API%20v2.md#in-app-details
      String tcString = prefs.getString("IABTCF_TCString", null);
      promise.resolve(tcString);
    } catch (Exception e) {
      ReactNativeModule.rejectPromiseWithCodeAndMessage(
          promise, "consent-string-error", e.toString());
    }
  }

  @Override
  @ReactMethod
  public void getGppString(Promise promise) {
    try {
      SharedPreferences prefs = defaultSharedPreferences(getReactApplicationContext());
      // https://github.com/InteractiveAdvertisingBureau/Global-Privacy-Platform/blob/main/Core/CMP%20API%20Specification.md#in-app-details
      String gppString = prefs.getString("IABGPP_HDR_GppString", null);
      promise.resolve(gppString);
    } catch (Exception e) {
      ReactNativeModule.rejectPromiseWithCodeAndMessage(
          promise, "consent-string-error", e.toString());
    }
  }

  @Override
  @ReactMethod
  public void getGdprApplies(Promise promise) {
    try {
      SharedPreferences prefs = defaultSharedPreferences(getReactApplicationContext());
      int gdprApplies = prefs.getInt("IABTCF_gdprApplies", 0);
      promise.resolve(gdprApplies == 1);
    } catch (Exception e) {
      ReactNativeModule.rejectPromiseWithCodeAndMessage(
          promise, "consent-string-error", e.toString());
    }
  }

  @Override
  @ReactMethod
  public void getPurposeConsents(Promise promise) {
    try {
      SharedPreferences prefs = defaultSharedPreferences(getReactApplicationContext());
      String purposeConsents = prefs.getString("IABTCF_PurposeConsents", "");
      promise.resolve(purposeConsents);
    } catch (Exception e) {
      ReactNativeModule.rejectPromiseWithCodeAndMessage(
          promise, "consent-string-error", e.toString());
    }
  }

  @Override
  @ReactMethod
  public void getPurposeLegitimateInterests(Promise promise) {
    try {
      SharedPreferences prefs = defaultSharedPreferences(getReactApplicationContext());
      String purposeLegitimateInterests = prefs.getString("IABTCF_PurposeLegitimateInterests", "");
      promise.resolve(purposeLegitimateInterests);
    } catch (Exception e) {
      ReactNativeModule.rejectPromiseWithCodeAndMessage(
          promise, "consent-string-error", e.toString());
    }
  }

  /**
   * Same store as deprecated {@code
   * android.preference.PreferenceManager#getDefaultSharedPreferences} ({@code
   * <packageName>_preferences}) without using that deprecated class.
   */
  private static SharedPreferences defaultSharedPreferences(Context context) {
    return context.getSharedPreferences(
        context.getPackageName() + "_preferences", Context.MODE_PRIVATE);
  }
}
