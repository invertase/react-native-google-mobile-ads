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

import {
  isPropertySet,
  isArray,
  isBoolean,
  isNumber,
  isObject,
  isString,
  isUndefined,
  isValidUrl,
} from './common';
import { version } from './version';
import { MediationExtras, RequestOptions } from './types/RequestOptions';

function customTargetingValueToString(key: string, value: unknown): string {
  if (isString(value)) {
    return value;
  }
  if (isNumber(value)) {
    if (!Number.isFinite(value)) {
      throw new Error(`'options.customTargeting' expected a finite number for object key "${key}"`);
    }
    return String(value);
  }
  throw new Error(
    `'options.customTargeting' expected a string, number, or array of strings and numbers for object key "${key}"`,
  );
}

function validateMediationExtras(value: unknown): MediationExtras[] {
  if (!Array.isArray(value)) {
    throw new Error("'options.mediationExtras' expected an array of objects");
  }

  return Array.from(value, (item: unknown, index) => {
    const name = `'options.mediationExtras[${index}]`;
    if (!isObject(item)) {
      throw new Error(`${name}' expected an object value`);
    }

    const { androidClassName, iosClassName, extras } = item as Partial<MediationExtras>;
    if (isUndefined(androidClassName) && isUndefined(iosClassName)) {
      throw new Error(`${name}' expected an androidClassName or an iosClassName`);
    }
    if (!isUndefined(androidClassName) && (!isString(androidClassName) || !androidClassName)) {
      throw new Error(`${name}.androidClassName' expected a non-empty string value`);
    }
    if (!isUndefined(iosClassName) && (!isString(iosClassName) || !iosClassName)) {
      throw new Error(`${name}.iosClassName' expected a non-empty string value`);
    }
    if (!isUndefined(extras) && !isObject(extras)) {
      throw new Error(`${name}.extras' expected an object of key/value pairs`);
    }

    return {
      ...(androidClassName && { androidClassName }),
      ...(iosClassName && { iosClassName }),
      extras: extras ?? {},
    };
  });
}

export function validateAdRequestOptions(options?: RequestOptions) {
  const out: RequestOptions = {
    requestAgent: `rn-invertase-${version}`,
  };

  if (isUndefined(options)) {
    return out;
  }

  if (!isObject(options)) {
    throw new Error("'options' expected an object value");
  }

  if (isPropertySet(options, 'requestNonPersonalizedAdsOnly')) {
    if (!isBoolean(options.requestNonPersonalizedAdsOnly)) {
      throw new Error("'options.requestNonPersonalizedAdsOnly' expected a boolean value");
    }

    out.requestNonPersonalizedAdsOnly = options.requestNonPersonalizedAdsOnly;
  }

  if (options.networkExtras) {
    if (!isObject(options.networkExtras)) {
      throw new Error("'options.networkExtras' expected an object of key/value pairs");
    }

    Object.entries(options.networkExtras).forEach(([key, value]) => {
      if (!isString(value)) {
        throw new Error(`'options.networkExtras' expected a string value for object key "${key}"`);
      }
    });

    out.networkExtras = options.networkExtras;
  }

  if (!isUndefined(options.mediationExtras)) {
    out.mediationExtras = validateMediationExtras(options.mediationExtras);
  }

  if (options.keywords) {
    if (!isArray(options.keywords)) {
      throw new Error("'options.keywords' expected an array containing string values");
    }

    for (let i = 0; i < options.keywords.length; i++) {
      const keyword = options.keywords[i];

      if (!isString(keyword)) {
        throw new Error("'options.keywords' expected an array containing string values");
      }
    }

    out.keywords = options.keywords;
  }

  if (options.contentUrl) {
    if (!isString(options.contentUrl)) {
      throw new Error("'options.contentUrl' expected a string value");
    }

    if (!isValidUrl(options.contentUrl)) {
      throw new Error("'options.contentUrl' expected a valid HTTP or HTTPS url.");
    }

    if (options.contentUrl.length > 512) {
      throw new Error("'options.contentUrl' maximum length of a content URL is 512 characters.");
    }

    out.contentUrl = options.contentUrl;
  }

  if (options.neighboringContentUrls) {
    if (!isArray(options.neighboringContentUrls)) {
      throw new Error(
        "'options.neighboringContentUrls' expected an array containing string values",
      );
    }

    if (options.neighboringContentUrls.length > 4) {
      throw new Error("'options.neighboringContentUrls' maximum of 4 URLs");
    }

    for (let i = 0; i < options.neighboringContentUrls.length; i++) {
      const url = options.neighboringContentUrls[i];

      if (!isString(url)) {
        throw new Error(
          "'options.neighboringContentUrls' expected an array containing string values",
        );
      }

      if (!isValidUrl(url)) {
        throw new Error("'options.neighboringContentUrls' expected valid HTTP or HTTPS urls.");
      }

      if (url.length > 512) {
        throw new Error(
          "'options.neighboringContentUrls' maximum length of a content URL is 512 characters.",
        );
      }
    }

    out.neighboringContentUrls = options.neighboringContentUrls;
  }

  if (options.requestAgent) {
    if (!isString(options.requestAgent)) {
      throw new Error("'options.requestAgent' expected a string value");
    }

    out.requestAgent = options.requestAgent;
  }

  if (options.serverSideVerificationOptions) {
    if (!isObject(options.serverSideVerificationOptions)) {
      throw new Error(
        "'options.serverSideVerificationOptions' expected an object of key/value pairs",
      );
    }

    const ssvOptions = options.serverSideVerificationOptions;

    if (ssvOptions.userId && !isString(ssvOptions.userId)) {
      throw new Error("'options.serverSideVerificationOptions.userId' expected a string value");
    }

    if (ssvOptions.customData && !isString(ssvOptions.customData)) {
      throw new Error("'options.serverSideVerificationOptions.customData' expected a string value");
    }

    out.serverSideVerificationOptions = options.serverSideVerificationOptions;
  }

  if (options.customTargeting) {
    if (!isObject(options.customTargeting)) {
      throw new Error("'options.customTargeting' expected an object of key/value pairs");
    }

    const customTargeting: Record<string, string | string[]> = {};
    Object.entries(options.customTargeting).forEach(([key, value]) => {
      if (isUndefined(value)) {
        return;
      }
      if (Array.isArray(value)) {
        customTargeting[key] = Array.from(value, item => customTargetingValueToString(key, item));
      } else {
        customTargeting[key] = customTargetingValueToString(key, value);
      }
    });

    out.customTargeting = customTargeting;
  }

  if (!isUndefined(options.categoryExclusions)) {
    const categoryExclusions: unknown = options.categoryExclusions;
    if (!Array.isArray(categoryExclusions)) {
      throw new Error("'options.categoryExclusions' expected an array containing string values");
    }

    const values: string[] = [];
    for (let i = 0; i < categoryExclusions.length; i++) {
      const value: unknown = categoryExclusions[i];
      if (!isString(value)) {
        throw new Error("'options.categoryExclusions' expected an array containing string values");
      }
      values.push(value);
    }

    if (values.length > 0) {
      out.categoryExclusions = values;
    }
  }

  if (options.publisherProvidedId) {
    if (!isString(options.publisherProvidedId)) {
      throw new Error("'options.publisherProvidedId' expected a string value");
    }
    out.publisherProvidedId = options.publisherProvidedId;
  }

  if (options.publisherProvidedSignals) {
    if (!isObject(options.publisherProvidedSignals)) {
      throw new Error("'options.publisherProvidedSignals' expected an object of key/value pairs");
    }

    Object.entries(options.publisherProvidedSignals).forEach(([key, value]) => {
      if (!isArray(value)) {
        throw new Error(`'options.publisherProvidedSignals.${key}' expected an array of numbers`);
      }
    });

    out.publisherProvidedSignals = options.publisherProvidedSignals;
  }

  return out;
}
