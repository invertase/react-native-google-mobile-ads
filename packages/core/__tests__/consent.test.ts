import { TCModel, TCString } from '@iabtcf/core';
import { Platform } from 'react-native';
import { AdsConsent } from '../src';
import NativeConsentModule from '../src/specs/modules/NativeConsentModule';

jest.mock('../src/specs/modules/NativeConsentModule', () => ({
  ...jest.requireActual('../src/specs/modules/NativeConsentModule'),
  __esModule: true,
  default: {
    getGppString: jest.fn(),
    getTCString: jest.fn(),
    requestInfoUpdate: jest.fn(),
  },
}));

const GPP_STRING = 'DBABMA~CPXxRfAPXxRfAAfKABENB-CgAAAAAAAAAAYgAAAAAAAA';

describe('Google Mobile Ads AdsConsent', function () {
  describe('requestInfoUpdate', function () {
    it('throws if options are not an object', function () {
      // @ts-ignore
      expect(() => AdsConsent.requestInfoUpdate('123')).toThrow(
        "AdsConsent.requestInfoUpdate(*) 'options' expected an object value.",
      );
    });

    it('accepts undefined properties without failing validation', function () {
      // Validation runs before the native call; invalid shapes throw synchronously.
      // Undefined optional fields must not throw in the validator.
      expect(() => {
        try {
          AdsConsent.requestInfoUpdate({
            debugGeography: undefined,
            tagForUnderAgeOfConsent: undefined,
            testDeviceIdentifiers: undefined,
          });
        } catch (e) {
          // Native module may be unmocked in Jest; only validation TypeErrors are failures.
          if (e instanceof Error && e.message.includes('expected')) {
            throw e;
          }
        }
      }).not.toThrow();
    });

    it('throws if options.debugGeography is not a valid value.', function () {
      // @ts-ignore
      expect(() => AdsConsent.requestInfoUpdate({ debugGeography: -1 })).toThrow(
        "AdsConsent.requestInfoUpdate(*) 'options.debugGeography' expected one of AdsConsentDebugGeography.DISABLED, AdsConsentDebugGeography.EEA, AdsConsentDebugGeography.NOT_EEA, AdsConsentDebugGeography.REGULATED_US_STATE or AdsConsentDebugGeography.OTHER.",
      );
    });

    it('throws if options.tagForUnderAgeOfConsent is not a boolean.', function () {
      // @ts-ignore
      expect(() => AdsConsent.requestInfoUpdate({ tagForUnderAgeOfConsent: '123' })).toThrow(
        "AdsConsent.requestInfoUpdate(*) 'options.tagForUnderAgeOfConsent' expected a boolean value.",
      );
    });

    it('throws if options.testDeviceIdentifiers is not an array', function () {
      // @ts-ignore
      expect(() => AdsConsent.requestInfoUpdate({ testDeviceIdentifiers: '123' })).toThrow(
        "AdsConsent.requestInfoUpdate(*) 'options.testDeviceIdentifiers' expected an array of string values.",
      );
    });

    it('throws if options.testDeviceIdentifiers contains a non-string', function () {
      expect(() =>
        AdsConsent.requestInfoUpdate({
          // @ts-ignore
          testDeviceIdentifiers: ['foo', 123],
        }),
      ).toThrow(
        "AdsConsent.requestInfoUpdate(*) 'options.testDeviceIdentifiers' expected an array of string values.",
      );
    });

    it('throws if options.forceTesting is not a boolean', function () {
      expect(() =>
        AdsConsent.requestInfoUpdate({
          // @ts-ignore
          forceTesting: 'yes',
        }),
      ).toThrow(
        "AdsConsent.requestInfoUpdate(*) 'options.forceTesting' expected a boolean value.",
      );
    });

    it('warns and still calls native when forceTesting is set on iOS', function () {
      const originalOS = Platform.OS;
      Platform.OS = 'ios';
      const warn = jest.spyOn(console, 'warn').mockImplementation(() => {});

      AdsConsent.requestInfoUpdate({ forceTesting: true });

      expect(warn).toHaveBeenCalledWith(
        "AdsConsent.requestInfoUpdate(*) 'options.forceTesting' is Android-only and was ignored. Google UMP has no iOS equivalent. On iOS, debug geography already applies to the simulator and to devices listed in testDeviceIdentifiers.",
      );
      expect(NativeConsentModule.requestInfoUpdate).toHaveBeenCalledWith({ forceTesting: true });

      warn.mockRestore();
      Platform.OS = originalOS;
    });

    it('does not warn when forceTesting is set on Android', function () {
      const originalOS = Platform.OS;
      Platform.OS = 'android';
      const warn = jest.spyOn(console, 'warn').mockImplementation(() => {});

      AdsConsent.requestInfoUpdate({ forceTesting: true });

      expect(warn).not.toHaveBeenCalled();
      expect(NativeConsentModule.requestInfoUpdate).toHaveBeenCalledWith({ forceTesting: true });

      warn.mockRestore();
      Platform.OS = originalOS;
    });

    it('throws if options.consentSyncId is not a string', function () {
      // @ts-ignore
      expect(() => AdsConsent.requestInfoUpdate({ consentSyncId: 123 })).toThrow(
        "AdsConsent.requestInfoUpdate(*) 'options.consentSyncId' expected a string value.",
      );
    });

    it('throws if options.consentSyncId is too short', function () {
      expect(() => AdsConsent.requestInfoUpdate({ consentSyncId: 'too-short' })).toThrow(
        "AdsConsent.requestInfoUpdate(*) 'options.consentSyncId' expected a UUID or 22–150 characters matching ^[0-9a-zA-Z+.=\/_\-$,{}]{22,150}$.",
      );
    });

    it('accepts a UUID consentSyncId without failing validation', function () {
      expect(() => {
        try {
          AdsConsent.requestInfoUpdate({
            consentSyncId: '123e4567-e89b-12d3-a456-426614174000',
          });
        } catch (e) {
          if (e instanceof Error && e.message.includes('expected')) {
            throw e;
          }
        }
      }).not.toThrow();
    });
  });

  describe('getGppString', function () {
    it('resolves the GPP string read by the native module', async function () {
      (NativeConsentModule.getGppString as jest.Mock).mockResolvedValueOnce(GPP_STRING);

      await expect(AdsConsent.getGppString()).resolves.toBe(GPP_STRING);
    });

    it('resolves null when no GPP string is stored', async function () {
      (NativeConsentModule.getGppString as jest.Mock).mockResolvedValueOnce(null);

      await expect(AdsConsent.getGppString()).resolves.toBeNull();
    });
  });

  describe('getTCModel / getUserChoices without a stored TC string', function () {
    it('returns an empty TCModel when getTCString resolves null or empty', async function () {
      const decode = jest.spyOn(TCString, 'decode');
      const getTCString = NativeConsentModule.getTCString as jest.Mock;

      for (const stored of [null, '']) {
        getTCString.mockResolvedValue(stored);

        const model = await AdsConsent.getTCModel();
        expect(model).toBeInstanceOf(TCModel);

        const choices = await AdsConsent.getUserChoices();
        expect(Object.values(choices).every(value => value === false)).toBe(true);
      }

      expect(decode).not.toHaveBeenCalled();
      decode.mockRestore();
    });
  });
});
