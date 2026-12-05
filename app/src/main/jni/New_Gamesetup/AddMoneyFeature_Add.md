# MoneyHack.h mein naya "Unlimited" feature jodna

Example: Unlimited Gems. `Gems` / `get_Gems` ki jagah apna naam rakho.

## Pehle dump.cs mein dekho
`CPlayerInfo` class mein getter ka exact naam aur return type:

| Return type | Hex (32-bit) |
|---|---|
| int   | `HEX_ARM32` |
| float | `HEX_ARM32_FLOAT` |
| long  | `HEX_ARM32_LONG` |

Type galat hua to value kharab hogi ya kaam nahi karega.

## MoneyHack.h

**1.** `DP_Gas` wali line ke neeche:
```cpp
inline DualPatch DP_Gems = { 0x0, 0x0, HEX_ARM32, HEX_ARM64 };
```

**2.** `SetGas(...)` wali line ke neeche:
```cpp
inline void SetGems(bool enable) { if (!SafePatchDual("libil2cpp.so", DP_Gems, enable)) LOGD("Gems patch skipped/failed"); }
```

**3.** `SetupMoneyStatus()` ke andar, `resolve(OBFUSCATE("get_Karma"), ...)` ke neeche:
```cpp
resolve(OBFUSCATE("get_Gems"), DP_Gems, "get_Gems");
```

## main.cpp

**4.** `GetFeatureList()` mein, `304_Toggle_Unlimited Gas` ke neeche:
```cpp
OBFUSCATE("305_Toggle_Unlimited Gems"),
```

**5.** `Changes()` mein, `case 304: SetGas(boolean); break;` ke neeche:
```cpp
case 305: SetGems(boolean); break;
```
