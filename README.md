# Krishna Licence Management - Android App

Android client for the Krishna Licence Management System. The app authenticates customers via JWT and accesses customer-focused endpoints with an API key header.

## Requirements
- Android Studio Hedgehog or newer
- JDK 17
- Android SDK 24+

## Backend
This app targets the backend in the sibling folder `krishna-licence-management-system`.
- Default dev URL: `http://localhost:8080`
- Update the base URL in `app/src/main/res/values/strings.xml` key `base_url` if your backend runs elsewhere (e.g. device, LAN, staging, prod).

## Networking & Auth
- JWT Bearer for frontend-protected APIs (e.g. `GET /api/v1/profile`)
- API Key for customer-focused subscription APIs (e.g. `/api/v1/subscriptions/*`)
- Both headers are sent automatically when available:
  - `Authorization: Bearer <jwt>`
  - `X-API-Key: <api_key>`

### Where values come from
- On customer login or signup (`/api/customer/login`, `/api/customer/signup`) the backend returns:
  - `token` (JWT)
  - `customer.api_key` (API key nested under `customer`)
- The app persists both values and attaches them on subsequent requests.
- SDK login (`/sdk/auth/login`) also returns an API key for SDK endpoints.

## Key Classes
- `core/NetworkModule.kt`: Builds Retrofit/OkHttp and adds headers.
- `data/local/TokenStorage.kt`: Persists JWT and API key.
- `data/remote/ApiService.kt`: Retrofit interface for auth, customer, and SDK endpoints.
- `domain/repository/AuthRepository.kt`: Login/Signup/SDK login/Profile/Logout logic, persists credentials.

## Building
```bash
./gradlew assembleDebug
```
APK output: `app/build/outputs/apk/debug/`

## Usage (Typical Flow)
1. Set `base_url` in `strings.xml` to your backend root (must end with `/`).
2. Run backend from `../krishna-licence-management-system`.
3. Launch the app.
4. Customer Login:
   - Call login with email/password.
   - App stores `token` and `customer.api_key`.
5. Call customer subscription APIs (e.g. request, current, history). Headers are sent automatically.
6. Logout clears both token and API key.

## Endpoints Used
- Auth
  - `POST /api/customer/login`
  - `POST /api/customer/signup`
  - `GET  /api/v1/profile`
  - `POST /sdk/auth/login`
- Customer Subscriptions (requires `X-API-Key`)
  - `POST /api/v1/subscriptions/request`
  - `GET  /api/v1/subscriptions/current`
  - `PUT  /api/v1/subscriptions/deactivate`
  - `GET  /api/v1/subscriptions/my-subscriptions`
- SDK Subscriptions (requires `X-API-Key`)
  - `GET  /sdk/v1/subscription`
  - `POST /sdk/v1/subscription/request`
  - `PUT  /sdk/v1/subscription/deactivate`
  - `GET  /sdk/v1/subscription/history`

## Troubleshooting
- Error: `{ "error": "API key required" }`
  - Ensure you have successfully logged in as a customer first.
  - The API key is read from either `auth.api_key` or `auth.customer.api_key` and stored.
  - Verify backend is reachable at `base_url`.
- Error: Unauthorized for `/api/v1/profile`
  - Ensure JWT token is present (login/signup returns `token`).

## Development Notes
- Moshi is used for JSON. Hilt for DI. Retrofit + OkHttp for networking.
- For different environments, consider multiple product flavors each overriding `base_url`.

## License
MIT
