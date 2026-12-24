package letmutex.compose.nativehost

import kotlin.test.Test
import kotlin.test.assertFalse

class LinuxRuntimeTest {
    @Test
    fun nativeHostIsUnavailableAndSkipsContent() {
        assertFalse(isComposeNativeHostAvailable())
        assertFalse(isComposeNativeHostSharedLibraryRuntime())
        ComposeNativeHost { error("Linux must not invoke hosted content") }
        logPhaseTiming("test")
    }
}
