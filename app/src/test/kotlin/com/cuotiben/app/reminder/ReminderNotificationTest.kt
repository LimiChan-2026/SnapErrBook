package com.cuotiben.app.reminder

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * L3：提醒通知的渠道、内容与权限拒绝分支（不验证 08:00 定时）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = com.cuotiben.app.SnapErrBookApplication::class)
class ReminderNotificationTest {

    private val app get() = RuntimeEnvironment.getApplication()
    private val notificationId = 1001

    @Test
    fun postsNotificationWithChannelAndCount() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        NotificationHelper.notifyDue(app, 3)

        val manager = app.getSystemService(NotificationManager::class.java)
        val notification: Notification? = shadowOf(manager).getNotification(notificationId)
        assertNotNull("notification should be posted", notification)
        assertEquals("review_reminder", notification!!.channelId)

        val text = notification.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        assertTrue("text=$text", text.contains("3"))
        assertNotNull(manager.getNotificationChannel("review_reminder"))
    }

    @Test
    fun skipsWhenPermissionDenied() {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)

        NotificationHelper.notifyDue(app, 5)

        val manager = app.getSystemService(NotificationManager::class.java)
        assertNull(shadowOf(manager).getNotification(notificationId))
    }
}
