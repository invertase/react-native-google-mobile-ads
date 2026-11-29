import { isString } from '../common';
import { AdEventType } from '../AdEventType';
import { GAMAdEventType } from '../GAMAdEventType';
import { AdEventListener } from '../types/AdEventListener';
import { AdEventsListener } from '../types/AdEventsListener';
import { RequestOptions } from '../types/RequestOptions';
import { validateAdRequestOptions } from '../validateAdRequestOptions';
import { allocateFullscreenRequestId } from '../internal/fullscreenRequestIds';
import NativeInterstitialModule from '../specs/modules/NativeInterstitialModule';
import { InterstitialAd } from './InterstitialAd';

export class GAMInterstitialAd extends InterstitialAd {
  /**
   * Creates a new GAMInterstitialAd instance.
   *
   * #### Example
   *
   * ```js
   * import { GAMInterstitialAd, AdEventType, TestIds } from 'react-native-google-mobile-ads';
   *
   * const interstitialAd = GAMInterstitialAd.createForAdRequest(TestIds.GAM_INTERSTITIAL, {
   *   requestAgent: 'CoolAds',
   * });
   *
   * interstitialAd.addAdEventListener(AdEventType.LOADED, () => {
   *   interstitialAd.show().catch(console.warn);
   * });
   *
   * interstitialAd.load();
   * ```
   *
   * @param adUnitId The Ad Unit ID for the Interstitial. You can find this on your Google Mobile Ads dashboard.
   * @param requestOptions Optional RequestOptions used to load the ad.
   */
  static createForAdRequest(adUnitId: string, requestOptions?: RequestOptions): GAMInterstitialAd {
    if (!isString(adUnitId)) {
      throw new Error(
        "GAMInterstitialAd.createForAdRequest(*) 'adUnitId' expected an string value.",
      );
    }

    let options = {};
    try {
      options = validateAdRequestOptions(requestOptions);
    } catch (e) {
      if (e instanceof Error) {
        throw new Error(`GAMInterstitialAd.createForAdRequest(_, *) ${e.message}.`);
      }
    }

    const requestId = allocateFullscreenRequestId();
    return new GAMInterstitialAd(
      'interstitial',
      requestId,
      adUnitId,
      (id, unitId, opts) => {
        NativeInterstitialModule.interstitialLoad(id, unitId, opts);
      },
      (id, unitId, opts) => NativeInterstitialModule.interstitialShow(id, unitId, opts),
      id => {
        NativeInterstitialModule.interstitialDestroy(id);
      },
      options,
    );
  }

  addAdEventsListener<T extends AdEventType | GAMAdEventType>(listener: AdEventsListener<T>) {
    return this._addAdEventsListener(listener);
  }

  addAdEventListener<T extends AdEventType | GAMAdEventType>(
    type: T,
    listener: AdEventListener<T>,
  ) {
    return this._addAdEventListener(type, listener);
  }
}
