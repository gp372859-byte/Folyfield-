#pragma once
#include <unordered_map>
#include <mutex>
#include <chrono>

struct EnemySnap {
    std::chrono::steady_clock::time_point seen;
    Vector3 pos;
    float hp;
    bool dead;
};

inline std::unordered_map<void *, EnemySnap> g_Enemies;
inline std::mutex g_EnemyMutex;

// ============================================================
// DEAD CHECK (jab NpcControl.get_IsDead method na mile)
// dump.cs mein NpcControl (ya parent class) ke fields dekho:
//   bool field (isDead / dead / _isDead ...)  -> NPC_DEAD_FIELD_OFF
//   float/int health field (health / hp ...)  -> NPC_HP_FIELD_OFF
// 0x0 = use nahi hoga. Sirf 32-bit offset (64-bit alag aayega).
// ============================================================
#define NPC_DEAD_FIELD_OFF 0x0     // bool, true = dead
#if defined(__aarch64__)
  #define NPC_HP_FIELD_OFF 0x0     // 64-bit offset alag aayega, abhi band
#else
  #define NPC_HP_FIELD_OFF 0x58    // private int health; // 0x58 (32-bit)
#endif
#define NPC_HP_IS_INT      1       // health int hai

inline bool NpcDeadByField(void *e) {
    if (e == nullptr) return false;
#if NPC_DEAD_FIELD_OFF
    if (*(bool *) ((uintptr_t) e + NPC_DEAD_FIELD_OFF)) return true;
#endif
#if NPC_HP_FIELD_OFF
  #if NPC_HP_IS_INT
    if (*(int *) ((uintptr_t) e + NPC_HP_FIELD_OFF) <= 0) return true;
  #else
    if (*(float *) ((uintptr_t) e + NPC_HP_FIELD_OFF) <= 0.0f) return true;
  #endif
#endif
    return false;
}
