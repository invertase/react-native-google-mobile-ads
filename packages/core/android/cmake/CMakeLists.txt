cmake_minimum_required(VERSION 3.13)

add_subdirectory(../generated/jni RNGoogleMobileAdsSpec_generated_build)

# Committed Codegen targets the peer-minimum React Native line. Newer lines can
# deprecate the JNI APIs it calls, which React Native's -Werror turns into build
# failures (0.89 deprecates the cachedMethodID invokeJavaMethod overload).
target_compile_options(react_codegen_RNGoogleMobileAdsSpec PRIVATE -Wno-deprecated-declarations)
