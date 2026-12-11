#include <cstdio>
#include <cstdint>

#include "mozilla/Utf8.h"

#include "js/Class.h"
#include "js/CompilationAndEvaluation.h"
#include "js/CompileOptions.h"
#include "js/Context.h"
#include "js/GlobalObject.h"
#include "js/Initialization.h"
#include "js/Realm.h"
#include "js/RealmOptions.h"
#include "js/RootingAPI.h"
#include "js/SourceText.h"
#include "js/Value.h"

namespace {

constexpr uint32_t kHeapLimitBytes = 64U * 1024U * 1024U;

const JSClass kGlobalClass = {
    "RainInseeSmoke",
    JSCLASS_GLOBAL_FLAGS,
    &JS::DefaultGlobalClassOps,
};

int EvaluateSmokeScript(JSContext* cx) {
    JS::RealmOptions realmOptions;
    JS::RootedObject global(
        cx, JS_NewGlobalObject(cx, &kGlobalClass, nullptr,
                               JS::FireOnNewGlobalHook, realmOptions));
    if (!global) {
        std::fprintf(stderr, "JS_NewGlobalObject failed.\n");
        return 20;
    }

    JSAutoRealm realm(cx, global);
    if (!JS::InitRealmStandardClasses(cx)) {
        std::fprintf(stderr, "InitRealmStandardClasses failed.\n");
        return 21;
    }

    constexpr char kScript[] =
        "globalThis.__rain_insee_smoke_result = 40 + 2; "
        "globalThis.__rain_insee_smoke_result === 42;";

    JS::SourceText<mozilla::Utf8Unit> source;
    if (!source.init(
            cx,
            reinterpret_cast<const mozilla::Utf8Unit*>(kScript),
            sizeof(kScript) - 1,
            JS::SourceOwnership::Borrowed)) {
        std::fprintf(stderr, "SourceText initialization failed.\n");
        return 22;
    }

    JS::CompileOptions options(cx);
    options.setFileAndLine("rain-insee-jsapi-smoke.js", 1);

    JS::RootedValue result(cx);
    if (!JS::Evaluate(cx, options, source, &result)) {
        std::fprintf(stderr, "JS::Evaluate failed.\n");
        return 23;
    }

    if (!result.isBoolean() || !result.toBoolean()) {
        std::fprintf(stderr, "SpiderMonkey returned an unexpected result.\n");
        return 24;
    }

    return 0;
}

}  // namespace

int main() {
    if (!JS_Init()) {
        std::fprintf(stderr, "JS_Init failed.\n");
        return 10;
    }

    JSContext* cx = JS_NewContext(kHeapLimitBytes);
    if (!cx) {
        std::fprintf(stderr, "JS_NewContext failed.\n");
        JS_ShutDown();
        return 11;
    }

    const int result = EvaluateSmokeScript(cx);

    // SpiderMonkey requires the context to be destroyed on its owning thread.
    JS_DestroyContext(cx);
    JS_ShutDown();

    if (result == 0) {
        std::puts("RAIN INSEE JSAPI smoke test passed.");
    }
    return result;
}
