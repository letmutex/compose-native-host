#include "HostLogging.h"
#include "NativeHostExports.h"
#include <windows.h>
#include <atomic>
#include <cstdio>
#include <mutex>
#include <string>
#include <vector>

namespace {

enum class LoggingState : int {
    Uninitialized = 0,
    Enabled = 1,
    Disabled = 2,
};

struct PendingPhaseLog {
    double durationMs;
    std::string name;
};

constexpr size_t kMaxPendingPhaseLogs = 64;

std::atomic<int> g_loggingState{static_cast<int>(LoggingState::Uninitialized)};
std::mutex g_loggingMutex;
std::vector<PendingPhaseLog> g_pendingPhaseLogs;

ULARGE_INTEGER GetAppProcessStartTime() {
    static ULARGE_INTEGER startTime = []() {
        FILETIME ftCreation, ftExit, ftKernel, ftUser;
        ULARGE_INTEGER ul = { 0 };
        if (GetProcessTimes(GetCurrentProcess(), &ftCreation, &ftExit, &ftKernel, &ftUser)) {
            ul.LowPart = ftCreation.dwLowDateTime;
            ul.HighPart = ftCreation.dwHighDateTime;
            return ul;
        }
        FILETIME ftNow;
        GetSystemTimePreciseAsFileTime(&ftNow);
        ul.LowPart = ftNow.dwLowDateTime;
        ul.HighPart = ftNow.dwHighDateTime;
        return ul;
    }();
    return startTime;
}

double GetElapsedMillisSinceProcessStart() {
    FILETIME ftNow;
    GetSystemTimePreciseAsFileTime(&ftNow);
    ULARGE_INTEGER ulNow;
    ulNow.LowPart = ftNow.dwLowDateTime;
    ulNow.HighPart = ftNow.dwHighDateTime;

    ULARGE_INTEGER ulStart = GetAppProcessStartTime();
    return (ulNow.QuadPart > ulStart.QuadPart)
        ? static_cast<double>(ulNow.QuadPart - ulStart.QuadPart) / 10000.0
        : 0.0;
}

void WritePhaseTimingLine(double durationMs, const char* namePtr) {
    char buffer[512];
    snprintf(buffer, sizeof(buffer), "[NativeHost] [%.2f ms] Phase: %s\n", durationMs, namePtr);
    std::fputs(buffer, stdout);
    std::fflush(stdout);
}

} // namespace

void SetHostLoggingEnabled(bool enabled) {
    std::vector<PendingPhaseLog> pending;
    {
        std::lock_guard<std::mutex> lock(g_loggingMutex);
        g_loggingState.store(
            static_cast<int>(enabled ? LoggingState::Enabled : LoggingState::Disabled),
            std::memory_order_release
        );
        pending = std::move(g_pendingPhaseLogs);
        g_pendingPhaseLogs.clear();
    }

    if (enabled) {
        for (const auto& entry : pending) {
            WritePhaseTimingLine(entry.durationMs, entry.name.c_str());
        }
    }
}

bool IsHostLoggingEnabled() {
    return g_loggingState.load(std::memory_order_acquire) == static_cast<int>(LoggingState::Enabled);
}

void logPhaseTiming(const char* namePtr) {
    if (!namePtr) return;

    int state = g_loggingState.load(std::memory_order_acquire);
    if (state == static_cast<int>(LoggingState::Disabled)) {
        return;
    }

    double duration = GetElapsedMillisSinceProcessStart();
    if (state == static_cast<int>(LoggingState::Enabled)) {
        WritePhaseTimingLine(duration, namePtr);
        return;
    }

    bool shouldWriteNow = false;
    {
        std::lock_guard<std::mutex> lock(g_loggingMutex);
        int lockedState = g_loggingState.load(std::memory_order_relaxed);
        if (lockedState == static_cast<int>(LoggingState::Uninitialized)) {
            if (g_pendingPhaseLogs.size() < kMaxPendingPhaseLogs) {
                g_pendingPhaseLogs.push_back({duration, namePtr});
            }
            return;
        }
        shouldWriteNow = (lockedState == static_cast<int>(LoggingState::Enabled));
    }

    if (shouldWriteNow) {
        WritePhaseTimingLine(duration, namePtr);
    }
}
