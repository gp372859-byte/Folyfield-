# Naye Game Mein Lagane Ki Guide

Ye mod sirf **Unity IL2CPP** games mein chalta hai (`libil2cpp.so` + `global-metadata.dat`).
Unity Mono, Unreal, Cocos, Godot mein nahi chalega.
Jin games mein libil2cpp ya metadata encrypted/protected ho, wahan dump nahi milega.

Ye guide is project ki files ke hisaab se hai: `main.cpp`, `MoneyHack.h`, `Aimbot.h`,
`StructESP.h`, `EnemyData.h`.

---

## Step 0: Pehle ye cheezein taiyar karo

1. Game ka APK lo aur `lib/arm64-v8a/` ya `lib/armeabi-v7a/` mein `libil2cpp.so` dekho.
2. **Il2CppDumper** chalao (`libil2cpp.so` + `global-metadata.dat`), isse `dump.cs` banta hai.
3. Jis arch ke liye mod bana rahe ho (32 ya 64-bit), usi arch ki `libil2cpp.so` se dump lo.
   32 aur 64-bit ke RVAs alag hote hain.
4. `Application.mk` mein `APP_ABI` game ke arch ke hisaab se rakho
   (`armeabi-v7a` = 32-bit, `arm64-v8a` = 64-bit).

---

## Step 1: Dump se ye list banao

dump.cs mein search karke ye sab likh lo:

| # | Kya chahiye | Kahan dhundna hai |
|---|---|---|
| 1 | Enemy class ka **namespace** aur **naam** | Jis class mein `Update` aur `IsDead` ho |
| 2 | Enemy `Update` ka RVA | Us class mein `void Update()` |
| 3 | Enemy dead/alive method | `get_IsDead`, `get_IsAlive`, `Dead`, `Alive` |
| 4 | Enemy kill method (Auto Kill ke liye) | `InstaKill`, `Kill`, `Die`, `Death` |
| 5 | Player class ka naam aur `Update` RVA | Jis class ko aap control karte ho |
| 6 | Money/XP wali class aur getters | `get_Gold`, `get_Coins`, `get_Xp`... |
| 7 | Speed getter ka RVA | `get_Speed`, `get_MoveSpeed`... |
| 8 | Getter ka **return type** | `int`, `float`, `long` (hex patch isi se chunna hai) |

Har RVA ke saath arch (32/64) likh lo.

---

## Step 2: `main.cpp` mein badlo

### 2a. Enemy class

```cpp
auto PlayerEntity = new LoadClass("DProject", OBFUSCATE("ZombieBase"));
```
`"DProject"` aur `"ZombieBase"` ki jagah naye game ka namespace aur class naam.
Agar class ka namespace khali hai to `""` likho.

### 2b. Dead/alive method

```cpp
DWORD IsAliveOff = PlayerEntity->GetMethodOffsetByName(OBFUSCATE("get_IsDead"), 0);
```
- Naye game mein `get_IsDead` hai to kuch mat badlo.
- Agar `get_IsAlive` hai, to naam badlo **aur** `SafeIsDead` mein `!` lagao:

```cpp
bool SafeIsDead(void *player) {
    if (player == nullptr || get_IsAlive == nullptr) return false;
    return !get_IsAlive(player);   // sirf tab jab method "IsAlive" ho
}
```

### 2c. Update / OnDestroy

```cpp
DWORD UpDate    = PlayerEntity->GetMethodOffsetByName(OBFUSCATE("LateUpdate"), 0);
DWORD OnDestroy = PlayerEntity->GetMethodOffsetByName(OBFUSCATE("OnDestroy"), 0);
```
- Naam dump ke hisaab se rakho (`Update`, `LateUpdate`, `FixedUpdate`).
- `OnDestroy` na mile to koi baat nahi, wo optional hai. Pooling wale games mein
  enemy destroy nahi hote, sirf disable hote hain.

### 2d. Unity ke addresses

`getAddr::Position`, `Transform`, `WorldTScrn`, `Camera` runtime pe naam se milte hain
(`get_position_Injected`, `get_transform`, `WorldToScreenPoint_Injected`, `get_main`).
Naye game mein agar `NOT FOUND: Transform.get_position_Injected` jaisa aaye, to dump mein
dekho ki Unity version purana hai ya naya:

- Purane Unity mein `get_position_Injected` nahi hota, seedha `get_position` hota hai
  (return `Vector3`, injected nahi). Phir `StructESP.h` mein function signature badalni padegi.
- Parameter count (`GetMethodOffsetByName(name, N)`) dump ke hisaab se check karo.

---

## Step 3: `MoneyHack.h` mein badlo

### 3a. Enemy class aur dead method (`SetupEnemyFns`)

```cpp
auto E = new LoadClass(OBFUSCATE("DProject"), OBFUSCATE("ZombieBase"));
e_IsDead = ... GetMethodOffsetByName(OBFUSCATE("get_IsDead"), 0);
```
Namespace, class aur method naam naye game ke. `get_IsAlive` ho to `s.dead = !e_IsDead(enemy);`.

### 3b. Auto Kill ke RVAs

```cpp
#define AK_KILL_32_LIT   "0x37C894C"     // InstaKill / Kill / Die
#define AK_UPDATE_32_LIT "0x37C73D4"     // enemy Update
// #define AK_KILL_64_LIT   "0x???????"
// #define AK_UPDATE_64_LIT "0x???????"
```
- Naye game ke RVAs daalo.
- Jis arch ka RVA nahi hai, uski line comment rakho, to wo feature skip hoga.
- Kill method ka RVA galat daala to Auto Kill on karte hi crash hoga. Dobara check karo.

### 3c. Money

```cpp
new LoadClass(OBFUSCATE("WalkingZombie"), OBFUSCATE("CPlayerInfo"));
resolve(OBFUSCATE("get_Xp"), DP_Xp, "get_Xp");
...
```
Class aur getter ke naam naye game ke. Zaroorat na ho to extra `resolve` hata do.

**Hex patch return type ke hisaab se chuno:**

| Getter ka return | 32-bit hex | 64-bit hex |
|---|---|---|
| `int` | `HEX_ARM32` | `HEX_ARM64` |
| `float` | `HEX_ARM32_FLOAT` | (float ke liye alag hex chahiye) |
| `long` | `HEX_ARM32_LONG` | (long ke liye alag hex chahiye) |

Galat type ka hex lagane se value galat aati hai ya game bigadta hai.

### 3d. Speed

```cpp
#define SPEED_OFF_32_LIT "0x1D79748"
// #define SPEED_OFF_64_LIT "0x???????"
```
Naye game ka speed getter RVA. Return type `float` hona chahiye.

---

## Step 4: `Aimbot.h` mein badlo

```cpp
#define AIM_PLAYER_NS     "WalkingZombie"
#define AIM_PLAYER_CLASS  "FILL_PLAYER_CLASS"
#define AIM_UPDATE_32_LIT "0x0000000"      // uncomment tab karo jab asli RVA mil jaye
#define AIM_MODE 1
```
- Player class aur Update RVA naye game ke.
- `AIM_MODE 1` = Transform rotation. Player na ghume to `AIM_MODE 2` aur `AIM_FIELD_NAME`
  (`lookDir`, `aimDir`...) bharo.
- Top-down game mein ye distance se target chunta hai. FPS/3D game mein screen-FOV
  wala tareeka behtar hota hai, wo alag se jodna padega.

---

## Step 5: `StructESP.h` ke hardcoded offsets

`Getname`, `GetPlayerHealth`, `GetPlayerMaxHealth` mein `0x149`, `0x129` jaise hardcoded
offsets hain jo ek purane game ke the. Naye game mein **ye galat honge**.
- ESP Name use nahi karte to is function ko ignore karo.
- Use karna ho to dump se field offset lo, ya `GetFieldOffset("fieldName")` runtime pe.
- `kMonoEye` (4) se boxes galat dikhein to 2 try karo.

---

## Step 6: Build ke baad test (logcat)

| Log / screen par | Matlab |
|---|---|
| `AutoKill hook OK` | Enemy Update hook laga |
| `Aimbot hook OK` | Player Update hook laga |
| `NOT FOUND: ...` (screen par) | Class ya method naam galat |
| ESP mein kuch nahi | Pehle dead/alive ulta to nahi (Step 2b), phir `getAddr::` check karo |
| Game crash | RVA galat, ya 32/64-bit ka mismatch, ya hex patch ka type galat |

Crash aaye to ek-ek feature band karke dhundo: pehle sirf ESP, phir Money, phir Auto Kill,
phir Aimbot.

---

## Checklist

- [ ] Game Unity IL2CPP hai
- [ ] `dump.cs` usi arch ki lib se bana hai jo mod ka `APP_ABI` hai
- [ ] `main.cpp`: enemy namespace/class, dead method, Update naam badle
- [ ] `MoneyHack.h`: `SetupEnemyFns`, `AK_*` RVAs, money class/getters, speed RVA badle
- [ ] Hex patch return type se match karta hai
- [ ] `Aimbot.h`: player class aur Update RVA bhare
- [ ] `StructESP.h` ke purane offsets use nahi ho rahe
- [ ] Jis arch ka RVA nahi hai, uski `#define` comment hai
- [ ] Build ke baad logcat mein sab hooks `OK` aaye

---

## Yaad rakhne wali baatein

- Game update aane par RVAs badal jate hain. Runtime lookup (`LoadClass` + naam) update ke baad
  bhi chalta hai, par `#define` wale RVAs dobara check karne padte hain.
- Online/multiplayer games mein aise mods se account ban ho sakta hai. Offline ya
  single-player testing ke liye hi use karo.
