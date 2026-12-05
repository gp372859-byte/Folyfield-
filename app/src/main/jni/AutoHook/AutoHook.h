#pragma once

#include "Struct.h"
#include <dlfcn.h>
#include <unistd.h>

typedef Il2CppClass1 *(*class_from_name_t)(const Il2CppImage *assembly, const char *name_space,
                                          const char *name);

typedef MethodInfo1 *(*class_get_method_from_name_t)(Il2CppClass1 *klass, const char *name,
                                                    int paramcount);

typedef Il2CppDomain *(*domain_get_t)();

typedef const Il2CppAssembly **(*domain_get_assemblies_t)(const Il2CppDomain *domain, size_t *size);

typedef const Il2CppImage *(*assembly_get_image_t)(const Il2CppAssembly *assembly);

typedef const Il2CppAssembly *(*domain_assembly_open_t)(Il2CppDomain *domain, const char *name);

typedef FieldInfo1 *(*class_get_field_from_name_t)(Il2CppClass1 *klass, const char *name);


template<typename T>
class Field : FieldInfo1 {
    bool statik;

    bool CheckStatic() {
        if ((type->attrs & 0x10) == 0)
            return false;

        if ((type->attrs & 0x40) != 0)
            return false;

        if (thread_static = offset == -1)
            LOGI(OBFUSCATE("thread static fields is not supported!"));

        return true;
    }

    bool CheckStaticFieldInfo(FieldInfo1 *fieldInfo) {
        if ((fieldInfo->type->attrs & 0x10) == 0)
            return false;

        if ((fieldInfo->type->attrs & 0x40) != 0)
            return false;

        if (fieldInfo->offset == -1)
            LOGI(OBFUSCATE("thread static fields is not supported!"));

        return true;
    }

public:
    bool init;
    bool thread_static;
    void *clazz;

    Field(FieldInfo1 *thiz, void *clas = NULL) {
        init = false;
        thread_static = false;
        statik = false;
        clazz = clas;
        if (thiz == NULL) return;   // old code dereferenced thiz before this check

        init = true;
        parent = thiz->parent;
        offset = thiz->offset;
        name = thiz->name;
        token = thiz->token;
        type = thiz->type;
        statik = CheckStatic();
    }

    DWORD get_offset() {
        return offset;
    }

    T get() {
        if (!init || thread_static) return T();
        if (statik) {
            return *(T *) ((uint64_t) parent->static_fields + offset);
        }
        return *(T *) ((uint64_t) clazz + offset);
    }

    void set(T val) {
        if (!init || thread_static) return;
        if (statik) {
            *(T *) ((uint64_t) parent->static_fields + offset) = val;
            return;
        }
        *(T *) ((uint64_t) clazz + offset) = val;
    }

    operator T() {
        return get();
    }

    void operator=(T val) {
        set(val);
    }

    bool operator==(Field other) {
        if (!init) return false;
        return (type == other.type && parent == other.parent &&
                offset == other.offset && name == other.name && token == other.token);
    }

    T operator()() {
        return get();
    }
};

class LoadClass {
    // The old constructors looped forever (and without sleeping, i.e. at 100%
    // CPU) when a class was not found, so `thisclass == nullptr` checks and
    // NotifyMissing() never ran and the whole hack thread hung there.
    // Now every lookup gives up after kMaxTries * kRetryDelayUs (20 seconds),
    // leaving thisclass == nullptr.
    static constexpr int kMaxTries = 40;
    static constexpr useconds_t kRetryDelayUs = 500000;

    void *get_il2cpp() {
        void *mod = 0;
        while (!mod) {
            mod = dlopen(OBFUSCATE("libil2cpp.so"), 4);
            if (!mod) usleep(100000);
        }
        return mod;
    }

    Il2CppClass1 *GetClassFromName(const char *name_space, const char *type_name) {
        void *il2cpp = get_il2cpp();
        auto domain_get = (domain_get_t) dlsym(il2cpp, OBFUSCATE("il2cpp_domain_get"));
        auto domain_get_assemblies = (domain_get_assemblies_t) dlsym(il2cpp, OBFUSCATE(
                "il2cpp_domain_get_assemblies"));
        auto assembly_get_image = (assembly_get_image_t) dlsym(il2cpp, OBFUSCATE(
                "il2cpp_assembly_get_image"));
        auto class_from_name = (class_from_name_t) dlsym(il2cpp,
                                                         OBFUSCATE("il2cpp_class_from_name"));
        if (!domain_get || !domain_get_assemblies || !assembly_get_image || !class_from_name) {
            return nullptr;
        }

        auto dom = domain_get();
        if (!dom) {
            return nullptr;
        }
        size_t assemb_count = 0;
        const Il2CppAssembly **allAssemb = domain_get_assemblies(dom, &assemb_count);
        if (!allAssemb) return nullptr;

        for (size_t i = 0; i < assemb_count; i++) {
            auto assemb = allAssemb[i];
            auto img = assembly_get_image(assemb);
            if (!img) {
                continue;
            }
            auto klass = class_from_name(img, name_space, type_name);
            if (klass) {
                namespaze_txt = name_space;
                clazz_txt = type_name;
                dllname_txt = img->name;
                dll = img;
                return klass;
            }
        }
        return nullptr;
    }

public:
    const Il2CppImage *dll = nullptr;
    Il2CppClass1 *thisclass = nullptr;
    const char *namespaze_txt = nullptr;
    const char *clazz_txt = nullptr;
    const char *dllname_txt = nullptr;

    LoadClass(const char *namespaze, const char *clazz) {
        thisclass = nullptr;
        for (int i = 0; i < kMaxTries && !thisclass; i++) {
            thisclass = GetClassFromName(namespaze, clazz);
            if (!thisclass) usleep(kRetryDelayUs);
        }
        if (!thisclass) LOGI(OBFUSCATE("LoadClass: class not found"));
    }

    LoadClass(const char *namespaze, const char *clazz, const char *dllname) {
        void *il2cpp = get_il2cpp();
        auto domain_assembly_open = (domain_assembly_open_t) dlsym(il2cpp, OBFUSCATE(
                "il2cpp_domain_assembly_open"));
        auto assembly_get_image = (assembly_get_image_t) dlsym(il2cpp, OBFUSCATE(
                "il2cpp_assembly_get_image"));
        auto domain_get = (domain_get_t) dlsym(il2cpp, OBFUSCATE("il2cpp_domain_get"));
        auto class_from_name = (class_from_name_t) dlsym(il2cpp,
                                                         OBFUSCATE("il2cpp_class_from_name"));
        thisclass = nullptr;
        if (!domain_assembly_open || !assembly_get_image || !domain_get || !class_from_name) return;

        for (int i = 0; i < kMaxTries && !thisclass; i++) {
            auto dom = domain_get();
            if (dom) {
                auto assemb = domain_assembly_open(dom, dllname);
                if (assemb) {
                    dll = assembly_get_image(assemb);
                    if (dll) thisclass = class_from_name(dll, namespaze, clazz);
                }
            }
            if (!thisclass) usleep(kRetryDelayUs);
        }
        if (!thisclass) LOGI(OBFUSCATE("LoadClass: class not found"));
    }

    FieldInfo1 *GetFieldInfoByName(const char *name) {
        if (!thisclass) return nullptr;
        auto class_get_field_from_name = (class_get_field_from_name_t) dlsym(get_il2cpp(),
                                                                             OBFUSCATE(
                                                                                     "il2cpp_class_get_field_from_name"));
        if (!class_get_field_from_name) return nullptr;
        return class_get_field_from_name(thisclass, name);
    }

    template<typename T>
    Field<T> GetFieldByName(const char *name) {
        return Field<T>(GetFieldInfoByName(name), (void *) thisclass);
    }

    DWORD GetFieldOffset(const char *name) {
        FieldInfo1 *f = GetFieldInfoByName(name);
        return f ? f->offset : 0;
    }

    DWORD GetFieldOffset(FieldInfo1 *filed) {
        return filed ? filed->offset : 0;
    }

    MethodInfo1 *GetMethodInfoByName(const char *name, int paramcount) {
        if (!thisclass) return nullptr;
        auto class_get_method_from_name = (class_get_method_from_name_t) dlsym(get_il2cpp(),
                                                                               OBFUSCATE(
                                                                                       "il2cpp_class_get_method_from_name"));
        if (!class_get_method_from_name) return nullptr;
        return class_get_method_from_name(thisclass, name, paramcount);
    }

    // Returns the ABSOLUTE address of the method (methodPointer), or 0.
    DWORD GetMethodOffsetByName(const char *name, int paramcount) {
        auto res = GetMethodInfoByName(name, paramcount);
        if (res && res->methodPointer)
            return (DWORD) res->methodPointer;
        return 0;
    }
};

void *get_Method(const char *str) {
    void *(*il2cpp_resolve_icall_0)(const char *str) = nullptr;
    void *h = nullptr;
    while (!h) {
        h = dlopen(OBFUSCATE("libil2cpp.so"), 4);
        if (!h) usleep(100000);
    }
    do {
        il2cpp_resolve_icall_0 = (void *(*)(const char *)) dlsym(h,
                                                                 OBFUSCATE("il2cpp_resolve_icall"));
        if (!il2cpp_resolve_icall_0) usleep(100000);
    } while (!il2cpp_resolve_icall_0);
    return il2cpp_resolve_icall_0(str);
}

#define InitResolveFunc(x, y) *reinterpret_cast<void **>(&x) = get_Method(y)
#define InitFunc(x, y) if (y != 0) *reinterpret_cast<void **>(&x) = (void *)(y)
#define FieldBN(myfield, type, inst, nameSpacec, clazzz, fieldName, key) Field<type> myfield = (new LoadClass(OBFUSCATE_KEY(nameSpacec, key), OBFUSCATE_KEY(clazzz, key)))->GetFieldByName<type>(OBFUSCATE_KEY(fieldName, key)); myfield.clazz = inst
