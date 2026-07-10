# Enabling Firebase Cloud Messaging (FCM)

The broadcast push-notification feature is **fully implemented on all 3 sides**
(NestJS server, Android app, Angular admin site) and currently runs in **demo
mode**: every API works normally and broadcast history is stored, but the real
push delivery is skipped until you provide the Firebase keys following the
steps below (~10 minutes).

## Architecture

```
┌─────────────────┐   POST /api/admin/broadcast    ┌──────────────────┐
│  Admin Website   │ ─────────────────────────────▶ │                  │
│  (staff)         │                                │  NestJS Server   │──▶ FCM ──▶ 📱 devices
├─────────────────┤   POST /api/admin/broadcast    │                  │
│  Mobile App      │ ─────────────────────────────▶ │  · target=ALL    │
│  (Leader / CEO,  │                                │    → topic       │
│   role ADMIN)    │   POST /api/me/device-token    │    all-customers │
│                  │ ─────────────────────────────▶ │  · target=       │
│  Mobile App      │   (register token after login) │    SELECTED      │
│  (customer)      │                                │    → multicast   │
└─────────────────┘                                └──────────────────┘
```

- **Broadcast ALL**: sent through the FCM topic `all-customers`. Every device
  with the app installed (including guests who never sign in) subscribes to
  this topic on app startup — ideal for mass marketing.
- **Broadcast SELECTED**: multicast to the device tokens of the chosen users —
  tokens are registered with the server after sign-in and removed on sign-out.

## Step 1 — Create a Firebase project

1. Go to https://console.firebase.google.com → **Add project**
2. Pick a name (e.g. `lostnfound-g3`); Google Analytics can be disabled → **Create**

## Step 2 — Add the Android app

1. In the project → **Android** icon (Add app)
2. **Android package name**: `com.group3.lostnfoundapplication` (must match exactly)
3. Click **Register app** → **Download google-services.json**
4. Copy the file into the **`app/`** folder of this Android project:
   ```
   253EIET02801_Mobile_G3/app/google-services.json
   ```
5. Rebuild the app (`./gradlew assembleDebug`). Done — Gradle detects the file
   automatically and enables Firebase (without the file the app still builds
   and runs, with FCM disabled).

## Step 3 — Get the service-account key for the server

1. Firebase Console → ⚙️ **Project settings** → **Service accounts** tab
2. Click **Generate new private key** → download the JSON file
3. Rename it to `firebase-service-account.json` and place it in the server folder:
   ```
   WEB/final_project_advance_web/server/firebase-service-account.json
   ```
   (or put it anywhere and declare the path in `.env`:
   `FIREBASE_SERVICE_ACCOUNT_PATH=D:/path/to/file.json`)
4. **NEVER commit this file to git** — it is already listed in `.gitignore`:
   ```
   firebase-service-account.json
   ```
5. Restart the server. The log will show `FCM enabled (project: lostnfound-g3)`
   instead of `FCM disabled`.

## Step 4 — End-to-end test

1. Run the app on an emulator/phone and **sign in with a regular account** →
   the app registers its device token automatically (log tag `FcmUtils`).
2. Sign in to the **admin site** (`http://localhost:4200`) → **"Send Broadcast
   (FCM)"** menu → compose a title + message → choose *All customers* → **Send**.
3. The notification appears on the device (even with the app in the background).
4. Try *Selected customers* → tick the user signed in on the device → send →
   only that device receives it.
5. On the app, sign in with an **ADMIN** account (`admin@lostfound.com`) → open
   the drawer → **"Send Broadcast"** → send from mobile (for Leaders/CEOs).

## API reference

| Endpoint | Access | Purpose |
|---|---|---|
| `POST /api/me/device-token` | Signed-in user | App registers its FCM token `{token, platform}` |
| `DELETE /api/me/device-token` | Signed-in user | Remove the token on logout |
| `POST /api/admin/broadcast` | ADMIN | `{title, message, target: "ALL"\|"SELECTED", userIds?, sentFrom?}` |
| `GET /api/admin/broadcast/users` | ADMIN | Customer list + device counts |
| `GET /api/admin/broadcast/history` | ADMIN | 50 most recent broadcasts |

While no Firebase key is configured, `POST /api/admin/broadcast` still returns
`success: true` but with `data.fcmEnabled: false` — the UI shows a "demo mode"
warning.

## Android 13+ note

The app requests the `POST_NOTIFICATIONS` runtime permission the first time
MainActivity opens — the user must tap **Allow** for notifications to appear.
