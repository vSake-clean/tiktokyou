// TikTok You native hook runtime (replacement libttmod.so).
//
// The proprietary libttmod.so bundles an LSPlant build that cannot initialise on newer ART mainline
// trains (ClassLinker::FixupStaticTrampolines and Instrumentation::InitializeMethodsCode are gone).
// When that happens its hook0 silently returns the target method itself as the "backup", so no hook
// ever fires and constructor hooks fail with "Constructor cannot be cast to Method".
//
// This library keeps the original for everything that still works: it is shipped next to this one
// as libttmod_orig.so, loaded from JNI_OnLoad, and its own JNI_OnLoad registers the CommonUtils
// natives, the crash guard, native logging and the hidden-API helpers. Afterwards the hook natives of
// com.windukk.hook.HookBridge (initialize0, hook0, unhook0, isHooked0, deoptimize0,
// makeClassInheritable0) are re-registered here on top of a current LSPlant. If the original cannot
// be loaded, harmless stand-ins are registered for its natives so Java never hits
// UnsatisfiedLinkError.
//
// Inline hooks of ART internals go through the host's own ShadowHook (libshadowhook.so ships with
// TikTok and is initialised by it), in UNIQUE mode per hook, like the original did.

#include <android/log.h>
#include <dlfcn.h>
#include <jni.h>

#include <cstdint>
#include <cstring>
#include <mutex>
#include <string>
#include <string_view>
#include <unordered_map>

#include "lsplant.hpp"
#include "xdl.h"

namespace {

constexpr const char *kTag = "TTModHook";
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, kTag, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, kTag, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, kTag, __VA_ARGS__)

constexpr const char *kHookBridgeClass = "com/windukk/hook/HookBridge";
constexpr const char *kCommonUtilsClass = "com/ss/android/ugc/aweme/utils/CommonUtils";
constexpr const char *kOriginalLibrary = "libttmod_orig.so";

// ---------------------------------------------------------------------------------------------
// ShadowHook (host copy)

// shadowhook.h (2.x): SHADOWHOOK_MODE_SHARED = 0; hook flag SHADOWHOOK_HOOK_WITH_UNIQUE_MODE.
constexpr int kShadowHookModeShared = 0;
constexpr uint32_t kShadowHookWithUniqueMode = TTMOD_SHADOWHOOK_UNIQUE_FLAG;

using ShInit = int (*)(int mode, bool debuggable);
using ShHookFuncAddr2 = void *(*)(void *func_addr, void *new_addr, void **orig_addr, uint32_t flags,
                                  ...);
using ShUnhook = int (*)(void *stub);
using ShGetErrno = int (*)();
using ShToErrmsg = const char *(*)(int error_number);

ShHookFuncAddr2 sh_hook_func_addr_2 = nullptr;
ShUnhook sh_unhook = nullptr;
ShGetErrno sh_get_errno = nullptr;
ShToErrmsg sh_to_errmsg = nullptr;

std::mutex g_stub_lock;
std::unordered_map<void *, void *> g_stubs;  // hooked function -> ShadowHook stub

void *InlineHooker(void *target, void *hooker) {
    void *original = nullptr;
    void *stub = sh_hook_func_addr_2(target, hooker, &original, kShadowHookWithUniqueMode);
    if (stub == nullptr) {
        int error = sh_get_errno ? sh_get_errno() : -1;
        LOGE("ShadowHook hook of %p failed: %d - %s", target, error,
             sh_to_errmsg ? sh_to_errmsg(error) : "?");
        return nullptr;
    }
    std::lock_guard lock(g_stub_lock);
    g_stubs[target] = stub;
    return original;
}

bool InlineUnhooker(void *target) {
    void *stub;
    {
        std::lock_guard lock(g_stub_lock);
        auto it = g_stubs.find(target);
        if (it == g_stubs.end()) return false;
        stub = it->second;
        g_stubs.erase(it);
    }
    return sh_unhook(stub) == 0;
}

// ---------------------------------------------------------------------------------------------
// LSPlant

void *g_art = nullptr;
bool g_lsplant_ready = false;

void *ResolveArtSymbol(std::string_view name) {
    std::string symbol(name);
    void *address = xdl_sym(g_art, symbol.c_str(), nullptr);
    return address ? address : xdl_dsym(g_art, symbol.c_str(), nullptr);
}

void *ResolveArtSymbolPrefix(std::string_view prefix) {
    std::string symbol(prefix);
    void *address = xdl_sym(g_art, symbol.c_str(), nullptr);
    return address ? address : xdl_dsym_prefix(g_art, symbol.c_str(), nullptr);
}

bool InitLsplant(JNIEnv *env) {
    void *shadowhook = dlopen("libshadowhook.so", RTLD_NOW);
    if (shadowhook == nullptr) {
        LOGE("Cannot open libshadowhook.so: %s", dlerror());
        return false;
    }
    auto sh_init = reinterpret_cast<ShInit>(dlsym(shadowhook, "shadowhook_init"));
    sh_hook_func_addr_2 =
        reinterpret_cast<ShHookFuncAddr2>(dlsym(shadowhook, "shadowhook_hook_func_addr_2"));
    sh_unhook = reinterpret_cast<ShUnhook>(dlsym(shadowhook, "shadowhook_unhook"));
    sh_get_errno = reinterpret_cast<ShGetErrno>(dlsym(shadowhook, "shadowhook_get_errno"));
    sh_to_errmsg = reinterpret_cast<ShToErrmsg>(dlsym(shadowhook, "shadowhook_to_errmsg"));
    if (sh_init == nullptr || sh_hook_func_addr_2 == nullptr || sh_unhook == nullptr) {
        LOGE("libshadowhook.so lacks the expected API");
        return false;
    }
    // Normally the host has already initialised ShadowHook; a second init only reports the result.
    if (int result = sh_init(kShadowHookModeShared, false); result != 0) {
        LOGE("ShadowHook init failed: %d - %s", result, sh_to_errmsg ? sh_to_errmsg(result) : "?");
        return false;
    }

    g_art = xdl_open("libart.so", XDL_DEFAULT);
    if (g_art == nullptr) {
        LOGE("Cannot open libart.so");
        return false;
    }
    lsplant::InitInfo info{
        .inline_hooker = InlineHooker,
        .inline_unhooker = InlineUnhooker,
        .art_symbol_resolver = ResolveArtSymbol,
        .art_symbol_prefix_resolver = ResolveArtSymbolPrefix,
        .generated_class_name = "TTUHooker_",
        .generated_source_name = "TTU",
    };
    bool ok = lsplant::Init(env, info);
    if (env->ExceptionCheck()) {
        env->ExceptionDescribe();
        env->ExceptionClear();
        ok = false;
    }
    LOGI("LSPlant runtime %s", ok ? "initialized" : "FAILED to initialize");
    return ok;
}

// ---------------------------------------------------------------------------------------------
// HookBridge natives served by this library

jboolean Initialize0(JNIEnv *env, jclass, jstring) {
    static std::once_flag once;
    std::call_once(once, [env] { g_lsplant_ready = InitLsplant(env); });
    return g_lsplant_ready;
}

jobject Hook0(JNIEnv *env, jclass, jobject hooker, jobject target, jobject callback) {
    if (!g_lsplant_ready) {
        // Same as the original library without a working runtime: the hook is a no-op.
        return target;
    }
    jobject backup = lsplant::Hook(env, target, hooker, callback);
    if (backup == nullptr) LOGE("LSPlant could not hook a method");
    return backup;
}

jboolean Unhook0(JNIEnv *env, jclass, jobject target) {
    return g_lsplant_ready && lsplant::UnHook(env, target);
}

jboolean IsHooked0(JNIEnv *env, jclass, jobject target) {
    return g_lsplant_ready && lsplant::IsHooked(env, target);
}

jboolean Deoptimize0(JNIEnv *env, jclass, jobject target) {
    return g_lsplant_ready && lsplant::Deoptimize(env, target);
}

jboolean MakeClassInheritable0(JNIEnv *env, jclass, jclass target) {
    return g_lsplant_ready && lsplant::MakeClassInheritable(env, target);
}

const JNINativeMethod kHookMethods[] = {
    {"initialize0", "(Ljava/lang/String;)Z", reinterpret_cast<void *>(Initialize0)},
    {"hook0",
     "(Ljava/lang/Object;Ljava/lang/reflect/Member;Ljava/lang/reflect/Method;)"
     "Ljava/lang/reflect/Member;",
     reinterpret_cast<void *>(Hook0)},
    {"unhook0", "(Ljava/lang/reflect/Member;)Z", reinterpret_cast<void *>(Unhook0)},
    {"isHooked0", "(Ljava/lang/reflect/Member;)Z", reinterpret_cast<void *>(IsHooked0)},
    {"deoptimize0", "(Ljava/lang/reflect/Member;)Z", reinterpret_cast<void *>(Deoptimize0)},
    {"makeClassInheritable0", "(Ljava/lang/Class;)Z",
     reinterpret_cast<void *>(MakeClassInheritable0)},
};

// Stand-ins for the original's natives, used only when libttmod_orig.so cannot be loaded.
jboolean ReturnFalse(JNIEnv *, jclass) { return JNI_FALSE; }
jboolean InstallCrashGuardStub(JNIEnv *, jclass, jstring, jboolean) { return JNI_FALSE; }
void SetCrashContextStub(JNIEnv *, jclass, jstring) {}
void SetCrashStartupStub(JNIEnv *, jclass, jboolean) {}
void ResumeNativeLoggingStub(JNIEnv *, jclass) {}
void CommonUtilsInitStub(JNIEnv *, jclass, jobject) {}
jboolean VerifySignatureStub(JNIEnv *, jclass, jobject) { return JNI_TRUE; }

const JNINativeMethod kHookBridgeStubs[] = {
    {"disableHiddenApiRestrictions0", "()Z", reinterpret_cast<void *>(ReturnFalse)},
    {"disableProfileSaver0", "()Z", reinterpret_cast<void *>(ReturnFalse)},
    {"installCrashGuard0", "(Ljava/lang/String;Z)Z", reinterpret_cast<void *>(InstallCrashGuardStub)},
    {"setCrashContext0", "(Ljava/lang/String;)V", reinterpret_cast<void *>(SetCrashContextStub)},
    {"setCrashStartup0", "(Z)V", reinterpret_cast<void *>(SetCrashStartupStub)},
    {"pauseNativeLogging0", "()Z", reinterpret_cast<void *>(ReturnFalse)},
    {"resumeNativeLogging0", "()V", reinterpret_cast<void *>(ResumeNativeLoggingStub)},
};

const JNINativeMethod kCommonUtilsStubs[] = {
    {"init", "(Landroid/content/Context;)V", reinterpret_cast<void *>(CommonUtilsInitStub)},
    {"verifySignatureNative", "(Landroid/content/Context;)Z",
     reinterpret_cast<void *>(VerifySignatureStub)},
};

// ---------------------------------------------------------------------------------------------
// Loading the original library

using RegisterNativesFn = jint (*)(JNIEnv *, jclass, const JNINativeMethod *, jint);
RegisterNativesFn g_real_register_natives = nullptr;
int g_original_registrations = 0;

jint CountingRegisterNatives(JNIEnv *env, jclass clazz, const JNINativeMethod *methods, jint count) {
    jint result = g_real_register_natives(env, clazz, methods, count);
    if (result == JNI_OK) g_original_registrations += count;
    return result;
}

bool LoadOriginal(JavaVM *vm, JNIEnv *env, void *reserved) {
    void *handle = dlopen(kOriginalLibrary, RTLD_NOW);
    if (handle == nullptr) {
        LOGW("Cannot load %s: %s", kOriginalLibrary, dlerror());
        return false;
    }
    auto on_load = reinterpret_cast<jint (*)(JavaVM *, void *)>(dlsym(handle, "JNI_OnLoad"));
    if (on_load == nullptr) {
        LOGW("%s has no JNI_OnLoad", kOriginalLibrary);
        return false;
    }
    // Count what the original registers: swap RegisterNatives in this thread's function table for
    // the duration of its JNI_OnLoad (it gets the same JNIEnv back from GetEnv).
    JNINativeInterface table = *env->functions;
    g_real_register_natives = table.RegisterNatives;
    table.RegisterNatives = CountingRegisterNatives;
    const JNINativeInterface *saved = env->functions;
    env->functions = &table;
    jint version = on_load(vm, reserved);
    env->functions = saved;
    if (env->ExceptionCheck()) {
        env->ExceptionDescribe();
        env->ExceptionClear();
    }
    LOGI("%s loaded: JNI_OnLoad=%d, %d native method(s) registered", kOriginalLibrary, version,
         g_original_registrations);
    return version > 0 && g_original_registrations > 0;
}

template <size_t N>
void Register(JNIEnv *env, const char *class_name, const JNINativeMethod (&methods)[N]) {
    jclass clazz = env->FindClass(class_name);
    if (clazz == nullptr) {
        env->ExceptionClear();
        LOGW("Class %s not found, natives not registered", class_name);
        return;
    }
    if (env->RegisterNatives(clazz, methods, N) != JNI_OK) {
        env->ExceptionClear();
        LOGE("RegisterNatives failed for %s", class_name);
    }
    env->DeleteLocalRef(clazz);
}

}  // namespace

extern "C" JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM *vm, void *reserved) {
    JNIEnv *env = nullptr;
    if (vm->GetEnv(reinterpret_cast<void **>(&env), JNI_VERSION_1_6) != JNI_OK) return JNI_ERR;
    if (!LoadOriginal(vm, env, reserved)) {
        LOGW("Running without the original library: registering stand-ins");
        Register(env, kHookBridgeClass, kHookBridgeStubs);
        Register(env, kCommonUtilsClass, kCommonUtilsStubs);
    }
    Register(env, kHookBridgeClass, kHookMethods);
    return JNI_VERSION_1_6;
}
