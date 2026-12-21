'use strict';

const fs = require('fs');
const path = require('path');

const packageRoot = path.resolve(__dirname, '..');
const packageJson = require('../package.json');
const podspecFile = fs.readdirSync(packageRoot).find(file => file.endsWith('.podspec'));
const podspec = fs.readFileSync(path.join(packageRoot, podspecFile), 'utf8');
const manifest = fs.readFileSync(path.join(packageRoot, 'Package.swift'), 'utf8');

// Google tags its mediation Swift packages with the pod version, every part after the third
// appended as two digits: 13.7.0.0 is 13.7.000 and 8.4.0.8.0 is 8.4.00800.
function swiftPackageTag(podVersion) {
  const [major, minor, patch, ...rest] = podVersion.split('.');
  return `${major}.${minor}.${patch}${rest.map(part => part.padStart(2, '0')).join('')}`;
}

describe('iOS Swift package', () => {
  it('ships in the npm package', () => {
    expect(packageJson.files).toContain('/Package.swift');
    expect(packageJson.files).toContain('/ios/');
  });

  it('uses the pod name, which React Native autolinking reads from the podspec', () => {
    const podName = podspec.match(/s\.name\s*=\s*"([^"]+)"/)[1];

    expect(podspecFile).toBe(`${podName}.podspec`);
    expect(manifest).toMatch(new RegExp(`let package = Package\\(\\s*name:\\s*"${podName}"`));
    expect(manifest).toMatch(new RegExp(`\\.library\\(\\s*name:\\s*"${podName}"`));
  });

  it('pins the mediation adapter version of the package defaults', () => {
    const pin = manifest.match(
      /url:\s*"https:\/\/github\.com\/googleads\/(googleads-mobile-ios-mediation-[a-z]+)\.git",\s*exact:\s*"([^"]+)"/,
    );

    expect(pin).not.toBeNull();
    expect(pin[2]).toBe(swiftPackageTag(packageJson.sdkVersions.ios.googleMobileAdsMediation));
    expect(manifest).toMatch(
      new RegExp(`\\.product\\(name:\\s*"\\w+AdapterTarget",\\s*package:\\s*"${pin[1]}"\\)`),
    );
  });

  it('matches the pod deployment target', () => {
    const deploymentTarget = podspec.match(/:ios\s*=>\s*"([^"]+)"/)[1];

    expect(manifest).toMatch(new RegExp(`\\.iOS\\(\\s*"${deploymentTarget}"\\s*\\)`));
  });
});
