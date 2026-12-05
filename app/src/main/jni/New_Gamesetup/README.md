# Aimbot Setup README

Is project mein 3 files ka kaam hai: `EnemyData.h`, `MoneyHack.h`, `Aimbot.h`.
Sab kuch dump.cs se bharna hai. 32-bit aur 64-bit ke offsets alag hote hain.

---

## Step 1: `EnemyData.h` (naya file, kuch bharna nahi)

Is file mein enemy list (`g_Enemies`) aur uska mutex hai. Bas project mein rakho.
`Vector3.h` isse pehle include honi chahiye.

---

## Step 2: `MoneyHack.h` (enemy Update offset)

### 2a. Enemy Update ka RVA badlo

dump.cs mein enemy class ka `Update()` dhundo aur RVA copy karo.
Is game ka enemy `Update` pehle se ye hai:

```cpp
#define AK_UPDATE_32_LIT "0x37C73D4"
// #define AK_UPDATE_64_LIT "0x???????"
```

- 32-bit ka RVA `AK_UPDATE_32_LIT` mein jata hai.
- 64-bit ka RVA `AK_UPDATE_64_LIT` mein jata hai (comment hatao).
- Agar RVA dump se match karta hai to kuch badalne ki zaroorat nahi.

Ye 3 function pointers is hook se **pehle** declare aur set honi chahiye:

```cpp
inline bool  (*e_IsDead)(void *) = nullptr;
inline void *(*e_GetTf)(void *)  = nullptr;
inline float (*e_HpPct)(void *)  = nullptr;

inline void SetupEnemyFns() {
    auto E = new LoadClass(OBFUSCATE("WalkingZombie"), OBFUSCATE("ENEMY_CLASS_NAAM"));
    if (!E->thisclass) { NotifyMissing("Enemy class"); return; }
    e_IsDead = (bool  (*)(void *)) E->GetMethodOffsetByName(OBFUSCATE("get_IsDead"), 0);
    e_GetTf  = (void *(*)(void *)) E->GetMethodOffsetByName(OBFUSCATE("get_Transform"), 0);
    e_HpPct  = (float (*)(void *)) E->GetMethodOffsetByName(OBFUSCATE("get_HealthPercentage"), 0);
}
```

`ENEMY_CLASS_NAAM` dump.cs mein us class ka naam hai jisme `get_IsDead` aur `Update` hain.

### 2c. `getAddr::` ke 4 addresses bharo (StructESP.h)

Ye game ke dump se lo. Agar koi 0 raha to position `(0,0,0)` aayegi.

| Variable | dump.cs mein dhundo |
|---|---|
| `getAddr::Camera` | `Camera.get_main` |
| `getAddr::Transform` | `Component.get_transform` |
| `getAddr::Position` | `Transform.get_position_Injected` |
| `getAddr::WorldTScrn` | `Camera.WorldToScreenPoint_Injected` |

---

## Step 3: `Aimbot.h` (player class aur update)

File ke upar sirf ye bharna hai:

### FILL 1: player class

```cpp
#define AIM_PLAYER_NS     "WalkingZombie"
#define AIM_PLAYER_CLASS  "PLAYER_CLASS_NAAM"
```

### FILL 2: player Update RVA

```cpp
#define AIM_UPDATE_32_LIT "0x......."
// #define AIM_UPDATE_64_LIT "0x......."
```

Player class ka `Update()` ya `LateUpdate()` dhundo. Jis arch ka RVA nahi hai, uski line comment rehne do.

### FILL 3: aim mode

```cpp
#define AIM_MODE 1
```

- `1` = player ka Transform rotation set hota hai. Pehle yahi try karo.
- `2` = aim field mein angle likhna. `AIM_FIELD_NAME` bharo aur `WriteAimField()` mein type check karo.

---

## Step 4: `main.cpp`

### Include order

```cpp
#include "Includes.h"
#include "Includes/Logger.h"
#include "Includes/obfuscate.h"
#include "Includes/Utils.h"
#include "Includes/Macros.h"
#include "Includes/Vector2.h"
#include "Includes/Vector3.h"
#include "Includes/Color.h"

#include "AutoHook.h"
#include "StructESP.h"
#include "ESP/ESP.h"
#include "MissingNotifier.h"

#include "EnemyData.h"      // MoneyHack.h se PEHLE
#include "MoneyHack.h"
#include "Aimbot.h"         // sabse last
```

### Hack thread mein calls

```cpp
SetupMoneyStatus();
SetupEnemyFns();      // enemy_update_hook se pehle
SetupAutoKillHook();
SetupAimbot();        // AutoKill ke baad
```

### Menu

`GetFeatureList()` mein:

```cpp
OBFUSCATE("Category_Aimbot"),
OBFUSCATE("2_Toggle_Aimbot"),
OBFUSCATE("3_SeekBar_Range_5_100"),
OBFUSCATE("4_SeekBar_Height_0_3"),
```

`Changes()` mein:

```cpp
case 2: Aimbot    = boolean;        break;
case 3: AimRange  = (float) value;  break;
case 4: AimHeight = (float) value;  break;
```

(Case numbers apne existing features ke hisab se adjust karo.)

---

## Checklist

- [ ] `EnemyData.h` project mein add kiya
- [ ] `AK_UPDATE_32_LIT` / `AK_UPDATE_64_LIT` dump se match karta hai
- [ ] `enemy_update_hook` ab `g_Enemies` bharta hai
- [ ] `SetupEnemyFns()` mein enemy class ka sahi naam
- [ ] `getAddr::` ke 4 addresses bhare
- [ ] `AIM_PLAYER_CLASS` aur `AIM_UPDATE_32_LIT` bhare
- [ ] Include order sahi hai
- [ ] `SetupEnemyFns()` aur `SetupAimbot()` hack thread mein call hue

---

## Debug (logcat)

| Log | Matlab |
|---|---|
| `AutoKill hook OK` | Enemy Update hook laga |
| `Aimbot hook OK` | Player Update hook laga |
| `NOT FOUND: ...` (screen par) | Class ya method naam galat |
| `g_Enemies.size() == 0` | Enemy hook nahi laga ya offset galat |
| Position `0,0,0` | `getAddr::` ke addresses 0 hain |
| Aimbot on par player nahi ghumta | `AIM_MODE 2` try karo ya `LateUpdate` hook karo |

## Notes

- Game update ke baad RVAs dobara check karo.
- Ye offline/single-player testing ke liye hai. Online games mein aise mods se account ban ho sakta hai.
