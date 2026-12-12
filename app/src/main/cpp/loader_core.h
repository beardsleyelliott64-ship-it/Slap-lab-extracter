#pragma once
#include <dlfcn.h>
#include <string>
// Returns "OK ..." or "ERROR ...". Runs plugin code in the CALLING process only.
inline std::string loadPlugin(const char* path) {
    void* h = dlopen(path, RTLD_NOW | RTLD_GLOBAL);
    if (!h) { const char* e = dlerror(); return std::string("ERROR dlopen: ") + (e ? e : "unknown"); }
    // Zeroed scratch space stands in for QuestLoader's ModInfo argument.
    alignas(16) static unsigned char info[4096];
    std::string called;
    for (const char* n : {"setup", "init", "load"}) {
        if (auto f = reinterpret_cast<void (*)(void*)>(dlsym(h, n))) { f(info); called += std::string(" ") + n; }
    }
    return called.empty() ? "OK library opened; no lifecycle functions" : "OK called:" + called;
}
