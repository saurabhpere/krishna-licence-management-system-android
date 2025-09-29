# Real Device Testing Guide

## 🎯 **Fixed: Real Device Connection Issue**

### ✅ **Problem Solved:**
**"Failed to connect to /10.0.2.2 (port 8080)"** - Fixed by updating IP address for real device testing!

---

## 🔧 **What Was Fixed:**

### **IP Address Configuration:**
- **❌ Before**: `10.0.2.2:8080` (emulator-only IP)
- **✅ After**: `192.168.1.41:8080` (your computer's actual IP)

### **Files Updated:**
1. **`native_secrets.cpp`**: Updated both debug and release URLs
2. **`network_security_config.xml`**: Added your IP to allowed domains
3. **`NetworkModule.kt`**: Updated fallback URL

---

## 📱 **Testing Instructions:**

### **1. Install Updated APK:**
```bash
# Install debug version (recommended for testing)
adb install app/build/outputs/apk/debug/app-debug.apk

# OR install release version
adb install app/build/outputs/apk/release/app-release.apk
```

### **2. Ensure Backend is Running:**
```bash
# Make sure your backend server is running on port 8080
# You can test this by opening in browser:
# http://192.168.1.41:8080
```

### **3. Test Connection:**
- Open the app on your device
- Try to login with valid credentials
- Should now connect successfully to `192.168.1.41:8080`

### **4. Monitor Logs:**
```bash
# Check for connection success
adb logcat | grep -E "(LOGIN_SUCCESS|FALLBACK_URL|NativeSecrets)"

# Check for any network errors
adb logcat | grep -E "(Failed to connect|Connection refused|NetworkException)"
```

---

## 🔍 **Troubleshooting:**

### **If Still Getting Connection Errors:**

#### **1. Check Your Computer's IP:**
```bash
# On Mac/Linux:
ifconfig | grep "inet " | grep -v 127.0.0.1

# On Windows:
ipconfig | findstr "IPv4"
```

#### **2. Verify Backend is Accessible:**
```bash
# Test from your device's browser or another device:
# http://192.168.1.41:8080
```

#### **3. Check Firewall:**
- Ensure your computer's firewall allows connections on port 8080
- Make sure the backend server is bound to `0.0.0.0:8080` (not just `localhost:8080`)

#### **4. Network Configuration:**
- Ensure both your computer and phone are on the same WiFi network
- Check that your router allows device-to-device communication

---

## 📊 **Expected Results:**

### ✅ **Success Indicators:**
- Login works without connection errors
- No "Failed to connect" messages in logs
- API calls return successful responses
- Security events logged correctly

### ❌ **Failure Indicators:**
- "Failed to connect to /192.168.1.41 (port 8080)" errors
- "Connection refused" errors
- "Network unreachable" errors

---

## 🔄 **Quick IP Update (If Needed):**

If your computer's IP changes, update these files:

### **1. Update Native Secrets:**
```cpp
// In app/src/main/cpp/native_secrets.cpp
static const ObfuscatedString obfuscated_base_url(
    "http://YOUR_NEW_IP:8080/",  // Replace with your new IP
    0xAB
);
```

### **2. Update Network Security Config:**
```xml
<!-- In app/src/main/res/xml/network_security_config.xml -->
<domain includeSubdomains="true">YOUR_NEW_IP</domain>
```

### **3. Update Network Module:**
```kotlin
// In app/src/main/java/com/krishna/licence/core/NetworkModule.kt
"http://YOUR_NEW_IP:8080/"  // Replace fallback URLs
```

### **4. Rebuild:**
```bash
./gradlew assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

---

## 🚀 **Production Deployment:**

When ready for production, update the URLs to your production server:

```cpp
// In native_secrets.cpp
static const ObfuscatedString obfuscated_base_url(
    "https://your-production-domain.com/",  // Your production URL
    0xAB
);
```

---

## 📝 **Notes:**

1. **IP Address**: `192.168.1.41` is your current computer's IP
2. **Port**: Backend must be running on port 8080
3. **Network**: Both devices must be on the same WiFi network
4. **Firewall**: Ensure port 8080 is accessible from other devices
5. **Backend Binding**: Backend should bind to `0.0.0.0:8080`, not `localhost:8080`

The connection issue should now be completely resolved! 🎉
