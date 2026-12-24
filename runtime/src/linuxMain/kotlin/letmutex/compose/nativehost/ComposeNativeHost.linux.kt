package letmutex.compose.nativehost

import androidx.compose.runtime.Composable

actual fun ComposeNativeHost(content: @Composable ComposeNativeHostScope.() -> Unit) = Unit

actual fun isComposeNativeHostAvailable(): Boolean = false

internal actual fun isComposeNativeHostSharedLibraryRuntime(): Boolean = false

internal actual fun logPhaseTiming(name: String) = Unit
