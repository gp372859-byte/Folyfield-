#pragma once
// ============================================================
// Aimbot.h  (FOV circle + head aim)
// Needs (include before this file):
//   AutoHook.h        -> LoadClass
//   ESP/ESP.h         -> ESP class (circle draw)
//   StructESP.h       -> getTransform(), get_position(), get_camera(),
//                        WorldToScreenPoint(), PtrOk()
//   EnemyData.h       -> g_Enemies, EnemySnap, g_EnemyMutex
//   MissingNotifier.h -> NotifyMissing()
//   Macros.h          -> HOOK_LIB
//   MoneyHack.h       -> IS_64BIT
// ============================================================
#include <cmath>
#include <mutex>
#include <chrono>
#include <vector>
#include <atomic>
#include <unordered_map>

// ============================================================
// FILL 1: PLAYER CLASS
// ============================================================
#define AIM_PLAYER_NS     ""
#define AIM_PLAYER_CLASS  "PlayerControl"

// ============================================================
// FILL 2: PLAYER Update RVA (32 / 64 bit alag)
// ============================================================
#define AIM_UPDATE_32_LIT "0xA04BB0"
// #define AIM_UPDATE_64_LIT "0x0000000"

// ============================================================
// FILL 3: AIM MODE (1 = Transform rotation, 2 = aim field)
// ============================================================
#define AIM_MODE 2
#define AIM_FIELD_NAME "_lookDir"   // Vector2 (pitch, yaw)

// Bone: koi hook nahi. Enemy (NpcControl) ke andar jo field CharacterGraphics
// type ka hai, uska naam yahan likho (dump.cs mein NpcControl ke fields dekho).
// Phir CharacterGraphics se headBone / chestBone (method + field) padhte hain.
#define AIM_NPC_NS         ""
#define AIM_NPC_CLASS      "NpcControl"
#define AIM_NPC_GFX_FIELD  "FILL_FIELD_NAME"   // type = CharacterGraphics

#define AIM_CHAR_NS      ""
#define AIM_CHAR_CLASS   "CharacterGraphics"

// ============================================================
// SPEED FIELD (PlayerControl ke andar, float). 32 / 64 bit alag.
// 64-bit ka offset milne par 0x0 ki jagah daalo.
// ============================================================
#if IS_64BIT
  #define SPEED_FIELD_OFF 0x0
#else
  #define SPEED_FIELD_OFF 0x80
#endif

#if IS_64BIT
  #ifdef AIM_UPDATE_64_LIT
    #define AIM_UPDATE_OFF AIM_UPDATE_64_LIT
  #endif
#else
  #ifdef AIM_UPDATE_32_LIT
    #define AIM_UPDATE_OFF AIM_UPDATE_32_LIT
  #endif
#endif

// ============================================================
// Settings (menu se badalte hain)
// ============================================================
inline bool  Aimbot    = false;
inline float AimRange  = 30.0f;   // meters
inline float AimHeight = 1.6f;    // enemy ke pair se upar: 1.6 = HEAD, 1.0 = chest
inline bool  AimFovOn  = false;   // true = sirf circle ke andar wale enemy par aim
inline bool  ShowFov   = true;    // circle dikhao
inline float AimFov    = 250.0f;  // circle radius (overlay pixels)
inline int   AimBone   = 0;       // 0 = Head, 1 = Chest, 2 = Hips

// Overlay (draw thread) aur game screen size
inline std::atomic<int> g_OvW{0}, g_OvH{0};
inline std::atomic<int> g_ScrW{0}, g_ScrH{0};
inline int (*Screen_get_width)()  = nullptr;   // UnityEngine.Screen
inline int (*Screen_get_height)() = nullptr;

// Bone offsets / methods (CharacterGraphics) + NpcControl ka CharacterGraphics field
inline DWORD g_NpcGfxOff = 0, g_CharHeadOff = 0, g_CharChestOff = 0;
inline void *(*CG_GetBoneHead)(void *self)  = nullptr;   // CharacterGraphics.GetBoneHead()
inline void *(*CG_GetBoneChest)(void *self) = nullptr;   // CharacterGraphics.GetBoneChest()

// ============================================================
// Unity functions
// ============================================================
struct Quat4 { float x, y, z, w; };

inline void (*set_rotation)(void *transform, Quat4 q)         = nullptr;
inline void (*set_rotation_inj)(void *transform, Quat4 *q)    = nullptr;
inline void (*old_player_update)(void *player)                = nullptr;
inline DWORD aimFieldOff = 0;

// ============================================================
// Screen helpers
// WorldToScreenPoint game ke pixel mein deta hai, overlay ka size alag ho sakta
// hai (isi se ESP "bagal" mein aata tha). Isliye overlay size mein scale karte hain.
// ============================================================
inline void RefreshScreenSize() {
    if (!Screen_get_width || !Screen_get_height) return;
    int w = Screen_get_width();
    int h = Screen_get_height();
    if (w > 0 && h > 0) { g_ScrW.store(w); g_ScrH.store(h); }
}

inline void ScaleToOverlay(Vector3 &p) {
    int ow = g_OvW.load(), oh = g_OvH.load();
    int sw = g_ScrW.load(), sh = g_ScrH.load();
    // Unity Screen.get_width yahan call NAHI karte (draw thread se freeze ho sakta hai);
    // size game thread ke player_update_hook mein cache hota hai.
    if (ow <= 0 || oh <= 0 || sw <= 0 || sh <= 0) return;
    p.x *= (float) ow / (float) sw;
    p.y *= (float) oh / (float) sh;
}

// ============================================================
// Target: FOV circle ke andar, crosshair ke sabse paas wala zinda enemy.
// FOV off ho to: sabse paas (horizontal distance) wala.
// out = enemy ka HEAD point (pair + AimHeight)
// ============================================================
inline bool IsZero3(const Vector3 &v) { return v.x == 0 && v.y == 0 && v.z == 0; }

// Bone: pehle method (GetBoneHead/Chest), na mile ya null aaye to field se.
inline void *CG_Head(void *self) {
    void *b = CG_GetBoneHead ? CG_GetBoneHead(self) : nullptr;
    if (!b && g_CharHeadOff) b = *(void **) ((uintptr_t) self + g_CharHeadOff);
    return b;
}
inline void *CG_Chest(void *self) {
    void *b = CG_GetBoneChest ? CG_GetBoneChest(self) : nullptr;
    if (!b && g_CharChestOff) b = *(void **) ((uintptr_t) self + g_CharChestOff);
    return b;
}

// Aim point: bone (Head / Chest). Hips ya bone na mile to pair + height.
inline Vector3 GetAimPoint(void *enemy, const Vector3 &feet) {
    if (g_NpcGfxOff && AimBone != 2 && enemy && PtrOk(enemy)) {
        void *cg = *(void **) ((uintptr_t) enemy + g_NpcGfxOff);
        if (cg && PtrOk(cg)) {
            void *bone = (AimBone == 0) ? CG_Head(cg) : CG_Chest(cg);   // har baar fresh
            if (bone && PtrOk(bone)) {
                Vector3 v = get_position(bone);
                if (!std::isnan(v.x) && !std::isnan(v.y) && !std::isnan(v.z) && !IsZero3(v)) return v;
            }
        }
    }
    float h = (AimBone == 0) ? AimHeight : (AimBone == 1) ? AimHeight * 0.75f : AimHeight * 0.55f;
    return Vector3(feet.x, feet.y + h, feet.z);
}

inline bool FindTarget(const Vector3 &me, void *camera, Vector3 &out) {
    struct Cand { void *e; Vector3 pos; };
    std::vector<Cand> list;
    {
        std::lock_guard<std::mutex> lk(g_EnemyMutex);
        auto now = std::chrono::steady_clock::now();
        float r2 = AimRange * AimRange;
        for (auto &kv : g_Enemies) {
            const EnemySnap &s = kv.second;
            if (s.dead) continue;
            auto ms = std::chrono::duration_cast<std::chrono::milliseconds>(now - s.seen).count();
            if (ms > 500) continue;                       // pooled / destroyed
            float dx = s.pos.x - me.x;
            float dz = s.pos.z - me.z;
            if (dx * dx + dz * dz > r2) continue;
            list.push_back({kv.first, s.pos});
        }
    }

    int ow = g_OvW.load(), oh = g_OvH.load();
    bool useFov = AimFovOn;
    if (useFov && (camera == nullptr || ow <= 0 || oh <= 0)) return false;   // circle ready nahi

    float cx = ow * 0.5f, cy = oh * 0.5f;
    float fov2 = AimFov * AimFov;
    float best = 1e30f;
    bool found = false;

    for (const Cand &c : list) {
        const Vector3 &p = c.pos;
        Vector3 head = GetAimPoint(c.e, p);
        float d2;
        if (useFov) {
            Vector3 s = WorldToScreenPoint(camera, head);
            if (s.z < 1.0f) continue;                     // camera ke peeche
            ScaleToOverlay(s);
            float sx = s.x;
            float sy = (float) oh - s.y;                  // Unity y neeche se, overlay upar se
            d2 = (sx - cx) * (sx - cx) + (sy - cy) * (sy - cy);
            if (d2 > fov2) continue;                      // circle ke bahar
        } else {
            float dx = p.x - me.x, dz = p.z - me.z;
            d2 = dx * dx + dz * dz;
        }
        if (d2 < best) { best = d2; out = head; found = true; }
    }
    return found;
}

// ============================================================
// MODE 1: Transform rotation (Y axis)
// ============================================================
inline void ApplyRotation(void *tf, float yawRad) {
    Quat4 q = { 0.0f, sinf(yawRad * 0.5f), 0.0f, cosf(yawRad * 0.5f) };
    if (set_rotation)          set_rotation(tf, q);
    else if (set_rotation_inj) set_rotation_inj(tf, &q);
}

// ============================================================
// MODE 2: aim field (Vector2 = pitch, yaw)
// Aim galat taraf jaye to: Vector2(yawDeg, pitchDeg) karo.
// Upar-neeche ulta ho to pitchDeg ka '-' hata do.
// ============================================================
inline void WriteAimField(void *player, const Vector3 &from, const Vector3 &target) {
    if (!aimFieldOff || !PtrOk(player)) return;

    float dx = target.x - from.x;
    float dy = target.y - from.y;
    float dz = target.z - from.z;
    float yawDeg   = atan2f(dx, dz) * 57.29578f;
    float pitchDeg = -atan2f(dy, sqrtf(dx * dx + dz * dz)) * 57.29578f;

    *(Vector2 *) ((uintptr_t) player + aimFieldOff) = Vector2(pitchDeg, yawDeg);
}

// ============================================================
// Player Update hook (game thread)
// ============================================================
inline void player_update_hook(void *player) {
    if (old_player_update) old_player_update(player);

    RefreshScreenSize();

    // Speed: field write (Aimbot off ho tab bhi chalta hai)
    if (SPEED_FIELD_OFF != 0 && Player_Speed > 1.0f && PtrOk(player)) {
        *(float *) ((uintptr_t) player + SPEED_FIELD_OFF) = Player_Speed;
    }

    if (!Aimbot || !PtrOk(player)) return;

    void *tf = getTransform(player);
    if (!tf) return;
    Vector3 me = get_position(tf);

    void *cam = get_camera ? get_camera() : nullptr;

    // aim ka origin = camera (aankh). Baithne / gaddhe mein bhi pitch sahi.
    Vector3 eye = me;
    if (cam) {
        void *ct = getTransform(cam);
        if (ct) eye = get_position(ct);
    }

    Vector3 target;
    if (!FindTarget(me, cam, target)) return;     // target = head point

#if AIM_MODE == 1
    float yaw = atan2f(target.x - eye.x, target.z - eye.z);
    ApplyRotation(tf, yaw);
#else
    WriteAimField(player, eye, target);
#endif
}

// ============================================================
// FOV circle draw (DrawESP ke andar, early return se PEHLE call karo)
// ============================================================
inline void DrawAimFov(ESP esp, int screenWidth, int screenHeight) {
    g_OvW.store(screenWidth);
    g_OvH.store(screenHeight);

    if (!Aimbot || !AimFovOn || !ShowFov) return;

    const int N = 64;
    const float cx = screenWidth * 0.5f, cy = screenHeight * 0.5f;
    Vector2 prev(cx + AimFov, cy);
    for (int i = 1; i <= N; i++) {
        float a = (6.2831853f * i) / N;
        Vector2 cur(cx + cosf(a) * AimFov, cy + sinf(a) * AimFov);
        esp.SetLine(prev, cur);
        esp.DrawLine(Color::White(), 2.0f);
        prev = cur;
    }
}

// ============================================================
// Setup: hack thread mein SetupAutoKillHook() ke baad call karo
// ============================================================
inline void SetupAimbot() {
    // Screen size (FOV circle + ESP scale ke liye)
    auto S = new LoadClass(OBFUSCATE("UnityEngine"), OBFUSCATE("Screen"));
    if (S && S->thisclass) {
        Screen_get_width  = (int (*)()) S->GetMethodOffsetByName(OBFUSCATE("get_width"), 0);
        Screen_get_height = (int (*)()) S->GetMethodOffsetByName(OBFUSCATE("get_height"), 0);
        if (!Screen_get_width || !Screen_get_height) NotifyMissing("Screen.get_width/height");
    } else {
        NotifyMissing("UnityEngine.Screen");
    }

    // Bone aim (koi hook nahi): NpcControl.characterGraphics -> CharacterGraphics -> bone
    auto N = new LoadClass(AIM_NPC_NS, OBFUSCATE(AIM_NPC_CLASS));
    bool npcOk = (N && N->thisclass);
    if (npcOk) g_NpcGfxOff = N->GetFieldOffset(OBFUSCATE(AIM_NPC_GFX_FIELD));

    auto C = new LoadClass(AIM_CHAR_NS, OBFUSCATE(AIM_CHAR_CLASS));
    bool charOk = (C && C->thisclass);
    if (charOk) {
        g_CharHeadOff   = C->GetFieldOffset(OBFUSCATE("headBone"));
        g_CharChestOff  = C->GetFieldOffset(OBFUSCATE("chestBone"));
        CG_GetBoneHead  = (void *(*)(void *)) C->GetMethodOffsetByName(OBFUSCATE("GetBoneHead"), 0);
        CG_GetBoneChest = (void *(*)(void *)) C->GetMethodOffsetByName(OBFUSCATE("GetBoneChest"), 0);
    }

    // 32-bit dump ke offset: class/field mile ya na mile, 0 ho to ye lagte hain
#if !IS_64BIT
    if (!g_NpcGfxOff)    g_NpcGfxOff    = 0x180;   // NpcControl.characterGraphics
    if (!g_CharHeadOff)  g_CharHeadOff  = 0x28;    // CharacterGraphics.headBone
    if (!g_CharChestOff) g_CharChestOff = 0x2C;    // CharacterGraphics.chestBone
#endif

    // Ab har problem ka alag message (kaun sa hissa fail hua)
    if (!npcOk)           NotifyMissing("Bone: NpcControl class");
    if (!charOk)          NotifyMissing("Bone: CharacterGraphics class (offsets use)");
    if (!g_NpcGfxOff)     NotifyMissing("Bone: characterGraphics offset");
    if (!(CG_GetBoneHead || g_CharHeadOff)) NotifyMissing("Bone: head getter/offset");
    if (g_NpcGfxOff && (CG_GetBoneHead || g_CharHeadOff)) LOGD("Bone aim ready");

#if AIM_MODE == 1
    auto T = new LoadClass(OBFUSCATE("UnityEngine"), OBFUSCATE("Transform"));
    if (!T->thisclass) { NotifyMissing("Transform"); return; }

    set_rotation = (void (*)(void *, Quat4)) T->GetMethodOffsetByName(OBFUSCATE("set_rotation"), 1);
    if (!set_rotation) {
        set_rotation_inj = (void (*)(void *, Quat4 *)) T->GetMethodOffsetByName(OBFUSCATE("set_rotation_Injected"), 1);
    }
    if (!set_rotation && !set_rotation_inj) { NotifyMissing("set_rotation"); return; }
#else
    auto P = new LoadClass(AIM_PLAYER_NS, OBFUSCATE(AIM_PLAYER_CLASS));
    if (!P->thisclass) { NotifyMissing("Player class"); return; }
    aimFieldOff = P->GetFieldOffset(OBFUSCATE(AIM_FIELD_NAME));
    if (!aimFieldOff) { NotifyMissing("Aim field"); return; }
#endif

#ifdef AIM_UPDATE_OFF
    void *addr = (void *) getAbsoluteAddress("libil2cpp.so", string2Offset(AIM_UPDATE_OFF));
    if (addr == nullptr) { LOGD("Aimbot update addr null, skip"); return; }
    HOOK_LIB("libil2cpp.so", AIM_UPDATE_OFF, player_update_hook, old_player_update);
    if (old_player_update != nullptr) LOGD("Aimbot hook OK");
    else LOGD("Aimbot hook failed");
#else
    LOGD("Aimbot Update offset not provided for this arch, skip");
#endif
}

// ============================================================
// MENU (main.cpp mein already jod diya hai)
//   2 Toggle Aimbot | 3 Range | 4 Aim Height (x0.1) |
//   5 Toggle FOV Circle | 6 FOV Size | 7 Aim Bone (Head/Chest; Hips = height)
// ============================================================
