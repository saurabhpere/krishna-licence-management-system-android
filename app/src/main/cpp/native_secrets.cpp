#include <jni.h>
#include <string>
#include <vector>
#include <algorithm>

// Obfuscated string storage using XOR encryption
class ObfuscatedString {
private:
    std::vector<char> encrypted_data;
    char key;
    
public:
    ObfuscatedString(const char* plaintext, char encryption_key) : key(encryption_key) {
        size_t len = strlen(plaintext);
        encrypted_data.resize(len);
        for (size_t i = 0; i < len; i++) {
            encrypted_data[i] = plaintext[i] ^ key ^ (i % 256);
        }
    }
    
    std::string decrypt() const {
        std::string result;
        result.resize(encrypted_data.size());
        for (size_t i = 0; i < encrypted_data.size(); i++) {
            result[i] = encrypted_data[i] ^ key ^ (i % 256);
        }
        return result;
    }
};

// Obfuscated storage for sensitive data
static const ObfuscatedString obfuscated_base_url(
    "http://192.168.1.41:8080/", 
    0xAB  // XOR key
);

static const ObfuscatedString obfuscated_dev_url(
    "http://192.168.1.41:8080/", 
    0xCD  // XOR key
);

static const ObfuscatedString obfuscated_api_key_prefix(
    "X-API-Key", 
    0xEF  // XOR key
);

// Additional obfuscated strings for security
static const ObfuscatedString obfuscated_auth_header(
    "Authorization", 
    0x12  // XOR key
);

static const ObfuscatedString obfuscated_bearer_prefix(
    "Bearer ", 
    0x34  // XOR key
);

// Function to get base URL based on build type
extern "C" JNIEXPORT jstring JNICALL
Java_com_krishna_licence_security_NativeSecrets_getBaseUrl(JNIEnv *env, jclass clazz, jboolean isDebug) {
    std::string url;
    if (isDebug) {
        url = obfuscated_dev_url.decrypt();
    } else {
        url = obfuscated_base_url.decrypt();
    }
    return env->NewStringUTF(url.c_str());
}

// Function to get API key header name
extern "C" JNIEXPORT jstring JNICALL
Java_com_krishna_licence_security_NativeSecrets_getApiKeyHeader(JNIEnv *env, jclass clazz) {
    std::string header = obfuscated_api_key_prefix.decrypt();
    return env->NewStringUTF(header.c_str());
}

// Function to get authorization header name
extern "C" JNIEXPORT jstring JNICALL
Java_com_krishna_licence_security_NativeSecrets_getAuthHeader(JNIEnv *env, jclass clazz) {
    std::string header = obfuscated_auth_header.decrypt();
    return env->NewStringUTF(header.c_str());
}

// Function to get bearer prefix
extern "C" JNIEXPORT jstring JNICALL
Java_com_krishna_licence_security_NativeSecrets_getBearerPrefix(JNIEnv *env, jclass clazz) {
    std::string prefix = obfuscated_bearer_prefix.decrypt();
    return env->NewStringUTF(prefix.c_str());
}

// Function to validate URL format
extern "C" JNIEXPORT jboolean JNICALL
Java_com_krishna_licence_security_NativeSecrets_isValidUrl(JNIEnv *env, jclass clazz, jstring url) {
    const char* urlStr = env->GetStringUTFChars(url, nullptr);
    if (urlStr == nullptr) return JNI_FALSE;
    
    std::string urlString(urlStr);
    env->ReleaseStringUTFChars(url, urlStr);
    
    // Basic URL validation
    bool isValid = (urlString.find("http://") == 0 || urlString.find("https://") == 0) &&
                   urlString.length() > 10 && urlString.length() < 200;
    
    return isValid ? JNI_TRUE : JNI_FALSE;
}

// Function to get security salt for hashing
extern "C" JNIEXPORT jstring JNICALL
Java_com_krishna_licence_security_NativeSecrets_getSecuritySalt(JNIEnv *env, jclass clazz) {
    // Generate a runtime salt (this would be more secure in production)
    std::string salt = "krishna_licence_salt_2024";
    return env->NewStringUTF(salt.c_str());
}
