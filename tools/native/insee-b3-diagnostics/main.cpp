#include <cstdio>
#include <atomic>
#include <cstdint>
#include <cstring>
#include <exception>
#include <thread>

#include "mozilla/Utf8.h"

#include "js/Class.h"
#include "js/CompilationAndEvaluation.h"
#include "js/CompileOptions.h"
#include "js/Context.h"
#include "js/GCAPI.h"
#include "js/GlobalObject.h"
#include "js/Initialization.h"
#include "js/Interrupt.h"
#include "js/Realm.h"
#include "js/RealmOptions.h"
#include "js/RootingAPI.h"
#include "js/SourceText.h"
#include "js/Value.h"

namespace {
constexpr uint32_t kHeapLimitBytes = 64U * 1024U * 1024U;
const JSClass kGlobalClass = {
    "RainInseeB3Diagnostics", JSCLASS_GLOBAL_FLAGS,
    &JS::DefaultGlobalClassOps,
};
std::atomic<bool> g_interrupt_callback_called{false};

bool OnInterrupt(JSContext*) {
  g_interrupt_callback_called.store(true, std::memory_order_release);
  return true;
}

void Log(const char* stage) {
  std::fprintf(stderr, "INSEE_B3_STAGE=%s\n", stage);
  std::fflush(stderr);
}

int RunOnOwnerThread(bool initializeSelfHostedCode) {
  Log("OWNER_THREAD_BEGIN");
  Log("JS_NEW_CONTEXT_BEGIN");
  JSContext* cx = JS_NewContext(kHeapLimitBytes);
  if (!cx) {
    Log("JS_NEW_CONTEXT_FAILED");
    return 10;
  }
  Log("JS_NEW_CONTEXT_OK");

  if (initializeSelfHostedCode) {
    Log("INIT_SELF_HOSTED_CODE_BEGIN");
    if (!JS::InitSelfHostedCode(cx)) {
      Log("INIT_SELF_HOSTED_CODE_FAILED");
      JS_DestroyContext(cx);
      Log("JS_DESTROY_CONTEXT_OK");
      return 11;
    }
    Log("INIT_SELF_HOSTED_CODE_OK");
  } else {
    Log("INIT_SELF_HOSTED_CODE_SKIPPED_NEGATIVE_CONTROL");
  }

  int result = 0;
  {
    JS::RealmOptions realmOptions;
    Log("JS_NEW_GLOBAL_OBJECT_BEGIN");
    JS::RootedObject global(
        cx, JS_NewGlobalObject(cx, &kGlobalClass, nullptr,
                               JS::DontFireOnNewGlobalHook, realmOptions));
    if (!global) {
      Log("JS_NEW_GLOBAL_OBJECT_FAILED");
      result = 12;
    } else {
      Log("JS_NEW_GLOBAL_OBJECT_OK");
      {
        Log("JS_ENTER_REALM_BEGIN");
        JSAutoRealm realm(cx, global);
        Log("JS_ENTER_REALM_OK");

        Log("INIT_REALM_STANDARD_CLASSES_BEGIN");
        if (!JS::InitRealmStandardClasses(cx)) {
          Log("INIT_REALM_STANDARD_CLASSES_FAILED");
          result = 13;
        } else {
          Log("INIT_REALM_STANDARD_CLASSES_OK");
          JS_FireOnNewGlobalObject(cx, global);
          Log("JS_FIRE_NEW_GLOBAL_HOOK_OK");
          constexpr char kScript[] =
              "globalThis.__rain_insee_b3 = 40 + 2; "
              "globalThis.__rain_insee_b3 === 42;";
          JS::SourceText<mozilla::Utf8Unit> source;
          Log("SOURCE_TEXT_INIT_BEGIN");
          if (!source.init(
                  cx,
                  reinterpret_cast<const mozilla::Utf8Unit*>(kScript),
                  sizeof(kScript) - 1,
                  JS::SourceOwnership::Borrowed)) {
            Log("SOURCE_TEXT_INIT_FAILED");
            result = 14;
          } else {
            Log("SOURCE_TEXT_INIT_OK");
            JS::CompileOptions options(cx);
            options.setFileAndLine("rain-insee-b3-diagnostics.js", 1);
            JS::RootedValue value(cx);
            Log("JS_EVALUATE_BEGIN");
            if (!JS::Evaluate(cx, options, source, &value)) {
              Log("JS_EVALUATE_FAILED");
              result = 15;
            } else if (!value.isBoolean() || !value.toBoolean()) {
              Log("JS_EVALUATE_UNEXPECTED_RESULT");
              result = 16;
            } else {
              Log("JS_EVALUATE_OK");
            }
          }
        }

        if (result == 0) {
          Log("JS_GC_BEGIN");
          const uint32_t majorGcBefore =
              JS_GetGCParameter(cx, JSGC_MAJOR_GC_NUMBER);
          JS_GC(cx, JS::GCReason::API);
          const uint32_t majorGcAfter =
              JS_GetGCParameter(cx, JSGC_MAJOR_GC_NUMBER);
          if (majorGcAfter <= majorGcBefore) {
            Log("JS_GC_FAILED");
            result = 17;
          } else {
            Log("JS_GC_OK");
          }
        }

        if (result == 0) {
          Log("JS_INTERRUPT_CALLBACK_REGISTER_BEGIN");
          g_interrupt_callback_called.store(false, std::memory_order_release);
          if (!JS_AddInterruptCallback(cx, &OnInterrupt)) {
            Log("JS_INTERRUPT_CALLBACK_REGISTER_FAILED");
            result = 18;
          } else {
            std::thread requester([cx]() { JS_RequestInterruptCallback(cx); });
            requester.join();
            if (!JS_CheckForInterrupt(cx) ||
                !g_interrupt_callback_called.load(std::memory_order_acquire)) {
              Log("JS_INTERRUPT_CALLBACK_FAILED");
              result = 19;
            } else {
              Log("JS_INTERRUPT_CALLBACK_OK");
            }
          }
        }
      }
      Log("JS_LEAVE_REALM_OK");
    }
  }

  Log("JS_DESTROY_CONTEXT_BEGIN");
  JS_DestroyContext(cx);
  Log("JS_DESTROY_CONTEXT_OK");
  Log("OWNER_THREAD_END");
  return result;
}
}  // namespace

int main(int argc, char** argv) {
  bool initializeSelfHostedCode = true;
  if (argc == 2 && std::strcmp(argv[1], "--probe=legacy-sequence") == 0) {
    initializeSelfHostedCode = false;
  } else if (argc == 2 &&
             std::strcmp(argv[1], "--probe=corrected-sequence") == 0) {
    initializeSelfHostedCode = true;
  } else {
    std::fprintf(stderr,
                 "Usage: %s --probe=legacy-sequence|--probe=corrected-sequence\n",
                 argv[0]);
    return 2;
  }

  Log("JS_INIT_BEGIN");
  if (!JS_Init()) {
    Log("JS_INIT_FAILED");
    return 3;
  }
  Log("JS_INIT_OK");

  int result = 0;
  try {
    std::thread owner([&result, initializeSelfHostedCode]() {
      result = RunOnOwnerThread(initializeSelfHostedCode);
    });
    owner.join();
  } catch (const std::exception& error) {
    std::fprintf(stderr, "OWNER_THREAD_EXCEPTION=%s\n", error.what());
    result = 4;
  }

  Log("JS_SHUTDOWN_BEGIN");
  JS_ShutDown();
  Log("JS_SHUTDOWN_OK");

  if (result == 0) {
    Log(initializeSelfHostedCode ? "CORRECTED_SEQUENCE_PASS"
                                 : "LEGACY_SEQUENCE_PASS");
  } else {
    std::fprintf(stderr, "INSEE_B3_EXIT_CODE=%d\n", result);
  }
  return result;
}
