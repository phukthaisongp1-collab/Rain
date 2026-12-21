#include <jni.h>
#include <android/log.h>

#include <atomic>
#include <cstdint>
#include <exception>
#include <string>
#include <thread>
#include <vector>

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
constexpr char kLogTag[] = "RAIN_INSEE";
const JSClass kGlobalClass = {
    "RainInseeAndroidDiagnostic", JSCLASS_GLOBAL_FLAGS,
    &JS::DefaultGlobalClassOps,
};
std::atomic_flag g_probe_started = ATOMIC_FLAG_INIT;
std::atomic<bool> g_interrupt_callback_called{false};

bool OnInterrupt(JSContext*) {
  g_interrupt_callback_called.store(true, std::memory_order_release);
  return true;
}

void Log(std::vector<std::string>& stages, const char* stage) {
  stages.emplace_back(stage);
  __android_log_write(ANDROID_LOG_INFO, kLogTag, stage);
}

int RunOnOwnerThread(std::vector<std::string>& stages) {
  Log(stages, "OWNER_THREAD_BEGIN");
  Log(stages, "JS_NEW_CONTEXT_BEGIN");
  JSContext* cx = JS_NewContext(kHeapLimitBytes);
  if (!cx) {
    Log(stages, "JS_NEW_CONTEXT_FAILED");
    return 10;
  }
  Log(stages, "JS_NEW_CONTEXT_OK");

  Log(stages, "INIT_SELF_HOSTED_CODE_BEGIN");
  if (!JS::InitSelfHostedCode(cx)) {
    Log(stages, "INIT_SELF_HOSTED_CODE_FAILED");
    JS_DestroyContext(cx);
    Log(stages, "JS_DESTROY_CONTEXT_OK");
    return 11;
  }
  Log(stages, "INIT_SELF_HOSTED_CODE_OK");

  int result = 0;
  {
    JS::RealmOptions realmOptions;
    Log(stages, "JS_NEW_GLOBAL_OBJECT_BEGIN");
    JS::RootedObject global(
        cx, JS_NewGlobalObject(cx, &kGlobalClass, nullptr,
                               JS::DontFireOnNewGlobalHook, realmOptions));
    if (!global) {
      Log(stages, "JS_NEW_GLOBAL_OBJECT_FAILED");
      result = 12;
    } else {
      Log(stages, "JS_NEW_GLOBAL_OBJECT_OK");
      {
        Log(stages, "JS_ENTER_REALM_BEGIN");
        JSAutoRealm realm(cx, global);
        Log(stages, "JS_ENTER_REALM_OK");

        Log(stages, "INIT_REALM_STANDARD_CLASSES_BEGIN");
        if (!JS::InitRealmStandardClasses(cx)) {
          Log(stages, "INIT_REALM_STANDARD_CLASSES_FAILED");
          result = 13;
        } else {
          Log(stages, "INIT_REALM_STANDARD_CLASSES_OK");
          JS_FireOnNewGlobalObject(cx, global);
          Log(stages, "JS_FIRE_NEW_GLOBAL_HOOK_OK");

          constexpr char kScript[] =
              "globalThis.__rain_insee_android = 40 + 2; "
              "globalThis.__rain_insee_android === 42;";
          JS::SourceText<mozilla::Utf8Unit> source;
          Log(stages, "SOURCE_TEXT_INIT_BEGIN");
          if (!source.init(
                  cx,
                  reinterpret_cast<const mozilla::Utf8Unit*>(kScript),
                  sizeof(kScript) - 1,
                  JS::SourceOwnership::Borrowed)) {
            Log(stages, "SOURCE_TEXT_INIT_FAILED");
            result = 14;
          } else {
            Log(stages, "SOURCE_TEXT_INIT_OK");
            JS::CompileOptions options(cx);
            options.setFileAndLine("rain-insee-android-diagnostic.js", 1);
            JS::RootedValue value(cx);
            Log(stages, "JS_EVALUATE_BEGIN");
            if (!JS::Evaluate(cx, options, source, &value)) {
              Log(stages, "JS_EVALUATE_FAILED");
              result = 15;
            } else if (!value.isBoolean() || !value.toBoolean()) {
              Log(stages, "JS_EVALUATE_UNEXPECTED_RESULT");
              result = 16;
            } else {
              Log(stages, "JS_EVALUATE_OK");
            }
          }
        }

        if (result == 0) {
          Log(stages, "JS_GC_BEGIN");
          const uint32_t majorGcBefore =
              JS_GetGCParameter(cx, JSGC_MAJOR_GC_NUMBER);
          JS_GC(cx, JS::GCReason::API);
          const uint32_t majorGcAfter =
              JS_GetGCParameter(cx, JSGC_MAJOR_GC_NUMBER);
          if (majorGcAfter <= majorGcBefore) {
            Log(stages, "JS_GC_FAILED");
            result = 17;
          } else {
            Log(stages, "JS_GC_OK");
          }
        }

        if (result == 0) {
          Log(stages, "JS_INTERRUPT_CALLBACK_REGISTER_BEGIN");
          g_interrupt_callback_called.store(false, std::memory_order_release);
          if (!JS_AddInterruptCallback(cx, &OnInterrupt)) {
            Log(stages, "JS_INTERRUPT_CALLBACK_REGISTER_FAILED");
            result = 18;
          } else {
            std::thread requester([cx]() { JS_RequestInterruptCallback(cx); });
            requester.join();
            if (!JS_CheckForInterrupt(cx) ||
                !g_interrupt_callback_called.load(std::memory_order_acquire)) {
              Log(stages, "JS_INTERRUPT_CALLBACK_FAILED");
              result = 19;
            } else {
              Log(stages, "JS_INTERRUPT_CALLBACK_OK");
            }
          }
        }
      }
      Log(stages, "JS_LEAVE_REALM_OK");
    }
  }

  Log(stages, "JS_DESTROY_CONTEXT_BEGIN");
  JS_DestroyContext(cx);
  Log(stages, "JS_DESTROY_CONTEXT_OK");
  Log(stages, "OWNER_THREAD_END");
  return result;
}

std::string RunCorrectedProbe() {
  std::vector<std::string> stages;
  if (g_probe_started.test_and_set()) {
    return "INSEE_NATIVE_PROBE_ALREADY_EXECUTED\n"
           "Close and relaunch the diagnostic app to run it again.\n"
           "RESULT: FAIL";
  }

  Log(stages, "JS_INIT_BEGIN");
  if (!JS_Init()) {
    Log(stages, "JS_INIT_FAILED");
    return "JS_INIT_FAILED\nRESULT: FAIL";
  }
  Log(stages, "JS_INIT_OK");

  int result = 0;
  try {
    std::thread owner([&stages, &result]() {
      try {
        result = RunOnOwnerThread(stages);
      } catch (const std::exception& error) {
        stages.emplace_back(std::string("OWNER_THREAD_EXCEPTION=") + error.what());
        result = 5;
      } catch (...) {
        stages.emplace_back("OWNER_THREAD_EXCEPTION=unknown");
        result = 6;
      }
    });
    owner.join();
  } catch (const std::exception& error) {
    stages.emplace_back(std::string("OWNER_THREAD_EXCEPTION=") + error.what());
    result = 4;
  }

  Log(stages, "JS_SHUTDOWN_BEGIN");
  JS_ShutDown();
  Log(stages, "JS_SHUTDOWN_OK");

  if (result == 0) {
    Log(stages, "CORRECTED_SEQUENCE_PASS");
  } else {
    stages.emplace_back("INSEE_B3_EXIT_CODE=" + std::to_string(result));
  }

  std::string output;
  for (const auto& stage : stages) {
    output.append(stage);
    output.push_back('\n');
  }
  output.append(result == 0 ? "RESULT: PASS" : "RESULT: FAIL");
  return output;
}
}  // namespace

extern "C" JNIEXPORT jstring JNICALL
Java_com_rain_browser_engine_insee_diagnostic_InseeNative_runCorrectedProbe(
    JNIEnv* env, jobject /* receiver */) {
  const std::string output = RunCorrectedProbe();
  return env->NewStringUTF(output.c_str());
}
