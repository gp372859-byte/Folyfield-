#include "Includes.h"
#include "Includes/Logger.h"
#include "Includes/Color.h"
#include "Includes/obfuscate.h"
#include "Includes/Utils.h"
#include "Includes/MonoString.h"
#include "Includes/Strings.h"
#include "KittyMemory/MemoryPatch.h"
#include "Menu/Setup.h"
#include "AutoHook/AutoHook.h"
#include "Includes/Vector2.h"
#include "Includes/Vector3.h"
#include "Includes/Rect.h"
#include "ESP/ESP.h"
#include "ESP/ESPManager.h"
#include "ESP/StructESP.h"

#define LIB OBFUSCATE("libil2cpp.so")

#include "Includes/Macros.h"

// Missing Notifier
#include "MissingNotifier.h"

// Money + Speed + Auto Kill
#include "EnemyData.h"                // g_Enemies, EnemySnap, g_EnemyMutex
#include "MoneyHack.h"                // IS_64BIT, Auto_Kill, enemy_update_hook
#include "Aimbot.h"

#include <algorithm>
#include <atomic>
#include <cmath>
#include <cstring>
#include <mutex>
#include <vector>

ESP espOverlay;

// ============================================================
// Shared state
// ============================================================
// `players` (declared in ESPManager.h / StructESP.h) is touched by the game
// thread (FixedUpdate hook) and the draw thread, so every access goes through
// this mutex.
static std::mutex playersMutex;

// Set to true only after every Unity address has been resolved.
static std::atomic<bool> unityReady{false};

// ============================================================
// Dead check: teen tareeke, jo mile wo sab use hote hain
//   1) UnityEngine.Object.IsNativeObjectAlive  -> object destroy ho gaya = dead
//   2) NpcControl.get_IsDead                   -> true = dead
//   3) NpcControl.get_IsAlive                  -> false = dead (! apne aap laga hai)
// Koi bhi ek "dead" bole to enemy dead maana jata hai.
// ============================================================
bool (*IsNativeObjectAlive)(void *obj)   = nullptr;
bool (*get_IsDeadFn)(void *player)       = nullptr;   // true = dead
bool (*get_IsAliveFn)(void *player)      = nullptr;   // true = alive

bool SafeIsDead(void *player) {
    if (player == nullptr) return false;
    if (IsNativeObjectAlive && !IsNativeObjectAlive(player)) return true;
    if (get_IsDeadFn  && get_IsDeadFn(player))   return true;
    if (get_IsAliveFn && !get_IsAliveFn(player)) return true;
    return NpcDeadByField(player);   // EnemyData.h: field offset (health/isDead), 0x0 = band
}

bool (*this_ScreenResolution)(...);
bool SetResolution(int width, int height, bool fullscreen) {
    return true;
}

enum LineOrigin {
    Top = 0,
    Center = 1,
    Bottom = 2
};

struct variables {
    bool Esp = false;
    bool ESPLine = false;
    bool ESPBox = false;
    bool ESPName = false;
    bool ESPDistance = false;
    bool ESPObject = false;

    float LineThickness = 3.0f;
    float BoxThickness = 3.0f;

    Color ESPLineColor = Color::White();
    Color ESPBoxColor = Color::White();
    int ESPLinePos = LineOrigin::Top;

} var;

static Color PickColor(int value) {
    switch (value) {
        case 0: return Color::White();
        case 1: return Color::Green();
        case 2: return Color(0, 255, 255, 255);   // Azul Ciano (cyan)
        case 3: return Color::Red();
        case 4: return Color::Black();
        case 5: return Color::Yellow();
        default: return Color::White();
    }
}

// ================================[ ESP CONFIG ]================================ //
void DrawESP(ESP esp, int screenWidth, int screenHeight) {

    // Missing Notifications
    DrawMissingNotifications(esp, screenWidth, screenHeight);

    // Money Status
    if (MoneySetupDone) {
        esp.DrawText(Color::Yellow(), MoneyStatus.c_str(), Vector2(20, 100), 20.0f);
    }

    // Aimbot FOV circle (ESP off ho tab bhi dikhna chahiye)
    DrawAimFov(esp, screenWidth, screenHeight);

    if (!var.Esp && !var.ESPObject) return;

    // Take a snapshot of the list; remove dead / bad entries under the lock.
    std::vector<void *> snapshot;
    {
        std::lock_guard<std::mutex> lock(playersMutex);
        for (size_t i = 0; i < players.size();) {
            if (players[i] == nullptr || SafeIsDead(players[i])) {
                players.erase(players.begin() + i);
            } else {
                ++i;
            }
        }
        snapshot.assign(players.begin(), players.end());
    }

    // ESP Object Count
    if (var.ESPObject) {
        int enemyCount = (int) snapshot.size();
        Vector2 circlePos(screenWidth / 2.0f, screenHeight * 0.05f);
        float circleRadius = 40.0f;
        esp.DrawFilledCircle(Color::Red(), circlePos, circleRadius);
        std::string enemyText = std::to_string(enemyCount);
        Vector2 textPos(circlePos.X, circlePos.Y + 10.0f);
        esp.DrawText(Color::White(), enemyText.c_str(), textPos, 25.0f);
    }

    if (!var.Esp) return;
    if (!unityReady.load()) return;
    if (get_camera == nullptr || get_position == nullptr || getTransform == nullptr) return;

    void *camera = get_camera();
    if (camera == nullptr) return;

    // Camera position (for real world distance)
    Vector3 camPos(0, 0, 0);
    bool haveCamPos = false;
    {
        void *camTransform = getTransform(camera);
        if (camTransform != nullptr) {
            camPos = get_position(camTransform);
            haveCamPos = !(std::isnan(camPos.x) || std::isnan(camPos.y) || std::isnan(camPos.z));
        }
    }

    for (void *Player : snapshot) {
        if (Player == nullptr) continue;

        void *transform = getTransform(Player);
        if (transform == nullptr) continue;

        Vector3 position = get_position(transform);

        if (std::isnan(position.x) || std::isnan(position.y) || std::isnan(position.z)) {
            std::lock_guard<std::mutex> lock(playersMutex);
            auto it = std::find(players.begin(), players.end(), Player);
            if (it != players.end()) players.erase(it);
            continue;
        }

        Vector3 PosPlayer    = WorldToScreenPoint(camera, Vector3(position.x, position.y + 1.70f, position.z));
        Vector3 NewPosPlayer = WorldToScreenPoint(camera, Vector3(position.x, position.y - 0.30f, position.z));

        // Behind the camera
        if (NewPosPlayer.z < 1.f || PosPlayer.z < 1.f) continue;

        // game pixel -> overlay pixel (ESP bagal mein aane ka fix)
        ScaleToOverlay(PosPlayer);
        ScaleToOverlay(NewPosPlayer);

        float boxHeight = fabsf(NewPosPlayer.y - PosPlayer.y);
        float boxWidth  = boxHeight * 0.6f;

        if (boxHeight <= 0 || boxWidth <= 0 || boxHeight > screenHeight * 2) continue;

        Rect rect = Rect(PosPlayer.x - (boxWidth / 2), screenHeight - PosPlayer.y, boxWidth, boxHeight);

        if (var.ESPLine) {
            Vector2 origin;
            switch (var.ESPLinePos) {
                case 0: origin = Vector2(screenWidth / 2.0f, 0); break;
                case 1: origin = Vector2(screenWidth / 2.0f, screenHeight / 2.0f); break;
                case 2:
                default: origin = Vector2(screenWidth / 2.0f, screenHeight); break;
            }
            Vector2 target;
            if (var.ESPLinePos == 0) target = Vector2(PosPlayer.x, screenHeight - PosPlayer.y);
            else target = Vector2(NewPosPlayer.x, screenHeight - NewPosPlayer.y);

            esp.SetLine(origin, target);
            esp.DrawLine(var.ESPLineColor, var.LineThickness);
        }

        if (var.ESPBox) {
            esp.DrawBox(var.ESPBoxColor, var.BoxThickness, rect);
        }

        if (var.ESPDistance && haveCamPos) {
            float dx = position.x - camPos.x;
            float dy = position.y - camPos.y;
            float dz = position.z - camPos.z;
            int distance = (int) sqrtf(dx * dx + dy * dy + dz * dz);
            std::string distances = std::to_string(distance) + "m";
            float centerX = rect.x + (rect.w / 2.0f);
            float textY = rect.y + rect.h + 20.0f;
            esp.DrawText(Color::White(), ("(" + distances + ")").c_str(), Vector2(centerX, textY), 15.0f);
        }

        if (var.ESPName) {
            MonoString *Nick = Getname(Player);
            const char *chars = Nick ? Nick->toChars() : nullptr;
            const char *playerName = chars ? chars : "Unknown";

            float fontSize = 23.0f;
            float paddingX = 90.0f;
            float paddingY = 15.0f;

            float textWidth = strlen(playerName) * (fontSize * 0.6f);
            float textHeight = fontSize;

            float centerX = rect.x + rect.w / 2.0f;
            float nameY = rect.y - textHeight - paddingY;

            Rect background(
                    centerX - textWidth / 2.0f - paddingX / 2.0f,
                    nameY - paddingY / 2.0f,
                    textWidth + paddingX,
                    textHeight + paddingY
            );

            esp.DrawFilledRect(Color(0, 0, 0, 180), background);
            float textX = centerX - textWidth / 2.0f;
            float textY = background.y + paddingY / 2.0f;
            esp.DrawText(Color::Yellow(), playerName, Vector2(textX, textY), fontSize);
        }
    }
}

//======================| Enemy Update |========================== //
void (*old_NpcControlUpdate)(...);
void new_NpcControlUpdate(void *player) {
    if (player != nullptr) {
        bool isDead = SafeIsDead(player);

        // Aimbot target list: ESP on ho ya na ho, hamesha bharo (ek hi hook)
        if (getTransform && get_position) {
            void *tf = getTransform(player);
            if (tf) {
                EnemySnap s;
                s.seen = std::chrono::steady_clock::now();
                s.dead = isDead;
                s.hp   = 1.0f;
                s.pos  = get_position(tf);
                std::lock_guard<std::mutex> lk(g_EnemyMutex);
                g_Enemies[player] = s;
            }
        }

        // Auto Kill (AK_KILL_32_LIT bharo, warna _instakill null rahega)
        if (Auto_Kill && _instakill && !isDead) _instakill(player);

        if (var.Esp || var.ESPObject) {
            std::lock_guard<std::mutex> lock(playersMutex);
            if (!isDead) {
                if (!playerFind(player)) players.push_back(player);
                if (players.size() > 99) players.clear();
            } else {
                auto it = std::find(players.begin(), players.end(), player);
                if (it != players.end()) players.erase(it);
            }
        }
    }
    if (old_NpcControlUpdate != nullptr) {
        old_NpcControlUpdate(player);
    }
}

// ======================| Enemy OnDestroy |========================== //
void (*old_NpcControlOnDestroy)(...);
void new_NpcControlOnDestroy(void *player) {
    if (player != nullptr) {
        {
            std::lock_guard<std::mutex> lk(g_EnemyMutex);
            g_Enemies.erase(player);
        }
        std::lock_guard<std::mutex> lock(playersMutex);
        auto it = std::find(players.begin(), players.end(), player);
        if (it != players.end()) players.erase(it);
    }
    if (old_NpcControlOnDestroy != nullptr) {
        old_NpcControlOnDestroy(player);
    }
}

// ================================================ //
void *hack_thread(void *) {

    do {
        sleep(5);
    } while (!isLibraryLoaded(LIB));

    // ---- 1) Unity classes FIRST (hooks use these addresses) ----
    auto Trans = new LoadClass("UnityEngine", OBFUSCATE("Transform"));
    auto Comp  = new LoadClass("UnityEngine", OBFUSCATE("Component"));
    auto Cam   = new LoadClass("UnityEngine", OBFUSCATE("Camera"));

    bool unityOk = true;

    if (Trans == nullptr || Trans->thisclass == nullptr) {
        NotifyMissing("UnityEngine.Transform");
        unityOk = false;
    } else {
        getAddr::Position = Trans->GetMethodOffsetByName(OBFUSCATE("get_position_Injected"), 1);
        if (getAddr::Position == 0) { NotifyMissing("Transform.get_position_Injected"); unityOk = false; }

        getAddr::SetPosition = Trans->GetMethodOffsetByName(OBFUSCATE("set_position_Injected"), 1);
        if (getAddr::SetPosition == 0) NotifyMissing("Transform.set_position_Injected");
    }

    if (Comp == nullptr || Comp->thisclass == nullptr) {
        NotifyMissing("UnityEngine.Component");
        unityOk = false;
    } else {
        getAddr::Transform = Comp->GetMethodOffsetByName(OBFUSCATE("get_transform"), 0);
        if (getAddr::Transform == 0) { NotifyMissing("Component.get_transform"); unityOk = false; }
    }

    if (Cam == nullptr || Cam->thisclass == nullptr) {
        NotifyMissing("UnityEngine.Camera");
        unityOk = false;
    } else {
        getAddr::WorldTScrn = Cam->GetMethodOffsetByName(OBFUSCATE("WorldToScreenPoint_Injected"), 3);
        if (getAddr::WorldTScrn == 0) { NotifyMissing("Camera.WorldToScreenPoint_Injected"); unityOk = false; }

        getAddr::Camera = Cam->GetMethodOffsetByName(OBFUSCATE("get_main"), 0);
        if (getAddr::Camera == 0) { NotifyMissing("Camera.get_main"); unityOk = false; }
    }

    unityReady.store(unityOk);

    // ---- 2) Money / Speed / Auto Kill ----
    SetupMoneyStatus();
    SetupSpeedHook();
    // SetupEnemyFns() hata diya: ZombieBase is game mein nahi hai (NpcControl hai)
    SetupAutoKillHook();
    SetupAimbot();

    // ---- 3) ESP hooks (only if Unity side is ready) ----
    if (!unityOk) {
        LOGD("Unity addresses missing - ESP hooks skipped");
        return NULL;
    }
// yaha per Enemy ka class or name space dalo
    auto PlayerEntity = new LoadClass("", OBFUSCATE("NpcControl"));
    if (PlayerEntity == nullptr || PlayerEntity->thisclass == nullptr) {
        NotifyMissing("Enemy");
        return NULL;
    }

    // get_alive FIRST so the hooks below never see a null get_IsAlive
    // yah per Enemy class Se dead yah alive ka offset  dalo
    DWORD IsDeadOff  = PlayerEntity->GetMethodOffsetByName(OBFUSCATE("get_IsDead"), 0);
    DWORD IsAliveOff = PlayerEntity->GetMethodOffsetByName(OBFUSCATE("get_IsAlive"), 0);
    if (IsDeadOff  != 0) { get_IsDeadFn  = (bool (*)(void *)) IsDeadOff;  LOGD("get_IsDead = 0x%lX",  (unsigned long) IsDeadOff); }
    if (IsAliveOff != 0) { get_IsAliveFn = (bool (*)(void *)) IsAliveOff; LOGD("get_IsAlive = 0x%lX", (unsigned long) IsAliveOff); }

    auto ObjCls = new LoadClass("UnityEngine", OBFUSCATE("Object"));
    if (ObjCls && ObjCls->thisclass) {
        IsNativeObjectAlive = (bool (*)(void *)) ObjCls->GetMethodOffsetByName(OBFUSCATE("IsNativeObjectAlive"), 1);
    }
    if (!IsNativeObjectAlive) NotifyMissing("Object.IsNativeObjectAlive");
    if (!get_IsDeadFn && !get_IsAliveFn) NotifyMissing("Enemy.get_IsDead/IsAlive");

    DWORD UpDate    = PlayerEntity->GetMethodOffsetByName(OBFUSCATE("Update"), 0);
    DWORD OnDestroy = PlayerEntity->GetMethodOffsetByName(OBFUSCATE("OnDestroy"), 0);

    if (UpDate != 0) {
        HOOK_AU((void *) UpDate, (void *) new_NpcControlUpdate, old_NpcControlUpdate);
        LOGD("FixedUpdate hook OK");
    } else {
        NotifyMissing("Enemy.FixedUpdate");
    }

    if (OnDestroy != 0) {
        HOOK_AU((void *) OnDestroy, (void *) new_NpcControlOnDestroy, old_NpcControlOnDestroy);
        LOGD("OnDestroy hook OK");
    } else {
        NotifyMissing("Enemy.OnDestroy");
    }

    return NULL;
}

extern "C"
JNIEXPORT void JNICALL
Java_com_android_support_Menu_DrawOn(JNIEnv *env, jclass type, jobject espView, jobject canvas) {
    espOverlay = ESP(env, espView, canvas);
    if (espOverlay.isValid()) {
        DrawESP(espOverlay, espOverlay.getWidth(), espOverlay.getHeight());
    }
}

jobjectArray GetFeatureList(JNIEnv *env, jobject context) {
    jobjectArray ret;

    const char *features[] = {

            OBFUSCATE("Category_ESP 👀"),
            OBFUSCATE("100_Toggle_Enable ESP"),
            OBFUSCATE("101_Toggle_ESP Line➖"),
            OBFUSCATE("102_Toggle_ESP Box 📦"),
            OBFUSCATE("103_Toggle_ESP Object"),
            OBFUSCATE("104_Toggle_ESP Distance"),
            OBFUSCATE("105_Toggle_ESP Name 🏷️"),

            OBFUSCATE("Category_ESP CONFIG"),
            OBFUSCATE("200_Spinner_Line Color_Branco,Verde,Azul Ciano,Vermelho,Preto,Amarelo"),
            OBFUSCATE("201_Spinner_Box Color_Branco,Verde,Azul Ciano,Vermelho,Preto,Amarelo"),
            OBFUSCATE("202_Spinner_Line Position_Top,Center,Bottom"),
            OBFUSCATE("203_SeekBar_Line Thickness_1_20"),
            OBFUSCATE("204_SeekBar_Box Thickness_1_20"),
            
            OBFUSCATE("Category_Aimbot 🎯"),
            OBFUSCATE("2_Toggle_Aimbot "),
            OBFUSCATE("3_SeekBar_Range_5_100"),
            OBFUSCATE("4_SeekBar_Fallback Height x0.1_0_25"),
            OBFUSCATE("5_Toggle_Aim FOV Circle ⭕"),
            OBFUSCATE("6_SeekBar_FOV Size_50_600"),
            OBFUSCATE("7_Spinner_Aim Bone_Head💀,Chest,Hips"),

            OBFUSCATE("Category_Speed 🚅"),
            OBFUSCATE("500_SeekBar_Speed_1_20"),

            OBFUSCATE("Category_Auto Kill ☠️"),
            OBFUSCATE("600_Toggle_Auto Kill"),

            OBFUSCATE("Category_Unlimited Money 💸"),
            OBFUSCATE("300_Toggle_Unlimited Gold"),
            OBFUSCATE("301_Toggle_Unlimited Silver"),
            OBFUSCATE("302_Toggle_Unlimited XP"),
            OBFUSCATE("303_Toggle_Unlimited Karma"),
            OBFUSCATE("304_Toggle_Unlimited Gas"),
    };

    int Total_Feature = (sizeof features / sizeof features[0]);
    ret = (jobjectArray)
            env->NewObjectArray(Total_Feature, env->FindClass(OBFUSCATE("java/lang/String")),
                                env->NewStringUTF(""));

    for (int i = 0; i < Total_Feature; i++)
        env->SetObjectArrayElement(ret, i, env->NewStringUTF(features[i]));

    return (ret);
}

void Changes(JNIEnv *env, jclass clazz, jobject obj,
             jint featNum, jstring featName, jint value,
             jboolean boolean, jstring str) {

    switch (featNum) {
        case 100: var.Esp = boolean; break;
        case 101: var.ESPLine = boolean; break;
        case 102: var.ESPBox = boolean; break;
        case 103: var.ESPObject = boolean; break;
        case 104: var.ESPDistance = boolean; break;
        case 105: var.ESPName = boolean; break;

        case 200: var.ESPLineColor = PickColor(value); break;
        case 201: var.ESPBoxColor = PickColor(value); break;

        case 202:
            if (value == 0) var.ESPLinePos = Top;
            else if (value == 1) var.ESPLinePos = Center;
            else if (value == 2) var.ESPLinePos = Bottom;
            break;

        case 203: if (value >= 1) var.LineThickness = value; break;
        case 204: if (value >= 1) var.BoxThickness = value; break;
        
        case 2: Aimbot    = boolean;        break;
        case 3: AimRange  = (float) value;  break;
        case 4: if (value > 0) AimHeight = value / 10.0f; break;
        case 5: AimFovOn = boolean; ShowFov = boolean; break;
        case 6: if (value >= 50) AimFov = (float) value; break;
        case 7: AimBone = value; break;

        // Speed
        case 500: Player_Speed = (float) value; break;

        // Auto Kill
        case 600: Auto_Kill = boolean; break;

        // Money
        case 300: SetGold(boolean); break;
        case 301: SetSilver(boolean); break;
        case 302: SetXp(boolean); break;
        case 303: SetKarma(boolean); break;
        case 304: SetGas(boolean); break;
    }
}

__attribute__((constructor))
void lib_main() {
    pthread_t ptid;
    pthread_create(&ptid, NULL, hack_thread, NULL);
}

int RegisterMenu(JNIEnv *env) {
    JNINativeMethod methods[] = {
            {OBFUSCATE("Icon"), OBFUSCATE("()Ljava/lang/String;"), reinterpret_cast<void *>(Icon)},
            {OBFUSCATE("IconWebViewData"),  OBFUSCATE("()Ljava/lang/String;"), reinterpret_cast<void *>(IconWebViewData)},
            {OBFUSCATE("IsGameLibLoaded"),  OBFUSCATE("()Z"), reinterpret_cast<void *>(isGameLibLoaded)},
            {OBFUSCATE("Init"),  OBFUSCATE("(Landroid/content/Context;Landroid/widget/TextView;Landroid/widget/TextView;)V"), reinterpret_cast<void *>(Init)},
            {OBFUSCATE("SettingsList"),  OBFUSCATE("()[Ljava/lang/String;"), reinterpret_cast<void *>(SettingsList)},
            {OBFUSCATE("GetFeatureList"),  OBFUSCATE("()[Ljava/lang/String;"), reinterpret_cast<void *>(GetFeatureList)},
    };

    jclass clazz = env->FindClass(OBFUSCATE("com/android/support/Menu"));
    if (!clazz)
        return JNI_ERR;
    if (env->RegisterNatives(clazz, methods, sizeof(methods) / sizeof(methods[0])) != 0)
        return JNI_ERR;
    return JNI_OK;
}

int RegisterPreferences(JNIEnv *env) {
    JNINativeMethod methods[] = {
            {OBFUSCATE("Changes"), OBFUSCATE("(Landroid/content/Context;ILjava/lang/String;IZLjava/lang/String;)V"), reinterpret_cast<void *>(Changes)},
    };
    jclass clazz = env->FindClass(OBFUSCATE("com/android/support/Preferences"));
    if (!clazz)
        return JNI_ERR;
    if (env->RegisterNatives(clazz, methods, sizeof(methods) / sizeof(methods[0])) != 0)
        return JNI_ERR;
    return JNI_OK;
}

int RegisterMain(JNIEnv *env) {
    JNINativeMethod methods[] = {
            {OBFUSCATE("CheckOverlayPermission"), OBFUSCATE("(Landroid/content/Context;)V"), reinterpret_cast<void *>(CheckOverlayPermission)},
    };
    jclass clazz = env->FindClass(OBFUSCATE("com/android/support/Main"));
    if (!clazz)
        return JNI_ERR;
    if (env->RegisterNatives(clazz, methods, sizeof(methods) / sizeof(methods[0])) != 0)
        return JNI_ERR;

    return JNI_OK;
}

extern "C"
JNIEXPORT jint JNICALL
JNI_OnLoad(JavaVM *vm, void *reserved) {
    JNIEnv *env;
    vm->GetEnv((void **) &env, JNI_VERSION_1_6);
    if (RegisterMenu(env) != 0)
        return JNI_ERR;
    if (RegisterPreferences(env) != 0)
        return JNI_ERR;
    if (RegisterMain(env) != 0)
        return JNI_ERR;
    return JNI_VERSION_1_6;
}