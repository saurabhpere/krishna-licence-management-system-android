# Native Secrets Configuration Guide

## Overview
This guide explains how to configure URLs and sensitive data in the native C++ code for maximum security.

## Files to Modify

### 1. `app/src/main/cpp/native_secrets.cpp`

#### Update Base URLs
```cpp
// Production URL (line ~25)
static const ObfuscatedString obfuscated_base_url(
    "https://yourdomain.com/",  // Replace with your production URL
    0xAB  // XOR key (change this for additional security)
);

// Development URL (line ~30)
static const ObfuscatedString obfuscated_dev_url(
    "http://10.0.2.2:8080/",  // Replace with your dev URL
    0xCD  // XOR key (change this for additional security)
);
```

#### Update API Key Header
```cpp
// API Key header name (line ~35)
static const ObfuscatedString obfuscated_api_key_prefix(
    "X-API-Key",  // Replace with your API key header name
    0xEF  // XOR key (change this for additional security)
);
```

#### Update Authorization Headers
```cpp
// Authorization header name (line ~40)
static const ObfuscatedString obfuscated_auth_header(
    "Authorization",  // Replace with your auth header name
    0x12  // XOR key (change this for additional security)
);

// Bearer prefix (line ~45)
static const ObfuscatedString obfuscated_bearer_prefix(
    "Bearer ",  // Replace with your bearer prefix
    0x34  // XOR key (change this for additional security)
);
```

### 2. `app/src/main/cpp/jni_interface.cpp`

#### Update Security Salt
```cpp
// Security salt (line ~85)
extern "C" JNIEXPORT jstring JNICALL
Java_com_krishna_licence_security_NativeSecrets_getSecuritySalt(JNIEnv *env, jclass clazz) {
    std::string salt = "your_custom_salt_here";  // Replace with your salt
    return env->NewStringUTF(salt.c_str());
}
```

#### Update Configuration Values
```cpp
// Configuration values (line ~95)
extern "C" JNIEXPORT jstring JNICALL
Java_com_krishna_licence_security_NativeSecrets_getObfuscatedConfig(JNIEnv *env, jclass clazz, jstring key) {
    // Add your custom configuration values here
    if (secureStringCompare(keyString, "timeout")) {
        return env->NewStringUTF("30000"); // Your timeout value
    } else if (secureStringCompare(keyString, "retry_count")) {
        return env->NewStringUTF("3"); // Your retry count
    }
    // Add more configurations as needed
}
```

## Security Best Practices

### 1. XOR Key Management
- Use different XOR keys for each obfuscated string
- Choose keys that are not easily guessable
- Consider using environment-specific keys

### 2. String Obfuscation
- The current implementation uses simple XOR encryption
- For production, consider implementing more sophisticated obfuscation
- You can add additional layers of encryption

### 3. Anti-Debugging
- Implement proper anti-debugging checks in `jni_interface.cpp`
- Add emulator detection
- Implement hook detection

### 4. Environment Validation
- Add more comprehensive environment checks
- Validate app signature
- Check for root detection

## Building and Testing

### 1. Clean Build
```bash
./gradlew clean
./gradlew assembleDebug
```

### 2. Test Native Library
- Ensure the native library loads correctly
- Test URL retrieval in both debug and release modes
- Verify security checks work as expected

### 3. Security Testing
- Test with debugger attached (should fail)
- Test on emulator (should fail in production)
- Test with root detection tools

## Production Deployment

### 1. Remove Fallback URLs
In `NetworkModule.kt`, remove the fallback URLs:
```kotlin
// Remove these lines in production
"http://10.0.2.2:8080/"
```

### 2. Enable All Security Checks
Ensure all security checks are enabled in production builds.

### 3. Update Certificate Pins
Update certificate pins in `CertificatePinner.kt` with your production certificates.

## Troubleshooting

### Common Issues

1. **Native Library Not Loading**
   - Check CMakeLists.txt configuration
   - Verify NDK version compatibility
   - Ensure all native files are included

2. **URL Not Retrieved**
   - Check XOR keys match between encryption and decryption
   - Verify string obfuscation is working
   - Check security validation is not blocking

3. **Security Checks Failing**
   - Review environment validation logic
   - Check anti-debugging implementation
   - Verify emulator detection

### Debug Mode
For debugging, you can temporarily disable security checks by modifying the validation functions in `jni_interface.cpp`.

## Additional Security Measures

### 1. Code Obfuscation
- Use additional obfuscation tools
- Implement control flow obfuscation
- Add dummy code to confuse reverse engineering

### 2. Runtime Protection
- Implement integrity checks
- Add anti-tampering measures
- Use code signing verification

### 3. Network Security
- Implement certificate pinning
- Use TLS 1.3
- Add request signing

---

**Important**: Always test thoroughly after making changes to native code. Native code errors can cause app crashes that are harder to debug than Kotlin/Java errors.
