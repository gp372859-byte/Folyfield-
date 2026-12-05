// Needs Utils.h (DWORD), Vector3.h, MonoString.h before this header.

namespace getAddr {
    uintptr_t Transform = 0;
    uintptr_t Position = 0;
    uintptr_t SetPosition = 0;
    uintptr_t WorldTScrn = 0;
    uintptr_t Camera = 0;
}

// Value passed as MonoOrStereoscopicEye. The old code used 4.
// In Unity's enum Mono is 2. If world-to-screen positions look wrong, try 2.
static const int kMonoEye = 4;

// The old code cached the function pointer in a function-local `static const`,
// so if the first call happened while the address was still 0, it stayed 0
// forever. Now the address is read on every call and checked for 0.

void *getTransform(void *player) {
    if (!player || !getAddr::Transform) return NULL;
    auto fn = reinterpret_cast<void *(*)(void *)>(getAddr::Transform);
    return fn(player);
}

Vector3 get_position(void *transform) {
    Vector3 position(0, 0, 0);
    if (!transform || !getAddr::Position) return position;
    auto fn = reinterpret_cast<void (*)(void *, Vector3 *)>(getAddr::Position);
    fn(transform, &position);
    return position;
}

void set_position(void *transform, Vector3 value) {
    if (!transform || !getAddr::SetPosition) return;
    auto fn = reinterpret_cast<void (*)(void *, Vector3 *)>(getAddr::SetPosition);
    fn(transform, &value);
}

Vector3 WorldToScreenPoint(void *camera, Vector3 world) {
    Vector3 out(0, 0, 0);
    if (!camera || !getAddr::WorldTScrn) return out;
    auto fn = reinterpret_cast<void (*)(void *, Vector3 *, int, Vector3 *)>(getAddr::WorldTScrn);
    fn(camera, &world, kMonoEye, &out);
    return out;
}

void *get_camera() {
    if (!getAddr::Camera) return NULL;
    auto fn = reinterpret_cast<void *(*)()>(getAddr::Camera);
    return fn();
}

Vector3 GetPlayerLocation(void *player) {
    return get_position(getTransform(player));
}

// =============[ ESP INFO ]============= //
// WARNING: the field offsets below (0x149, 0x50, 0x129, 0x139, 0x10, 0x110)
// were copied from some other game/version. 0x149 is not even 4-byte aligned,
// which an IL2CPP object field never is on 32-bit. Check them against your
// Il2CppDumper dump (Enemy class) before enabling "ESP Name".

static inline bool PtrOk(const void *p) {
    return (uintptr_t) p > 0x10000;
}

MonoString *Getname(void *player) {
    if (!PtrOk(player)) return nullptr;
    void *owner = *(void **) ((uintptr_t) player + 0x149);
    if (!PtrOk(owner)) return nullptr;
    MonoString *name = *(MonoString **) ((uintptr_t) owner + 0x50);
    return PtrOk(name) ? name : nullptr;
}

float GetPlayerHealth(void *player) {
    if (!PtrOk(player)) return 0.0f;
    void *owner = *(void **) ((uintptr_t) player + 0x129);
    if (!PtrOk(owner)) return 0.0f;
    return *(float *) ((uintptr_t) owner + 0x139);
}

float GetPlayerMaxHealth(void *player) {
    if (!PtrOk(player)) return 0.0f;
    void *owner = *(void **) ((uintptr_t) player + 0x10);
    if (!PtrOk(owner)) return 0.0f;
    return *(float *) ((uintptr_t) owner + 0x110);
}

bool PlayerAlive(void *player) {
    return player != NULL && GetPlayerHealth(player) > 0;
}

std::string float_to_string(int value) {
    std::string str = std::to_string(value);
    str += "M";
    return str;
}
