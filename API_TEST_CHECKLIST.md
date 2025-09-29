# API Testing Checklist

## 🧪 **Test All APIs for HTTP 307 Issues**

### **Prerequisites:**
1. Backend server running on `http://10.0.2.2:8080`
2. Install release APK: `adb install app/build/outputs/apk/release/app-release.apk`
3. Check logs: `adb logcat | grep -E "(HTTP_307|REDIRECT|NetworkModule)"`

---

## **Authentication APIs**

### ✅ **Customer Login**
- **Endpoint**: `POST /api/customer/login`
- **Test**: Login with valid credentials
- **Expected**: No HTTP 307, successful login
- **Log Check**: Look for `LOGIN_SUCCESS` event

### ✅ **Customer Signup**
- **Endpoint**: `POST /api/customer/signup`
- **Test**: Signup with new credentials
- **Expected**: No HTTP 307, successful signup
- **Log Check**: Look for `SIGNUP_SUCCESS` event

### ✅ **SDK Login**
- **Endpoint**: `POST /sdk/auth/login`
- **Test**: SDK login with valid credentials
- **Expected**: No HTTP 307, successful login
- **Log Check**: Look for `SDK_LOGIN_SUCCESS` event

### ✅ **Get Profile**
- **Endpoint**: `GET /api/v1/profile`
- **Test**: Fetch user profile after login
- **Expected**: No HTTP 307, profile data returned
- **Log Check**: Look for `PROFILE_SUCCESS` event

---

## **Subscription APIs (Customer)**

### ✅ **Request Subscription**
- **Endpoint**: `POST /api/v1/subscriptions/request`
- **Test**: Request a subscription pack
- **Expected**: No HTTP 307, subscription created
- **Log Check**: Look for `SUBSCRIPTION_REQUEST_SUCCESS` event

### ✅ **Get Current Subscription**
- **Endpoint**: `GET /api/v1/subscriptions/current`
- **Test**: Fetch current subscription
- **Expected**: No HTTP 307, subscription data returned
- **Log Check**: Look for `CURRENT_SUBSCRIPTION_SUCCESS` event

### ✅ **Deactivate Subscription**
- **Endpoint**: `PUT /api/v1/subscriptions/deactivate`
- **Test**: Deactivate current subscription
- **Expected**: No HTTP 307, subscription deactivated
- **Log Check**: Look for `DEACTIVATE_SUBSCRIPTION_SUCCESS` event

### ✅ **Get My Subscriptions**
- **Endpoint**: `GET /api/v1/subscriptions/my-subscriptions`
- **Test**: Fetch all user subscriptions
- **Expected**: No HTTP 307, subscription list returned
- **Log Check**: Look for `MY_SUBSCRIPTIONS_SUCCESS` event

---

## **Subscription APIs (SDK)**

### ✅ **SDK Get Current Subscription**
- **Endpoint**: `GET /sdk/v1/subscription`
- **Test**: Fetch SDK current subscription
- **Expected**: No HTTP 307, subscription data returned
- **Log Check**: Look for `SDK_CURRENT_SUBSCRIPTION_SUCCESS` event

### ✅ **SDK Request Subscription**
- **Endpoint**: `POST /sdk/v1/subscription/request`
- **Test**: Request SDK subscription
- **Expected**: No HTTP 307, subscription created
- **Log Check**: Look for `SDK_SUBSCRIPTION_REQUEST_SUCCESS` event

### ✅ **SDK Deactivate Subscription**
- **Endpoint**: `PUT /sdk/v1/subscription/deactivate`
- **Test**: Deactivate SDK subscription
- **Expected**: No HTTP 307, subscription deactivated
- **Log Check**: Look for `SDK_DEACTIVATE_SUBSCRIPTION_SUCCESS` event

### ✅ **SDK Get Subscription History**
- **Endpoint**: `GET /sdk/v1/subscription/history`
- **Test**: Fetch SDK subscription history
- **Expected**: No HTTP 307, history data returned
- **Log Check**: Look for `SDK_SUBSCRIPTION_HISTORY_SUCCESS` event

---

## **Error Scenarios to Test**

### ❌ **Invalid Credentials**
- **Test**: Login with wrong email/password
- **Expected**: HTTP 401/400, no HTTP 307
- **Log Check**: Look for `LOGIN_VALIDATION_ERROR` event

### ❌ **Network Issues**
- **Test**: Turn off backend server, try API calls
- **Expected**: Connection error, no HTTP 307
- **Log Check**: Look for network error logs

### ❌ **Invalid API Key**
- **Test**: Use invalid API key in headers
- **Expected**: HTTP 401/403, no HTTP 307
- **Log Check**: Look for `API_KEY_VALIDATION_ERROR` event

---

## **Debug Commands**

### **Check Network Logs:**
```bash
adb logcat | grep -E "(HTTP_307|REDIRECT|NetworkModule|OkHttp)"
```

### **Check Security Logs:**
```bash
adb logcat | grep -E "(SECURITY|LOGIN|SIGNUP|SUBSCRIPTION)"
```

### **Check Native Secrets:**
```bash
adb logcat | grep -E "(NativeSecrets|FALLBACK_URL)"
```

### **Check Redirect Handler:**
```bash
adb logcat | grep -E "(HTTP_307_REDIRECT|REDIRECT_LOCATION|PROTOCOL_REDIRECT)"
```

---

## **Expected Results**

### ✅ **Success Indicators:**
- All API calls return HTTP 200/201/204
- No HTTP 307 redirect errors in logs
- Security events logged correctly
- Native secrets working (no fallback URL messages)

### ❌ **Failure Indicators:**
- HTTP 307 redirect errors
- "FALLBACK_URL_USED" messages
- Network connection errors
- Security validation failures

---

## **Quick Test Script**

```bash
# Install release APK
adb install app/build/outputs/apk/release/app-release.apk

# Start monitoring logs
adb logcat | grep -E "(HTTP_307|REDIRECT|LOGIN|SUBSCRIPTION)" &

# Test login (replace with actual credentials)
# Use the app to login and test all APIs

# Check for any HTTP 307 errors
adb logcat | grep "HTTP_307_REDIRECT"
```

---

## **Notes**

1. **Backend Required**: Ensure backend is running on `http://10.0.2.2:8080`
2. **Emulator**: Test on Android emulator for `10.0.2.2` to work
3. **Real Device**: For real device testing, update URL to your computer's IP
4. **Logs**: All network and security events are logged for debugging
5. **Fallback**: If native secrets fail, fallback URL is used automatically
