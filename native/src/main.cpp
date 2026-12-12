#include <android/log.h>
#include <string>
#define LOG_TAG "PhantomGTagInfo"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
struct ModInfo { std::string id; std::string version; };
extern "C" __attribute__((visibility("default"))) void setup(ModInfo& info) {
    info.id = "phantom-gtag-info"; info.version = "0.1.0";
}
extern "C" __attribute__((visibility("default"))) void init() {
    LOGI("Phantom Gorilla Tag Info module initialized.");
}
extern "C" __attribute__((visibility("default"))) void load() {
    LOGI("Phantom GTag module loaded. Native loader starter only; no game UI hooks yet.");
}
