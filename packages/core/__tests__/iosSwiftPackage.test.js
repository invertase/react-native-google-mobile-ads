'use strict';

const fs = require('fs');
const path = require('path');

const coreRoot = path.resolve(__dirname, '..');
const read = (...parts) => fs.readFileSync(path.join(coreRoot, ...parts), 'utf8');

const packageJson = require('../package.json');
const manifest = read('Package.swift');
const podspec = read('RNGoogleMobileAds.podspec');

function nativeSources(dir) {
  return fs.readdirSync(dir, { withFileTypes: true }).flatMap(entry => {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      return nativeSources(full);
    }
    return /\.(h|m|mm)$/.test(entry.name) ? [full] : [];
  });
}

function pinnedVersion(repository) {
  const match = manifest.match(
    new RegExp(
      `url:\\s*"https://github\\.com/googleads/${repository}\\.git",\\s*exact:\\s*"([^"]+)"`,
    ),
  );
  return match && match[1];
}

describe('iOS Swift package', () => {
  it('ships in the npm package', () => {
    expect(packageJson.files).toContain('/Package.swift');
    expect(packageJson.files).toContain('/ios/');
  });

  it('uses the pod name, which React Native autolinking reads from the podspec', () => {
    const podName = podspec.match(/s\.name\s*=\s*"([^"]+)"/)[1];

    expect(manifest).toMatch(new RegExp(`let package = Package\\(\\s*name:\\s*"${podName}"`));
    expect(manifest).toMatch(new RegExp(`\\.library\\(\\s*name:\\s*"${podName}"`));
  });

  it('pins the same Google SDK versions as the package defaults', () => {
    const { googleMobileAds, googleUmp } = packageJson.sdkVersions.ios;

    expect(pinnedVersion('swift-package-manager-google-mobile-ads')).toBe(googleMobileAds);
    expect(pinnedVersion('swift-package-manager-google-user-messaging-platform')).toBe(googleUmp);
  });

  it('matches the pod deployment target', () => {
    const deploymentTarget = podspec.match(/s\.ios\.deployment_target\s*=\s*"([^"]+)"/)[1];

    expect(manifest).toMatch(new RegExp(`\\.iOS\\(\\s*"${deploymentTarget}"\\s*\\)`));
  });

  it('builds the committed codegen and ships the privacy manifest', () => {
    expect(manifest).toMatch(/sources:\s*\[\s*"RNGoogleMobileAds",\s*"generated"\s*\]/);
    expect(manifest).toMatch(/\.headerSearchPath\(\s*"generated"\s*\)/);
    expect(manifest).toMatch(/\.copy\(\s*"PrivacyInfo\.xcprivacy"\s*\)/);
    expect(fs.existsSync(path.join(coreRoot, 'ios', 'PrivacyInfo.xcprivacy'))).toBe(true);
  });

  it('imports the Fabric plugin header by its framework path', () => {
    const quoted = nativeSources(path.join(coreRoot, 'ios', 'RNGoogleMobileAds')).filter(file =>
      fs.readFileSync(file, 'utf8').includes('"RCTFabricComponentsPlugins.h"'),
    );

    expect(quoted).toEqual([]);
  });
});
