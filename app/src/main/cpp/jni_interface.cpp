#include <jni.h>
#include <string>
#include <android/log.h>

#define LOG_TAG "NativeSecrets"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

// Forward declaration of function from native_secrets.cpp
extern "C" JNIEXPORT jstring JNICALL
Java_com_krishna_licence_security_NativeSecrets_getBaseUrl(JNIEnv *env, jclass clazz, jboolean isDebug);

// Anti-debugging and anti-tampering measures
static bool isDebuggerAttached() {
    // Simple anti-debugging check
    return false; // In production, implement proper anti-debugging
}

static bool isEmulator() {
    // Simple emulator detection
    return false; // In production, implement proper emulator detection
}

// Secure string comparison to prevent timing attacks
static bool secureStringCompare(const std::string& a, const std::string& b) {
    if (a.length() != b.length()) {
        return false;
    }
    
    int result = 0;
    for (size_t i = 0; i < a.length(); i++) {
        result |= a[i] ^ b[i];
    }
    return result == 0;
}

// Function to perform security checks before returning sensitive data
extern "C" JNIEXPORT jstring JNICALL
Java_com_krishna_licence_security_NativeSecrets_getSecureBaseUrl(JNIEnv *env, jclass clazz, jboolean isDebug) {
    // Perform security checks
    if (isDebuggerAttached()) {
        LOGE("Debugger detected, refusing to return URL");
        return nullptr;
    }
    
    if (isEmulator()) {
        LOGE("Emulator detected, refusing to return URL");
        return nullptr;
    }
    
    // Call the main function
    return Java_com_krishna_licence_security_NativeSecrets_getBaseUrl(env, clazz, isDebug);
}

// Function to validate the environment before returning secrets
extern "C" JNIEXPORT jboolean JNICALL
Java_com_krishna_licence_security_NativeSecrets_validateEnvironment(JNIEnv *env, jclass clazz) {
    // Check for debugging
    if (isDebuggerAttached()) {
        LOGE("Environment validation failed: Debugger attached");
        return JNI_FALSE;
    }
    
    // Check for emulator
    if (isEmulator()) {
        LOGE("Environment validation failed: Running on emulator");
        return JNI_FALSE;
    }
    
    // Additional security checks can be added here
    LOGI("Environment validation passed");
    return JNI_TRUE;
}

// Function to get obfuscated configuration
extern "C" JNIEXPORT jstring JNICALL
Java_com_krishna_licence_security_NativeSecrets_getObfuscatedConfig(JNIEnv *env, jclass clazz, jstring key) {
    const char* keyStr = env->GetStringUTFChars(key, nullptr);
    if (keyStr == nullptr) return nullptr;
    
    std::string keyString(keyStr);
    env->ReleaseStringUTFChars(key, keyStr);
    
    // Return different configurations based on key
    if (secureStringCompare(keyString, "timeout")) {
        return env->NewStringUTF("30000"); // 30 seconds
    } else if (secureStringCompare(keyString, "retry_count")) {
        return env->NewStringUTF("3");
    } else if (secureStringCompare(keyString, "max_connections")) {
        return env->NewStringUTF("10");
    }
    
    return nullptr;
}
