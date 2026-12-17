cmake_minimum_required(VERSION 3.13)

# Keep this file outside android/generated/, which Codegen wipes on regeneration.
add_subdirectory(../generated/jni generated)

# Committed Codegen targets the peer-minimum React Native line. Newer lines can
# deprecate the JNI APIs it calls, and React Native's -Werror would fail the build.
target_compile_options(react_codegen_RNGoogleMobileAdsSpec PRIVATE -Wno-deprecated-declarations)
