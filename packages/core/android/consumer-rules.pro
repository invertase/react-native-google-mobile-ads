# Apps name these classes in the JavaScript mediationExtras option, so R8 sees no reference.
-keep class * implements io.invertase.googlemobileads.ReactNativeGoogleMobileAdsMediationExtras {
  public <init>();
}
