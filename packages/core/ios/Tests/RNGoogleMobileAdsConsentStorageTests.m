/**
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
 */

#import <XCTest/XCTest.h>

#import "RNGoogleMobileAds/RNGoogleMobileAdsConsentStorage.h"

static NSString *const kSuiteName = @"io.invertase.googlemobileads.ConsentStorageTests";
static NSString *const kGppString = @"DBABMA~CPXxRfAPXxRfAAfKABENB-CgAAAAAAAAAAYgAAAAAAAA";

@interface RNGoogleMobileAdsConsentStorageTests : XCTestCase
@property(nonatomic, strong) NSUserDefaults *userDefaults;
@end

@implementation RNGoogleMobileAdsConsentStorageTests

- (void)setUp {
  [super setUp];
  [[NSUserDefaults standardUserDefaults] removePersistentDomainForName:kSuiteName];
  self.userDefaults = [[NSUserDefaults alloc] initWithSuiteName:kSuiteName];
}

- (void)tearDown {
  [[NSUserDefaults standardUserDefaults] removePersistentDomainForName:kSuiteName];
  [super tearDown];
}

- (void)testReturnsStoredGppString {
  [self.userDefaults setObject:kGppString forKey:@"IABGPP_HDR_GppString"];
  XCTAssertEqualObjects(
      [RNGoogleMobileAdsConsentStorage gppStringFromUserDefaults:self.userDefaults], kGppString);
}

- (void)testReturnsNilWhenNoGppStringIsStored {
  XCTAssertNil([RNGoogleMobileAdsConsentStorage gppStringFromUserDefaults:self.userDefaults]);
}

- (void)testReturnsStoredPurposeConsents {
  [self.userDefaults setObject:@"100" forKey:@"IABTCF_PurposeConsents"];
  XCTAssertEqualObjects(
      [RNGoogleMobileAdsConsentStorage purposeConsentsFromUserDefaults:self.userDefaults], @"100");
}

- (void)testReturnsEmptyStringWhenNoPurposeConsentsAreStored {
  XCTAssertEqualObjects(
      [RNGoogleMobileAdsConsentStorage purposeConsentsFromUserDefaults:self.userDefaults], @"");
}

- (void)testReturnsStoredPurposeLegitimateInterests {
  [self.userDefaults setObject:@"010" forKey:@"IABTCF_PurposeLegitimateInterests"];
  XCTAssertEqualObjects([RNGoogleMobileAdsConsentStorage
                            purposeLegitimateInterestsFromUserDefaults:self.userDefaults],
                        @"010");
}

- (void)testReturnsEmptyStringWhenNoPurposeLegitimateInterestsAreStored {
  XCTAssertEqualObjects([RNGoogleMobileAdsConsentStorage
                            purposeLegitimateInterestsFromUserDefaults:self.userDefaults],
                        @"");
}

- (void)testReturnsStoredTcString {
  [self.userDefaults setObject:@"CPxxxx" forKey:@"IABTCF_TCString"];
  XCTAssertEqualObjects(
      [RNGoogleMobileAdsConsentStorage tcStringFromUserDefaults:self.userDefaults], @"CPxxxx");
}

- (void)testReturnsNilWhenNoTcStringIsStored {
  XCTAssertNil([RNGoogleMobileAdsConsentStorage tcStringFromUserDefaults:self.userDefaults]);
}

- (void)testGdprAppliesIsFalseWhenMissing {
  XCTAssertFalse([RNGoogleMobileAdsConsentStorage gdprAppliesFromUserDefaults:self.userDefaults]);
}

- (void)testGdprAppliesIsTrueWhenStoredAsOne {
  [self.userDefaults setInteger:1 forKey:@"IABTCF_gdprApplies"];
  XCTAssertTrue([RNGoogleMobileAdsConsentStorage gdprAppliesFromUserDefaults:self.userDefaults]);
}

- (void)testGdprAppliesIsFalseWhenStoredAsZero {
  [self.userDefaults setInteger:0 forKey:@"IABTCF_gdprApplies"];
  XCTAssertFalse([RNGoogleMobileAdsConsentStorage gdprAppliesFromUserDefaults:self.userDefaults]);
}

@end
