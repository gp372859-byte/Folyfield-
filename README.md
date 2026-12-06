# Polyfield. Mod Menu

A floating mod menu for a Unity (IL2CPP) Android game. Java overlay menu + native C++ hooks, with a key login screen.

> ⚠️ **Disclaimer:** This project is for **educational and offline/single-player use only**. Modifying a game can break its Terms of Service and may get your account banned. Do not use it to cheat other real players. You use it at your own risk. This project is not affiliated with or endorsed by the game's developers.

---

## 📸 Screenshots

<p align="center">
  <img src="https://github.com/gp372859-byte/Key/blob/main/Screenshot_20261205-211951.png" width="260" alt="Login screen">
  <img src="https://github.com/gp372859-byte/Key/blob/main/Screenshot_20261205-212623.png" width="260" alt="Mod menu">
  <img src="https://github.com/gp372859-byte/Key/blob/main/Screenshot_20261205-212515.png" width="260" alt="FOV circle">
</p>

---

## ✨ Features

**Login**
- Animated key login panel; features appear only after a valid key is entered
- Key is stored as a SHA-256 hash (not plain text) and remembered after the first login

**Money / Stats**
- Unlimited Gold, Silver, XP, Karma, Gas and Money (getter patches)

**Player**
- Speed hack (field write)

**Aimbot**
- FOV circle with adjustable size
- Aim bone: Head / Chest / Hips
- Adjustable range and aim height
- Picks the nearest enemy inside the FOV circle
- Skips dead enemies using the enemy health field

**Other**
- Auto Kill
- On-screen "NOT FOUND" notifier when an offset or method cannot be resolved
- Menu settings are saved between sessions

> Feature availability depends on the game version and on the offsets you fill in.

---

## 📱 Supported

| Item | Status |
|---|---|
| Android | 6.0+ (overlay permission required) |
| Architecture | **ARM32 (armeabi-v7a)** supported. ARM64 needs its own offsets |
| Unity | IL2CPP builds |

---

## 🛠️ Build

**Requirements:** Android NDK, an Android project with the Java menu sources, and the game's IL2CPP dump (`dump.cs`, for example from Il2CppDumper).

1. Clone the repo.
2. Fill in the offsets for your game version (see below).
3. Build the native library:
   ```bash
   ndk-build
   ```
4. Build/package the Java side (`Menu.java`, `Login.java`) with your project, then sign and install.

> Make sure the file name in `Android.mk` matches the real source file name exactly (`main.cpp` vs `Main.cpp`). Linux builds are case-sensitive.

---

## 🔧 Updating offsets

Offsets change with every game update, and 32-bit and 64-bit values are different. Use `dump.cs` to find them:

| What | Where to look |
|---|---|
| Method hook (e.g. `Update`, `FireBullet`, kill method) | `// RVA: 0x...` above the method |
| Field write/read (e.g. speed, health) | `// 0x..` after the field |

Rules of thumb:
- **Hook = method RVA.** A field offset is not an address you can hook.
- A method that takes `this` needs a real instance of its class (the code captures one from that class's `Update` hook).
- If an offset is `0x0` or commented out, that feature is skipped, and the notifier shows `NOT FOUND`.

---

## 🔑 Login key

The key is not stored in code, only its hash. To set your own key:

```bash
echo -n "YOUR-KEY" | sha256sum
```

Put the resulting hash into `VALID_KEY_HASHES` in `Login.java`.

> **Note:** This is a local check. Anyone who decompiles the APK can bypass it. For real protection, verify keys on a server.

---

## 🗂️ Project layout

```
.
├── jni/
│   ├── main.cpp            # JNI, hooks, menu feature list
│   ├── MoneyHack.h         # money patches, speed, auto kill
│   ├── Aimbot.h            # aimbot + FOV circle
│   ├── EnemyData.h         # enemy list + dead check
│   ├── MissingNotifier.h   # "NOT FOUND" on-screen messages
│   ├── Android.mk
│   └── Application.mk
└── java/
    ├── Menu.java           # floating menu
    └── Login.java          # key login panel
```

---

## ❓ Troubleshooting

| Problem | Fix |
|---|---|
| Game crashes on start | Wrong hook offset or wrong architecture offsets |
| `NOT FOUND: ...` on screen | That method/class was not found, check the name/offset in `dump.cs` |
| Aim goes to the wrong side | Swap yaw/pitch order or flip the pitch sign in `WriteAimField` |
| Aim stays on a dead enemy | Fill the enemy health field offset in `EnemyData.h` |
| FOV circle off-center | Adjust the center offset values in `Aimbot.h` |
| Menu doesn't show | Overlay permission not granted |

---

## 🙏 Credits

This project is built on top of **[LGLTeam/Android-Mod-Menu](https://github.com/LGLTeam/Android-Mod-Menu)** (floating mod menu template for IL2CPP / native Android games). Thanks to the people whose work that template is based on:

- [Octowolve / Escanor](https://github.com/z3r0Sec/Substrate-Template-With-Mod-Menu): mod menu and hooking
- [VanHoevenTR](https://github.com/LGLTeam/VanHoevenTR_Android_Mod_Menu): mod menu
- [MrIkso](https://github.com/MrIkso/FloatingModMenu): first mod menu template
- [MJx0 (Ruit)](https://github.com/MJx0/KittyMemory): KittyMemory
- [Rprop](https://github.com/Rprop/And64InlineHook): And64InlineHook

Some JNI helper code (dialog / toast / overlay permission) comes from [MrDarkRXx/DarkMod-Floating](https://github.com/MrDarkRXx/DarkMod-Floating).

Added in this project: key login panel, money/speed/aimbot/auto-kill features, enemy health check and the missing-offset notifier.

Modded by **Raj Vishvakarma** · [YouTube](https://youtube.com/@sarthibroayd)

## 📄 License

**GNU General Public License v3.0**, same as the base project. If you share this project (source or built APK), keep this license and make the source available. See [`LICENSE`](LICENSE).
