package letmutex.compose.nativehost.plugin

import java.util.Locale

enum class ComposeNativeHostTargetRuntime {
    Jvm,
    SharedLibrary,
}

internal val hostOsPrefix: String?
    get() {
        val os = System.getProperty("os.name").lowercase(Locale.US)
        return when {
            os.startsWith("windows") -> "windows"
            os.startsWith("mac") || os == "darwin" -> "macos"
            else -> null
        }
    }

internal val ComposeNativeHostTargetRuntime.plistValue: String
    get() =
        when (this) {
            ComposeNativeHostTargetRuntime.Jvm -> "jvm"
            ComposeNativeHostTargetRuntime.SharedLibrary -> "sharedLibrary"
        }

internal val ComposeNativeHostTargetRuntime.taskPrefix: String
    get() {
        val prefix = checkNotNull(hostOsPrefix)
        return when (this) {
            ComposeNativeHostTargetRuntime.Jvm -> prefix
            ComposeNativeHostTargetRuntime.SharedLibrary -> "${prefix}NativeImage"
        }
    }

