package com.mohamadrezalak.pianomidi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * رفتار ضدِ flapping و صف‌بندی اتصال. این تست‌ها بدون گوشی اجرا می‌شوند.
 */
class ConnectionCoordinatorTest {

    private val debounce = 300L

    private fun coordinator() = ConnectionCoordinator(debounceMs = debounce)

    @Test
    fun `initial scan connects immediately without waiting`() {
        // پیانوی از قبل وصل‌شده نباید ۳۰۰ms صبر کند؛ این کندی محسوس بود.
        val c = coordinator()
        val action = c.onInitialScan(deviceId = 2)
        assertTrue(action is ConnectionCoordinator.Action.ConnectNow)
        c.onConnected(2, 110, (action as ConnectionCoordinator.Action.ConnectNow).generation)
        assertEquals(2, c.activeDeviceId)
    }

    @Test
    fun `initial scan runs only once`() {
        val c = coordinator()
        c.onInitialScan(1)
        assertEquals(ConnectionCoordinator.Action.None, c.onInitialScan(2))
    }

    @Test
    fun `device added after the first scan still goes through debounce`() {
        val c = coordinator()
        c.onInitialScan(1)
        val action = c.onDeviceAdded(2, 90, now = 5_000)
        assertTrue(action is ConnectionCoordinator.Action.WaitForStability)
    }

    @Test
    fun `first device waits for the debounce window`() {
        val c = coordinator()
        val action = c.onDeviceAdded(deviceId = 1, score = 110, now = 0L)
        assertEquals(ConnectionCoordinator.Action.WaitForStability(1, debounce), action)
        assertNull(c.activeDeviceId)
    }

    @Test
    fun `stable device connects after the window and gets a generation`() {
        val c = coordinator()
        c.onDeviceAdded(1, 110, now = 0L)
        val action = c.onStable(1)
        assertTrue(action is ConnectionCoordinator.Action.ConnectNow)
        val generation = (action as ConnectionCoordinator.Action.ConnectNow).generation
        assertTrue(c.isCurrent(generation))

        c.onConnected(1, 110, generation)
        assertEquals(1, c.activeDeviceId)
        assertTrue(c.isConnected)
    }

    @Test
    fun `repeated add events inside the window do not open twice`() {
        val c = coordinator()
        c.onDeviceAdded(1, 110, 0L)
        // USB در حال flapping: چند باره وصل/قطع می‌شود.
        c.onDeviceRemoved(1)
        // بعد از قطع، پنجرهٔ پایداری از نو شروع می‌شود (محافظه‌کارانه و درست‌تر).
        val again = c.onDeviceAdded(1, 110, 50L)
        assertEquals(ConnectionCoordinator.Action.WaitForStability(1, debounce), again)
    }

    @Test
    fun `a device that disappears before the window never connects`() {
        val c = coordinator()
        c.onDeviceAdded(1, 110, 0L)
        c.onDeviceRemoved(1)
        assertEquals(ConnectionCoordinator.Action.None, c.onStable(1))
    }

    @Test
    fun `stale async response is discarded`() {
        val c = coordinator()
        c.onDeviceAdded(1, 110, 0L)
        val action = c.onStable(1) as ConnectionCoordinator.Action.ConnectNow
        // قبل از باز شدن، دستگاه قطع شد.
        c.onDeviceRemoved(1)
        assertFalse(c.isCurrent(action.generation))
        assertFalse(c.onConnected(1, 110, action.generation))
        assertNull("پاسخ کهنه نباید دستگاه را وصل کند", c.activeDeviceId)
    }

    @Test
    fun `a better device replaces the current one`() {
        val c = coordinator()
        c.onDeviceAdded(1, score = 20, now = 0L)
        val first = c.onStable(1) as ConnectionCoordinator.Action.ConnectNow
        c.onConnected(1, 20, first.generation)

        // پیانو با امتیاز بالاتر وصل می‌شود.
        val action = c.onDeviceAdded(2, score = 110, now = 1000L)
        assertTrue(action is ConnectionCoordinator.Action.WaitForStability)
        val second = c.onStable(2) as ConnectionCoordinator.Action.ConnectNow
        assertEquals("تا اتصال تازه، دستگاه قبلی سر جایش است", 1, c.activeDeviceId)
        c.onConnected(2, 110, second.generation)
        assertEquals(2, c.activeDeviceId)
    }

    @Test
    fun `a worse device does not replace the current one`() {
        val c = coordinator()
        c.onDeviceAdded(1, score = 110, now = 0L)
        val first = c.onStable(1) as ConnectionCoordinator.Action.ConnectNow
        c.onConnected(1, 110, first.generation)

        val action = c.onDeviceAdded(2, score = 20, now = 1000L)
        assertEquals(ConnectionCoordinator.Action.None, action)
        assertEquals(1, c.activeDeviceId)
    }

    @Test
    fun `re-adding the connected device is a no-op`() {
        val c = coordinator()
        c.onDeviceAdded(1, 110, 0L)
        val action = c.onStable(1) as ConnectionCoordinator.Action.ConnectNow
        c.onConnected(1, 110, action.generation)
        assertEquals(ConnectionCoordinator.Action.None, c.onDeviceAdded(1, 110, 2000L))
        assertEquals(1, c.activeDeviceId)
    }

    @Test
    fun `connect failure allows a retry`() {
        val c = coordinator()
        c.onDeviceAdded(1, 110, 0L)
        val action = c.onStable(1) as ConnectionCoordinator.Action.ConnectNow
        c.onConnectFailed(1)
        assertNull(c.activeDeviceId)
        assertFalse(c.isCurrent(action.generation))
        assertTrue(c.onDeviceAdded(1, 110, 500L) is ConnectionCoordinator.Action.WaitForStability)
    }

    @Test
    fun `zero debounce reports the shortest wait (handler fires immediately)`() {
        // با debounce صفر، مسیر همیشه WaitForStability با تأخیر صفر است؛ یعنی یک نقطهٔ کد
        // بیشتر برای «بررسی پایداری» وجود ندارد.
        val c = ConnectionCoordinator(debounceMs = 0L)
        assertEquals(
            ConnectionCoordinator.Action.WaitForStability(1, 0L),
            c.onDeviceAdded(1, 110, 0L),
        )
        assertTrue(c.onStable(1) is ConnectionCoordinator.Action.ConnectNow)
    }

    @Test
    fun `device removed while opening invalidates the generation`() {
        // باگ واقعی: اگر دستگاه قبل از پاسخ openDevice قطع شود، پاسخ دیررس نباید وصل کند.
        val c = coordinator()
        c.onDeviceAdded(1, 110, 0L)
        val action = c.onStable(1) as ConnectionCoordinator.Action.ConnectNow
        assertTrue(c.isCurrent(action.generation))

        c.onDeviceRemoved(1)

        assertFalse("نسل باید باطل شود", c.isCurrent(action.generation))
        assertFalse(c.onConnected(1, 110, action.generation))
        assertNull(c.activeDeviceId)
    }

    @Test
    fun `disconnect invalidates in-flight work`() {
        val c = coordinator()
        c.onDeviceAdded(1, 110, 0L)
        val action = c.onStable(1) as ConnectionCoordinator.Action.ConnectNow
        c.onDeviceRemoved(1)
        assertFalse(c.isCurrent(action.generation))
        // دستگاه دیگری که در راه است هم باید از نو شروع کند.
        val next = c.onDeviceAdded(2, 90, 400L)
        assertEquals(ConnectionCoordinator.Action.WaitForStability(2, debounce), next)
        assertTrue(c.isDebounceEnabled)
    }
}
