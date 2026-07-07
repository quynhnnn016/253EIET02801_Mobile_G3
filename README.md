# Lost & Found — Android App

Native Android client (Java) for the Lost & Found platform: post/browse lost & found
items, auto-matching between LOST/FOUND posts, claim & QR handover flow, in-app chat
(REST + Socket.IO realtime), notifications, and subscription tiers (FREE/PRO/PREMIUM).

Backend: [`web2/server`](../web2/server) (NestJS + MongoDB). This app talks to it over
a REST API prefixed at `/api`; see [README_API.md](README_API.md) for the Retrofit
client conventions and endpoint examples.

## Tech stack

- Java, single-module Gradle (Kotlin DSL) app, `minSdk 26` / `targetSdk` & `compileSdk 36`
- **UI**: Fragments + `BottomNavigationView` (show/hide, no recreation) hosted in a
  single `MainActivity`, Material Components, `ViewPager2` + `TabLayout` for the
  Profile screen
- **Networking**: Retrofit2 + Gson, OkHttp interceptor that auto-attaches the stored
  JWT as `Authorization: Bearer <token>`
- **Realtime**: Socket.IO client (chat)
- **Images**: Glide
- **QR**: ZXing Android Embedded (claim handover flow)

## Project structure

```
app/src/main/java/com/group3/lostnfoundapplication/
├── MainActivity.java      # Drawer + bottom nav shell hosting the tab fragments
├── fragments/             # Home, Chat, Manage (My Posts/Claims), Matching, Profile, Subscription, Orders
├── activities/            # Post detail/create/edit, claim & QR handover, chat detail,
│                           # login/register, subscription + mock payment, etc.
├── adapters/               # RecyclerView adapters
├── models/                 # DTOs mirroring the backend's JSON shapes
├── network/                # ApiClient (Retrofit singleton), ApiService, SocketManager
└── utils/                  # SessionManager (JWT + cached profile), CategoryUtils, etc.
```

## Prerequisites

- Android Studio (Ladybug or newer) with an SDK Platform matching `compileSdk 36`
- JDK 17 (bundled with recent Android Studio)
- The backend server running — see [`web2/server`'s setup](../web2/server) (needs its
  own `.env` with `MONGO_URI`, `JWT_SECRET`, etc.)

## Setup

1. Open the project root in Android Studio and let Gradle sync.
2. Create `local.properties` in the project root if it doesn't exist (Android Studio
   usually generates the `sdk.dir` line automatically):
   ```properties
   sdk.dir=/path/to/Android/Sdk
   api.local_ip=192.168.1.X
   ```
   `api.local_ip` should be your computer's LAN IP (the one running the backend
   server) — see `local.properties.example`. It's only used when running on a
   **physical device**; an emulator always reaches the host machine via
   `10.0.2.2` automatically ([`ApiClient.java`](app/src/main/java/com/group3/lostnfoundapplication/network/ApiClient.java)
   detects the emulator and skips this). If you omit `api.local_ip`, Gradle falls
   back to auto-detecting your machine's LAN IP at build time (see `app/build.gradle.kts`).
   This file is git-ignored — each teammate sets their own IP.
3. Start the backend (`cd web2/server && npm run start:prod`, or `npm run start` for
   hot-reload) so it's listening on port 3000.
4. Run the app on an emulator or a physical device **on the same Wi-Fi network** as
   the backend.

## Build

```bash
./gradlew assembleDebug     # debug APK -> app/build/outputs/apk/debug/
./gradlew installDebug      # build + install on a connected device/emulator
```

## Notes on demo/mock behavior

A few flows are intentionally mocked for demo purposes when the backend is
unreachable or an endpoint isn't implemented yet:

- **Home feed**: falls back to hardcoded sample posts and shows a "demo mode" toast
  if the network call fails (see `HomeFragment.handleNetworkFailure`).
- **Orders tab**: fully local/mock (`OrderStore`), not backed by a real orders API.
- **Subscription upgrade**: `MockPaymentBottomSheet` collects fake card details and
  calls `POST /subscriptions/upgrade`; if that's unreachable or returns 404, it mocks
  a successful upgrade and persists the tier on-device via `SessionManager` so the UI
  still reflects it.

## Related

- [`web2/client-site`](../web2/client-site) — Angular web client for the same backend
- [`web2/admin-site`](../web2/admin-site) — Angular admin dashboard
- [README_API.md](README_API.md) — Retrofit client usage & endpoint reference
