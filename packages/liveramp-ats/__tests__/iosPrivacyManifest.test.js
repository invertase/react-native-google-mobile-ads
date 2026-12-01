'use strict';

const fs = require('fs');
const path = require('path');

const packageRoot = path.resolve(__dirname, '..');
const manifestPath = path.join(packageRoot, 'ios', 'PrivacyInfo.xcprivacy');
const podspec = fs.readFileSync(
  path.join(packageRoot, 'RNGoogleMobileAdsLiveRampAts.podspec'),
  'utf8',
);
const packageJson = JSON.parse(fs.readFileSync(path.join(packageRoot, 'package.json'), 'utf8'));

function nativeSources(dir) {
  return fs.readdirSync(dir, { withFileTypes: true }).flatMap(entry => {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      return nativeSources(full);
    }
    return /\.(h|m|mm|swift)$/.test(entry.name) ? [full] : [];
  });
}

describe('LiveRamp ATS iOS privacy manifest', () => {
  it('ships with the pod in a named resource bundle', () => {
    expect(fs.existsSync(manifestPath)).toBe(true);
    expect(podspec).toMatch(
      /s\.resource_bundles\s*=\s*\{\s*"RNGoogleMobileAdsLiveRampAtsPrivacyInfo"\s*=>\s*\["ios\/PrivacyInfo\.xcprivacy"\]\s*\}/,
    );
    expect(podspec).not.toMatch(/s\.resources\s*=/);
    expect(packageJson.files).toContain('/ios/');
  });

  it('declares user defaults when the native sources use them', () => {
    const usesUserDefaults = nativeSources(path.join(packageRoot, 'ios')).some(file =>
      /\bNSUserDefaults\b|\bUserDefaults\b/.test(fs.readFileSync(file, 'utf8')),
    );
    expect(usesUserDefaults).toBe(true);

    const manifest = fs.readFileSync(manifestPath, 'utf8');
    expect(manifest).toMatch(
      /<key>NSPrivacyAccessedAPIType<\/key>\s*<string>NSPrivacyAccessedAPICategoryUserDefaults<\/string>\s*<key>NSPrivacyAccessedAPITypeReasons<\/key>\s*<array>\s*<string>CA92\.1<\/string>\s*<\/array>/,
    );
  });
});
