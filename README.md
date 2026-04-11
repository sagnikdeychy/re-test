# ♞ Lichess Mobile — Android Client

A native Android client for [lichess.org](https://lichess.org) that lets you play chess online using the Lichess Board API.

![Android](https://img.shields.io/badge/Android-26%2B-green?logo=android)
![Kotlin](https://img.shields.io/badge/Kotlin-1.9-blue?logo=kotlin)
![License](https://img.shields.io/badge/License-MIT-yellow)

---

## Features

- 🔐 **Secure token auth** — API token stored with AES-256 encryption  
- 🤖 **Play vs AI** — Levels 1–8, all time controls  
- ⚔️ **Challenge players** — Rated or casual, any time format  
- ⏱ **All time controls** — Bullet, Blitz, Rapid, Classical  
- ♟ **All variants** — Standard, Chess960, Crazyhouse, Antichess, Atomic, Horde, King of the Hill, Racing Kings, Three-check  
- 📡 **Live game streaming** — Real-time board updates via SSE  
- 💬 **In-game chat** — Message your opponent during play  
- 🔄 **Board flip** — Rotate board to your preferred view  

---

## Getting Started

### 1. Clone the repo

```bash
git clone https://github.com/your-username/lichess-android.git
cd lichess-android
```

### 2. Open in Android Studio

Open Android Studio → **Open** → select the `lichess-android` folder.

### 3. Get a Lichess API Token

1. Log in to [lichess.org](https://lichess.org)
2. Go to **Account → Preferences → API Access Tokens**
3. Click **Generate a personal token**
4. Enable these scopes:
   - ✅ Read preferences
   - ✅ Play games with the board API
   - ✅ Read incoming challenges
5. Copy the token (starts with `lip_`)

### 4. Build & Run

```bash
./gradlew assembleDebug
```

Or press ▶ **Run** in Android Studio.

---

## Project Structure

```
app/src/main/
├── java/com/lichess/mobile/
│   ├── api/                    # Retrofit API service + OkHttp client
│   ├── auth/                   # Encrypted token storage
│   ├── data/
│   │   ├── model/              # Kotlin serialization data classes
│   │   └── repository/         # GameRepository with SSE streaming
│   └── ui/
│       ├── MainActivity.kt     # Navigation host
│       ├── login/              # Token login screen
│       ├── home/               # Home screen, game creation
│       └── game/               # Chess board, game activity
└── res/
    ├── layout/                 # XML layouts
    ├── navigation/             # NavGraph
    ├── values/                 # Colors, strings, themes
    └── drawable/               # Shape drawables
```

---

## GitHub Actions CI/CD

The workflow at `.github/workflows/build.yml` handles:

| Trigger | Jobs |
|---|---|
| Any push / PR | Lint + Unit tests |
| Push to `main` or `develop` | Debug APK |
| Push to `main` | Release APK |
| Tag `v*` | GitHub Release with APK attached |
| Manual dispatch | Choose debug or release |

### Release signing (optional)

Add these secrets to your GitHub repository:

| Secret | Description |
|---|---|
| `KEYSTORE_BASE64` | Base64-encoded `.jks` keystore file |
| `KEY_ALIAS` | Key alias in the keystore |
| `KEY_PASSWORD` | Key password |
| `STORE_PASSWORD` | Keystore password |

Generate a keystore:
```bash
keytool -genkey -v -keystore release.keystore \
  -alias lichess-key -keyalg RSA -keysize 2048 -validity 10000

# Then encode it:
base64 -i release.keystore | pbcopy  # macOS
base64 release.keystore | xclip      # Linux
```

---

## Tech Stack

| Library | Purpose |
|---|---|
| Kotlin 1.9 | Language |
| Retrofit 2 + OkHttp 4 | HTTP client |
| kotlinx.serialization | JSON parsing |
| OkHttp SSE | Real-time game streaming |
| AndroidX Security Crypto | Encrypted token storage |
| AndroidX Navigation | Fragment navigation |
| Material Components 3 | UI components |
| Lifecycle ViewModel + LiveData | State management |

---

## Notes

- Uses the [Lichess Board API](https://lichess.org/api#tag/Board) — no WebSocket, pure HTTPS + SSE
- Chess move validation is handled server-side by Lichess
- For full FEN reconstruction from move lists, integrate [bhlangonijr/chesslib](https://github.com/bhlangonijr/chesslib) as a dependency

---

## License

MIT License — see [LICENSE](LICENSE) file.
