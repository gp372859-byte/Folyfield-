#pragma once
#include "Includes.h"
#include "Includes/Logger.h"
#include "Includes/Macros.h"
#include "KittyMemory/MemoryPatch.h"
#include "MissingNotifier.h"
#include <string>
#include <cstring>
#include <dlfcn.h>

// ============================================================
// IMPORTANT
// 32-bit aur 64-bit offsets ALAG hote hain (Il2CppDumper se alag-alag lo).
// Jis arch ka offset nahi hai, uska #define comment kar do -> feature skip.
// ============================================================

// ============================================================
// ARCHITECTURE: compile time (dlopen/dlsym har frame chalane ki zaroorat nahi)
// Application.mk ka APP_ABI hi decide karta hai.
// ============================================================
#if defined(__aarch64__)
  #define IS_64BIT 1
#else
  #define IS_64BIT 0
#endif

inline bool Is64BitBinary(const char * /*libName*/) { return IS_64BIT; }

// GetMethodOffsetByName kabhi absolute address deta hai, kabhi offset.
// Dono case handle: agar value base se bada hai to base minus kar do.
inline uintptr_t ToLibOffset(const char *libName, uintptr_t value) {
    uintptr_t base = (uintptr_t) getAbsoluteAddress(libName, 0);
    if (base != 0 && value >= base) return value - base;
    return value;
}

// ============================================================
// DUAL ARCH PATCH STRUCT (patch object persistent hai)
// ============================================================
struct DualPatch {
    uintptr_t offset32;   // 0x0 = skip
    uintptr_t offset64;   // 0x0 = skip
    const char *hex32;
    const char *hex64;
    MemoryPatch patch;    // ek baar banta hai, taaki Restore() asli bytes wapas kare
    bool created = false;
};

inline std::string MoneyStatus = "Money Hack:\n";
inline bool MoneySetupDone = false;

// ============================================================
// SAFE PATCH
// ============================================================
inline bool SafePatchDual(const char *libName, DualPatch &dp, bool enable) {
    if (!MoneySetupDone) {
        LOGD("Money setup not finished yet, skipping");
        return false;
    }

    uintptr_t offset = IS_64BIT ? dp.offset64 : dp.offset32;
    const char *hexBytes = IS_64BIT ? dp.hex64 : dp.hex32;

    if (offset == 0 || hexBytes == nullptr) {
        LOGD("offset/hex not provided for this arch, skipping");
        return false;
    }

    if (!dp.created) {
        void *addr = (void *) getAbsoluteAddress(libName, offset);
        if (addr == nullptr || (uintptr_t) addr < 0x1000) {
            LOGD("Bad address for offset 0x%lX", (unsigned long) offset);
            return false;
        }

        dp.patch = MemoryPatch::createWithHex(libName, offset, hexBytes);
        if (!dp.patch.isValid()) {
            LOGD("Invalid patch at 0x%lX", (unsigned long) offset);
            return false;
        }
        dp.created = true;   // original bytes yahin save hote hain
    }

    return enable ? dp.patch.Modify() : dp.patch.Restore();
}

// ============================================================
// UNLIMITED MONEY
// ============================================================
// ARM32: movw r0,#0xC9FF ; movt r0,#0x3B9A ; bx lr   -> return 999999999
static const char *HEX_ARM32 = "FF 09 0C E3 9A 0B 43 E3 1E FF 2F E1";

// ARM64: movz w0,#0xC9FF ; movk w0,#0x3B9A,lsl 16 ; ret -> return 999999999
// (pehle wala "MOV W0,#0" 0 return karta tha, yani paisa 0 ho jata)
static const char *HEX_ARM64 = "E0 3F 99 52 40 73 A7 72 C0 03 5F D6";

// ARM32 variants, pick by the getter's RETURN TYPE (check dump.cs):
//  int   -> HEX_ARM32        returns 999999999
//  float -> HEX_ARM32_FLOAT  returns 1000000.0f (the int hex above would return
//                            0.0047 as a float, i.e. nearly empty gas!)
//  long  -> HEX_ARM32_LONG   returns 999999999 in r0 and 0 in r1
// The float hex also works for an int getter (returns a huge number).
static const char *HEX_ARM32_FLOAT = "00 04 02 E3 74 09 44 E3 1E FF 2F E1";
static const char *HEX_ARM32_LONG  = "FF 09 0C E3 9A 0B 43 E3 00 10 A0 E3 1E FF 2F E1";

// These are only the fallback; SetupMoneyStatus overwrites them with the
// runtime lookup. NOTE: Karma's offset is unchanged from the old build while the
// others moved - probably stale, re-check it in the new dump.
inline DualPatch DP_Gold   = { 0x1333A50, 0x0, HEX_ARM32, HEX_ARM64 };
inline DualPatch DP_Silver = { 0x13296D8, 0x0, HEX_ARM32, HEX_ARM64 };
inline DualPatch DP_Xp     = { 0x334B6DC, 0x0, HEX_ARM32, HEX_ARM64 };
inline DualPatch DP_Karma  = { 0x3348A40, 0x0, HEX_ARM32, HEX_ARM64 };
inline DualPatch DP_Gas    = { 0x334E430, 0x0, HEX_ARM32_FLOAT, HEX_ARM64 };
inline DualPatch DP_Money = { 0x0, 0x0, HEX_ARM32, HEX_ARM64 };

inline void SetGold(bool enable)   { if (!SafePatchDual("libil2cpp.so", DP_Gold,   enable)) LOGD("Gold patch skipped/failed"); }
inline void SetSilver(bool enable) { if (!SafePatchDual("libil2cpp.so", DP_Silver, enable)) LOGD("Silver patch skipped/failed"); }
inline void SetXp(bool enable)     { if (!SafePatchDual("libil2cpp.so", DP_Xp,     enable)) LOGD("XP patch skipped/failed"); }
inline void SetKarma(bool enable)  { if (!SafePatchDual("libil2cpp.so", DP_Karma,  enable)) LOGD("Karma patch skipped/failed"); }
inline void SetGas(bool enable)    { if (!SafePatchDual("libil2cpp.so", DP_Gas,    enable)) LOGD("Gas patch skipped/failed"); }
inline void SetMoney(bool enable) { if (!SafePatchDual("libil2cpp.so", DP_Money, enable)) LOGD("Money patch skipped/failed"); }

// ============================================================
// SPEED HACK
// ============================================================
inline float Player_Speed = 0;   // menu (main.cpp case 500) isse set karta hai

// Speed ab field write se hota hai: PlayerControl + 0x80 (Aimbot.h ke
// player_update_hook mein). Alag hook nahi, isliye yahan kuch setup nahi.
inline void SetupSpeedHook() {
    LOGD("Speed: field write mode (Aimbot.h player_update_hook)");
}

// ============================================================
// AUTO KILL
// ============================================================
inline bool Auto_Kill = false;
inline void (*_instakill)(void *enemy) = nullptr;
inline void (*old_enemy_update)(void *enemy) = nullptr;

// Enemy class: DProject.ZombieBase (main.cpp mein bhi yahi hai)
inline bool (*e_IsDead)(void *) = nullptr;

inline void SetupEnemyFns() {
    auto E = new LoadClass(OBFUSCATE("DProject"), OBFUSCATE("ZombieBase"));
    if (E == nullptr || E->thisclass == nullptr) { NotifyMissing("ZombieBase"); return; }

    // GetMethodOffsetByName absolute address deta hai
    e_IsDead = (bool (*)(void *)) E->GetMethodOffsetByName(OBFUSCATE("get_IsDead"), 0);
  //  e_IsDead = (bool (*)(void *)) E->GetMethodOffsetByName(OBFUSCATE("get_IsAlive"), 0);
  //Ager get_alive Hai to uper wala comment Ker do 
    if (!e_IsDead) NotifyMissing("ZombieBase.get_IsDead");
}

// Game thread pe chalta hai. Enemy ka snapshot g_Enemies mein rakhta hai
// (Aimbot isi list se target chunta hai).
inline void enemy_update_hook(void *enemy) {
    if (enemy != NULL) {
        EnemySnap s;
        s.seen = std::chrono::steady_clock::now();
        s.dead = e_IsDead ? e_IsDead(enemy) : false;
        s.hp   = 1.0f;
        s.pos  = get_position(getTransform(enemy));   // null safe (StructESP.h)

        {
            std::lock_guard<std::mutex> lk(g_EnemyMutex);
            g_Enemies[enemy] = s;
        }

        if (Auto_Kill && _instakill && !s.dead) _instakill(enemy);
    }
    if (old_enemy_update) old_enemy_update(enemy);
}

// FILL: NpcControl ka kill/Die method RVA (32-bit). Jab tak na mile, comment rakho.
// #define AK_KILL_32_LIT   "0x0000000"
// #define AK_KILL_64_LIT   "0x???????"

#if IS_64BIT
  #ifdef AK_KILL_64_LIT
    #define AK_KILL_OFF AK_KILL_64_LIT
  #endif
#else
  #ifdef AK_KILL_32_LIT
    #define AK_KILL_OFF AK_KILL_32_LIT
  #endif
#endif

// Hook nahi lagta. Sirf kill function ka pointer set hota hai.
// Kill call main.cpp ke new_NpcControlUpdate se hota hai (ek hi enemy hook).
inline void SetupAutoKillHook() {
#ifdef AK_KILL_OFF
    void *killAddr = (void *) getAbsoluteAddress("libil2cpp.so", string2Offset(AK_KILL_OFF));
    if (killAddr == nullptr) { LOGD("AutoKill kill addr null, skip"); return; }
    _instakill = (void (*)(void *)) killAddr;
    LOGD("AutoKill ready");
#else
    LOGD("AutoKill offset not provided, skip");
#endif
}

// ============================================================
// MONEY STATUS SETUP
// ============================================================
inline void SetupMoneyStatus() {
    std::string status = "Money Hack:\n";

    auto PlayerInfo = new LoadClass(OBFUSCATE("WalkingZombie"), OBFUSCATE("CPlayerInfo"));
    if (PlayerInfo == nullptr || PlayerInfo->thisclass == nullptr) {
        MoneyStatus = "CPlayerInfo NOT FOUND";
        MoneySetupDone = true;
        LOGD("CPlayerInfo not found");
        return;
    }

    status += "Class OK\n";
    status += IS_64BIT ? "Mode: 64-bit\n" : "Mode: 32-bit\n";

    auto resolve = [&](const char *method, DualPatch &dp, const char *label) {
        uintptr_t off = (uintptr_t) PlayerInfo->GetMethodOffsetByName(method, 0);
        if (off != 0) {
            off = ToLibOffset("libil2cpp.so", off);
            if (IS_64BIT) dp.offset64 = off; else dp.offset32 = off;
            status += std::string("OK ") + label + "\n";
        } else {
            status += std::string("MISSING ") + label + "\n";
        }
    };

    resolve(OBFUSCATE("get_Xp"),         DP_Xp,     "get_Xp");
    resolve(OBFUSCATE("get_Gas"),        DP_Gas,    "get_Gas");
    resolve(OBFUSCATE("get_CoinsGold"),  DP_Gold,   "get_CoinsGold");
    resolve(OBFUSCATE("get_CoinsSilver"),DP_Silver, "get_CoinsSilver");
    resolve(OBFUSCATE("get_Karma"),      DP_Karma,  "get_Karma");
    resolve(OBFUSCATE("get_Money"), DP_Money, "get_Money");

    MoneyStatus = status;
    MoneySetupDone = true;
}
